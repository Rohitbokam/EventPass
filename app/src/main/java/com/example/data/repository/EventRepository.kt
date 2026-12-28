package com.example.data.repository

import com.example.data.local.EventDao
import com.example.data.model.EventEntity
import com.example.data.model.EventWithGuests
import com.example.data.model.GuestTicketEntity
import com.example.data.model.GuestWithEvent
import com.example.util.MorseCodeHelper
import kotlinx.coroutines.flow.Flow
import com.example.util.PassCodeParser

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
        val code = PassCodeParser.parse(token) ?: return null
        return eventDao.getGuestWithEventByQrToken(code)
    }

    private suspend fun generateUniqueGuestToken(reserved: Set<String> = emptySet()): String {
        var token: String
        do {
            token = MorseCodeHelper.generateShortToken(5)
        } while (token in reserved || eventDao.getGuestByQrToken(token) != null)
        return token
    }

    suspend fun createEventWithGuests(
        event: EventEntity,
        guestInputs: List<Pair<String, Pair<String, String>>> // Name to (Email, Phone)
    ): Long {
        val reserved = mutableSetOf<String>()
        val guests = guestInputs.map { (name, contact) ->
            val (email, phone) = contact
            val uniqueToken = generateUniqueGuestToken(reserved)
            reserved.add(uniqueToken)
            val passLink = "https://eventpass.app/ticket/$uniqueToken"
            GuestTicketEntity(
                eventId = 0,
                guestName = name.trim(),
                email = email.trim(),
                phone = phone.trim(),
                qrToken = uniqueToken,
                passUrl = passLink,
                isVerified = false
            )
        }
        return eventDao.insertEventWithGuests(event, guests)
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
        val code = PassCodeParser.parse(rawToken)
            ?: return VerificationResult.InvalidTicket(rawToken.take(120), "Enter one exact admission code or its Morse pattern.")
        val match = eventDao.getGuestWithEventByQrToken(code)
            ?: return VerificationResult.InvalidTicket(code, "Pass code not found in system")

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
        if (eventDao.claimVerification(guest.id, currentTime) == 1) {
            return VerificationResult.Success(guest.copy(isVerified = true, verifiedAt = currentTime), event, currentTime)
        }
        // A competing scanner callback or status change may have won after our read.
        val latest = eventDao.getGuestWithEventByQrToken(code)
            ?: return VerificationResult.InvalidTicket(code, "Pass was removed")
        val latestEvent = latest.event
        if (latestEvent == null || latestEvent.isDraft || !latestEvent.isLive) {
            return VerificationResult.EventNotLive(latest.guest, latestEvent ?: event)
        }
        if (latest.guest.isVerified) {
            return VerificationResult.AlreadyVerified(latest.guest, latestEvent, latest.guest.verifiedAt ?: currentTime)
        }
        return VerificationResult.InvalidTicket(code, "Pass status changed. Try again.")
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
