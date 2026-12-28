package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

sealed class ParsedQrPayload {
    data class SuperShareCode(val code: String) : ParsedQrPayload()
    data class OfflineNote(val rawBentokiPayload: String) : ParsedQrPayload()
    data class Unknown(val raw: String) : ParsedQrPayload()
}

object QrCodeHelper {
    const val SUPER_SHARE_QR_PREFIX = "BENTOKI-SS:"
    const val OFFLINE_NOTE_QR_PREFIX = "BENTOKI:"
    const val MAX_OFFLINE_QR_LENGTH = 1600

    fun buildSuperShareQrPayload(code: String): String =
        "$SUPER_SHARE_QR_PREFIX${code.trim()}"

    fun parseQrPayload(raw: String): ParsedQrPayload {
        val cleaned = raw.trim()
        if (cleaned.startsWith(SUPER_SHARE_QR_PREFIX, ignoreCase = true)) {
            val code = cleaned.substring(SUPER_SHARE_QR_PREFIX.length).trim()
            if (code.length in 3..10) return ParsedQrPayload.SuperShareCode(code)
        }
        val offlineIdx = cleaned.indexOf(OFFLINE_NOTE_QR_PREFIX)
        if (offlineIdx >= 0 && !cleaned.startsWith(SUPER_SHARE_QR_PREFIX, ignoreCase = true)) {
            return ParsedQrPayload.OfflineNote(cleaned.substring(offlineIdx))
        }
        if (cleaned.length in 3..10 && cleaned.none { it.isWhitespace() }) {
            return ParsedQrPayload.SuperShareCode(cleaned)
        }
        return ParsedQrPayload.Unknown(cleaned)
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 720,
        darkColor: Int = android.graphics.Color.parseColor("#141418"),
        lightColor: Int = android.graphics.Color.WHITE
    ): Bitmap? {
        if (content.isBlank() || sizePx < 64) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2
            )
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix.get(x, y)) darkColor else lightColor
                }
            }
            Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
        }.getOrNull()
    }

    private val qrReader: MultiFormatReader by lazy {
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                    DecodeHintType.TRY_HARDER to true,
                    DecodeHintType.CHARACTER_SET to "UTF-8"
                )
            )
        }
    }

    /**
     * Decodes a QR code directly from a camera YUV luminance plane (Y channel).
     * Avoids heavy bitmap allocations for smooth 60fps preview scanning.
     */
    fun decodeQrFromYPlane(
        yBytes: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int
    ): String? {
        if (width <= 0 || height <= 0 || yBytes.isEmpty()) return null
        val tightData = if (rowStride == width) {
            yBytes
        } else {
            val out = ByteArray(width * height)
            for (row in 0 until height) {
                val srcOffset = row * rowStride
                val dstOffset = row * width
                val copyLen = minOf(width, yBytes.size - srcOffset)
                if (copyLen > 0) {
                    System.arraycopy(yBytes, srcOffset, out, dstOffset, copyLen)
                }
            }
            out
        }

        // Try centered crop first (faster & handles noisy edges), then full frame
        val attempts = listOf(
            PlanarYUVLuminanceSource(
                tightData, width, height,
                width / 8, height / 8,
                (width * 3) / 4, (height * 3) / 4,
                false
            ),
            PlanarYUVLuminanceSource(
                tightData, width, height,
                0, 0, width, height,
                false
            )
        )

        for (source in attempts) {
            try {
                val result = qrReader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))
                if (!result.text.isNullOrBlank()) return result.text
            } catch (_: NotFoundException) {
                // Keep trying
            } catch (_: Exception) {
                // Ignore transient decode artifacts
            } finally {
                qrReader.reset()
            }
        }
        return null
    }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val binarizers = listOf(HybridBinarizer(source), GlobalHistogramBinarizer(source))
        for (bin in binarizers) {
            try {
                val result = qrReader.decodeWithState(BinaryBitmap(bin))
                if (!result.text.isNullOrBlank()) return result.text
            } catch (_: NotFoundException) {
                // Try fallback binarizer
            } catch (_: Exception) {
                // Ignore
            } finally {
                qrReader.reset()
            }
        }
        return null
    }

    fun decodeQrFromUri(context: Context, uri: Uri): String? = runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 1080) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@runCatching null
        try {
            decodeQrFromBitmap(bmp)
        } finally {
            bmp.recycle()
        }
    }.getOrNull()

    fun shareQrBitmap(context: Context, bitmap: Bitmap, label: String): Result<Unit> = runCatching {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportsDir, "bentoki_super_share_qr.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.flush()
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Scan this QR in Bentoki Notes → Super Share ($label)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Share Super Share QR").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }
}
