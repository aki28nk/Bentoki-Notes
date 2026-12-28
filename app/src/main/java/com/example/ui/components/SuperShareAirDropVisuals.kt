package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Note
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.IncomingNearbyOffer
import com.example.util.LocalHaptics
import com.example.util.NearbyPeer
import com.example.util.QrCodeHelper
import com.example.util.UiSoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class AirDropStageMode {
    SENDING,
    WAITING_ACCEPT,
    RECEIVING,
    SENT,
    RECEIVED,
    ERROR
}

/**
 * AirDrop-style expanding sonar radar displaying real discovered nearby Bentoki devices
 * on the same Wi-Fi network or hotspot.
 */
@Composable
fun AirDropRadarView(
    selfLabel: String,
    peers: List<NearbyPeer>,
    isScanning: Boolean,
    statusNote: String,
    canTapPeers: Boolean,
    onPeerClick: (NearbyPeer) -> Unit,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "airdrop_radar")
    val ring1 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "r1"
    )
    val ring2 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, delayMillis = 800, easing = LinearEasing), RepeatMode.Restart),
        label = "r2"
    )
    val ring3 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, delayMillis = 1600, easing = LinearEasing), RepeatMode.Restart),
        label = "r3"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1A2533), Color(0xFF13131C))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Concentric radar sonar waves
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.62f
                val maxR = size.minDimension * 0.88f

                // Static faint guide arcs
                listOf(0.32f, 0.56f, 0.82f).forEach { factor ->
                    drawCircle(
                        color = SkyBlue.copy(alpha = 0.08f),
                        radius = maxR * factor,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Dynamic expanding ripples
                if (isScanning || peers.isNotEmpty()) {
                    listOf(ring1, ring2, ring3).forEach { p ->
                        val r = (0.18f + p * 0.82f) * maxR
                        val alpha = (1f - p).coerceIn(0f, 1f) * 0.42f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(SkyBlue.copy(alpha = alpha * 0.25f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = r
                            ),
                            radius = r,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = SkyBlue.copy(alpha = alpha),
                            radius = r,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                }
            }

            // Center "You" device orb
            Column(
                modifier = Modifier.offset(y = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SkyBlue.copy(alpha = 0.2f),
                    border = BorderStroke(2.dp, SkyBlue.copy(alpha = 0.85f)),
                    modifier = Modifier.size((52 * pulse).dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.WifiTethering,
                            contentDescription = "Your device",
                            tint = SkyBlue,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Text(
                    text = "You • ${selfLabel.take(14)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = WarmCream.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Real discovered nearby peer bubbles orbiting in an upper arc
            val displayedPeers = peers.take(4)
            displayedPeers.forEachIndexed { index, peer ->
                val count = displayedPeers.size
                val angleDeg = when (count) {
                    1 -> -90.0
                    2 -> if (index == 0) -132.0 else -48.0
                    3 -> listOf(-142.0, -90.0, -38.0)[index]
                    else -> listOf(-150.0, -110.0, -70.0, -30.0)[index]
                }
                val rad = Math.toRadians(angleDeg)
                val rx = 115f
                val ry = 68f
                val ox = (cos(rad) * rx).roundToInt()
                val oy = (sin(rad) * ry + 10f).roundToInt()

                androidx.compose.runtime.key(peer.id) {
                    val peerEnter = remember { Animatable(0f) }
                    LaunchedEffect(Unit) {
                        peerEnter.animateTo(1f, animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(ox.dp.roundToPx(), oy.dp.roundToPx()) }
                            .graphicsLayer {
                                val s = peerEnter.value
                                scaleX = s
                                scaleY = s
                                alpha = s.coerceIn(0f, 1f)
                            }
                    ) {
                        NearbyPeerBubble(
                            peer = peer,
                            enabled = canTapPeers,
                            onClick = { onPeerClick(peer) }
                        )
                    }
                }
            }
        }

        Text(
            text = statusNote,
            style = MaterialTheme.typography.labelSmall,
            color = if (peers.isNotEmpty()) SageGreen else Color(0xFF9E9EAC),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun NearbyPeerBubble(
    peer: NearbyPeer,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("nearby_peer_bubble_${peer.id}")
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF21312A),
            border = BorderStroke(2.dp, if (enabled) SageGreen else Color(0x55FFFFFF)),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Smartphone,
                    contentDescription = "Send to ${peer.displayName}",
                    tint = if (enabled) SageGreen else Color(0xFFB4B4C2),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = peer.displayName.take(12),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = WarmCream,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Iconic AirDrop-style sending / receiving / completion animation stage.
 * Plays expanding radiant waves while beaming, inward converging waves while receiving,
 * and an explosive shockwave + sparkle burst + spring-drawn checkmark on completion!
 */
@Composable
fun AirDropTransferStage(
    mode: AirDropStageMode,
    title: String,
    subtitle: String,
    code: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val isComplete = mode == AirDropStageMode.SENT || mode == AirDropStageMode.RECEIVED
    val isError = mode == AirDropStageMode.ERROR
    val isReceiving = mode == AirDropStageMode.RECEIVING

    val accent = when (mode) {
        AirDropStageMode.SENT, AirDropStageMode.RECEIVED -> SageGreen
        AirDropStageMode.ERROR -> CoralTerracotta
        AirDropStageMode.WAITING_ACCEPT -> SolarYellow
        else -> SkyBlue
    }

    val inf = rememberInfiniteTransition(label = "airdrop_transfer_inf")
    val wave1 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "tw1"
    )
    val wave2 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, delayMillis = 500, easing = LinearEasing), RepeatMode.Restart),
        label = "tw2"
    )
    val sweep by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tp"
    )

    // Completion burst & checkmark draw animatables
    val burstProgress = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }
    val badgeScale = remember { Animatable(0.85f) }

    LaunchedEffect(mode) {
        if (isComplete) {
            haptics.success()
            UiSoundPlayer.playSaveChime(context)
            burstProgress.snapTo(0f)
            checkProgress.snapTo(0f)
            badgeScale.snapTo(0.75f)
            launch {
                burstProgress.animateTo(1f, animationSpec = tween(950, easing = FastOutSlowInEasing))
            }
            launch {
                badgeScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium))
            }
            launch {
                checkProgress.animateTo(1f, animationSpec = tween(520, delayMillis = 120, easing = FastOutSlowInEasing))
            }
        }
    }

    // Deterministic sparkling particle angles
    val particleColors = remember(accent) {
        listOf(accent, SolarYellow, SkyBlue, WarmCream, SageGreen)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(204.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val center = Offset(cx, cy)
                val maxR = size.minDimension * 0.48f

                if (isComplete) {
                    val bp = burstProgress.value
                    // Shockwave halo ring
                    val waveR = (0.34f + bp * 0.66f) * maxR
                    val waveAlpha = (1f - bp).coerceIn(0f, 1f) * 0.8f
                    drawCircle(
                        color = accent.copy(alpha = waveAlpha),
                        radius = waveR,
                        center = center,
                        style = Stroke(width = (6f * (1f - bp) + 1.5f).dp.toPx())
                    )
                    // Ambient resting aura
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                            center = center,
                            radius = maxR * 0.9f
                        ),
                        radius = maxR * 0.9f,
                        center = center
                    )
                    // Radial AirDrop sparkle burst particles
                    val particleCount = 16
                    for (i in 0 until particleCount) {
                        val angle = (2.0 * PI * i) / particleCount + (bp * 0.25)
                        val distFactor = if (i % 2 == 0) 1.0f else 0.72f
                        val dist = maxR * (0.36f + bp * 0.62f * distFactor)
                        val alpha = (1f - bp * bp).coerceIn(0f, 1f)
                        val px = cx + (cos(angle) * dist).toFloat()
                        val py = cy + (sin(angle) * dist).toFloat()
                        val dotSize = ((if (i % 2 == 0) 5.5f else 3.5f) * (1f - bp * 0.45f)).dp.toPx()
                        drawCircle(
                            color = particleColors[i % particleColors.size].copy(alpha = alpha),
                            radius = dotSize,
                            center = Offset(px, py)
                        )
                    }
                } else if (!isError) {
                    // Expanding (sending) or converging (receiving) waves
                    listOf(wave1, wave2).forEach { raw ->
                        val p = if (isReceiving) 1f - raw else raw
                        val radius = (0.28f + p * 0.70f) * maxR
                        val alpha = (if (isReceiving) raw else (1f - raw)).coerceIn(0f, 1f) * 0.72f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = alpha * 0.35f), Color.Transparent),
                                center = center,
                                radius = radius
                            ),
                            radius = radius,
                            center = center
                        )
                        drawCircle(
                            color = accent.copy(alpha = alpha),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }

                    // Streaming AirDrop light orbs around the ring
                    val orbCount = 6
                    for (i in 0 until orbCount) {
                        val angle = Math.toRadians((sweep + i * (360f / orbCount)).toDouble())
                        val r = maxR * if (isReceiving) 0.62f else 0.72f
                        drawCircle(
                            color = accent.copy(alpha = 0.7f),
                            radius = 3.2.dp.toPx(),
                            center = Offset(
                                cx + (cos(angle) * r).toFloat(),
                                cy + (sin(angle) * r).toFloat()
                            )
                        )
                    }

                    // Sweeping progress arc hugging the central badge
                    drawArc(
                        color = accent,
                        startAngle = sweep,
                        sweepAngle = 110f,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                        topLeft = Offset(cx - maxR * 0.44f, cy - maxR * 0.44f),
                        size = androidx.compose.ui.geometry.Size(maxR * 0.88f, maxR * 0.88f)
                    )
                }
            }

            // Central orb badge with animated drawn checkmark on completion
            val currentScale = if (isComplete) badgeScale.value else if (isError) 1f else pulse
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.22f),
                border = BorderStroke(2.5.dp, accent),
                modifier = Modifier.size((84f * currentScale).dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isComplete) {
                        Canvas(modifier = Modifier.size(40.dp)) {
                            val t = checkProgress.value
                            val p0 = Offset(size.width * 0.2f, size.height * 0.54f)
                            val p1 = Offset(size.width * 0.42f, size.height * 0.76f)
                            val p2 = Offset(size.width * 0.82f, size.height * 0.28f)
                            val path = Path().apply {
                                moveTo(p0.x, p0.y)
                                val seg1 = (t / 0.4f).coerceIn(0f, 1f)
                                lineTo(
                                    p0.x + (p1.x - p0.x) * seg1,
                                    p0.y + (p1.y - p0.y) * seg1
                                )
                                if (t > 0.4f) {
                                    val seg2 = ((t - 0.4f) / 0.6f).coerceIn(0f, 1f)
                                    lineTo(
                                        p1.x + (p2.x - p1.x) * seg2,
                                        p1.y + (p2.y - p1.y) * seg2
                                    )
                                }
                            }
                            drawPath(
                                path = path,
                                color = accent,
                                style = Stroke(
                                    width = 4.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    } else if (isError) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Transfer error",
                            tint = accent,
                            modifier = Modifier.size(38.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.WifiTethering,
                            contentDescription = "AirDrop transfer active",
                            tint = accent,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = WarmCream,
            textAlign = TextAlign.Center
        )

        if (code.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1F222C),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
            ) {
                Text(
                    text = code,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    ),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFC5C5D2),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

/**
 * High-contrast QR Code Display Card for instant face-to-face scanning.
 */
@Composable
fun QrCodeDisplayCard(
    payload: String,
    badgeLabel: String,
    displayCode: String,
    onCopyCode: () -> Unit,
    copiedFeedback: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    var qrBitmap by remember(payload) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(payload) {
        qrBitmap = withContext(Dispatchers.Default) {
            QrCodeHelper.generateQrBitmap(payload, sizePx = 640)
        }
    }

    val inf = rememberInfiniteTransition(label = "qr_beacon")
    val glowAlpha by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF191924),
        border = BorderStroke(1.dp, SkyBlue.copy(alpha = glowAlpha * 0.65f)),
        modifier = modifier.fillMaxWidth().testTag("super_share_qr_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(SageGreen.copy(alpha = glowAlpha))
                )
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = SageGreen
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                modifier = Modifier.size(188.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                    val bmp = qrBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Super Share QR code",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().testTag("super_share_qr_image")
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = "Generating QR code",
                            tint = Color(0xFF22222A),
                            modifier = Modifier.size(72.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.tap()
                        onCopyCode()
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("qr_copy_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = WarmCream, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (copiedFeedback) "Copied!" else if (displayCode.isNotBlank()) "Copy Code" else "Copy Payload",
                        color = WarmCream,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = {
                        val bmp = qrBitmap ?: return@OutlinedButton
                        haptics.tap()
                        QrCodeHelper.shareQrBitmap(context, bmp, displayCode.ifBlank { "Offline Note" })
                    },
                    enabled = qrBitmap != null,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("qr_share_image_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share QR", color = SkyBlue, maxLines = 1)
                }
            }
        }
    }
}

