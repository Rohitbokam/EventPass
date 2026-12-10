package com.example.util

import android.annotation.SuppressLint
import android.graphics.ImageFormat
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import java.nio.ByteBuffer
import java.util.EnumMap
import java.util.regex.Pattern

/**
 * Ultra-high-accuracy, triple-engine optical scanner for Admission Passes:
 * 
 * 1. Google ML Kit Barcode Scanner: Deep neural network scanning for QR codes, DataMatrix,
 *    Aztec, and linear barcodes across extreme angles, motion blur, glare, and low contrast.
 * 2. ZXing Engine: Low-latency multi-orientation YUV planar fallback reader.
 * 3. Google ML Kit Text Recognition Engine: Reads text directly from SMS messages, email passes,
 *    physical passes, or mobile/desktop screens. Contextually parses labeled tokens (e.g.
 *    "TOKEN: 7K9X2", "Pass Code: 7K9X2", "Admission Token: 7K9X2", multiline pass cards),
 *    URLs, EP- codes, and Morse dot-dash sequences in real-time.
 */
class MorseCodeAnalyzer(
    private val onCodeDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {

    companion object {
        private val KEYBOARD_AND_STOPWORDS = setOf(
            "SHIFT", "CTRL", "ALT", "CAPS", "LOCK", "ENTER", "SPACE", "TAB", "ESC", "DEL", "DELETE",
            "BACK", "HOME", "PAGE", "PGUP", "PGDN", "INS", "INSERT", "END", "NUM", "PAUSE", "PRTSC",
            "PRINT", "SCROLL", "FN", "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8", "F9", "F10",
            "F11", "F12", "WIN", "CMD", "OPT", "MENU", "PWR", "VOL", "MUTE", "UP", "DOWN", "LEFT",
            "RIGHT", "HELP", "CLEAR", "ERASE", "TYPE", "KEY", "KEYS", "BOARD", "DELL", "ASUS",
            "ACER", "APPLE", "LENOVO", "HP", "SONY", "INTEL", "RYZEN", "CORE", "SSD", "HDD", "USB",
            "HDMI", "WIFI", "BLUETOOTH", "HELLO", "DEAR", "EVENT", "DETAILS", "VENUE", "DATE",
            "TIME", "NOTES", "ENTRY", "DOOR", "STAFF", "PASS", "TICKET", "TOKEN", "MORSE", "CODE",
            "ATTEND", "ATTENDEE", "CONFIRMED", "REGARDS", "TEAM", "ORGANIZING", "GRAND", "HALL",
            "HOTEL", "CENTER", "CENTRE", "STREET", "AVENUE", "SUITE", "ROOM", "MAIN", "BALLROOM",
            "STAGE", "PRESENT", "SCANNER", "SINGLE", "SYSTEM", "EMAIL", "PHONE", "OPTICAL", "YOUR",
            "SHOW", "VALID", "UNTIL", "START", "EVENTPASS", "INVITE", "INVITATION", "JAN", "FEB",
            "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC", "SUNDAY",
            "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "PM", "AM", "GMT",
            "UTC", "JUN", "JUL", "MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN", "YEAR", "CITY", "PARK",
            "PLAZA", "ROAD", "BLVD", "LANE", "NORTH", "SOUTH", "EAST", "WEST", "VIEW", "CARD",
            "CHECK", "VALID", "STATUS", "GUEST", "ADMIN", "ABOUT", "TOTAL", "SHARE", "SAVE",
            "DRIVE", "PLEASE", "NUMBER", "HOURS", "HOUR", "MINS", "MINUTE", "NOON", "AMISSION",
            "ADMISSION", "PASSES", "TICKETS", "TOKENS", "CODES"
        )
    }

    // Initialize Google ML Kit Barcode Scanner (Deep Neural Model)
    private val barcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_DATA_MATRIX,
                Barcode.FORMAT_AZTEC,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_PDF417
            )
            .build()
    )

    // Initialize ZXing MultiFormat Reader as direct-buffer fallback
    private val zxingReader = MultiFormatReader().apply {
        val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
            put(DecodeHintType.POSSIBLE_FORMATS, listOf(
                BarcodeFormat.QR_CODE,
                BarcodeFormat.DATA_MATRIX,
                BarcodeFormat.AZTEC,
                BarcodeFormat.CODE_128,
                BarcodeFormat.CODE_39
            ))
            put(DecodeHintType.CHARACTER_SET, "UTF-8")
            put(DecodeHintType.TRY_HARDER, java.lang.Boolean.TRUE)
        }
        setHints(hints)
    }

    // Initialize Google ML Kit On-Device Text Recognizer (OCR)
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    @Volatile
    private var isAnalyzing = false
    @Volatile
    private var lastAnalyzedTimestamp = 0L
    @Volatile
    private var lastDetectedToken: String? = null
    @Volatile
    private var lastTokenTimestamp = 0L

    private val labeledTokenPattern = Pattern.compile(
        "(?i)(?:•|\\*|-+)?\\s*(?:admission\\s*token|admission\\s*pass|admission\\s*code|pass\\s*code|ticket\\s*code|entry\\s*code|pass\\s*token|ticket\\s*token|entry\\s*token|pass\\s*id|token|ticket|pass|code|ref)\\s*[:=#\\-–—]+\\s*([A-Za-z0-9\\-_]{3,16})"
    )
    private val labeledTokenNoColonPattern = Pattern.compile(
        "(?i)(?:admission\\s*token|admission\\s*pass|admission\\s*code|pass\\s*code|ticket\\s*code|entry\\s*code|pass\\s*token|entry\\s*token|pass\\s*id|token|pass|code)\\s+([0-9A-Za-z]{4,8})\\b"
    )
    private val epPattern = Pattern.compile("(?i)\\b(EP-[A-Za-z0-9\\-_]{3,14})\\b")
    private val ticketUrlPattern = Pattern.compile("(?i)(?:ticket|pass)/([A-Za-z0-9\\-_]{3,16})")
    private val queryTokenPattern = Pattern.compile("(?i)[?&]token=([A-Za-z0-9\\-_]{3,16})")

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val currentTimestamp = System.currentTimeMillis()
        if (isAnalyzing) {
            imageProxy.close()
            return
        }
        isAnalyzing = true

        // 1. Fast Synchronous Check via ZXing Direct Memory Buffer
        var fastZxToken: String? = null
        if (imageProxy.format == ImageFormat.YUV_420_888 || imageProxy.format == ImageFormat.YUV_422_888 || imageProxy.format == ImageFormat.YUV_444_888) {
            try {
                fastZxToken = decodeWithZxing(imageProxy)
            } catch (_: Exception) {}
        }

        if (!fastZxToken.isNullOrBlank()) {
            deliverResult(fastZxToken, currentTimestamp)
            imageProxy.close()
            isAnalyzing = false
            return
        }

        // 2. Prepare ML Kit Input Image
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            isAnalyzing = false
            return
        }

        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        val inputImage = InputImage.fromMediaImage(mediaImage, rotationDegrees)

        // 3. Primary Hardware-Accelerated ML Kit Barcode Scan
        barcodeScanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                val detectedBarcode = barcodes.firstOrNull { 
                    !it.rawValue.isNullOrBlank() || !it.displayValue.isNullOrBlank() 
                }
                if (detectedBarcode != null) {
                    val raw = detectedBarcode.rawValue ?: detectedBarcode.displayValue ?: ""
                    val token = cleanExtractedToken(raw)
                    if (token.isNotBlank()) {
                        deliverResult(token, System.currentTimeMillis())
                        imageProxy.close()
                        isAnalyzing = false
                        return@addOnSuccessListener
                    }
                }

                // 4. Secondary ML Kit OCR & Morse Pattern Scan on the same frame
                textRecognizer.process(inputImage)
                    .addOnSuccessListener { visionText ->
                        val fullText = visionText.text
                        if (fullText.isNotBlank()) {
                            val parsedToken = extractTokenFromRecognizedText(visionText)
                            if (!parsedToken.isNullOrBlank()) {
                                deliverResult(parsedToken, System.currentTimeMillis())
                            }
                        }
                    }
                    .addOnCompleteListener {
                        imageProxy.close()
                        isAnalyzing = false
                    }
            }
            .addOnFailureListener {
                // Fallback to text recognizer if barcode scanner fails
                textRecognizer.process(inputImage)
                    .addOnSuccessListener { visionText ->
                        val fullText = visionText.text
                        if (fullText.isNotBlank()) {
                            val parsedToken = extractTokenFromRecognizedText(visionText)
                            if (!parsedToken.isNullOrBlank()) {
                                deliverResult(parsedToken, System.currentTimeMillis())
                            }
                        }
                    }
                    .addOnCompleteListener {
                        imageProxy.close()
                        isAnalyzing = false
                    }
            }
    }

    private fun decodeWithZxing(imageProxy: ImageProxy): String? {
        try {
            val plane = imageProxy.planes[0]
            val buffer = plane.buffer
            val rowStride = plane.rowStride
            val width = imageProxy.width
            val height = imageProxy.height

            val data: ByteArray
            if (rowStride == width) {
                data = buffer.toByteArray()
            } else {
                data = ByteArray(width * height)
                var offset = 0
                for (row in 0 until height) {
                    buffer.position(row * rowStride)
                    buffer.get(data, offset, width)
                    offset += width
                }
            }

            val source = PlanarYUVLuminanceSource(
                data,
                width,
                height,
                0,
                0,
                width,
                height,
                false
            )

            var rawResult: com.google.zxing.Result? = null
            try {
                val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
                rawResult = zxingReader.decodeWithState(binaryBitmap)
            } catch (_: Exception) {
                try {
                    val fallbackBitmap = BinaryBitmap(GlobalHistogramBinarizer(source))
                    rawResult = zxingReader.decodeWithState(fallbackBitmap)
                } catch (_: Exception) {
                    try {
                        val invertedBitmap = BinaryBitmap(HybridBinarizer(source.invert()))
                        rawResult = zxingReader.decodeWithState(invertedBitmap)
                    } catch (_: Exception) {
                        try {
                            val rot = imageProxy.imageInfo.rotationDegrees
                            val rotatedSource = when (rot) {
                                90 -> source.rotateCounterClockwise().rotateCounterClockwise().rotateCounterClockwise()
                                180 -> source.rotateCounterClockwise().rotateCounterClockwise()
                                270 -> source.rotateCounterClockwise()
                                else -> null
                            }
                            if (rotatedSource != null) {
                                val rotatedBitmap = BinaryBitmap(HybridBinarizer(rotatedSource))
                                rawResult = zxingReader.decodeWithState(rotatedBitmap)
                            }
                        } catch (_: Exception) {}
                    }
                }
            }

            if (rawResult != null && rawResult.text.isNotBlank()) {
                return cleanExtractedToken(rawResult.text)
            }
        } catch (_: Exception) {
        } finally {
            zxingReader.reset()
        }
        return null
    }

    private fun cleanExtractedToken(rawText: String): String {
        val zxText = rawText.trim()
        return when {
            zxText.contains("/ticket/") -> zxText.substringAfter("/ticket/").substringBefore("?").substringBefore("/").trim()
            zxText.contains("token=") -> zxText.substringAfter("token=").substringBefore("&").trim()
            else -> zxText
        }
    }

    private fun extractTokenFromRecognizedText(visionText: com.google.mlkit.vision.text.Text): String? {
        val fullText = visionText.text

        // 1. High-Precision Regex: "TOKEN: 7K9X2", "• Token: 7K9X2", "Pass Code: 7K9X2", "Admission Token: 7K9X2"
        val tokenMatcher = labeledTokenPattern.matcher(fullText)
        if (tokenMatcher.find()) {
            val token = tokenMatcher.group(1)?.trim()
            if (!token.isNullOrBlank() && token.length in 3..16 && !KEYBOARD_AND_STOPWORDS.contains(token.uppercase())) {
                return token.uppercase()
            }
        }

        // 1b. Labeled pattern without colon: "Admission Token 7K9X2", "Pass Code 7K9X2", "Token 7K9X2"
        val noColonMatcher = labeledTokenNoColonPattern.matcher(fullText)
        if (noColonMatcher.find()) {
            val token = noColonMatcher.group(1)?.trim()
            if (!token.isNullOrBlank() && token.length in 3..16 && !KEYBOARD_AND_STOPWORDS.contains(token.uppercase())) {
                return token.uppercase()
            }
        }

        // 2. Regex for EP- prefix tokens (e.g. EP-01-A9B2)
        val epMatcher = epPattern.matcher(fullText)
        if (epMatcher.find()) {
            val epToken = epMatcher.group(1)?.trim()
            if (!epToken.isNullOrBlank()) {
                return epToken.uppercase()
            }
        }

        // 3. Regex for ticket URLs (e.g. eventpass.app/ticket/7K9X2 or ?token=7K9X2)
        val urlMatcher = ticketUrlPattern.matcher(fullText)
        if (urlMatcher.find()) {
            val urlToken = urlMatcher.group(1)?.trim()
            if (!urlToken.isNullOrBlank() && urlToken.length in 3..16 && !KEYBOARD_AND_STOPWORDS.contains(urlToken.uppercase())) {
                return urlToken.uppercase()
            }
        }
        val queryMatcher = queryTokenPattern.matcher(fullText)
        if (queryMatcher.find()) {
            val queryToken = queryMatcher.group(1)?.trim()
            if (!queryToken.isNullOrBlank() && queryToken.length in 3..16 && !KEYBOARD_AND_STOPWORDS.contains(queryToken.uppercase())) {
                return queryToken.uppercase()
            }
        }

        // 4. Contextual line scan (e.g. "ADMISSION TOKEN", "Pass Code:", or preceding word)
        val allLines = visionText.textBlocks.flatMap { it.lines }
        for (i in allLines.indices) {
            val line = allLines[i].text.trim()
            
            // Check if line contains Morse pattern (e.g. "Morse: • — • • —" or "• — • •  — • — •")
            val cleanMorse = line.replace(Regex("(?i)^.*?morse(?:\\s*code)?[:\\s=#\\-–—]*"), "").trim()
            if (isMorseCodeLine(cleanMorse)) {
                val decoded = MorseCodeHelper.morseToText(cleanMorse)
                if (isValidTokenFormat(decoded)) {
                    return decoded.uppercase()
                }
            }

            // Check if line mentions token/ticket label
            if (line.contains(Regex("(?i)\\b(?:admission\\s*token|admission\\s*pass|admission\\s*code|pass\\s*code|ticket\\s*code|entry\\s*code|token|ticket|pass\\s*token|admission|pass|code)\\b"))) {
                // Try to find the token on the same line after the label
                val cleanedLine = line.replace(Regex("(?i)^.*?\\b(?:admission\\s*token|admission\\s*pass|admission\\s*code|pass\\s*code|ticket\\s*code|entry\\s*code|token|ticket|pass\\s*token|admission|pass|code)[:\\s=#\\-–—]*"), "").trim()
                val candidateWord = cleanedLine.split(Regex("[\\s,;()]+")).firstOrNull()?.trim()
                if (candidateWord != null && isValidTokenFormat(candidateWord)) {
                    return candidateWord.uppercase()
                }
                
                // If label was alone or at the end of the line, check all words of the next line
                if (i + 1 < allLines.size) {
                    val nextLine = allLines[i + 1].text.trim()
                    val nextWords = nextLine.split(Regex("[\\s,;()]+"))
                    for (nw in nextWords) {
                        if (isValidTokenFormat(nw.trim())) {
                            return nw.trim().uppercase()
                        }
                    }
                }
            }
        }

        // 5. Standalone token check: 4 to 8 chars, containing both digits and letters (e.g. "7K9X2", "M3P8", "EP92X")
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                for (element in line.elements) {
                    val word = element.text.trim()
                    if (isValidTokenFormat(word)) {
                        return word.trim('.', ',', ':', ';', '!', '?', '-', '_', '•', '—', '`', '\'', '"', '*', '#').uppercase()
                    }
                }
            }
        }

        return null
    }

    /**
     * Enforces token constraints:
     * - Must be 4 to 8 characters long
     * - Must match valid token alphabet ([0-9A-Z])
     * - Must contain at least one digit AND at least one letter
     * - Must not be a keyboard key or dictionary word
     */
    private fun isValidTokenFormat(candidate: String): Boolean {
        val upper = candidate.uppercase().trim().trim('.', ',', ':', ';', '!', '?', '-', '_', '•', '—', '`', '\'', '"', '*', '#')
        if (upper.length !in 4..8) return false
        if (!upper.matches(Regex("^[0-9A-Z]{4,8}$"))) return false
        if (!upper.any { it.isDigit() }) return false
        if (!upper.any { it.isLetter() }) return false
        if (KEYBOARD_AND_STOPWORDS.contains(upper)) return false
        return true
    }

    private fun isMorseCodeLine(text: String): Boolean {
        val clean = text.trim()
        if (clean.length < 3) return false
        if (clean.any { it in 'A'..'Z' || it in 'a'..'z' }) return false
        val morseChars = clean.count { it == '•' || it == '—' || it == '.' || it == '-' || it == '_' || it == '/' || it == ' ' || it == '*' || it == '·' }
        return morseChars.toFloat() / clean.length.toFloat() > 0.75f
    }

    private fun deliverResult(rawCode: String, timestamp: Long) {
        var cleanCode = rawCode.trim()

        // If it's a morse string, translate to text
        if (cleanCode.contains("•") || cleanCode.contains("—") || cleanCode.matches(Regex("^[.\\- /_~*·]+$"))) {
            val decoded = MorseCodeHelper.morseToText(cleanCode)
            if (decoded.isNotBlank()) {
                cleanCode = decoded.trim()
            }
        }

        if (cleanCode.isNotBlank() && (cleanCode != lastDetectedToken || (timestamp - lastTokenTimestamp > 1200))) {
            lastDetectedToken = cleanCode
            lastTokenTimestamp = timestamp
            lastAnalyzedTimestamp = timestamp
            onCodeDetected(cleanCode)
        }
    }

    private fun ByteBuffer.toByteArray(): ByteArray {
        rewind()
        val data = ByteArray(remaining())
        get(data)
        return data
    }
}
