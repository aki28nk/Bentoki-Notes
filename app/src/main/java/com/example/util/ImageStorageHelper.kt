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

    fun removeBackgroundBitmap(source: Bitmap, sensitivity: Float = 0.24f): Bitmap {
        // Cap max processing size for crisp quality and smooth responsiveness on phone CPUs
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
        val total = w * h
        val pixels = IntArray(total)
        working.getPixels(pixels, 0, w, 0, 0, w, h)

        // 1. Sample the entire perimeter ring (all 4 edges) and quantize into color clusters
        //    so uneven lighting, shadows, or gradients along the backdrop are handled cleanly.
        val bucketCounts = HashMap<Int, Int>(64)
        val bucketSumR = HashMap<Int, Long>(64)
        val bucketSumG = HashMap<Int, Long>(64)
        val bucketSumB = HashMap<Int, Long>(64)
        val step = maxOf(1, minOf(w, h) / 80)

        fun recordBorderPixel(c: Int) {
            if (((c ushr 24) and 0xFF) < 20) return
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val key = ((r ushr 4) shl 8) or ((g ushr 4) shl 4) or (b ushr 4)
            bucketCounts[key] = (bucketCounts[key] ?: 0) + 1
            bucketSumR[key] = (bucketSumR[key] ?: 0L) + r
            bucketSumG[key] = (bucketSumG[key] ?: 0L) + g
            bucketSumB[key] = (bucketSumB[key] ?: 0L) + b
        }

        for (px in 0 until w step step) {
            recordBorderPixel(pixels[px])
            recordBorderPixel(pixels[(h - 1) * w + px])
            if (h > 4) {
                recordBorderPixel(pixels[2 * w + px])
                recordBorderPixel(pixels[(h - 3) * w + px])
            }
        }
        for (py in 0 until h step step) {
            recordBorderPixel(pixels[py * w])
            recordBorderPixel(pixels[py * w + (w - 1)])
            if (w > 4) {
                recordBorderPixel(pixels[py * w + 2])
                recordBorderPixel(pixels[py * w + (w - 3)])
            }
        }

        val topBuckets = bucketCounts.entries
            .sortedByDescending { it.value }
            .take(6)
            .map { (key, count) ->
                val ar = ((bucketSumR[key] ?: 0L) / count).toInt().coerceIn(0, 255)
                val ag = ((bucketSumG[key] ?: 0L) / count).toInt().coerceIn(0, 255)
                val ab = ((bucketSumB[key] ?: 0L) / count).toInt().coerceIn(0, 255)
                Triple(ar, ag, ab)
            }

        val bgPalette = if (topBuckets.isNotEmpty()) {
            topBuckets
        } else {
            val c = pixels[0]
            listOf(Triple((c ushr 16) and 0xFF, (c ushr 8) and 0xFF, c and 0xFF))
        }
        val dominantBg = bgPalette.first()

        fun colorDistRgb(r1: Int, g1: Int, b1: Int, r2: Int, g2: Int, b2: Int): Float {
            val dr = r1 - r2
            val dg = g1 - g2
            val db = b1 - b2
            // Redmean perceptual distance normalized to [0..1]
            val rMean = (r1 + r2) * 0.5
            val distSq = (2.0 + rMean / 256.0) * dr * dr + 4.0 * dg * dg + (2.0 + (255.0 - rMean) / 256.0) * db * db
            return (kotlin.math.sqrt(distSq) / 765.0).toFloat()
        }

        fun minDistAndMatch(pixel: Int): Pair<Float, Triple<Int, Int, Int>> {
            val a = (pixel ushr 24) and 0xFF
            if (a < 16) return 0f to dominantBg
            val r = (pixel ushr 16) and 0xFF
            val g = (pixel ushr 8) and 0xFF
            val b = pixel and 0xFF
            var best = 1f
            var bestCol = dominantBg
            for (cand in bgPalette) {
                val d = colorDistRgb(r, g, b, cand.first, cand.second, cand.third)
                if (d < best) {
                    best = d
                    bestCol = cand
                }
            }
            return best to bestCol
        }

        val threshold = sensitivity.coerceIn(0.06f, 0.65f)
        val featherRange = (threshold * 0.42f).coerceIn(0.03f, 0.16f)
        val strictHoleThreshold = (threshold * 0.55f).coerceIn(0.03f, 0.24f)

        val visited = BooleanArray(total)
        val bgMask = ByteArray(total) // 0 = foreground, 1 = transparent bg, 2 = feathered edge
        val distCache = FloatArray(total) { 1f }
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        // 2. Flood-fill inward from every border pixel matching dominant background clusters
        fun seed(px: Int, py: Int) {
            val idx = py * w + px
            if (visited[idx]) return
            val (d, _) = minDistAndMatch(pixels[idx])
            distCache[idx] = d
            if (d <= threshold) {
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
            val (d, _) = minDistAndMatch(pixels[n])
            distCache[n] = d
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

        // 3. Gently remove obvious enclosed background pockets (e.g. inside arms/loops)
        //    that closely match the dominant border background color.
        for (i in 0 until total) {
            if (bgMask[i].toInt() == 0) {
                val p = pixels[i]
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val dDom = colorDistRgb(r, g, b, dominantBg.first, dominantBg.second, dominantBg.third)
                if (dDom <= strictHoleThreshold) {
                    bgMask[i] = 1
                    distCache[i] = dDom
                }
            }
        }

        // 4. Smooth 1px edge softening & background color despill to remove ugly white/color halos
        val outPixels = pixels.copyOf()
        for (py in 0 until h) {
            val rowOff = py * w
            for (px in 0 until w) {
                val idx = rowOff + px
                when (bgMask[idx].toInt()) {
                    1 -> outPixels[idx] = pixels[idx] and 0x00FFFFFF
                    2 -> {
                        val (d, bgCol) = minDistAndMatch(pixels[idx])
                        val alphaFrac = ((d - threshold) / featherRange).coerceIn(0f, 1f)
                        val newAlpha = (alphaFrac * 255f).toInt().coerceIn(0, 255)
                        val p = pixels[idx]
                        val r = (p ushr 16) and 0xFF
                        val g = (p ushr 8) and 0xFF
                        val b = p and 0xFF
                        // Subtle despill away from matched background color on edge pixels
                        val invA = if (alphaFrac > 0.25f) 1f / alphaFrac else 4f
                        val dr = ((r - bgCol.first * (1f - alphaFrac)) * invA).toInt().coerceIn(0, 255)
                        val dg = ((g - bgCol.second * (1f - alphaFrac)) * invA).toInt().coerceIn(0, 255)
                        val db = ((b - bgCol.third * (1f - alphaFrac)) * invA).toInt().coerceIn(0, 255)
                        val mix = 0.55f
                        val fr = (r * (1f - mix) + dr * mix).toInt().coerceIn(0, 255)
                        val fg = (g * (1f - mix) + dg * mix).toInt().coerceIn(0, 255)
                        val fb = (b * (1f - mix) + db * mix).toInt().coerceIn(0, 255)
                        outPixels[idx] = (newAlpha shl 24) or (fr shl 16) or (fg shl 8) or fb
                    }
                    else -> {
                        // Softly erode hard jagged 1px border touching transparent pixels
                        var bgNeighbors = 0
                        if (px > 0 && bgMask[idx - 1].toInt() == 1) bgNeighbors++
                        if (px < w - 1 && bgMask[idx + 1].toInt() == 1) bgNeighbors++
                        if (py > 0 && bgMask[idx - w].toInt() == 1) bgNeighbors++
                        if (py < h - 1 && bgMask[idx + w].toInt() == 1) bgNeighbors++
                        if (bgNeighbors >= 3) {
                            val p = pixels[idx]
                            val a = ((p ushr 24) and 0xFF)
                            val softened = (a * 0.35f).toInt().coerceIn(0, 255)
                            outPixels[idx] = (softened shl 24) or (p and 0x00FFFFFF)
                        }
                    }
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPixels, 0, w, 0, 0, w, h)
        if (working != source) working.recycle()
        return out
    }

    suspend fun encodeSharedImageDataUrl(
        context: Context,
        ref: String,
        maxSide: Int = 560,
        preferPng: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        try {
            if (ref.startsWith("data:image/")) return@withContext ref.takeIf { it.length <= 160_000 }
            val bmp = loadBitmap(context, ref, maxSide = maxSide) ?: return@withContext null
            val baos = java.io.ByteArrayOutputStream()
            val mime = if (preferPng) {
                bmp.compress(Bitmap.CompressFormat.PNG, 95, baos)
                if (baos.size() > 110_000) {
                    baos.reset()
                    bmp.compress(Bitmap.CompressFormat.JPEG, 76, baos)
                    "image/jpeg"
                } else "image/png"
            } else {
                bmp.compress(Bitmap.CompressFormat.JPEG, 76, baos)
                "image/jpeg"
            }
            bmp.recycle()
            val bytes = baos.toByteArray()
            if (bytes.size > 120_000) {
                val smaller = loadBitmap(context, ref, maxSide = 380) ?: return@withContext null
                val baos2 = java.io.ByteArrayOutputStream()
                smaller.compress(Bitmap.CompressFormat.JPEG, 64, baos2)
                smaller.recycle()
                val b2 = baos2.toByteArray()
                if (b2.size > 120_000) return@withContext null
                val b64 = android.util.Base64.encodeToString(b2, android.util.Base64.NO_WRAP)
                return@withContext "data:image/jpeg;base64,$b64"
            }
            val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            "data:$mime;base64,$b64"
        } catch (_: Exception) {
            null
        }
    }

    fun decodeDataUrlBitmap(dataUrl: String): Bitmap? = try {
        val commaIdx = dataUrl.indexOf(',')
        if (commaIdx < 0) null
        else {
            val bytes = android.util.Base64.decode(dataUrl.substring(commaIdx + 1), android.util.Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    } catch (_: Exception) {
        null
    }

    fun loadBitmap(context: Context, ref: String, maxSide: Int = 1280): Bitmap? {
        return try {
            if (ref.startsWith("data:image/")) {
                return decodeDataUrlBitmap(ref)
            }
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