/**
 * Real CameraX + ZXing QR Code Scanner with animated viewfinder brackets, laser sweep,
 * torch toggle, runtime permission flow, and zero-permission Gallery Photo Picker fallback.
 */
@Composable
fun QrScannerView(
    onQrDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var scannerMessage by remember { mutableStateOf("Point camera at a Bentoki QR code") }
    var lockedOn by remember { mutableStateOf(false) }
    val scanConsumed = remember { AtomicBoolean(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            scannerMessage = "Camera access denied. Pick a QR photo from your gallery below."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scannerMessage = "Reading QR from image…"
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    QrCodeHelper.decodeQrFromUri(context, uri)
                }
                if (!decoded.isNullOrBlank()) {
                    lockedOn = true
                    haptics.success()
                    onQrDetected(decoded)
                } else {
                    scannerMessage = "No Bentoki QR code found in that image."
                    haptics.error()
                }
            }
        }
    }

    val inf = rememberInfiniteTransition(label = "qr_laser")
    val laserY by inf.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ly"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0A0A0F))
                .testTag("qr_scanner_container"),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

                DisposableEffect(Unit) {
                    onDispose {
                        analysisExecutor.shutdown()
                    }
                }

                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            runCatching {
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val selector = ResolutionSelector.Builder()
                                    .setResolutionStrategy(
                                        ResolutionStrategy(
                                            Size(1280, 720),
                                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                        )
                                    )
                                    .build()
                                val analysis = ImageAnalysis.Builder()
                                    .setResolutionSelector(selector)
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                    try {
                                        if (!scanConsumed.get()) {
                                            val plane = imageProxy.planes.firstOrNull()
                                            if (plane != null) {
                                                val buffer = plane.buffer
                                                val bytes = ByteArray(buffer.remaining())
                                                buffer.get(bytes)
                                                val hit = QrCodeHelper.decodeQrFromYPlane(
                                                    yBytes = bytes,
                                                    width = imageProxy.width,
                                                    height = imageProxy.height,
                                                    rowStride = plane.rowStride
                                                )
                                                if (!hit.isNullOrBlank() && scanConsumed.compareAndSet(false, true)) {
                                                    previewView.post {
                                                        lockedOn = true
                                                        haptics.success()
                                                        onQrDetected(hit)
                                                    }
                                                }
                                            }
                                        }
                                    } finally {
                                        imageProxy.close()
                                    }
                                }
                                cameraProvider.unbindAll()
                                val cam = cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis
                                )
                                cameraRef = cam
                            }.onFailure {
                                scannerMessage = "Camera preview unavailable. Try picking a QR photo below."
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Animated viewfinder overlay
                val bracketColor = if (lockedOn) SageGreen else SolarYellow
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val boxSize = size.minDimension * 0.66f
                    val left = (size.width - boxSize) / 2f
                    val top = (size.height - boxSize) / 2f
                    val right = left + boxSize
                    val bottom = top + boxSize
                    val corner = 26.dp.toPx()
                    val stroke = 4.dp.toPx()

                    // Soft dark dim border
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.25f),
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(0f)
                    )

                    // 4 crisp corner brackets
                    // Top-left
                    drawLine(bracketColor, Offset(left, top + corner), Offset(left, top), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(bracketColor, Offset(left, top), Offset(left + corner, top), strokeWidth = stroke, cap = StrokeCap.Round)
                    // Top-right
                    drawLine(bracketColor, Offset(right - corner, top), Offset(right, top), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(bracketColor, Offset(right, top), Offset(right, top + corner), strokeWidth = stroke, cap = StrokeCap.Round)
                    // Bottom-left
                    drawLine(bracketColor, Offset(left, bottom - corner), Offset(left, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(bracketColor, Offset(left, bottom), Offset(left + corner, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
                    // Bottom-right
                    drawLine(bracketColor, Offset(right - corner, bottom), Offset(right, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(bracketColor, Offset(right, bottom), Offset(right, bottom - corner), strokeWidth = stroke, cap = StrokeCap.Round)

                    // Laser sweep line
                    val ly = top + boxSize * laserY
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, bracketColor, Color.Transparent),
                            startX = left + 8.dp.toPx(),
                            endX = right - 8.dp.toPx()
                        ),
                        start = Offset(left + 8.dp.toPx(), ly),
                        end = Offset(right - 8.dp.toPx(), ly),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Torch button
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = !torchEnabled
                            torchEnabled = next
                            cameraRef?.cameraControl?.enableTorch(next)
                            haptics.tap()
                        },
                        modifier = Modifier.testTag("qr_torch_button")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = "Toggle flashlight",
                            tint = if (torchEnabled) SolarYellow else WarmCream
                        )
                    }
                }
            } else {
                // Camera permission prompt UI
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(shape = CircleShape, color = SolarYellow.copy(alpha = 0.16f), modifier = Modifier.size(64.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = SolarYellow, modifier = Modifier.size(30.dp))
                        }
                    }
                    Text(
                        "Scan QR Codes Instantly",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmCream
                    )
                    Text(
                        "Allow camera access to scan Super Share QR codes, or pick a QR image from your gallery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB4B4C2),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = {
                            haptics.tap()
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color(0xFF141416)),
                        modifier = Modifier.height(48.dp).testTag("qr_enable_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enable Camera", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Text(
            text = scannerMessage,
            style = MaterialTheme.typography.labelSmall,
            color = if (lockedOn) SageGreen else Color(0xFFB4B4C2),
            textAlign = TextAlign.Center
        )

        // Zero-permission Photo Picker gallery scan button
        OutlinedButton(
            onClick = {
                haptics.tap()
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            shape = CircleShape,
            border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("qr_pick_gallery_button")
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Scan QR from Gallery", color = SkyBlue, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * AirDrop-style incoming share request prompt shown on the receiving device.
 */
@Composable
fun IncomingAirDropOfferCard(
    offer: IncomingNearbyOffer,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "offer_pulse")
    val borderAlpha by inf.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ba"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF172230),
        border = BorderStroke(2.dp, SkyBlue.copy(alpha = borderAlpha)),
        modifier = modifier.fillMaxWidth().testTag("incoming_airdrop_offer_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = SkyBlue.copy(alpha = 0.2f),
                border = BorderStroke(1.5.dp, SkyBlue),
                modifier = Modifier.size(62.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (offer.kind == "folder") Icons.Rounded.Folder else Icons.Rounded.Note,
                        contentDescription = null,
                        tint = if (offer.kind == "folder") SolarYellow else SkyBlue,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = "AirDrop from ${offer.senderName}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = WarmCream,
                textAlign = TextAlign.Center
            )
            Text(
                text = "“${offer.title}” • ${offer.items.size} ${if (offer.items.size == 1) "item" else "items"} from ${offer.senderDevice}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFC5D0DE),
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDecline,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CoralTerracotta.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("incoming_airdrop_decline")
                ) {
                    Text("Decline", color = CoralTerracotta, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onAccept,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Color(0xFF141416)),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("incoming_airdrop_accept")
                ) {
                    Text("Accept", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
