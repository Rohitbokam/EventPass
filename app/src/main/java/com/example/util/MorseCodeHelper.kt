package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.util.EnumMap

object MorseCodeHelper {

    private val CHAR_TO_MORSE = mapOf(
        'A' to ".-",    'B' to "-...",  'C' to "-.-.",  'D' to "-..",
        'E' to ".",     'F' to "..-.",  'G' to "--.",   'H' to "....",
        'I' to "..",    'J' to ".---",  'K' to "-.-",   'L' to ".-..",
        'M' to "--",    'N' to "-.",    'O' to "---",   'P' to ".--.",
        'Q' to "--.-",  'R' to ".-.",   'S' to "...",   'T' to "-",
        'U' to "..-",   'V' to "...-",  'W' to ".--",   'X' to "-..-",
        'Y' to "-.--",  'Z' to "--..",
        '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--",
        '4' to "....-", '5' to ".....", '6' to "-....", '7' to "--...",
        '8' to "---..", '9' to "----.",
        '-' to "-....-", '_' to "..--.-", ':' to "---...", ' ' to "/"
    )

    private val MORSE_TO_CHAR = CHAR_TO_MORSE.entries.associate { (k, v) -> v to k }

    private const val TOKEN_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private val secureRandom = SecureRandom()

    /**
     * Generates a concise, high-entropy 4 to 5 character alphanumeric token (e.g. "7K9X2", "M3P8", "4X9K").
     * Always contains both numbers and letters.
     * Omits easily confused characters like 0/O and 1/I for optimal optical accuracy.
     */
    fun generateShortToken(length: Int = 5): String {
        val targetLen = length.coerceIn(4, 5)
        var token: String
        do {
            token = (1..targetLen)
                .map { TOKEN_CHARS[secureRandom.nextInt(TOKEN_CHARS.length)] }
                .joinToString("")
        } while (!token.any { it.isDigit() } || !token.any { it.isLetter() })
        return token
    }

    /**
     * Converts raw text or token string to standard dots & dashes (. and -).
     */
    fun textToMorseRaw(text: String): String {
        return text.uppercase().map { ch ->
            CHAR_TO_MORSE[ch] ?: ""
        }.filter { it.isNotBlank() }.joinToString(" ")
    }

    /**
     * Formats Morse code for display with elegant typographic symbols (• and —).
     */
    fun textToMorseDisplay(text: String): String {
        val raw = textToMorseRaw(text)
        return raw.replace(".", "•").replace("-", "—")
    }

    /**
     * Decodes Morse string (either dots/dashes or •/—) back to plain text.
     */
    fun morseToText(morse: String): String {
        val normalized = morse
            .replace("•", ".")
            .replace("·", ".")
            .replace("*", ".")
            .replace("o", ".")
            .replace("O", ".")
            .replace(",", ".")
            .replace("’", ".")
            .replace("'", ".")
            .replace("`", ".")
            .replace("—", "-")
            .replace("–", "-")
            .replace("_", "-")
            .replace("~", "-")
            .replace("=", "-")
            .trim()

        val words = normalized.split(Regex("[/|]+|\n+"))
        return words.joinToString(" ") { word ->
            val letters = word.trim().split(Regex("\\s+"))
            letters.mapNotNull { code ->
                val cleanCode = code.trim().filter { it == '.' || it == '-' }
                if (cleanCode.isNotEmpty()) MORSE_TO_CHAR[cleanCode]?.toString() else null
            }.joinToString("")
        }.trim()
    }

