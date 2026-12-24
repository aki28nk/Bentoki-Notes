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
        rotationDegrees: Float = 0f,
        removeBg: Boolean = false,
        bgSensitivity: Float = 0.28f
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
            if (cropped != srcBmp) srcBmp.recycle()

            val finalBmp = if (removeBg) {
                val cutout = removeBackgroundBitmap(cropped, bgSensitivity)
                if (cutout != cropped) cropped.recycle()
                cutout
            } else {
                cropped
            }

            val dir = File(context.filesDir, "note_images").apply { mkdirs() }
            val ext = if (removeBg) "png" else "jpg"
            val outFile = File(dir, "crop_${UUID.randomUUID()}.$ext")
            FileOutputStream(outFile).use { fos ->
                if (removeBg) {
                    finalBmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                } else {
                    finalBmp.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                }
            }
            finalBmp.recycle()
            outFile.absolutePath
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun removeBackground(
        context: Context,
        sourceRef: String,
        sensitivity: Float = 0.28f
    ): String? = withContext(Dispatchers.IO) {
        try {
            val loaded = loadBitmap(context, sourceRef) ?: return@withContext null
            val result = removeBackgroundBitmap(loaded, sensitivity)
            if (result != loaded) loaded.recycle()
            val dir = File(context.filesDir, "note_images").apply { mkdirs() }
            val outFile = File(dir, "cutout_${UUID.randomUUID()}.png")
            FileOutputStream(outFile).use { fos ->
                result.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            result.recycle()
            outFile.absolutePath
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun removeBackgroundBitmap(source: Bitmap, sensitivity: Float = 0.28f): Bitmap {
        // Cap max processing size for instant responsiveness on phone CPUs
        val maxSide = 960
        val scale = if (maxOf(source.width, source.height) > maxSide) {
            maxSide.toFloat() / maxOf(source.width, source.height).toFloat()
        } else 1f
        val targetW = (source.width * scale).toInt().coerceAtLeast(1)
        val targetH = (source.height * scale).toInt().coerceAtLeast(1)
        val working = if (scale < 1f) {
            Bitmap.createScaledBitmap(source, targetW, targetH, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        val w = working.width
        val h = working.height
        val pixels = IntArray(w * h)
        working.getPixels(pixels, 0, w, 0, 0, w, h)

        // Sample average color from the 4 corners + edge midpoints
        val sampleCoords = listOf(
            0 to 0, (w - 1) to 0, 0 to (h - 1), (w - 1) to (h - 1),
            w / 2 to 0, w / 2 to (h - 1), 0 to h / 2, (w - 1) to h / 2
        )
        val cornerColors = sampleCoords.map { (sx, sy) ->
            pixels[sy.coerceIn(0, h - 1) * w + sx.coerceIn(0, w - 1)]
        }

        fun colorDist(c1: Int, c2: Int): Float {
            val r1 = (c1 ushr 16) and 0xFF
            val g1 = (c1 ushr 8) and 0xFF
            val b1 = c1 and 0xFF
            val r2 = (c2 ushr 16) and 0xFF
            val g2 = (c2 ushr 8) and 0xFF
            val b2 = c2 and 0xFF
            val dr = r1 - r2
            val dg = g1 - g2
            val db = b1 - b2
            // Weighted perceptual distance (max ~765)
            return kotlin.math.sqrt((2.0 * dr * dr + 4.0 * dg * dg + 3.0 * db * db)).toFloat() / 765f
        }

        val threshold = sensitivity.coerceIn(0.06f, 0.72f)
        val featherRange = (threshold * 0.45f).coerceAtLeast(0.04f)
        val visited = BooleanArray(w * h)
        val bgMask = ByteArray(w * h) // 0 = keep, 1 = transparent, 2 = feather
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun minDistToSamples(pixel: Int): Float {
            var best = 1f
            for (s in cornerColors) {
                val d = colorDist(pixel, s)
                if (d < best) best = d
            }
            return best
        }

        // Seed BFS flood-fill from image borders where pixels resemble corner background
        fun seed(px: Int, py: Int) {
            val idx = py * w + px
            if (visited[idx]) return
            if (minDistToSamples(pixels[idx]) <= threshold) {
                visited[idx] = true
                bgMask[idx] = 1
                queue[tail++] = idx
            }
        }
        for (px in 0 until w) {
            seed(px, 0)
            seed(px, h - 1)
        }
        for (py in 0 until h) {
            seed(0, py)
            seed(w - 1, py)
        }

        fun visitNeighbor(n: Int) {
            if (visited[n]) return
            val d = minDistToSamples(pixels[n])
            if (d <= threshold) {
                visited[n] = true
                bgMask[n] = 1
                queue[tail++] = n
            } else if (d <= threshold + featherRange) {
                visited[n] = true
                bgMask[n] = 2
            }
        }

        while (head < tail) {
            val cur = queue[head++]
            val cx = cur % w
            val cy = cur / w
            if (cx > 0) visitNeighbor(cur - 1)
            if (cx < w - 1) visitNeighbor(cur + 1)
            if (cy > 0) visitNeighbor(cur - w)
            if (cy < h - 1) visitNeighbor(cur + w)
        }

        for (i in pixels.indices) {
            when (bgMask[i].toInt()) {
                1 -> pixels[i] = pixels[i] and 0x00FFFFFF
                2 -> {
                    val d = minDistToSamples(pixels[i])
                    val alphaFrac = ((d - threshold) / featherRange).coerceIn(0f, 1f)
                    val newAlpha = (alphaFrac * 255f).toInt()
                    pixels[i] = (newAlpha shl 24) or (pixels[i] and 0x00FFFFFF)
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        if (working != source) working.recycle()
        return out
    }

    fun loadBitmap(context: Context, ref: String, maxSide: Int = 1280): Bitmap? {
        return try {
            val resId = resolveDrawableRes(ref)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val path = if (resId != null) {
                BitmapFactory.decodeResource(context.resources, resId, bounds)
                null
            } else {
                val f = File(ref)
                if (!f.exists()) return null
                BitmapFactory.decodeFile(f.absolutePath, bounds)
                f.absolutePath
            }
            var sample = 1
            while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            if (resId != null) {
                BitmapFactory.decodeResource(context.resources, resId, opts)
            } else {
                BitmapFactory.decodeFile(path, opts)
            }
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }
}
