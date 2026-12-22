package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.ui.components.FrostedGlassContainer
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val transition = rememberInfiniteTransition(label = "orbit")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbit_angle"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
    ) {
        // Ambient orbital glow backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.34f
            val rad = Math.toRadians(angle.toDouble())
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x33F5EED8), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.62f
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.62f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x28E67550), Color.Transparent),
                    center = Offset(
                        cx + (cos(rad) * size.width * 0.28f).toFloat(),
                        cy + (sin(rad) * size.width * 0.2f).toFloat()
                    ),
                    radius = size.minDimension * 0.42f
                ),
                radius = size.minDimension * 0.42f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x22F8D856), Color.Transparent),
                    center = Offset(
                        cx - (cos(rad) * size.width * 0.26f).toFloat(),
                        cy + size.height * 0.34f
                    ),
                    radius = size.minDimension * 0.46f
                ),
                radius = size.minDimension * 0.46f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF121116),
                    shadowElevation = 18.dp,
                    modifier = Modifier.size(104.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_moonship),
                        contentDescription = "Bentoki Notes logo",
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = "Bentoki\nNotes",
                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "High-contrast obsidian workspace meets warm tactile pages, Gemini AI sorting, and live collaboration.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFB3B0A8),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        "AI Sort" to CoralTerracotta,
                        "Sketch" to SolarYellow,
                        "Co-edit" to SageGreen
                    ).forEach { (label, dot) ->
                        FrostedGlassContainer(
                            shape = CircleShape,
                            tintColor = Color(0x991C1C22),
                            borderColor = dot.copy(alpha = 0.4f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dot))
                                Text(label, style = MaterialTheme.typography.labelMedium, color = WarmCream)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CoralTerracotta.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFFB5A6),
                            modifier = Modifier.padding(14.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                GoogleSignInButton(
                    onAuthSuccess = {
                        errorMessage = null
                        onAuthSuccess()
                    },
                    onAuthError = { errorMessage = it }
                )
                OutlinedButton(
                    onClick = onContinueAsGuest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("continue_guest_button"),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0x44F5EED8)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0x331D1D24),
                        contentColor = WarmCream
                    )
                ) {
                    Text(
                        text = "Continue as Guest",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                Text(
                    text = "Sign in for cloud sync & sharing, or explore locally as Guest",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF7B7B85),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