    /**
     * Generates a high-precision admission pass graphic combining:
     * 1. Ultra-accurate, high-contrast scannable optical matrix barcode
     * 2. Prominent 4-5 char Token typography
     * 3. Distinct Morse Code dots and dashes (• and —)
     * All without enclosing inner border boxes.
     */
    fun generateMorseBitmap(
        morseContent: String,
        tokenLabel: String,
        width: Int = 600,
        height: Int = 360,
        darkColor: Color = Color(0xFF18181B),
        lightColor: Color = Color(0xFFFFFFFF)
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Clean Canvas Background
        val bgPaint = Paint().apply {
            color = lightColor.toArgb()
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Generate Scannable Optical QR Matrix for the token (High contrast & error correction)
        val qrSize = 220
        try {
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H)
                put(EncodeHintType.MARGIN, 1)
                put(EncodeHintType.CHARACTER_SET, "UTF-8")
            }
            val bitMatrix = QRCodeWriter().encode(tokenLabel.trim().uppercase(), BarcodeFormat.QR_CODE, qrSize, qrSize, hints)
            val matrixLeft = 24f
            val matrixTop = (height - qrSize) / 2f

            val bitPaint = Paint().apply {
                color = darkColor.toArgb()
                style = Paint.Style.FILL
            }

            for (x in 0 until qrSize) {
                for (y in 0 until qrSize) {
                    if (bitMatrix.get(x, y)) {
                        canvas.drawRect(
                            matrixLeft + x,
                            matrixTop + y,
                            matrixLeft + x + 1,
                            matrixTop + y + 1,
                            bitPaint
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        // Right-hand Column: Token Details & Morse Code Pattern
        val textStartX = 270f

        // Header label
        val labelPaint = Paint().apply {
            color = Color(0xFF71717A).toArgb()
            textSize = 13f
            isFakeBoldText = true
            isAntiAlias = true
            letterSpacing = 0.12f
        }
        canvas.drawText("ADMISSION TOKEN", textStartX, 70f, labelPaint)

        // Big, Bold 4-5 Character Token
        val tokenPaint = Paint().apply {
            color = darkColor.toArgb()
            textSize = 44f
            isFakeBoldText = true
            isAntiAlias = true
            letterSpacing = 0.14f
        }
        canvas.drawText(tokenLabel.uppercase(), textStartX, 122f, tokenPaint)

        // Morse Code Label
        canvas.drawText("MORSE CODE PATTERN", textStartX, 172f, labelPaint)

        // Morse Dots & Dashes (• and —)
        val morseDisplay = textToMorseDisplay(tokenLabel)
        val morsePaint = Paint().apply {
            color = darkColor.toArgb()
            textSize = 28f
            isFakeBoldText = true
            isAntiAlias = true
            letterSpacing = 0.18f
        }
        canvas.drawText(morseDisplay, textStartX, 218f, morsePaint)

        // Visual Audio Frequency Indicator Bars
        val barPaint = Paint().apply {
            color = Color(0xFF18181B).toArgb()
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val bars = listOf(14f, 28f, 20f, 36f, 24f, 40f, 30f, 18f, 32f, 22f, 16f, 28f, 34f, 20f, 15f)
        var bx = textStartX
        bars.forEach { bh ->
            canvas.drawRoundRect(
                RectF(bx, 275f - bh / 2f, bx + 5f, 275f + bh / 2f),
                2.5f, 2.5f, barPaint
            )
            bx += 10f
        }

        // Subtitle instructions
        val subPaint = Paint().apply {
            color = Color(0xFFA1A1AA).toArgb()
            textSize = 12f
            isAntiAlias = true
        }
        canvas.drawText("Scan optical code or verify via token", textStartX, 318f, subPaint)

        return bitmap
    }

    /**
     * Synthesizes and plays Morse Code audio beeps (800 Hz sine wave) asynchronously.
     * Can receive alphanumeric tokens (e.g. "7K9X"), plain text, or raw Morse dots and dashes.
     */
    fun playMorseAudio(context: Context, rawInput: String, scope: CoroutineScope = CoroutineScope(Dispatchers.IO)) {
        scope.launch {
            try {
                // Ensure we have raw Morse dots and dashes
                val morse = if (rawInput.any { it.isLetterOrDigit() }) {
                    textToMorseRaw(rawInput)
                } else {
                    rawInput.replace("•", ".").replace("—", "-")
                }

                val sampleRate = 44100
                val freq = 800.0 // 800 Hz audible tone
                val dotDurationMs = 80
                val dashDurationMs = 240
                val intraCharGapMs = 70
                val letterGapMs = 200
                val wordGapMs = 400

                // Build a list of audio sample chunks (PCM 16-bit)
                val allSamples = mutableListOf<Short>()

                fun appendTone(durationMs: Int) {
                    val numSamples = (durationMs * sampleRate) / 1000
                    for (i in 0 until numSamples) {
                        val angle = 2.0 * Math.PI * i / (sampleRate / freq)
                        val sinVal = Math.sin(angle)
                        // Smooth 4ms fade in/out envelope to prevent click/pop artifacts
                        val fadeSamples = (0.004 * sampleRate).toInt()
                        val envelope = when {
                            i < fadeSamples -> i.toDouble() / fadeSamples
                            i > numSamples - fadeSamples -> (numSamples - i).toDouble() / fadeSamples
                            else -> 1.0
                        }
                        val sampleVal = (sinVal * envelope * 28000.0).toInt().coerceIn(-32767, 32767).toShort()
                        allSamples.add(sampleVal)
                    }
                }

                fun appendSilence(durationMs: Int) {
                    val numSamples = (durationMs * sampleRate) / 1000
                    for (i in 0 until numSamples) {
                        allSamples.add(0.toShort())
                    }
                }

                for (i in morse.indices) {
                    when (morse[i]) {
                        '.' -> {
                            appendTone(dotDurationMs)
                            appendSilence(intraCharGapMs)
                        }
                        '-' -> {
                            appendTone(dashDurationMs)
                            appendSilence(intraCharGapMs)
                        }
                        ' ' -> {
                            appendSilence(letterGapMs)
                        }
                        '/' -> {
                            appendSilence(wordGapMs)
                        }
                    }
                }

                if (allSamples.isEmpty()) return@launch

                val buffer = allSamples.toShortArray()
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.setVolume(1.0f)
                audioTrack.play()

                // Calculate total duration to release audio track cleanly after completion
                val totalDurationMs = (buffer.size.toDouble() / sampleRate * 1000).toLong()
                kotlinx.coroutines.delay(totalDurationMs + 100)
                try {
                    audioTrack.stop()
                    audioTrack.release()
                } catch (_: Exception) {}
            } catch (e: Exception) {
                // Fallback tone in case of any system track creation issue
                try {
                    val toneGen = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 100)
                    toneGen.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 300)
                    kotlinx.coroutines.delay(350)
                    toneGen.release()
                } catch (_: Exception) {}
            }
        }
    }
}

