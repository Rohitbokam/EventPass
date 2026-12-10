package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.example.data.model.EventEntity
import com.example.data.model.GuestTicketEntity

object DispatchHelper {

    fun formatInvitationMessage(
        guestName: String,
        event: EventEntity,
        qrToken: String
    ): String {
        val morseDisplay = MorseCodeHelper.textToMorseDisplay(qrToken.take(12))
        val notes = if (event.description.isNotBlank()) "\nNotes: ${event.description}" else ""
        return buildString {
            append("ADMISSION PASS: ").append(event.title).append("\n\n")
            append("Hello ").append(guestName).append(",\n")
            append("You are confirmed to attend ").append(event.title).append(".\n\n")
            append("Date: ").append(event.date).append("\n")
            append("Time: ").append(event.time).append("\n")
            append("Venue: ").append(event.venue).append(notes).append("\n\n")
            append("MORSE CODE PASS:\n")
            append(morseDisplay).append("\n\n")
            append("TOKEN: ").append(qrToken).append("\n\n")
            append("Present this Morse Code pass at the venue entrance for optical scanner verification.\n\n")
            append("— Sent via EventPass")
        }
    }

    fun formatEmailSubject(event: EventEntity, guestName: String = ""): String {
        return if (guestName.isNotBlank()) {
            "Official Morse Code Admission Pass: ${event.title} - $guestName"
        } else {
            "Official Morse Code Admission Pass: ${event.title}"
        }
    }

    fun formatEmailBody(
        guestName: String,
        event: EventEntity,
        qrToken: String
    ): String {
        val morseDisplay = MorseCodeHelper.textToMorseDisplay(qrToken.take(14))
        val notes = if (event.description.isNotBlank()) "Notes: ${event.description}\n\n" else ""
        return buildString {
            append("Hello ").append(guestName).append(",\n\n")
            append("You are cordially invited to attend ").append(event.title).append(".\n\n")
            append("EVENT DETAILS\n")
            append("• Event: ").append(event.title).append("\n")
            append("• Date:  ").append(event.date).append("\n")
            append("• Time:  ").append(event.time).append("\n")
            append("• Venue: ").append(event.venue).append("\n\n")
            if (notes.isNotBlank()) {
                append(notes)
            }
            append("YOUR MORSE CODE ADMISSION PASS\n")
            append("• Attendee: ").append(guestName).append("\n")
            append("• Token: ").append(qrToken).append("\n")
            append("• Morse Pattern:\n").append(morseDisplay).append("\n\n")
            append("ENTRY INSTRUCTIONS\n")
            append("1. Present your Morse Code admission pass at the entrance.\n")
            append("2. Door staff will scan the optical Morse code pattern.\n")
            append("3. Each admission pass is single-use and permanently verified upon entrance.\n\n")
            append("We look forward to welcoming you to ").append(event.title).append("!\n\n")
            append("Best regards,\n")
            append(event.title).append(" Organizing Team\n\n")
            append("______________________________________\n")
            append("Powered by EventPass • Smart Admission & Pass Verification")
        }
    }

    fun formatBatchEmailBody(
        event: EventEntity,
        guestList: List<GuestTicketEntity>
    ): String {
        val passesList = guestList.joinToString("\n\n") { g ->
            val morse = MorseCodeHelper.textToMorseDisplay(g.qrToken.take(10))
            "• ${g.guestName} (Token: ${g.qrToken})\n  Morse: $morse"
        }

        return buildString {
            append("Hello,\n\n")
            append("Here are the Morse Code admission passes for ").append(event.title).append(".\n\n")
            append("EVENT INFORMATION\n")
            append("• Event: ").append(event.title).append("\n")
            append("• Date:  ").append(event.date).append("\n")
            append("• Time:  ").append(event.time).append("\n")
            append("• Venue: ").append(event.venue).append("\n\n")
            if (event.description.isNotBlank()) {
                append("Notes: ").append(event.description).append("\n\n")
            }
            append("ATTENDEE MORSE CODE PASSES\n")
            append(passesList).append("\n\n")
            append("ADMISSION & VERIFICATION\n")
            append("Each pass is verified via optical Morse code scanner at the door for one-time admission.\n\n")
            append("Best regards,\n")
            append("Organizing Team\n\n")
            append("— Generated & Sent via EventPass")
        }
    }

