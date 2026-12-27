package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.util.Base64
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.NoteBlock
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private object StickerBitmapCache {
    private val cache = object : LruCache<String, Bitmap>(32) {}

    fun get(key: String): Bitmap? {
        val bmp = cache.get(key)
        return if (bmp != null && !bmp.isRecycled) bmp else null
    }

    fun put(key: String, bmp: Bitmap) {
        if (!bmp.isRecycled) cache.put(key, bmp)
    }
}

private fun safeRound(v: Float, fallback: Int = 0): Int = if (v.isFinite()) v.roundToInt() else fallback

private fun safeClamp(v: Float, minVal: Float, maxVal: Float, fallback: Float = minVal): Float {
    if (!v.isFinite()) return fallback
    return v.coerceIn(minVal, maxOf(minVal, maxVal))
}

/**
 * Simple, rock-solid free-floating sticker layer inside the scrollable note page Box.
 * - Stickers float freely with NO boxes or borders around them (only white contoured edges + soft shadow).
 * - Freely draggable anywhere on the note page.
 * - Tap a sticker to show simple inline controls: Opacity slider, Move indicator, and Delete button.
 */
@Composable
fun FloatingStickerOverlayLayer(
    stickers: List<NoteBlock>,
    newlyAddedStickerId: String?,
    onClearNewlyAdded: () -> Unit,
    onUpdateSticker: (NoteBlock) -> Unit,
    onBringToFront: (String) -> Unit,
    onDeleteSticker: (String) -> Unit,
    onEditPhotoSticker: (String) -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true
) {
    if (stickers.isEmpty()) return

    var selectedStickerId by remember { mutableStateOf<String?>(null) }
    var movingStickerId by remember { mutableStateOf<String?>(null) }
    var pageWidthPx by remember { mutableFloatStateOf(1080f) }
    var pageHeightPx by remember { mutableFloatStateOf(1800f) }

    Box(
        modifier = modifier.onSizeChanged { sz ->
            if (sz.width > 0) pageWidthPx = sz.width.toFloat()
            if (sz.height > 0) pageHeightPx = sz.height.toFloat()
        }
    ) {
        if (selectedStickerId != null && interactive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(selectedStickerId) {
                        detectTapGestures {
                            selectedStickerId = null
                            movingStickerId = null
                        }
                    }
            )
        }

        stickers.forEachIndexed { idx, sticker ->
            key(sticker.id) {
                val isSelected = selectedStickerId == sticker.id
                val isMoveEnabled = movingStickerId == sticker.id
                val isFreshPaste = newlyAddedStickerId == sticker.id

                SimpleFloatingStickerItem(
                    sticker = sticker,
                    fallbackIndex = idx,
                    pageWidthPx = pageWidthPx,
                    pageHeightPx = pageHeightPx,
                    isSelected = isSelected,
                    isMoveEnabled = isMoveEnabled,
                    isFreshPaste = isFreshPaste,
                    onFreshPasteDone = {
                        if (isFreshPaste) onClearNewlyAdded()
                    },
                    onToggleSelect = {
                        if (isSelected) {
                            selectedStickerId = null
                            movingStickerId = null
                        } else {
                            selectedStickerId = sticker.id
                            movingStickerId = null
                        }
                        onBringToFront(sticker.id)
                    },
                    onToggleMoveMode = {
                        selectedStickerId = sticker.id
                        movingStickerId = if (isMoveEnabled) null else sticker.id
                        onBringToFront(sticker.id)
                    },
                    onBringToFront = { onBringToFront(sticker.id) },
                    onUpdate = onUpdateSticker,
                    onDelete = {
                        if (selectedStickerId == sticker.id) selectedStickerId = null
                        if (movingStickerId == sticker.id) movingStickerId = null
                        onDeleteSticker(sticker.id)
                    },
                    interactive = interactive,
                    modifier = Modifier.zIndex(if (isSelected) 50f else (idx + 1).toFloat())
                )
            }
        }
    }
}

