package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryTag
import com.example.data.local.TimerPreset
import com.example.data.model.AmbientSoundType
import com.example.data.model.TimerMode
import com.example.data.model.TimerPhase
import com.example.data.preferences.UserSettings
import com.example.ui.components.AmbientSoundSheet
import com.example.ui.components.OrbitalTimerRing
import com.example.ui.components.PresetsSheet
import com.example.ui.theme.JetBrainsMono
import com.example.ui.viewmodel.TimerUiState
import com.example.ui.viewmodel.ZenOrientationMode
import com.example.util.FormatUtils
import com.example.util.rememberDebouncedAction

private val NoTextSelectionColors = TextSelectionColors(
    handleColor = Color.Transparent,
    backgroundColor = Color.Transparent,
)

@Composable
fun TimerScreen(
    timerState: TimerUiState,
    settings: UserSettings,
    categories: List<CategoryTag>,
    presets: List<TimerPreset>,
    todayMinutes: Int,
    onSelectMode: (TimerMode) -> Unit,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onRecordLap: () -> Unit,
    onFinishStopwatchSave: () -> Unit,
    onFinishFlowStartBreak: () -> Unit,
    onAdjustMillis: (Long) -> Unit,
    onSetCountdownSeconds: (Int) -> Unit,
    onSelectCategory: (CategoryTag) -> Unit,
    onClearLinkedTask: () -> Unit,
    onApplyPreset: (TimerPreset) -> Unit,
    onCreatePreset: (String, String, Int, Int, Int, Int, Int, Int, Int, Int) -> Unit,
    onDeletePreset: (TimerPreset) -> Unit,
    onSelectAmbientSound: (AmbientSoundType) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onUpdateIntervalConfig: (Int, Int, Int, Int) -> Unit,
    onToggleZenMode: (Boolean) -> Unit,
    onToggleZenOrientation: () -> Unit,
    onDismissStrictWarning: () -> Unit,
    onGoToTasks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSoundSheet by remember { mutableStateOf(false) }
    var showPresetsSheet by remember { mutableStateOf(false) }

    // Debounced primary actions to guard against accidental rapid double-taps & jank
    val safeStartPause = rememberDebouncedAction(160L, onStartPause)
    val safeReset = rememberDebouncedAction(220L, onReset)
    val safeSkip = rememberDebouncedAction(220L, onSkip)
    val safeZenOpen = rememberDebouncedAction(240L) { onToggleZenMode(true) }
    val safeZenExit = rememberDebouncedAction(240L) { onToggleZenMode(false) }
    val safeToggleOrientation = rememberDebouncedAction(300L, onToggleZenOrientation)

    val targetAccent = when (timerState.phase) {
        TimerPhase.FOCUS, TimerPhase.WORK, TimerPhase.COUNTDOWN -> MaterialTheme.colorScheme.primary
        TimerPhase.SHORT_BREAK, TimerPhase.LONG_BREAK, TimerPhase.REST -> MaterialTheme.colorScheme.secondary
        TimerPhase.PREPARE -> MaterialTheme.colorScheme.tertiary
        TimerPhase.FLOW, TimerPhase.STOPWATCH -> MaterialTheme.colorScheme.primary
    }
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "phase_accent",
    )

    // Ultra-lightweight breathing alpha (zero Brush re-allocation when running via drawWithCache + graphicsLayer!)
    val atmosphereAlpha = if (timerState.isRunning) {
        val t = rememberInfiniteTransition(label = "living_atm")
        t.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "atm_alpha",
        ).value
    } else 0.78f

    val mainContentScale by animateFloatAsState(
        targetValue = if (timerState.isZenMode) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "zen_parallax_scale",
    )

    val isFocusStyle = timerState.mode != TimerMode.STOPWATCH && timerState.mode != TimerMode.FLOWMODORO
    val hideSecondsNow = settings.hideSecondsInFocus &&
        isFocusStyle &&
        timerState.displayMillis >= 60_000L &&
        (timerState.phase == TimerPhase.FOCUS || timerState.phase == TimerPhase.COUNTDOWN)

    val formattedTime = when {
        timerState.mode == TimerMode.STOPWATCH -> FormatUtils.formatStopwatch(timerState.displayMillis)
        hideSecondsNow -> {
            val totalMins = ((timerState.displayMillis + 59_999L) / 60_000L)
            val hrs = totalMins / 60L
            val mins = totalMins % 60L
            if (hrs > 0L) String.format(java.util.Locale.US, "%d:%02d", hrs, mins)
            else "${totalMins} د"
        }
        timerState.mode == TimerMode.FLOWMODORO && !timerState.isFlowBreakPhase -> {
            FormatUtils.formatDuration(timerState.displayMillis, showHoursIfZero = timerState.displayMillis >= 3_600_000L)
        }
        else -> FormatUtils.formatDuration(timerState.displayMillis)
    }

    val isCountUp = timerState.mode == TimerMode.STOPWATCH ||
        (timerState.mode == TimerMode.FLOWMODORO && !timerState.isFlowBreakPhase)

    val progress = if (isCountUp || timerState.targetMillis <= 0L) {
        0f
    } else {
        (timerState.displayMillis.toFloat() / timerState.targetMillis.toFloat()).coerceIn(0f, 1f)
    }

    val ringSubtitle = when (timerState.mode) {
        TimerMode.POMODORO -> "الجولة ${timerState.currentRound} من ${timerState.totalRounds}"
        TimerMode.INTERVAL -> "الجولة ${timerState.currentRound} من ${timerState.totalRounds}"
        TimerMode.FLOWMODORO -> if (timerState.isFlowBreakPhase) {
            "استراحة مكتسبة تلقائياً"
        } else {
            val earnedSec = (timerState.displayMillis / 1000L) / settings.flowBreakDivisor.coerceIn(3, 6)
            "الاستراحة المكتسبة: ${FormatUtils.formatCompactDuration(earnedSec.coerceAtLeast(if (timerState.hasStarted) 60L else 0L))}"
        }
        TimerMode.STOPWATCH -> if (timerState.laps.isNotEmpty()) "${timerState.laps.size} لفات مسجلة" else "جاهز لقياس الوقت بدقة"
        TimerMode.COUNTDOWN -> "مؤقت عام لكل الأنشطة"
    }

    val dailyProgress = (todayMinutes.toFloat() / settings.dailyGoalMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val bgColor = MaterialTheme.colorScheme.background

    // Anti-selection protection for all timer chrome & labels
    CompositionLocalProvider(LocalTextSelectionColors provides NoTextSelectionColors) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(bgColor),
        ) {
            // Cached GPU ambient glow backdrop layer (zero allocations per frame)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = atmosphereAlpha }
                    .drawWithCache {
                        val center = Offset(size.width * 0.5f, size.height * 0.24f)
                        val radius = size.maxDimension * 0.62f
                        val brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.14f),
                                accentColor.copy(alpha = 0.04f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = radius,
                        )
                        onDrawBehind {
                            drawCircle(brush = brush, radius = radius, center = center)
                        }
                    },
            )

            val isLandscapeDeskClock = maxWidth > maxHeight && maxWidth >= 560.dp

            if (isLandscapeDeskClock) {
                LandscapeDeskClock(
                    timeText = formattedTime,
                    phaseLabel = timerState.phase.labelAr,
                    subtitle = timerState.selectedTaskTitle ?: timerState.selectedCategoryName,
                    progress = progress,
                    accentColor = accentColor,
                    isRunning = timerState.isRunning,
                    isCountUp = isCountUp,
                    ambientLabel = timerState.ambientSound.labelAr,
                    isZenMode = timerState.isZenMode,
                    onStartPause = safeStartPause,
                    onReset = safeReset,
                    onSkip = safeSkip,
                    onOpenSound = { showSoundSheet = true },
                    onToggleOrientation = safeToggleOrientation,
                    onExitZen = safeZenExit,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = mainContentScale
                            scaleY = mainContentScale
                        }
                        .verticalScroll(rememberScrollState())
                        .widthIn(max = 600.dp)
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Student Hub",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "اليوم: ${todayMinutes} / ${settings.dailyGoalMinutes} د (${FormatUtils.formatPercent((dailyProgress * 100).toInt())})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showSoundSheet = true },
                                modifier = Modifier.testTag("ambient_sound_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = "الأصوات المحيطية",
                                    tint = if (timerState.ambientSound != AmbientSoundType.OFF) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { showPresetsSheet = true },
                                modifier = Modifier.testTag("presets_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "القوالب الجاهزة",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = safeZenOpen,
                                modifier = Modifier.testTag("zen_mode_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = "وضع الشاشة الكاملة",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 5-Mode Spring Segmented Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TimerMode.entries.forEach { mode ->
                            val selected = timerState.mode == mode
                            Surface(
                                shape = CircleShape,
                                color = if (selected) accentColor else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = if (!selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)) else null,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onSelectMode(mode) }
                                    .testTag("mode_chip_${mode.name.lowercase()}"),
                            ) {
                                Text(
                                    text = mode.labelAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    AnimatedVisibility(
                        visible = timerState.selectedTaskTitle != null,
                        enter = fadeIn(tween(140)),
                        exit = fadeOut(tween(110)),
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = accentColor.copy(alpha = 0.11f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = timerState.selectedTaskTitle.orEmpty(),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = onClearLinkedTask) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "إزالة ربط المهمة",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (categories.isNotEmpty() && timerState.selectedTaskTitle == null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            categories.forEach { cat ->
                                val isSelected = timerState.selectedCategoryName == cat.name
                                val dotColor = Color(cat.colorHex)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onSelectCategory(cat) },
                                    label = { Text(cat.name, maxLines = 1) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(dotColor),
                                        )
                                    },
                                    modifier = Modifier.testTag("category_chip_${cat.id}"),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OrbitalTimerRing(
                        progress = progress,
                        timeText = formattedTime,
                        phaseLabel = timerState.phase.labelAr,
                        subtitle = ringSubtitle,
                        accentColor = accentColor,
                        isRunning = timerState.isRunning,
                        isCountUp = isCountUp,
                        currentRound = timerState.currentRound,
                        totalRounds = timerState.totalRounds,
                        showRoundDots = timerState.mode == TimerMode.POMODORO || timerState.mode == TimerMode.INTERVAL,
                        celebrationPulse = timerState.sessionJustFinishedPulse,
                        maxDialSize = 296.dp,
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Primary Tactile Transport Controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                if (timerState.mode == TimerMode.STOPWATCH && !timerState.isRunning && timerState.hasStarted) {
                                    onFinishStopwatchSave()
                                } else {
                                    safeReset()
                                }
                            },
                            enabled = timerState.hasStarted || timerState.isRunning,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            modifier = Modifier
                                .size(58.dp)
                                .testTag("timer_reset_button"),
                        ) {
                            val isSave = timerState.mode == TimerMode.STOPWATCH && !timerState.isRunning && timerState.hasStarted
                            Icon(
                                imageVector = if (isSave) Icons.Rounded.Save else Icons.Rounded.Refresh,
                                contentDescription = if (isSave) "حفظ الجلسة" else "إعادة ضبط",
                                modifier = Modifier.size(24.dp),
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = accentColor,
                            shadowElevation = if (timerState.isRunning) 6.dp else 3.dp,
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .clickable { safeStartPause() }
                                .testTag("timer_start_pause_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (timerState.isRunning) "إيقاف مؤقت" else "ابدأ",
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }

                        FilledTonalIconButton(
                            onClick = {
                                when (timerState.mode) {
                                    TimerMode.STOPWATCH -> if (timerState.isRunning) onRecordLap() else safeReset()
                                    TimerMode.FLOWMODORO -> if (!timerState.isFlowBreakPhase && timerState.hasStarted) onFinishFlowStartBreak() else safeSkip()
                                    else -> safeSkip()
                                }
                            },
                            enabled = when (timerState.mode) {
                                TimerMode.STOPWATCH -> timerState.hasStarted
                                TimerMode.FLOWMODORO -> timerState.hasStarted
                                TimerMode.COUNTDOWN -> timerState.hasStarted
                                else -> true
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            modifier = Modifier
                                .size(58.dp)
                                .testTag("timer_secondary_button"),
                        ) {
                            val icon = when (timerState.mode) {
                                TimerMode.STOPWATCH -> if (timerState.isRunning) Icons.Rounded.Flag else Icons.Rounded.Refresh
                                else -> Icons.Rounded.SkipNext
                            }
                            val desc = when (timerState.mode) {
                                TimerMode.STOPWATCH -> if (timerState.isRunning) "لفة جديدة" else "إعادة ضبط"
                                else -> "تخطي"
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = desc,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    // Crisp quick pill to enter Fullscreen Focus Mode right after starting timer
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(
                            onClick = safeZenOpen,
                            modifier = Modifier.testTag("quick_fullscreen_button"),
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("الشاشة الكاملة")
                        }
                        if (timerState.mode == TimerMode.FLOWMODORO && timerState.hasStarted && !timerState.isFlowBreakPhase) {
                            FilledTonalButton(
                                onClick = onFinishFlowStartBreak,
                                modifier = Modifier.testTag("flow_take_break_button"),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("أخذ استراحة")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    when (timerState.mode) {
                        TimerMode.POMODORO -> {
                            PomodoroQuickCard(
                                settings = settings,
                                onAdjustMinutes = { onAdjustMillis(it * 60_000L) },
                                onOpenPresets = { showPresetsSheet = true },
                                onGoToTasks = onGoToTasks,
                            )
                        }
                        TimerMode.COUNTDOWN -> {
                            CountdownQuickCard(
                                onSelectSeconds = onSetCountdownSeconds,
                                onAdjustSeconds = { onAdjustMillis(it * 1000L) },
                            )
                        }
                        TimerMode.INTERVAL -> {
                            IntervalConfigCard(
                                settings = settings,
                                isLocked = timerState.isRunning,
                                onUpdate = onUpdateIntervalConfig,
                            )
                        }
                        TimerMode.STOPWATCH -> {
                            StopwatchLapsCard(
                                laps = timerState.laps,
                                canSave = timerState.hasStarted && !timerState.isRunning,
                                onSave = onFinishStopwatchSave,
                            )
                        }
                        TimerMode.FLOWMODORO -> {
                            FlowmodoroInfoCard(divisor = settings.flowBreakDivisor)
                        }
                    }
                }

                // Fullscreen Deep Focus Zen Mode Overlay (Portrait) with crisp Landscape/Portrait toggle
                AnimatedVisibility(
                    visible = timerState.isZenMode,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(200, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.95f, animationSpec = tween(150)),
                ) {
                    ZenFocusOverlay(
                        timeText = formattedTime,
                        phaseLabel = timerState.phase.labelAr,
                        subtitle = timerState.selectedTaskTitle ?: timerState.selectedCategoryName,
                        progress = progress,
                        accentColor = accentColor,
                        isRunning = timerState.isRunning,
                        isCountUp = isCountUp,
                        celebrationPulse = timerState.sessionJustFinishedPulse,
                        ambientLabel = timerState.ambientSound.labelAr,
                        zenOrientation = timerState.zenOrientation,
                        onStartPause = safeStartPause,
                        onOpenSound = { showSoundSheet = true },
                        onToggleOrientation = safeToggleOrientation,
                        onExit = safeZenExit,
                    )
                }
            }
        }
    }

    if (showSoundSheet) {
        AmbientSoundSheet(
            selectedSound = timerState.ambientSound,
            volume = settings.ambientVolume,
            onSelectSound = onSelectAmbientSound,
            onVolumeChange = onVolumeChange,
            onDismiss = { showSoundSheet = false },
        )
    }

    if (showPresetsSheet) {
        PresetsSheet(
            presets = presets,
            onApplyPreset = onApplyPreset,
            onCreatePreset = onCreatePreset,
            onDeletePreset = onDeletePreset,
            onDismiss = { showPresetsSheet = false },
        )
    }

    if (timerState.strictLeftAppWarning) {
        AlertDialog(
            onDismissRequest = onDismissStrictWarning,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                )
            },
            title = { Text("تنبيه الوضع الصارم") },
            text = { Text("لقد غادرت التطبيق أثناء جلسة التركيز النشطة. عُد الآن لإتمام جلستك بأفضل تركيز ممكن!") },
            confirmButton = {
                Button(onClick = onDismissStrictWarning) {
                    Text("العودة إلى التركيز")
                }
            },
        )
    }
}

@Composable
private fun LandscapeDeskClock(
    timeText: String,
    phaseLabel: String,
    subtitle: String,
    progress: Float,
    accentColor: Color,
    isRunning: Boolean,
    isCountUp: Boolean,
    ambientLabel: String,
    isZenMode: Boolean,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onOpenSound: () -> Unit,
    onToggleOrientation: () -> Unit,
    onExitZen: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.14f),
            ) {
                Text(
                    text = "$phaseLabel • $subtitle",
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onOpenSound() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                        Text(ambientLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }
                // Explicit switch back to Portrait (شاقولي)
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onToggleOrientation() }
                        .testTag("desk_clock_orientation_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = "تبديل إلى الوضع الشاقولي",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "شاقولي",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                if (isZenMode) {
                    IconButton(
                        onClick = onExitZen,
                        modifier = Modifier.testTag("exit_zen_landscape_button"),
                    ) {
                        Icon(Icons.Rounded.FullscreenExit, contentDescription = "الخروج من الشاشة الكاملة")
                    }
                }
            }
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = timeText,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (timeText.length >= 8) 72.sp else 92.sp,
                    letterSpacing = (-2.5).sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
            }
            if (!isCountUp) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = accentColor,
                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconButton(onClick = onReset, modifier = Modifier.size(52.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = "إعادة ضبط")
            }
            Button(
                onClick = onStartPause,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp),
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isRunning) "إيقاف مؤقت" else "ابدأ", style = MaterialTheme.typography.titleMedium)
            }
            FilledTonalIconButton(onClick = onSkip, modifier = Modifier.size(52.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "تخطي")
            }
        }
    }
}