    /**
     * Cleans and sanitizes a phone number for SMS sending.
     * Handles Excel float exports (.0), scientific notation (e.g. 9.87E9), leading quotes,
     * spaces, hyphens, and formatting, preserving a leading '+' if present.
     */
    fun cleanPhoneNumber(phoneNumber: String): String {
        var trimmed = phoneNumber.trim()
        if (trimmed.isBlank()) return ""

        // Strip leading single quote from spreadsheet exports (e.g. '+1234567890)
        if (trimmed.startsWith("'")) {
            trimmed = trimmed.substring(1).trim()
        }

        // Handle Excel numeric float export ending with ".0" (e.g. "9876543210.0" -> "9876543210")
        if (trimmed.endsWith(".0")) {
            trimmed = trimmed.substringBeforeLast(".0")
        }

        // Handle scientific notation from spreadsheets (e.g. "9.87654E+09" or "9.87654E9")
        if (trimmed.contains("E+", ignoreCase = true) || trimmed.contains("E", ignoreCase = true)) {
            try {
                val bd = java.math.BigDecimal(trimmed)
                trimmed = bd.toPlainString().substringBefore(".")
            } catch (_: Exception) {}
        }

        val hasPlus = trimmed.startsWith("+")
        val digitsOnly = trimmed.replace(Regex("[^0-9]"), "")
        return if (hasPlus) "+$digitsOnly" else digitsOnly
    }

    /**
     * Compact, ultra-clean 7-bit GSM SMS invitation message.
     * Strictly uses standard 7-bit ASCII characters (dots '.' and dashes '-' for Morse code)
     * so that the message fits within a single standard 160-character SMS segment.
     * Prevents UCS-2 16-bit encoding that would otherwise trigger multi-part SMS bursts and carrier throttling.
     */
    fun formatSmsInvitationMessage(
        guestName: String,
        event: EventEntity,
        qrToken: String
    ): String {
        val morseRaw = MorseCodeHelper.textToMorseRaw(qrToken.take(6))
        return buildString {
            append("EventPass: ").append(event.title.take(25)).append("\n")
            append("Guest: ").append(guestName.take(22)).append("\n")
            append("Date: ").append(event.date).append(" ").append(event.time).append("\n")
            append("Venue: ").append(event.venue.take(28)).append("\n")
            append("Pass Code: ").append(qrToken).append("\n")
            append("Morse: ").append(morseRaw).append("\n")
            append("Show code at door.")
        }
    }

    fun sendSmsDirect(
        context: Context,
        phoneNumber: String,
        message: String
    ): Boolean {
        val cleanPhone = cleanPhoneNumber(phoneNumber)
        if (cleanPhone.length < 5) return false

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) return false

