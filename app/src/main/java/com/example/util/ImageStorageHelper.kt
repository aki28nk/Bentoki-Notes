package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageStorageHelper {

    fun resolveDrawableRes(ref: String?): Int? = when (ref) {
        "drawable:img_note_portrait" -> R.drawable.img_note_portrait
        "drawable:img_note_landscape" -> R.drawable.img_note_landscape
        "drawable:img_avatar_alex" -> R.drawable.img_avatar_alex
        "drawable:img_avatar_maya" -> R.drawable.img_avatar_maya
        else -> null
    }

    suspend fun importImageFromUri(
        context: Context,
        uri: Uri,
        prefix: String = "note"
    ): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "note_images").apply { mkdirs() }
            val outFile = File(dir, "${prefix}_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val rawBytes = input.readBytes()
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)

                // Preserve FULL aspect ratio (never auto-crop long screenshots/photos!)
                // Only gently downsample if wider than 1600px to keep memory smooth
                var sample = 1
                while (bounds.outWidth / sample > 1600 && bounds.outHeight / sample > 1600) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
                    ?: return@withContext null

                FileOutputStream(outFile).use { fos ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                }
                bmp.recycle()
            } ?: return@withContext null
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveCroppedBitmap(
        context: Context,
        sourceRef: String,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float,
        rotationDegrees: Float = 0f
    ): String? = withContext(Dispatchers.IO) {
        try {
            val loaded = loadBitmap(context, sourceRef) ?: return@withContext null
            val normDeg = ((rotationDegrees % 360f) + 360f) % 360f
            val srcBmp = if (normDeg > 0.5f && normDeg < 359.5f) {
                val matrix = android.graphics.Matrix().apply { postRotate(normDeg) }
                val rotated = Bitmap.createBitmap(loaded, 0, 0, loaded.width, loaded.height, matrix, true)
                if (rotated != loaded) loaded.recycle()
                rotated
            } else {
                loaded
            }
            val w = srcBmp.width
            val h = srcBmp.height
            val x = (leftFrac.coerceIn(0f, 0.95f) * w).toInt()
            val y = (topFrac.coerceIn(0f, 0.95f) * h).toInt()
            val cropW = ((rightFrac - leftFrac).coerceIn(0.05f, 1f) * w).toInt().coerceAtMost(w - x)
            val cropH = ((bottomFrac - topFrac).coerceIn(0.05f, 1f) * h).toInt().coerceAtMost(h - y)
            if (cropW <= 4 || cropH <= 4) {
                srcBmp.recycle()
                return@withContext null
            }
            val cropped = Bitmap.createBitmap(srcBmp, x, y, cropW, cropH)
            val dir = File(context.filesDir, "note_images").apply { mkdirs() }
            val outFile = File(dir, "crop_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { fos ->
                cropped.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            if (cropped != srcBmp) cropped.recycle()
            srcBmp.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun loadBitmap(context: Context, ref: String): Bitmap? {
        val resId = resolveDrawableRes(ref)
        if (resId != null) {
            return BitmapFactory.decodeResource(context.resources, resId)
        }
        val f = File(ref)
        return if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }
}