@Composable
private fun PomodoroQuickCard(
    settings: UserSettings,
    onAdjustMinutes: (Int) -> Unit,
    onOpenPresets: () -> Unit,
    onGoToTasks: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "بروتوكول: ${settings.pomodoroFocusMinutes} / ${settings.pomodoroShortBreakMinutes} د",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                TextButton(onClick = onOpenPresets) {
                    Text("تغيير القالب")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(onClick = { onAdjustMinutes(5) }, modifier = Modifier.weight(1f)) { Text("+5 د") }
                FilledTonalButton(onClick = { onAdjustMinutes(1) }, modifier = Modifier.weight(1f)) { Text("+1 د") }
                FilledTonalButton(onClick = { onAdjustMinutes(-1) }, modifier = Modifier.weight(1f)) { Text("-1 د") }
            }
            Spacer(modifier = Modifier.height(6.dp))
            TextButton(onClick = onGoToTasks, modifier = Modifier.align(Alignment.End)) {
                Text("ربط الجلسة بمهمة من قائمة المهام")
            }
        }
    }
}

@Composable
private fun CountdownQuickCard(
    onSelectSeconds: (Int) -> Unit,
    onAdjustSeconds: (Int) -> Unit,
) {
    val quickOptions = remember {
        listOf(
            5 * 60 to "5 د",
            10 * 60 to "10 د",
            15 * 60 to "15 د",
            25 * 60 to "25 د",
            45 * 60 to "45 د",
            60 * 60 to "60 د",
        )
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "اختيار سريع للمدة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickOptions.forEach { (secs, label) ->
                    FilledTonalButton(
                        onClick = { onSelectSeconds(secs) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(label, fontFamily = JetBrainsMono)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(onClick = { onAdjustSeconds(300) }, modifier = Modifier.weight(1f)) { Text("+5 د") }
                FilledTonalButton(onClick = { onAdjustSeconds(60) }, modifier = Modifier.weight(1f)) { Text("+1 د") }
                FilledTonalButton(onClick = { onAdjustSeconds(-60) }, modifier = Modifier.weight(1f)) { Text("-1 د") }
            }
        }
    }
}

