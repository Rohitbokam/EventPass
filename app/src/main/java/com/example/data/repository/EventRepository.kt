package com.example.data.repository

import com.example.data.local.EventDao
import com.example.data.model.EventEntity
import com.example.data.model.EventWithGuests
import com.example.data.model.GuestTicketEntity
import com.example.data.model.GuestWithEvent
import com.example.util.MorseCodeHelper
import kotlinx.coroutines.flow.Flow
import java.util.UUID

sealed class VerificationResult {
    data class Success(val guest: GuestTicketEntity, val event: EventEntity?, val verifiedTime: Long) : VerificationResult()
    data class AlreadyVerified(val guest: GuestTicketEntity, val event: EventEntity?, val originalVerifiedTime: Long) : VerificationResult()
    data class EventNotLive(val guest: GuestTicketEntity, val event: EventEntity) : VerificationResult()
    data class InvalidTicket(val rawToken: String, val message: String) : VerificationResult()
}

class EventRepository(private val eventDao: EventDao) {

    val allEventsWithGuests: Flow<List<EventWithGuests>> = eventDao.getAllEventsWithGuests()

    fun getEventWithGuests(eventId: Long): Flow<EventWithGuests?> {
        return eventDao.getEventWithGuestsById(eventId)
    }

    fun getGuestsForEvent(eventId: Long): Flow<List<GuestTicketEntity>> {
        return eventDao.getGuestsForEvent(eventId)
    }

    suspend fun getGuestsListForEvent(eventId: Long): List<GuestTicketEntity> {
        return eventDao.getGuestsListForEvent(eventId)
    }

    suspend fun getEventById(eventId: Long): EventEntity? {
        return eventDao.getEventById(eventId)
    }