@Composable
private fun SimpleFloatingStickerItem(
    sticker: NoteBlock,
    fallbackIndex: Int,
    pageWidthPx: Float,
    pageHeightPx: Float,
    isSelected: Boolean,
    isMoveEnabled: Boolean,
    isFreshPaste: Boolean,
    onFreshPasteDone: () -> Unit,
    onToggleSelect: () -> Unit,
    onToggleMoveMode: () -> Unit,
    onBringToFront: () -> Unit,
    onUpdate: (NoteBlock) -> Unit,
    onDelete: () -> Unit,
    interactive: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()

    val baseSizeDp = 122.dp
    val baseSizePx = with(density) { baseSizeDp.toPx() }.coerceAtLeast(1f)

    var posXPx by remember(sticker.id) {
        val initX = if (sticker.posX != 0.0 || sticker.posY != 0.0) {
            with(density) { sticker.posX.toFloat().dp.toPx() }
        } else {
            val stagger = ((fallbackIndex % 3) - 1) * 52f
            safeClamp((pageWidthPx - baseSizePx) * 0.5f + stagger, 12f, pageWidthPx - baseSizePx - 12f, 40f)
        }
        mutableFloatStateOf(if (initX.isFinite()) initX else 40f)
    }
    var posYPx by remember(sticker.id) {
        val initY = if (sticker.posX != 0.0 || sticker.posY != 0.0) {
            with(density) { sticker.posY.toFloat().dp.toPx() }
        } else {
            with(density) { (140 + (fallbackIndex % 4) * 52).dp.toPx() }
        }
        mutableFloatStateOf(if (initY.isFinite()) initY else 140f)
    }

    LaunchedEffect(sticker.posX, sticker.posY) {
        if (sticker.posX != 0.0 || sticker.posY != 0.0) {
            val nx = with(density) { sticker.posX.toFloat().dp.toPx() }
            val ny = with(density) { sticker.posY.toFloat().dp.toPx() }
            if (nx.isFinite() && abs(nx - posXPx) > 4f) posXPx = nx
            if (ny.isFinite() && abs(ny - posYPx) > 4f) posYPx = ny
        }
    }

    var localOpacity by remember(sticker.id, sticker.stickerOpacity) {
        mutableFloatStateOf(safeClamp(sticker.stickerOpacity.toFloat(), 0.25f, 1f, 1f))
    }
    var isDragging by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }

    // Simple crisp paste-in bounce (always 100% visible, never transparent)
    val pasteScale = remember(sticker.id) { Animatable(if (isFreshPaste) 1.32f else 1f) }
    LaunchedEffect(sticker.id, isFreshPaste) {
        if (isFreshPaste) {
            pasteScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 420f))
            haptics.tap()
            onFreshPasteDone()
        }
    }

    val deleteProgress = remember(sticker.id) { Animatable(0f) }
    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "sticker_drag_scale"
    )

    val edgePx = safeClamp(sticker.stickerEdgePx.toFloat(), 0f, 14f, 4f)
    val isEmoji = sticker.stickerEmoji.isNotBlank()
    val photoRef = sticker.imageRefs.firstOrNull().orEmpty()
    val cacheKey = if (isEmoji) {
        "emoji:${sticker.stickerEmoji}:${safeRound(edgePx)}"
    } else {
        "photo:$photoRef:${safeRound(edgePx)}"
    }

    var renderedBitmap by remember(cacheKey) {
        mutableStateOf(StickerBitmapCache.get(cacheKey))
    }
    LaunchedEffect(cacheKey) {
        if (renderedBitmap == null) {
            val bmp = withContext(Dispatchers.Default) {
                runCatching {
                    val created = if (isEmoji) {
                        renderDieCutEmojiBitmap(sticker.stickerEmoji, safeRound(edgePx * 2.0f, 8))
                    } else {
                        val raw = decodeStickerBitmapRefSafe(photoRef, maxDimPx = 320)
                        raw?.let { buildStickerWithContourAndShadow(it, safeRound(edgePx * 1.6f, 8)) }
                    }
                    if (created != null) StickerBitmapCache.put(cacheKey, created)
                    created
                }.getOrNull()
            }
            if (bmp != null && !bmp.isRecycled) {
                renderedBitmap = bmp
            }
        }
    }

    val baseScale = safeClamp(sticker.imageScale.toFloat(), 0.5f, 2.5f, 1f)
    val baseRot = if (sticker.imageRotationDeg.toFloat().isFinite()) sticker.imageRotationDeg.toFloat() else 0f

    Box(
        modifier = Modifier
            .offset {
                IntOffset(safeRound(posXPx), safeRound(posYPx - deleteProgress.value * 40f))
            }
            .then(modifier)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Clean box-free floating sticker (only the contoured white edge + soft shadow)
            Box(
                modifier = Modifier
                    .size(baseSizeDp)
                    .then(
                        if (interactive) {
                            Modifier
                                .pointerInput(sticker.id) {
                                    detectTapGestures {
                                        haptics.tick()
                                        onToggleSelect()
                                    }
                                }
                                .then(
                                    if (isMoveEnabled) {
                                        Modifier.pointerInput(sticker.id, true) {
                                            detectDragGestures(
                                                onDragStart = {
                                                    isDragging = true
                                                    haptics.tick()
                                                    onBringToFront()
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    val dx = if (dragAmount.x.isFinite()) dragAmount.x else 0f
                                                    val dy = if (dragAmount.y.isFinite()) dragAmount.y else 0f
                                                    posXPx = safeClamp(posXPx + dx, -baseSizePx * 0.35f, pageWidthPx - baseSizePx * 0.35f, posXPx)
                                                    posYPx = safeClamp(posYPx + dy, -12f, pageHeightPx - baseSizePx * 0.35f, posYPx)
                                                },
                                                onDragEnd = {
                                                    isDragging = false
                                                    haptics.tap()
                                                    val xDp = with(density) { posXPx.toDp().value }.toDouble()
                                                    val yDp = with(density) { posYPx.toDp().value }.toDouble()
                                                    onUpdate(sticker.copy(posX = xDp, posY = yDp))
                                                },
                                                onDragCancel = { isDragging = false }
                                            )
                                        }
                                    } else Modifier
                                )
                        } else Modifier
                    )
                    .graphicsLayer {
                        val s = safeClamp(baseScale * pasteScale.value * dragScale * (1f - deleteProgress.value * 0.3f), 0.3f, 3.2f, 1f)
                        scaleX = s
                        scaleY = s
                        rotationZ = baseRot - deleteProgress.value * 12f
                        alpha = safeClamp(localOpacity * (1f - deleteProgress.value), 0f, 1f, 1f)
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = renderedBitmap
                if (bmp != null && !bmp.isRecycled) {
                    val imgBmp = remember(bmp) { bmp.asImageBitmap() }
                    Image(
                        bitmap = imgBmp,
                        contentDescription = if (isEmoji) "Sticker ${sticker.stickerEmoji}" else "Sticker",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (isEmoji) {
                    Text(text = sticker.stickerEmoji, fontSize = 64.sp)
                }
            }

            // Simple compact menu shown when you click the sticker: Move/Lock toggle, Opacity, Delete
            AnimatedVisibility(
                visible = isSelected && !isDragging && !isDeleting,
                enter = fadeIn(tween(120)) + scaleIn(tween(140), initialScale = 0.88f),
                exit = fadeOut(tween(90)) + scaleOut(tween(100), targetScale = 0.9f)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xEE181820),
                    border = BorderStroke(
                        1.dp,
                        if (isMoveEnabled) SolarYellow.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)
                    ),
                    shadowElevation = 8.dp,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                haptics.tap()
                                onToggleMoveMode()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isMoveEnabled) SolarYellow else Color(0xFF282834),
                            border = BorderStroke(1.dp, if (isMoveEnabled) SolarYellow else Color(0x33FFFFFF)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sticker_move_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMoveEnabled) Icons.Rounded.OpenWith else Icons.Rounded.Lock,
                                    contentDescription = if (isMoveEnabled) "Moving sticker, tap to lock" else "Sticker locked, tap to move",
                                    tint = if (isMoveEnabled) Color(0xFF141416) else WarmCream,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isMoveEnabled) "Moving" else "Move",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMoveEnabled) Color(0xFF141416) else WarmCream
                                )
                            }
                        }
                        Column(modifier = Modifier.width(104.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Opacity", style = MaterialTheme.typography.labelSmall, color = WarmCream)
                                Text("${safeRound(localOpacity * 100f)}%", style = MaterialTheme.typography.labelSmall, color = SolarYellow)
                            }
                            Slider(
                                value = localOpacity,
                                onValueChange = { v ->
                                    localOpacity = safeClamp(v, 0.25f, 1f, 1f)
                                },
                                onValueChangeFinished = {
                                    onUpdate(sticker.copy(stickerOpacity = localOpacity.toDouble()))
                                },
                                valueRange = 0.25f..1f,
                                modifier = Modifier.height(24.dp),
                                colors = SliderDefaults.colors(thumbColor = SolarYellow, activeTrackColor = SolarYellow)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (!isDeleting) {
                                    isDeleting = true
                                    haptics.snapDelete()
                                    scope.launch {
                                        deleteProgress.animateTo(1f, tween(220))
                                        onDelete()
                                    }
                                }
                            },
                            modifier = Modifier.testTag("sticker_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete sticker",
                                tint = CoralTerracotta,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Renders an emoji into a crisp, 100% opaque white-edged die-cut sticker bitmap
 * with a soft baked paper shadow (zero rectangular box).
 */
fun renderDieCutEmojiBitmap(emoji: String, edgeWidthPx: Int = 10): Bitmap {
    val safeEdge = edgeWidthPx.coerceIn(0, 22)
    val cacheKey = "emoji_raw:$emoji:$safeEdge"
    StickerBitmapCache.get(cacheKey)?.let { return it }

    val canvasSize = 220
    val pad = safeEdge + 22
    val glyphBitmap = Bitmap.createBitmap(canvasSize, canvasSize, Bitmap.Config.ARGB_8888)
    val glyphCanvas = AndroidCanvas(glyphBitmap)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = (canvasSize - pad * 2).coerceAtLeast(80).toFloat()
        textAlign = Paint.Align.CENTER
        color = AndroidColor.BLACK
        alpha = 255
    }
    val fm = textPaint.fontMetrics
    val x = canvasSize / 2f
    val y = canvasSize / 2f - (fm.ascent + fm.descent) / 2f
    glyphCanvas.drawText(emoji, x, y, textPaint)

    val result = buildStickerWithContourAndShadow(glyphBitmap, safeEdge)
    glyphBitmap.recycle()
    StickerBitmapCache.put(cacheKey, result)
    return result
}

/**
 * Bakes a smooth white vinyl die-cut contour + subtle blurred shadow directly into one bitmap.
 */
fun buildStickerWithContourAndShadow(src: Bitmap, edgeWidthPx: Int): Bitmap {
    val safeEdge = edgeWidthPx.coerceIn(0, 24)
    val shadowPad = 14
    val contourW = src.width + safeEdge * 2
    val contourH = src.height + safeEdge * 2
    val contourBmp = Bitmap.createBitmap(contourW, contourH, Bitmap.Config.ARGB_8888)
    val contourCanvas = AndroidCanvas(contourBmp)

    if (safeEdge > 0) {
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = PorterDuffColorFilter(AndroidColor.WHITE, PorterDuff.Mode.SRC_IN)
            alpha = 255
        }
        val rings = if (safeEdge > 10) listOf(safeEdge.toFloat(), safeEdge * 0.55f) else listOf(safeEdge.toFloat())
        val steps = 16
        for (r in rings) {
            for (i in 0 until steps) {
                val angle = (2.0 * PI * i) / steps
                val dx = (cos(angle) * r).toFloat() + safeEdge
                val dy = (sin(angle) * r).toFloat() + safeEdge
                contourCanvas.drawBitmap(src, dx, dy, whitePaint)
            }
        }
    }
    contourCanvas.drawBitmap(src, safeEdge.toFloat(), safeEdge.toFloat(), null)

    val outW = contourW + shadowPad * 2
    val outH = contourH + shadowPad * 2
    val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val outCanvas = AndroidCanvas(out)

    val offsetXY = IntArray(2)
    val shadowMask = contourBmp.extractAlpha(
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            maskFilter = BlurMaskFilter(8f, BlurMaskFilter.Blur.NORMAL)
        },
        offsetXY
    )
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.BLACK
        alpha = 60
    }
    outCanvas.drawBitmap(
        shadowMask,
        shadowPad.toFloat() + offsetXY[0] + 2f,
        shadowPad.toFloat() + offsetXY[1] + 4f,
        shadowPaint
    )
    shadowMask.recycle()

    outCanvas.drawBitmap(contourBmp, shadowPad.toFloat(), shadowPad.toFloat(), null)
    contourBmp.recycle()

    return out
}