@Composable
private fun IntervalConfigCard(
    settings: UserSettings,
    isLocked: Boolean,
    onUpdate: (Int, Int, Int, Int) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "إعدادات الفترات المتكررة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            IntervalStepperRow(
                label = "العمل",
                valueText = "${settings.intervalWorkSeconds} ث",
                enabled = !isLocked,
                onDec = { onUpdate(settings.intervalPrepareSeconds, (settings.intervalWorkSeconds - 5).coerceAtLeast(5), settings.intervalRestSeconds, settings.intervalRounds) },
                onInc = { onUpdate(settings.intervalPrepareSeconds, (settings.intervalWorkSeconds + 5).coerceAtMost(3600), settings.intervalRestSeconds, settings.intervalRounds) },
            )
            IntervalStepperRow(
                label = "الراحة",
                valueText = "${settings.intervalRestSeconds} ث",
                enabled = !isLocked,
                onDec = { onUpdate(settings.intervalPrepareSeconds, settings.intervalWorkSeconds, (settings.intervalRestSeconds - 5).coerceAtLeast(5), settings.intervalRounds) },
                onInc = { onUpdate(settings.intervalPrepareSeconds, settings.intervalWorkSeconds, (settings.intervalRestSeconds + 5).coerceAtMost(1800), settings.intervalRounds) },
            )
            IntervalStepperRow(
                label = "عدد الجولات",
                valueText = "${settings.intervalRounds}",
                enabled = !isLocked,
                onDec = { onUpdate(settings.intervalPrepareSeconds, settings.intervalWorkSeconds, settings.intervalRestSeconds, (settings.intervalRounds - 1).coerceAtLeast(1)) },
                onInc = { onUpdate(settings.intervalPrepareSeconds, settings.intervalWorkSeconds, settings.intervalRestSeconds, (settings.intervalRounds + 1).coerceAtMost(50)) },
            )
        }
    }
}