    suspend fun getGuestWithEventByToken(token: String): GuestWithEvent? {
        var cleaned = token.trim()
        if (cleaned.contains("•") || cleaned.contains("—") || cleaned.matches(Regex("^[.\\- /_~*·]+$"))) {
            val decoded = MorseCodeHelper.morseToText(cleaned)
            if (decoded.isNotBlank()) {
                cleaned = decoded.trim()
            }
        }

        val direct = eventDao.getGuestWithEventByQrToken(cleaned)
        if (direct != null) return direct

        // Try extracting from labeled patterns or URLs
        val candidates = extractAllTokenCandidates(token)
        for (cand in candidates) {
            val found = eventDao.getGuestWithEventByQrToken(cand)
            if (found != null) return found
        }

        // Try fuzzy OCR variant matching
        for (cand in candidates + listOf(cleaned)) {
            val fuzzyMatch = findGuestByFuzzyOcrToken(cand)
            if (fuzzyMatch != null) return fuzzyMatch
        }

        return try {
            val asLong = cleaned.toLongOrNull()
            if (asLong != null) {
                val guest = eventDao.getGuestById(asLong)
                if (guest != null) {
                    val event = eventDao.getEventById(guest.eventId)
                    GuestWithEvent(guest, event)
                } else null
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun extractAllTokenCandidates(rawInput: String): List<String> {
        val candidates = linkedSetOf<String>()
        val text = rawInput.trim()

        // 1. Regex for labeled tokens: "TOKEN: 7K9X2", "• Token: 7K9X2", "Pass Code: 7K9X2", "Admission Token: 7K9X2", "Ticket: 7K9X2"
        val labeledRegex = Regex("(?i)(?:•|\\*|-+)?\\s*(?:admission\\s*token|admission\\s*pass|admission\\s*code|pass\\s*code|ticket\\s*code|entry\\s*code|pass\\s*token|ticket\\s*token|entry\\s*token|pass\\s*id|token|ticket|pass|code|ref)\\s*[:=#\\-–—]+\\s*([A-Za-z0-9\\-_]{3,16})")
        labeledRegex.findAll(text).forEach { m ->
            candidates.add(m.groupValues[1].trim().uppercase())
        }

        // 1b. Labeled tokens without colon: "Pass Code 7K9X2", "Admission Token 7K9X2", "Token 7K9X2"
        val labeledNoColonRegex = Regex("(?i)(?:admission\\s*token|admission\\s*pass|admission\\s*code|pass\\s*code|ticket\\s*code|entry\\s*code|pass\\s*token|entry\\s*token|pass\\s*id|token|pass|code)\\s+([0-9A-Za-z]{4,8})\\b")
        labeledNoColonRegex.findAll(text).forEach { m ->
            candidates.add(m.groupValues[1].trim().uppercase())
        }

        // 2. Regex for EP- prefix tokens (e.g. EP-01-A9B2)
        val epRegex = Regex("(?i)\\b(EP-[A-Za-z0-9\\-_]{3,14})\\b")
        epRegex.findAll(text).forEach { m ->
            candidates.add(m.groupValues[1].trim().uppercase())
        }

        // 3. Regex for ticket URLs
        val urlRegex = Regex("(?i)(?:ticket|pass)/([A-Za-z0-9\\-_]{3,16})")
        urlRegex.findAll(text).forEach { m ->
            candidates.add(m.groupValues[1].trim().uppercase())
        }
        val queryRegex = Regex("(?i)[?&]token=([A-Za-z0-9\\-_]{3,16})")
        queryRegex.findAll(text).forEach { m ->
            candidates.add(m.groupValues[1].trim().uppercase())
        }

        // 4. Lines with Morse dot-dash patterns (supports optional 'Morse:' label)
        val lines = text.split("\n")
        for (line in lines) {
            val stripped = line.replace(Regex("(?i)^.*?morse(?:\\s*code)?[:\\s=#\\-–—]*"), "").trim()
            if (stripped.length >= 3 && stripped.count { it == '•' || it == '—' || it == '.' || it == '-' || it == '_' || it == '*' || it == '·' } >= 3) {
                val decoded = MorseCodeHelper.morseToText(stripped)
                if (decoded.isNotBlank() && decoded.length in 3..16) {
                    candidates.add(decoded.uppercase())
                }
            }
        }

        // 5. Individual alphanumeric tokens of length 4..8 containing both digits and letters (allows 0-9 and A-Z for OCR fuzzy swaps)
        val words = text.split(Regex("[\\s,;:\n\r()\"'\\[\\]]+"))
        for (w in words) {
            val cleanWord = w.trim().trim('.', ',', ':', ';', '!', '?', '-', '_', '•', '—', '`', '\'', '"', '*', '#').uppercase()
            if (cleanWord.length in 4..8 && 
                cleanWord.matches(Regex("^[0-9A-Z]{4,8}$")) &&
                cleanWord.any { it.isDigit() } &&
                cleanWord.any { it.isLetter() }
            ) {
                candidates.add(cleanWord)
            }
        }

        return candidates.toList()
    }

    private suspend fun findGuestByFuzzyOcrToken(token: String): GuestWithEvent? {
        val upper = token.uppercase().trim()
        if (upper.length !in 3..8) return null

        // Test common OCR character swaps
        val charSwaps = mapOf(
            '0' to listOf('O', 'Q', 'D'),
            'O' to listOf('0', 'Q', 'D'),
            '1' to listOf('I', 'L'),
            'I' to listOf('1', 'L'),
            '8' to listOf('B'),
            'B' to listOf('8'),
            '5' to listOf('S'),
            'S' to listOf('5'),
            '2' to listOf('Z'),
            'Z' to listOf('2')
        )

        for ((targetChar, replacements) in charSwaps) {
            if (upper.contains(targetChar)) {
                for (rep in replacements) {
                    val variant = upper.replace(targetChar, rep)
                    val found = eventDao.getGuestWithEventByQrToken(variant)
                    if (found != null) return found
                }
            }
        }
        return null
    }

    private suspend fun generateUniqueGuestToken(): String {
        var token: String
        do {
            token = MorseCodeHelper.generateShortToken(5)
        } while (eventDao.getGuestByQrToken(token) != null)
        return token
    }

    suspend fun createEventWithGuests(
        event: EventEntity,
        guestInputs: List<Pair<String, Pair<String, String>>> // Name to (Email, Phone)
    ): Long {
        val eventId = eventDao.insertEvent(event)
        val guests = guestInputs.map { (name, contact) ->
            val (email, phone) = contact
            val uniqueToken = generateUniqueGuestToken()
            val passLink = "https://eventpass.app/ticket/$uniqueToken"
            GuestTicketEntity(
                eventId = eventId,
                guestName = name.trim(),
                email = email.trim(),
                phone = phone.trim(),
                qrToken = uniqueToken,
                passUrl = passLink,
                isVerified = false
            )
        }
        if (guests.isNotEmpty()) {
            eventDao.insertGuests(guests)
        }
        return eventId
    }

    suspend fun addGuestToEvent(eventId: Long, name: String, email: String, phone: String): GuestTicketEntity {
        val uniqueToken = generateUniqueGuestToken()
        val passLink = "https://eventpass.app/ticket/$uniqueToken"
        val guest = GuestTicketEntity(
            eventId = eventId,
            guestName = name.trim(),
            email = email.trim(),
            phone = phone.trim(),
            qrToken = uniqueToken,
            passUrl = passLink,
            isVerified = false
        )
        val id = eventDao.insertGuest(guest)
        return guest.copy(id = id)
    }

    suspend fun verifyTicket(rawToken: String): VerificationResult {
        var cleanedToken = rawToken.trim()

        // 1. Direct or decoded Morse check
        var match = getGuestWithEventByToken(rawToken)

        if (match == null) {
            // Try all token candidates from raw input
            val candidates = extractAllTokenCandidates(rawToken)
            for (cand in candidates) {
                val found = getGuestWithEventByToken(cand)
                if (found != null) {
                    match = found
                    cleanedToken = cand
                    break
                }
            }
        }

        if (match == null) {
            return VerificationResult.InvalidTicket(
                rawToken = cleanedToken,
                message = "Pass code '$cleanedToken' not found in system"
            )
        }

        val guest = match.guest
        val event = match.event

        // Check if event is currently LIVE (Scanner strictly processes active event passes only)
        if (event == null || event.isDraft || !event.isLive) {
            return VerificationResult.EventNotLive(
                guest = guest,
                event = event ?: EventEntity(
                    id = 0,
                    title = "Inactive Event",
                    date = "",
                    time = "",
                    venue = "",
                    isLive = false,
                    isDraft = true
                )
            )
        }

        if (guest.isVerified) {
            return VerificationResult.AlreadyVerified(
                guest = guest,
                event = match.event,
                originalVerifiedTime = guest.verifiedAt ?: System.currentTimeMillis()
            )
        }

        val currentTime = System.currentTimeMillis()
        eventDao.updateVerification(guest.qrToken, isVerified = true, timestamp = currentTime)
        val updatedGuest = guest.copy(isVerified = true, verifiedAt = currentTime)
        return VerificationResult.Success(
            guest = updatedGuest,
            event = match.event,
            verifiedTime = currentTime
        )
    }

    suspend fun toggleEventLiveStatus(eventId: Long, isLive: Boolean) {
        eventDao.updateEventLiveStatus(eventId, isLive)
    }

    suspend fun toggleManualVerification(guestId: Long, verify: Boolean) {
        val guest = eventDao.getGuestById(guestId) ?: return
        val timestamp = if (verify) System.currentTimeMillis() else null
        eventDao.updateVerification(guest.qrToken, isVerified = verify, timestamp = timestamp)
    }

    suspend fun markSmsSent(guestId: Long) {
        eventDao.updateSmsSentStatus(guestId, smsSent = true, timestamp = System.currentTimeMillis())
    }

    suspend fun markEmailSent(guestId: Long) {
        eventDao.updateEmailSentStatus(guestId, emailSent = true, timestamp = System.currentTimeMillis())
    }

    suspend fun getAllEventsList(): List<EventEntity> {
        return eventDao.getAllEventsList()
    }

    suspend fun updateEvent(event: EventEntity) {
        eventDao.updateEvent(event)
    }

    suspend fun deleteEvent(event: EventEntity) {
        eventDao.deleteEvent(event)
    }

    suspend fun deleteGuest(guest: GuestTicketEntity) {
        eventDao.deleteGuest(guest)
    }
}
