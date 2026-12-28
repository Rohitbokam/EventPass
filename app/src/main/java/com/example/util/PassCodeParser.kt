package com.example.util

import java.net.URI
import java.util.Locale

/** Accept only a single, explicitly recognizable admission code. No fuzzy admission. */
object PassCodeParser {
    private val tokenPattern = Regex("^[A-Z0-9]{4,8}$")
    private val label = Regex(
        """(?im)^\s*(?:[•*]\s*)?(?:admission\s+token|admission\s+code|pass\s+code|ticket\s+code|entry\s+code|token|pass\s+token)\s*[:=]?\s*(?:\n\s*)?([A-Za-z0-9]{4,8})\s*$"""
    )
    private val morseLabel = Regex("(?i)^\\s*morse(?:\\s+code(?:\\s+pattern)?)?\\s*[:=]?\\s*")
    private val morsePattern = Regex("^[.\\-•—·–_*~\\s]+$")
    private val urlPattern = Regex("""(?i)(?:https?://eventpass\.app/ticket/|eventpass://ticket/)[A-Za-z0-9]{4,8}(?![A-Za-z0-9])""")

    private fun normalizeToken(value: String): String? {
        val token = value.trim().uppercase(Locale.ROOT)
        return token.takeIf { tokenPattern.matches(it) && it.any(Char::isLetter) && it.any(Char::isDigit) }
    }

    private fun fromUrl(value: String): String? {
        val uri = runCatching { URI(value.trim()) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        val host = uri.host?.lowercase(Locale.ROOT)
        if (uri.userInfo != null || uri.port != -1) return null
        val code = when {
            (scheme == "https" || scheme == "http") && host == "eventpass.app" ->
                uri.path?.takeIf { it.startsWith("/ticket/") }?.removePrefix("/ticket/")
            scheme == "eventpass" && host == "ticket" -> uri.path?.removePrefix("/")
            else -> null
        }
        return code?.let(::normalizeToken)
    }

    private fun fromMorse(value: String): String? {
        val stripped = morseLabel.replace(value.trim(), "")
        if (!morsePattern.matches(stripped)) return null
        val canonical = stripped.replace('•', '.').replace('·', '.').replace('*', '.')
            .replace('—', '-').replace('–', '-').replace('_', '-').replace('~', '-')
            .trim().split(Regex("\\s+")).joinToString(" ")
        val decoded = MorseCodeHelper.morseToText(canonical)
        val normalized = normalizeToken(decoded) ?: return null
        // The legacy decoder silently drops invalid symbols; round-trip to reject them.
        return normalized.takeIf { MorseCodeHelper.textToMorseRaw(it) == canonical }
    }

    fun parse(raw: String): String? {
        val input = raw.trim()
        if (input.isBlank() || input.length > 4096) return null
        normalizeToken(input)?.let { return it }
        fromUrl(input)?.let { return it }
        fromMorse(input)?.let { return it }
        // Don't reinterpret a wholly unrelated URL as an OCR document.
        if (input.contains("://") && !input.contains('\n')) return null
        val candidates = linkedSetOf<String>()
        label.findAll(input).forEach { normalizeToken(it.groupValues[1])?.let(candidates::add) }
        urlPattern.findAll(input).forEach { fromUrl(it.value)?.let(candidates::add) }
        for (line in input.lines()) fromMorse(line)?.let(candidates::add)
        return candidates.singleOrNull()
    }
}