@Composable
private fun IntervalStepperRow(
    label: String,
    valueText: String,
    enabled: Boolean,
    onDec: () -> Unit,
    onInc: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalIconButton(onClick = onDec, enabled = enabled) {
                Icon(Icons.Rounded.Remove, contentDescription = "إنقاص")
            }
            Text(
                text = valueText,
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.widthIn(min = 56.dp),
            )
            FilledTonalIconButton(onClick = onInc, enabled = enabled) {
                Icon(Icons.Rounded.Add, contentDescription = "زيادة")
            }
        }
    }
}

@Composable
private fun StopwatchLapsCard(
    laps: List<com.example.data.model.LapRecord>,
    canSave: Boolean,
    onSave: () -> Unit,
) {
    val fastest = if (laps.size >= 2) laps.minByOrNull { it.splitMillis }?.number else null
    val slowest = if (laps.size >= 2) laps.maxByOrNull { it.splitMillis }?.number else null

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "سجل اللفات (${laps.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (canSave) {
                    Button(
                        onClick = onSave,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ")
                    }
                }
            }
            if (laps.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "اضغط زر العلم أثناء التشغيل لتسجيل اللفات بدقة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                laps.take(10).forEach { lap ->
                    val badgeColor = when (lap.number) {
                        fastest -> MaterialTheme.colorScheme.primary
                        slowest -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "#${lap.number}",
                                fontFamily = JetBrainsMono,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold,
                            )
                            if (lap.number == fastest) {
                                Text("الأسرع", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            } else if (lap.number == slowest) {
                                Text("الأبطأ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                            }
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    text = "+${FormatUtils.formatStopwatch(lap.splitMillis)}",
                                    fontFamily = JetBrainsMono,
                                    color = badgeColor,
                                    fontSize = 13.sp,
                                )
                                Text(
                                    text = FormatUtils.formatStopwatch(lap.totalMillis),
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowmodoroInfoCard(divisor: Int) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "كيف يعمل وضع التدفق؟",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "يبدأ الوقت بالتصاعد الحر دون مقاطعة تركيزك. عند انتهائك يحسب التطبيق استراحتك تلقائياً بقسمة وقت تركيزك على ${divisor} (قابلة للتعديل من الإعدادات).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ZenFocusOverlay(
    timeText: String,
    phaseLabel: String,
    subtitle: String,
    progress: Float,
    accentColor: Color,
    isRunning: Boolean,
    isCountUp: Boolean,
    celebrationPulse: Int,
    ambientLabel: String,
    zenOrientation: ZenOrientationMode,
    onStartPause: () -> Unit,
    onOpenSound: () -> Unit,
    onToggleOrientation: () -> Unit,
    onExit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onOpenSound() },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(ambientLabel, style = MaterialTheme.typography.labelLarge)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                // Dedicated Orientation Toggle Button: Landscape (أفقي) <-> Portrait (شاقولي)
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onToggleOrientation() }
                        .testTag("zen_orientation_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = "تبديل اتجاه الشاشة",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (zenOrientation == ZenOrientationMode.PORTRAIT) "أفقي" else "شاقولي",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                IconButton(
                    onClick = onExit,
                    modifier = Modifier.testTag("exit_zen_button"),
                ) {
                    Icon(Icons.Rounded.FullscreenExit, contentDescription = "الخروج من وضع الشاشة الكاملة")
                }
            }
        }

        OrbitalTimerRing(
            progress = progress,
            timeText = timeText,
            phaseLabel = phaseLabel,
            subtitle = subtitle,
            accentColor = accentColor,
            isRunning = isRunning,
            isCountUp = isCountUp,
            celebrationPulse = celebrationPulse,
            maxDialSize = 330.dp,
            modifier = Modifier.align(Alignment.Center),
        )

        Button(
            onClick = onStartPause,
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 36.dp, vertical = 16.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
        ) {
            Icon(
                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isRunning) "إيقاف مؤقت" else "استئناف التركيز",
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