fun addContouredVinylBorder(src: Bitmap, edgeWidthPx: Int): Bitmap =
    buildStickerWithContourAndShadow(src, edgeWidthPx)

private fun decodeStickerBitmapRefSafe(ref: String, maxDimPx: Int = 320): Bitmap? {
    if (ref.isBlank()) return null
    return runCatching {
        val rawBytes: ByteArray?
        val filePath: String?
        if (ref.startsWith("data:image")) {
            val b64 = ref.substringAfter("base64,", "")
            if (b64.isBlank()) return null
            rawBytes = Base64.decode(b64, Base64.DEFAULT)
            filePath = null
        } else if (File(ref).exists()) {
            rawBytes = null
            filePath = ref
        } else {
            return null
        }

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        if (rawBytes != null) {
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        } else {
            BitmapFactory.decodeFile(filePath, boundsOpts)
        }
        val w = boundsOpts.outWidth
        val h = boundsOpts.outHeight
        if (w <= 0 || h <= 0) return null

        var sample = 1
        while ((w / sample) > maxDimPx * 2 || (h / sample) > maxDimPx * 2) sample *= 2

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = if (rawBytes != null) {
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
        } else {
            BitmapFactory.decodeFile(filePath, decodeOpts)
        } ?: return null

        val longest = maxOf(decoded.width, decoded.height)
        if (longest > maxDimPx) {
            val s = maxDimPx.toFloat() / longest.toFloat()
            val scaled = Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * s).roundToInt().coerceAtLeast(1),
                (decoded.height * s).roundToInt().coerceAtLeast(1),
                true
            )
            if (scaled !== decoded) decoded.recycle()
            scaled
        } else {
            decoded
        }
    }.getOrNull()
}
