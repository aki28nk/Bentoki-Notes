package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics
import kotlinx.coroutines.delay

@Composable
fun MatrixIntroScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHaptics.current
    var showWelcome by remember { mutableStateOf(false) }
    val welcomeAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }

    // Full-screen white Japanese Matrix rain with bold app name for ~4.8 seconds
    LaunchedEffect(Unit) {
        titleAlpha.animateTo(1f, tween(900, easing = LinearEasing))
        delay(3_900L)
        showWelcome = true
    }

    LaunchedEffect(showWelcome) {
        if (showWelcome) {
            welcomeAlpha.animateTo(1f, tween(1_200, easing = LinearEasing))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF040406))
    ) {
        // Full-screen dense white Japanese Matrix rain (Intro ONLY)
        WhiteMatrixBackground(
            columnCount = 30,
            alphaMultiplier = if (showWelcome) 0.22f else 1.0f,
            speedMultiplier = if (showWelcome) 0.30f else 1.08f,
            glowEnabled = !showWelcome,
            inkColor = Color.White
        )

        // Minimal radial readability vignette only during Welcome / soft center halo during Matrix
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (showWelcome) {
                        Brush.verticalGradient(
                            listOf(Color(0xDE040406), Color(0xBA040406), Color(0xEC040406))
                        )
                    } else {
                        Brush.radialGradient(
                            colors = listOf(Color(0xAD040406), Color(0x18040406), Color(0x55040406))
                        )
                    }
                )
        )

        AnimatedContent(
            targetState = showWelcome,
            transitionSpec = { fadeIn(tween(750)) togetherWith fadeOut(tween(420)) },
            label = "white_matrix_to_welcome",
            modifier = Modifier.fillMaxSize()
        ) { isWelcome ->
            if (!isWelcome) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                ) {
                    // Bold app logo & name prominently inside the starting Matrix rain
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_bentoki_scratch_1798028715692),
                            contentDescription = "Bentoki Notes Logo",
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "BENTOKI",
                            color = Color.White.copy(alpha = titleAlpha.value),
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 6.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "NOTES",
                            color = Color.White.copy(alpha = (titleAlpha.value * 0.90f)),
                            fontFamily = JetBrainsMono,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    IosPillButton(
                        text = "Skip",
                        onClick = { showWelcome = true },
                        containerColor = Color(0x6616161B),
                        contentColor = Color.White,
                        borderColor = Color(0x40FFFFFF),
                        modifier = Modifier.align(Alignment.TopEnd),
                        testTag = "intro_skip_button"
                    )
                }
            } else {
                // Clean Material Welcome reveal
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 28.dp, vertical = 32.dp)
                ) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        shape = RoundedCornerShape(32.dp),
                        color = Color(0xEE121216),
                        border = BorderStroke(1.dp, Color(0x1FFFFFFF)),
                        tonalElevation = 4.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 36.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_bentoki_scratch_1798028715692),
                                contentDescription = "Bentoki Notes Logo",
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(24.dp))
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Welcome",
                                    fontFamily = PlayfairDisplay,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 60.sp,
                                    color = Color.White.copy(alpha = welcomeAlpha.value.coerceIn(0f, 1f)),
                                    letterSpacing = (-1.5).sp
                                )
                                Canvas(
                                    modifier = Modifier
                                        .width(216.dp)
                                        .height(10.dp)
                                        .align(Alignment.BottomCenter)
                                ) {
                                    val p = Path().apply {
                                        moveTo(0f, size.height * 0.55f)
                                        quadraticTo(
                                            size.width * 0.5f,
                                            size.height * 1.15f,
                                            size.width * welcomeAlpha.value,
                                            size.height * 0.35f
                                        )
                                    }
                                    drawPath(
                                        p,
                                        brush = Brush.horizontalGradient(
                                            listOf(CoralTerracotta, SolarYellow, SageGreen, SkyBlue)
                                        ),
                                        style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = "BENTOKI NOTES",
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 4.sp,
                                color = WarmCream.copy(alpha = 0.85f)
                            )
                        }
                    }

                    // Minimalist iOS-style Continue pill
                    Surface(
                        onClick = {
                            haptics.toggle()
                            onFinished()
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .width(210.dp)
                            .height(50.dp)
                            .testTag("intro_continue_button"),
                        shape = CircleShape,
                        color = Color.White,
                        contentColor = Color(0xFF141416)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Continue",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
        }
    }
}
