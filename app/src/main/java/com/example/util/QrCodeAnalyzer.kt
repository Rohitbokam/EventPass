package com.example.util

import android.graphics.ImageFormat
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import java.nio.ByteBuffer
import java.util.EnumMap

class QrCodeAnalyzer(
    private val onQrCodeDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val reader = MultiFormatReader().apply {
        val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
            put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
            put(DecodeHintType.CHARACTER_SET, "UTF-8")
            put(DecodeHintType.TRY_HARDER, java.lang.Boolean.TRUE)
        }
        setHints(hints)
    }

    @Volatile
    private var lastAnalyzedTimestamp = 0L
    @Volatile
    private var lastDetectedToken: String? = null
    @Volatile
    private var lastTokenTimestamp = 0L

    override fun analyze(image: ImageProxy) {
        val currentTimestamp = System.currentTimeMillis()
        // Responsive throttle: 120ms for buttery-smooth responsiveness
        if (currentTimestamp - lastAnalyzedTimestamp < 120) {
            image.close()
            return
        }

        if (image.format == ImageFormat.YUV_420_888 || image.format == ImageFormat.YUV_422_888 || image.format == ImageFormat.YUV_444_888) {
            try {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val rowStride = plane.rowStride
                val width = image.width
                val height = image.height

                val data: ByteArray
                if (rowStride == width) {
                    data = buffer.toByteArray()
                } else {
                    // Extract precise continuous luminance plane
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

                // 1. First attempt with HybridBinarizer (standard for high contrast)
                var rawResult: com.google.zxing.Result? = null
                try {
                    val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
                    rawResult = reader.decodeWithState(binaryBitmap)
                } catch (_: Exception) {
                    // 2. Fallback attempt with GlobalHistogramBinarizer (great for varying lighting/glare)
                    try {
                        val fallbackBitmap = BinaryBitmap(GlobalHistogramBinarizer(source))
                        rawResult = reader.decodeWithState(fallbackBitmap)
                    } catch (_: Exception) {
                        // Not found in this frame
                    }
                }

                val text = rawResult?.text?.trim()
                if (!text.isNullOrBlank()) {
                    // Prevent duplicate rapid duplicate triggering in continuous scan within 800ms
                    if (text != lastDetectedToken || (currentTimestamp - lastTokenTimestamp > 800)) {
                        lastDetectedToken = text
                        lastTokenTimestamp = currentTimestamp
                        lastAnalyzedTimestamp = currentTimestamp
                        onQrCodeDetected(text)
                    }
                }
            } catch (_: Exception) {
                // Safeguard against unexpected frame format exceptions
            } finally {
                reader.reset()
            }
        }
        image.close()
    }

    private fun ByteBuffer.toByteArray(): ByteArray {
        rewind()
        val data = ByteArray(remaining())
        get(data)
        return data
    }
}
