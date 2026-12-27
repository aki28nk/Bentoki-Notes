package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.util.ImageStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private object BentoImageCache {
    private val cache = object : LruCache<String, ImageBitmap>(18 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return (value.width * value.height * 4).coerceAtLeast(1)
        }
    }

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bmp: ImageBitmap) {
        cache.put(key, bmp)
    }
}

@Composable
fun BentoAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    colorFilter: ColorFilter? = null,
    maxSide: Int = 1280
) {
    val context = LocalContext.current
    val keyStr = when (model) {
        is File -> model.absolutePath
        is String -> model
        else -> null
    }
    val cacheKey = if (keyStr != null) "$maxSide|$keyStr" else null
    val cached = cacheKey?.let { BentoImageCache.get(it) }

    val loadedBitmap by produceState<ImageBitmap?>(initialValue = cached, key1 = cacheKey) {
        if (cached != null) {
            value = cached
            return@produceState
        }
        if (keyStr.isNullOrBlank() || cacheKey == null) {
            value = null
            return@produceState
        }
        val decoded = withContext(Dispatchers.IO) {
            try {
                if (keyStr.startsWith("http://") || keyStr.startsWith("https://")) {
                    val conn = (URL(keyStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6_000
                        readTimeout = 6_000
                        instanceFollowRedirects = true
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            val bytes = conn.inputStream.use { it.readBytes() }
                            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                            var sample = 1
                            while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) {
                                sample *= 2
                            }
                            BitmapFactory.decodeByteArray(
                                bytes,
                                0,
                                bytes.size,
                                BitmapFactory.Options().apply { inSampleSize = sample }
                            )?.asImageBitmap()
                        } else null
                    } finally {
                        conn.disconnect()
                    }
                } else {
                    ImageStorageHelper.loadBitmap(context, keyStr, maxSide = maxSide)?.asImageBitmap()
                }
            } catch (_: OutOfMemoryError) {
                null
            } catch (_: Exception) {
                null
            }
        }
        if (decoded != null) {
            BentoImageCache.put(cacheKey, decoded)
        }
        value = decoded
    }

    val bmp = loadedBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = contentScale,
            colorFilter = colorFilter,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier)
    }
}
