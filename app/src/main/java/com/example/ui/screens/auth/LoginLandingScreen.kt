package com.example.ui.screens.auth

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.auth.AuthResult
import com.example.ui.viewmodel.AuthViewModel

// DESIGN TOKENS
private val BgDarkStart = Color(0xFF05070C)
private val BgDarkEnd = Color(0xFF0A0F18)
private val CyanAccent = Color(0xFF23E9D6)
private val VioletAccent = Color(0xFF7C5CFF)
private val TextPrimary = Color(0xFFEEF3F5)
private val TextMuted = Color(0xFF7D8798)
private val CardBg = Color(0xD90F1420) // ~0.85 alpha
private val CardBorder = Color(0xFF1D2534)

@Composable
fun LoginLandingScreen(
    authViewModel: AuthViewModel,
    onGoogleSignInClick: () -> Unit
) {
    val authState by authViewModel.authState.collectAsState()
    val haptic = LocalHapticFeedback.current

    // Infinite transitions for ambient animations
    val infiniteTransition = rememberInfiniteTransition(label = "login_anim")

    // Animated path progress (0f to 1f over 3.5s)
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    // Wave height oscillation
    val waveOscillation by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_oscillation"
    )

    // Pulsing alpha for loading state
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    // Shimmer offset for loading state
    val shimmerTranslate by infiniteTransition.animateFloat(
        initialValue = -300f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(BgDarkStart, BgDarkEnd)
                )
            )
    ) {
        // 1. AMBIENT BACKGROUND GLOWS
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-left cyan glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CyanAccent.copy(alpha = 0.16f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(0f, 0f),
                    radius = size.width * 0.9f
                ),
                center = androidx.compose.ui.geometry.Offset(0f, 0f),
                radius = size.width * 0.9f
            )

            // Bottom-right violet glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(VioletAccent.copy(alpha = 0.16f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width, size.height),
                    radius = size.width * 0.9f
                ),
                center = androidx.compose.ui.geometry.Offset(size.width, size.height),
                radius = size.width * 0.9f
            )
        }

        // MAIN CONTENT LAYOUT
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // 2. SIGNATURE HERO ELEMENT & WORDMARK SECTION
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Concentric Rings + Flowing Wave + Equalizer Hero Component
                Box(
                    modifier = Modifier
                        .size(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Outer Ring (Cyan-tinted border alpha 0.18)
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .clip(CircleShape)
                            .background(Color.Transparent)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = CyanAccent.copy(alpha = 0.18f),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                    }

                    // Inner Ring (Violet-tinted border alpha 0.16)
                    Box(
                        modifier = Modifier.size(145.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = VioletAccent.copy(alpha = 0.16f),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                    }

                    // Animated Flowing Ribbon Wave
                    Canvas(
                        modifier = Modifier
                            .size(190.dp)
                    ) {
                        val width = size.width
                        val height = size.height

                        val fullPath = Path().apply {
                            moveTo(width * 0.1f, height * 0.5f)
                            cubicTo(
                                width * 0.35f, height * (0.15f + 0.25f * waveOscillation),
                                width * 0.65f, height * (0.85f - 0.25f * waveOscillation),
                                width * 0.9f, height * 0.5f
                            )
                        }

                        val pathMeasure = PathMeasure()
                        pathMeasure.setPath(fullPath, false)
                        val pathLength = pathMeasure.length

                        val segmentPath = Path()
                        val startLen = (wavePhase * pathLength * 0.6f)
                        val endLen = (wavePhase * pathLength).coerceAtMost(pathLength)
                        pathMeasure.getSegment(startLen, endLen, segmentPath, true)

                        drawPath(
                            path = if (endLen > startLen) segmentPath else fullPath,
                            brush = Brush.linearGradient(
                                colors = listOf(CyanAccent, VioletAccent)
                            ),
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // 7 Equalizer Bars Center Below Wave
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        val barDelays = listOf(0, 180, 360, 120, 280, 420, 80)
                        for (i in 0 until 7) {
                            val barAnim by infiniteTransition.animateFloat(
                                initialValue = 12f,
                                targetValue = 38f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(
                                        durationMillis = 650 + (i * 70),
                                        easing = FastOutSlowInEasing,
                                        delayMillis = barDelays[i]
                                    ),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "bar_$i"
                            )

                            Box(
                                modifier = Modifier
                                    .width(4.5.dp)
                                    .height(barAnim.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(CyanAccent, VioletAccent)
                                        )
                                    )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // 3. WORDMARK WITH GRADIENT "Flow"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "SKT ",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.SansSerif,
                        color = TextPrimary,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "Flow",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.SansSerif,
                        style = TextStyle(
                            brush = Brush.linearGradient(
                                colors = listOf(CyanAccent, VioletAccent)
                            )
                        ),
                        letterSpacing = (-0.5).sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 4. TAGLINE
                Text(
                    text = "Your intelligent companion, tuned to you",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.SansSerif,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 5. BOTTOM CARD (26.dp radius, semi-transparent dark container with border)
            val isVerifying = authState is AuthResult.Loading

            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                border = if (isVerifying) {
                    BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            colors = listOf(
                                CyanAccent.copy(alpha = pulseAlpha),
                                VioletAccent.copy(alpha = pulseAlpha)
                            )
                        )
                    )
                } else {
                    BorderStroke(1.dp, CardBorder)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Eyebrow Text or Active Verifying Banner
                    if (isVerifying) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CyanAccent.copy(alpha = 0.12f),
                            border = BorderStroke(0.5.dp, CyanAccent.copy(alpha = pulseAlpha * 0.8f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 18.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(CyanAccent.copy(alpha = pulseAlpha))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "VERIFYING CREDENTIALS WITH GOOGLE...",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.SansSerif,
                                    color = CyanAccent,
                                    letterSpacing = 1.2.sp
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "SIGN IN TO CONTINUE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.SansSerif,
                            color = TextMuted,
                            letterSpacing = 2.sp,
                            modifier = Modifier.padding(bottom = 18.dp)
                        )
                    }

                    // Error Message Display
                    if (authState is AuthResult.Error) {
                        Surface(
                            color = Color(0x33EF4444),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0x66EF4444)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Text(
                                text = (authState as AuthResult.Error).message,
                                color = Color(0xFFFCA5A5),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Continue with Google Button with Cyan Glow Halo & Shimmer Overlay
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = if (isVerifying) 16.dp else 12.dp,
                                shape = RoundedCornerShape(16.dp),
                                ambientColor = CyanAccent.copy(alpha = if (isVerifying) pulseAlpha * 0.6f else 0.35f),
                                spotColor = CyanAccent.copy(alpha = if (isVerifying) pulseAlpha * 0.8f else 0.5f)
                            )
                    ) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onGoogleSignInClick()
                            },
                            enabled = !isVerifying,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF0F172A),
                                disabledContainerColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 2.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("login_btn_google")
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isVerifying) {
                                    // Smooth Shimmer Sweep Overlay
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawRect(
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    CyanAccent.copy(alpha = pulseAlpha * 0.25f),
                                                    VioletAccent.copy(alpha = pulseAlpha * 0.25f),
                                                    Color.Transparent
                                                ),
                                                start = androidx.compose.ui.geometry.Offset(shimmerTranslate, 0f),
                                                end = androidx.compose.ui.geometry.Offset(shimmerTranslate + 250f, size.height)
                                            )
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = Color(0xFF4285F4),
                                            strokeWidth = 2.5.dp
                                        )

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Text(
                                            text = "Authenticating...",
                                            color = Color(0xFF0F172A),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            fontFamily = FontFamily.SansSerif
                                        )
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        // Official Multi-Color Google "G" Logo
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_google_logo),
                                            contentDescription = "Google Logo",
                                            modifier = Modifier.size(22.dp)
                                        )

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Text(
                                            text = "Continue with Google",
                                            color = Color(0xFF0F172A),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            fontFamily = FontFamily.SansSerif
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Fine Print Text
                    val finePrintText = buildAnnotatedString {
                        append("By continuing you agree to keep your session ")
                        withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, color = TextPrimary)) {
                            append("synced across devices")
                        }
                        append(" — playlists, likes and downloads follow your account.")
                    }

                    Text(
                        text = finePrintText,
                        fontSize = 12.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp,
                        fontFamily = FontFamily.SansSerif
                    )
                }
            }
        }
    }
}