        // Attempt 1: Standard Context-bound SmsManager (Android 12+ / S+)
        try {
            val smsManager: SmsManager? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            if (smsManager != null) {
                val parts = smsManager.divideMessage(message)
                if (parts.size > 1) {
                    smsManager.sendMultipartTextMessage(cleanPhone, null, parts, null, null)
                } else {
                    smsManager.sendTextMessage(cleanPhone, null, message, null, null)
                }
                return true
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Attempt 2: Fallback to default SmsManager instance
        return try {
            @Suppress("DEPRECATION")
            val defaultSmsManager = SmsManager.getDefault()
            val parts = defaultSmsManager.divideMessage(message)
            if (parts.size > 1) {
                defaultSmsManager.sendMultipartTextMessage(cleanPhone, null, parts, null, null)
            } else {
                defaultSmsManager.sendTextMessage(cleanPhone, null, message, null, null)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun launchSmsApp(context: Context, phoneNumber: String, message: String) {
        val cleanPhone = cleanPhoneNumber(phoneNumber)
        val targetNumber = cleanPhone.ifBlank { phoneNumber }
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:${Uri.encode(targetNumber)}")
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("sms:${Uri.encode(targetNumber)}?body=${Uri.encode(message)}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
        }
    }

    fun launchEmailApp(
        context: Context,
        email: String,
        subject: String,
        body: String
    ) {
        val uriString = "mailto:${Uri.encode(email)}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
        val mailtoUri = Uri.parse(uriString)

        try {
            val gmailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
                `package` = "com.google.android.gm"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (context.packageManager.resolveActivity(gmailIntent, 0) != null) {
                context.startActivity(gmailIntent)
                return
            }
        } catch (_: Exception) {}

        try {
            val intent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(Intent.createChooser(fallbackIntent, "Send Admission Pass via Email").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            } catch (_: Exception) {}
        }
    }

    fun launchBatchEmailApp(
        context: Context,
        emails: List<String>,
        subject: String,
        body: String
    ) {
        val validEmails = emails.filter { it.isNotBlank() }
        if (validEmails.isEmpty()) return

        val emailArray = validEmails.toTypedArray()
        val uriString = "mailto:?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
        val mailtoUri = Uri.parse(uriString)

        try {
            val gmailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
                `package` = "com.google.android.gm"
                putExtra(Intent.EXTRA_BCC, emailArray)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (context.packageManager.resolveActivity(gmailIntent, 0) != null) {
                context.startActivity(gmailIntent)
                return
            }
        } catch (_: Exception) {}

        try {
            val intent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
                putExtra(Intent.EXTRA_BCC, emailArray)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_BCC, emailArray)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(Intent.createChooser(fallbackIntent, "Broadcast Invitation Passes").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            } catch (_: Exception) {}
        }
    }

    fun formatWhatsAppPassMessage(
        guestName: String,
        event: EventEntity,
        qrToken: String
    ): String {
        val morseDisplay = MorseCodeHelper.textToMorseDisplay(qrToken.take(12))
        val notes = if (event.description.isNotBlank()) "\n📌 *Notes:* ${event.description}" else ""
        return buildString {
            append("🎫 *OFFICIAL ADMISSION PASS: ").append(event.title).append("*\n\n")
            append("Hello *").append(guestName).append("*,\n")
            append("You are confirmed to attend *").append(event.title).append("*.\n\n")
            append("📅 *Date:* ").append(event.date).append("\n")
            append("⏰ *Time:* ").append(event.time).append("\n")
            append("📍 *Venue:* ").append(event.venue).append(notes).append("\n\n")
            append("⚡ *MORSE CODE PASS:*\n")
            append("`").append(morseDisplay).append("`\n\n")
            append("🔑 *TOKEN:* `").append(qrToken).append("`\n\n")
            append("✨ *Instructions:* Present this Morse Code pass at the entrance for quick optical verification.\n\n")
            append("📲 _Sent via EventPass_")
        }
    }

    /**
     * WhatsApp integration is disabled per user request.
     * Safely redirects to standard ticket pass sharing.
     */
    @Deprecated("WhatsApp integration disabled per user request")
    fun sendWhatsAppDirect(
        context: Context,
        phoneNumber: String,
        message: String
    ): Boolean {
        shareGeneralText(context, message, "Share Admission Pass")
        return true
    }

    /**
     * WhatsApp integration is disabled per user request.
     * Safely redirects to standard ticket pass sharing.
     */
    @Deprecated("WhatsApp integration disabled per user request")
    fun sendWhatsAppPdfPass(
        context: Context,
        guest: GuestTicketEntity,
        event: EventEntity
    ) {
        shareTicketPass(context, guest, event)
    }

    fun shareTicketPass(
        context: Context,
        guest: GuestTicketEntity,
        event: EventEntity
    ) {
        val message = formatInvitationMessage(guest.guestName, event, guest.qrToken)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Morse Code Pass: ${event.title} - ${guest.guestName}")
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Morse Code Pass"))
    }

    fun shareGeneralText(
        context: Context,
        message: String,
        title: String = "Share"
    ) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(shareIntent, title))
    }

    fun triggerHapticFeedback(context: Context, isSuccess: Boolean) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (isSuccess) {
                    val effect = VibrationEffect.createWaveform(longArrayOf(0, 80, 50, 100), -1)
                    vibrator?.vibrate(effect)
                } else {
                    val effect = VibrationEffect.createWaveform(longArrayOf(0, 150, 80, 200), -1)
                    vibrator?.vibrate(effect)
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(if (isSuccess) 150L else 300L)
            }
        } catch (_: Exception) {
            // Ignore if vibration unavailable
        }
    }
}
