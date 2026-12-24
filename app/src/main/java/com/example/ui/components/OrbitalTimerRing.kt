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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "ring_progress",
    )

    // Subtle celebration halo ripple + gentle scale bounce on completion
    val rippleProgress = remember { Animatable(0f) }
    val bounceScale = remember { Animatable(1f) }
    LaunchedEffect(celebrationPulse) {
        if (celebrationPulse > 0) {
            rippleProgress.snapTo(0f)
            bounceScale.snapTo(1f)
            bounceScale.animateTo(1.045f, spring(stiffness = Spring.StiffnessMedium))
            bounceScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            rippleProgress.animateTo(1f, tween(durationMillis = 1200, easing = FastOutSlowInEasing))
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ring_ambient")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "halo_pulse",
    )
    val countUpRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "count_up_sweep",
    )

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
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokePx = minDim * 0.042f
            val outerRadius = (minDim / 2f) - strokePx * 1.45f

            // Quiet expanding celebration rings when a session finishes
            if (rippleProgress.value > 0f && rippleProgress.value < 1f) {
                val p = rippleProgress.value
                val alpha1 = (1f - p) * 0.52f
                drawCircle(
                    color = warmCelebration.copy(alpha = alpha1),
                    radius = outerRadius + p * strokePx * 2.1f,
                    center = center,
                    style = Stroke(width = (1f - p) * strokePx * 0.65f),
                )
                val p2 = (p * 1.15f - 0.15f).coerceIn(0f, 1f)
                if (p2 > 0f) {
                    drawCircle(
                        color = accentColor.copy(alpha = (1f - p2) * 0.42f),
                        radius = outerRadius + p2 * strokePx * 2.6f,
                        center = center,
                        style = Stroke(width = (1f - p2) * strokePx * 0.5f),
                    )
                }
            }

            // Soft breathing radial aura behind the dial when active
            val auraAlpha = if (isRunning) 0.20f else 0.07f
            val auraRadius = outerRadius * (if (isRunning) 1.15f * pulseScale else 1.05f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = auraAlpha),
                        accentColor.copy(alpha = auraAlpha * 0.35f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = auraRadius,
                ),
                radius = auraRadius,
                center = center,
            )

            // Inner porcelain disk
            drawCircle(
                color = surfaceGlow.copy(alpha = 0.88f),
                radius = outerRadius - strokePx * 1.15f,
                center = center,
            )

            // Fine dial tick marks (60 ticks, major every 5)
            val tickOuter = outerRadius - strokePx * 0.68f
            for (i in 0 until 60) {
                val angleRad = ((i * 6.0) - 90.0) * PI / 180.0
                val isMajor = i % 5 == 0
                val tickInner = tickOuter - if (isMajor) strokePx * 0.48f else strokePx * 0.26f
                val start = Offset(
                    center.x + (tickInner * cos(angleRad)).toFloat(),
                    center.y + (tickInner * sin(angleRad)).toFloat(),
                )
                val end = Offset(
                    center.x + (tickOuter * cos(angleRad)).toFloat(),
                    center.y + (tickOuter * sin(angleRad)).toFloat(),
                )
                val tickProgressAngle = if (isCountUp) {
                    (i * 6f + 360f - countUpRotation) % 360f
                } else {
                    if (i / 60f <= animatedProgress) 0f else 180f
                }
                val color = when {
                    isRunning && isCountUp && tickProgressAngle < 90f -> accentColor.copy(alpha = 0.65f)
                    !isCountUp && i / 60f <= animatedProgress && animatedProgress > 0f -> accentColor.copy(alpha = 0.45f)
                    else -> tickColor
                }
                drawLine(
                    color = color,
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.5f else 1.4f,
                    cap = StrokeCap.Round,
                )
            }

            // Base circular track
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

            // Active progress arc or graceful rotating arc for count-up modes
            val sweepAngle: Float
            val startAngle: Float
            if (isCountUp) {
                startAngle = if (isRunning) countUpRotation - 90f else -90f
                sweepAngle = if (isRunning) 110f else 18f
            } else {
                startAngle = -90f
                sweepAngle = 360f * animatedProgress
            }

            if (sweepAngle > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.68f),
                            accentColor,
                            accentColor.copy(alpha = 0.94f),
                        ),
                        center = center,
                    ),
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
                    color = accentColor.copy(alpha = if (isRunning) 0.35f else 0.18f),
                    radius = strokePx * 1.15f,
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
                AnimatedContent(
                    targetState = timeText,
                    transitionSpec = {
                        (fadeIn(tween(160)) + slideInVertically(tween(160)) { it / 8 }) togetherWith
                            (fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 8 })
                    },
                    label = "timer_digits",
                ) { formatted ->
                    val fontSize = when {
                        formatted.length >= 10 -> 34.sp
                        formatted.length >= 8 -> 40.sp
                        formatted.length <= 4 -> 58.sp
                        else -> 54.sp
                    }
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
