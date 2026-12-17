package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.components.PageContainer
import com.example.ui.theme.LocalRelationColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object StartupSplashDefaults {
    const val SPIN_DURATION_MS = 900
    const val CROSS_DURATION_MS = 800
    const val MIN_SETTLED_HOLD_MS = 450L
    const val MAX_WAIT_READY_MS = 6000L
    const val EXIT_FADE_MS = 260
}

@Composable
fun StartupSplashScreen(
    isAppReady: Boolean,
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val currentAppReady by rememberUpdatedState(isAppReady)
    val currentOnFinished by rememberUpdatedState(onSplashFinished)

    // 0f -> 1f: fast synchronized dual spin + orbit
    val spinProgress = remember { Animatable(0f) }
    // 0f -> 1f: smooth crossing motion into final top/bottom arrangement
    val crossProgress = remember { Animatable(0f) }
    // 1f -> 0f: smooth exit fade once ready
    val exitAlpha = remember { Animatable(1f) }
    var isHoldingForReady by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        spinProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = StartupSplashDefaults.SPIN_DURATION_MS,
                easing = LinearEasing
            )
        )
        crossProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = StartupSplashDefaults.CROSS_DURATION_MS,
                easing = FastOutSlowInEasing
            )
        )
        isHoldingForReady = true
        delay(StartupSplashDefaults.MIN_SETTLED_HOLD_MS)
        if (!currentAppReady) {
            withTimeoutOrNull(StartupSplashDefaults.MAX_WAIT_READY_MS) {
                snapshotFlow { currentAppReady }.first { it }
            }
        }
        exitAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = StartupSplashDefaults.EXIT_FADE_MS,
                easing = FastOutSlowInEasing
            )
        )
        currentOnFinished()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_loading_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val dotPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dot_phase"
    )

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_menu,
        bottomBackdropAlpha = 0.30f,
        bottomBackdropOverlayBottomAlpha = 0.18f,
        bottomBackdropHeightFraction = 0.54f,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .testTag("startup_splash_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFF8F2B).copy(alpha = 0.78f),
                            colors.brandOrange.copy(alpha = 0.72f)
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            val logoSize = when {
                maxWidth < 360.dp -> 68.dp
                maxWidth < 440.dp -> 78.dp
                else -> 88.dp
            }
            val startHorizontalOffset = logoSize * 0.65f
            val finalVerticalOffset = logoSize * 0.68f
            val stageHeight = logoSize * 2.5f

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = logoSize * 2.6f, height = stageHeight)
                ) {
                    // Subtle loading orbit halo behind the logos
                    Canvas(
                        modifier = Modifier
                            .size(logoSize * 2.0f)
                            .graphicsLayer {
                                val s = if (isHoldingForReady) pulseScale else 1f
                                scaleX = s
                                scaleY = s
                            }
                    ) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.16f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    // Bottom/second logo: FilanT 225 (ends at bottom)
                    Box(
                        modifier = Modifier
                            .size(logoSize)
                            .offset {
                                val spin = spinProgress.value
                                val cross = crossProgress.value
                                val startX = startHorizontalOffset.toPx()
                                val finalY = finalVerticalOffset.toPx()
                                val orbitRadians = spin * 2.0 * PI
                                val xPx = if (cross == 0f) {
                                    startX * cos(orbitRadians).toFloat()
                                } else {
                                    val crossWave = sin(cross * PI).toFloat()
                                    val crossSwing = startX * 0.65f
                                    startX * (1f - cross) - crossSwing * crossWave
                                }
                                val yPx = if (cross == 0f) {
                                    startX * sin(orbitRadians).toFloat()
                                } else {
                                    finalY * cross
                                }
                                IntOffset(x = xPx.roundToInt(), y = yPx.roundToInt())
                            }
                            .zIndex(1f)
                            .testTag("splash_logo_filant225")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.splash_logo_filant225),
                            contentDescription = stringResource(R.string.cd_splash_logo_filant225),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val spin = spinProgress.value
                                    val cross = crossProgress.value
                                    val crossWave = sin(cross * PI).toFloat()
                                    val scaleFilant = 1f - 0.06f * crossWave
                                    rotationZ = spin * 720f + cross * 360f
                                    scaleX = scaleFilant
                                    scaleY = scaleFilant
                                }
                        )
                    }

                    // Top/first logo: RELATION MG (ends at top, passes cleanly in front during cross)
                    Box(
                        modifier = Modifier
                            .size(logoSize)
                            .offset {
                                val spin = spinProgress.value
                                val cross = crossProgress.value
                                val startX = startHorizontalOffset.toPx()
                                val finalY = finalVerticalOffset.toPx()
                                val orbitRadians = spin * 2.0 * PI
                                val xPx = if (cross == 0f) {
                                    -startX * cos(orbitRadians).toFloat()
                                } else {
                                    val crossWave = sin(cross * PI).toFloat()
                                    val crossSwing = startX * 0.65f
                                    -startX * (1f - cross) + crossSwing * crossWave
                                }
                                val yPx = if (cross == 0f) {
                                    -startX * sin(orbitRadians).toFloat()
                                } else {
                                    -finalY * cross
                                }
                                IntOffset(x = xPx.roundToInt(), y = yPx.roundToInt())
                            }
                            .zIndex(2f)
                            .testTag("splash_logo_relation_mg")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.splash_logo_relation_mg),
                            contentDescription = stringResource(R.string.cd_splash_logo_relation_mg),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val spin = spinProgress.value
                                    val cross = crossProgress.value
                                    val crossWave = sin(cross * PI).toFloat()
                                    val scaleRelationMg = 1f + 0.08f * crossWave
                                    rotationZ = spin * 720f + cross * 360f
                                    scaleX = scaleRelationMg
                                    scaleY = scaleRelationMg
                                }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Persistent compact loading effect until app is ready to open
                Surface(
                    shape = CircleShape,
                    color = colors.pureWhite.copy(alpha = 0.18f),
                    modifier = Modifier.testTag("splash_loading_indicator")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = colors.pureWhite,
                            strokeWidth = 2.4.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.splash_loading_label),
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                letterSpacing = 0.3.sp
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(3) { index ->
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .graphicsLayer {
                                            val active = ((dotPhase - index + 3f) % 3f) < 1.2f
                                            alpha = if (active) 1f else 0.35f
                                        }
                                        .background(
                                            color = colors.pureWhite,
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
