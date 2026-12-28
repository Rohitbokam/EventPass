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

/**
 * Ultra-high-accuracy, triple-engine optical scanner for Admission Passes:
 * 
 * 1. Google ML Kit Barcode Scanner: Deep neural network scanning for QR codes, DataMatrix,
 *    Aztec, and linear barcodes across extreme angles, motion blur, glare, and low contrast.
 * 2. ZXing Engine: Low-latency multi-orientation YUV planar fallback reader.
 * 3. Google ML Kit Text Recognition Engine: Reads text directly from SMS messages, email passes,
 *    physical passes, or mobile/desktop screens. Contextually parses labeled tokens (e.g.
 *    "TOKEN: 7K9X2", "Pass Code: 7K9X2", "Admission Token: 7K9X2", multiline pass cards),
 *    EventPass ticket URLs and complete Morse dot-dash sequences.
 */
class MorseCodeAnalyzer(
    private val onCodeDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {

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

    private fun cleanExtractedToken(rawText: String): String =
        PassCodeParser.parse(rawText).orEmpty()

    private fun extractTokenFromRecognizedText(visionText: com.google.mlkit.vision.text.Text): String? =
        PassCodeParser.parse(visionText.text)

    private fun deliverResult(rawCode: String, timestamp: Long) {
        val code = PassCodeParser.parse(rawCode) ?: return
        if (code != lastDetectedToken || timestamp - lastTokenTimestamp > 1200) {
            lastDetectedToken = code
            lastTokenTimestamp = timestamp
            lastAnalyzedTimestamp = timestamp
            onCodeDetected(code)
        }
    }

    private fun ByteBuffer.toByteArray(): ByteArray {
        rewind()
        val data = ByteArray(remaining())
        get(data)
        return data
    }
}
