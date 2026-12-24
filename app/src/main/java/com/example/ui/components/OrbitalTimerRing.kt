package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMono
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Precomputed 60-tick unit vectors to eliminate per-frame trig allocations
private val TICK_UNIT_VECTORS: List<Offset> = List(60) { i ->
    val rad = ((i * 6.0) - 90.0) * PI / 180.0
    Offset(cos(rad).toFloat(), sin(rad).toFloat())
}

@Composable
fun OrbitalTimerRing(
    progress: Float,
    timeText: String,
    phaseLabel: String,
    subtitle: String?,
    accentColor: Color,
    isRunning: Boolean,
    isCountUp: Boolean,
    currentRound: Int = 1,
    totalRounds: Int = 1,
    showRoundDots: Boolean = false,
    celebrationPulse: Int = 0,
    maxDialSize: Dp = 300.dp,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "ring_progress",
    )

    val rippleProgress = remember { Animatable(0f) }
    val bounceScale = remember { Animatable(1f) }
    LaunchedEffect(celebrationPulse) {
        if (celebrationPulse > 0) {
            rippleProgress.snapTo(0f)
            bounceScale.snapTo(1f)
            bounceScale.animateTo(1.04f, spring(stiffness = Spring.StiffnessMedium))
            bounceScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            rippleProgress.animateTo(1f, tween(durationMillis = 950, easing = FastOutSlowInEasing))
        }
    }

    // Only drive infinite transitions while actually running to save CPU/GPU/battery when idle
    val infiniteTransition = if (isRunning) rememberInfiniteTransition(label = "ring_active") else null
    val pulseScale = if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "halo_pulse",
        ).value
    } else 1f

    val countUpRotation = if (infiniteTransition != null && isCountUp) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "count_up_sweep",
        ).value
    } else 0f

    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    val surfaceGlow = MaterialTheme.colorScheme.surface
    val warmCelebration = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = maxDialSize)
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = bounceScale.value
                scaleY = bounceScale.value
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { clip = false },
        ) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokePx = minDim * 0.042f
            val outerRadius = (minDim / 2f) - strokePx * 1.45f

            // Quiet expanding celebration rings on session completion
            val rp = rippleProgress.value
            if (rp > 0f && rp < 1f) {
                drawCircle(
                    color = warmCelebration.copy(alpha = (1f - rp) * 0.48f),
                    radius = outerRadius + rp * strokePx * 2.0f,
                    center = center,
                    style = Stroke(width = (1f - rp) * strokePx * 0.6f),
                )
            }

            // Soft GPU-friendly breathing aura behind dial (no expensive sweep allocations)
            val auraAlpha = if (isRunning) 0.16f else 0.06f
            val auraRadius = outerRadius * (if (isRunning) 1.12f * pulseScale else 1.04f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = auraAlpha), Color.Transparent),
                    center = center,
                    radius = auraRadius,
                ),
                radius = auraRadius,
                center = center,
            )

            // Inner porcelain disk
            drawCircle(
                color = surfaceGlow.copy(alpha = 0.9f),
                radius = outerRadius - strokePx * 1.15f,
                center = center,
            )

            // Precomputed dial tick marks (zero trig calls per frame)
            val tickOuter = outerRadius - strokePx * 0.68f
            val majorLen = strokePx * 0.48f
            val minorLen = strokePx * 0.25f
            for (i in 0 until 60) {
                val u = TICK_UNIT_VECTORS[i]
                val isMajor = i % 5 == 0
                val innerR = tickOuter - if (isMajor) majorLen else minorLen
                val isLit = if (isCountUp) {
                    isRunning && ((i * 6f + 360f - countUpRotation) % 360f) < 90f
                } else {
                    animatedProgress > 0f && (i / 60f) <= animatedProgress
                }
                drawLine(
                    color = if (isLit) accentColor.copy(alpha = 0.5f) else tickColor,
                    start = Offset(center.x + u.x * innerR, center.y + u.y * innerR),
                    end = Offset(center.x + u.x * tickOuter, center.y + u.y * tickOuter),
                    strokeWidth = if (isMajor) 2.4f else 1.3f,
                    cap = StrokeCap.Round,
                )
            }

            val arcTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
            val arcSize = Size(outerRadius * 2f, outerRadius * 2f)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            val startAngle = if (isCountUp) (if (isRunning) countUpRotation - 90f else -90f) else -90f
            val sweepAngle = if (isCountUp) (if (isRunning) 108f else 18f) else 360f * animatedProgress

            if (sweepAngle > 0.5f) {
                drawArc(
                    color = accentColor,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )

                val endRad = (startAngle + sweepAngle) * PI / 180.0
                val dotCenter = Offset(
                    center.x + (outerRadius * cos(endRad)).toFloat(),
                    center.y + (outerRadius * sin(endRad)).toFloat(),
                )
                drawCircle(
                    color = accentColor.copy(alpha = if (isRunning) 0.34f else 0.16f),
                    radius = strokePx * 1.1f,
                    center = dotCenter,
                )
                drawCircle(
                    color = Color.White,
                    radius = strokePx * 0.42f,
                    center = dotCenter,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.13f),
            ) {
                Text(
                    text = phaseLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val fontSize = when {
                    timeText.length >= 10 -> 34.sp
                    timeText.length >= 8 -> 40.sp
                    timeText.length <= 4 -> 58.sp
                    else -> 54.sp
                }
                if (isCountUp && isRunning) {
                    // Direct draw in rapid stopwatch mode to guarantee zero frame jitter
                    Text(
                        text = timeText,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Medium,
                        fontSize = fontSize,
                        letterSpacing = (-1.5).sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                    )
                } else {
                    AnimatedContent(
                        targetState = timeText,
                        transitionSpec = { fadeIn(tween(110)) togetherWith fadeOut(tween(90)) },
                        label = "timer_digits",
                    ) { formatted ->
                        Text(
                            text = formatted,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Medium,
                            fontSize = fontSize,
                            letterSpacing = (-1.5).sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (subtitle != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            if (showRoundDots && totalRounds in 2..12) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(totalRounds) { idx ->
                        val active = (idx + 1) <= currentRound
                        val isCurrent = (idx + 1) == currentRound
                        Surface(
                            shape = CircleShape,
                            color = when {
                                isCurrent -> accentColor
                                active -> accentColor.copy(alpha = 0.55f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            },
                            modifier = Modifier.size(if (isCurrent) 10.dp else 7.dp),
                        ) {}
                    }
                }
            }
        }
    }
}
