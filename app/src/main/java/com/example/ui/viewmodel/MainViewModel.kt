package com.example.ui.viewmodel

import android.app.Application
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.audio.AmbientAudioEngine
import com.example.data.local.CategoryTag
import com.example.data.local.FocusSession
import com.example.data.local.FocusTask
import com.example.data.local.StudentHubDatabase
import com.example.data.local.TimerPreset
import com.example.data.model.AmbientSoundType
import com.example.data.model.LapRecord
import com.example.data.model.TaskPriority
import com.example.data.model.TimerMode
import com.example.data.model.TimerPhase
import com.example.data.preferences.PersistedTimerSnapshot
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserSettings
import com.example.data.repository.StudentHubRepository
import com.example.service.LiveWidgetState
import com.example.service.TimerCommandBus
import com.example.service.TimerExternalCommand
import com.example.service.TimerForegroundService
import com.example.ui.theme.AppThemeMode
import com.example.util.CsvExporter
import com.example.util.DndHelper
import com.example.util.FormatUtils
import com.example.util.NotificationHelper
import com.example.widget.StudentHubWidgetProvider
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

data class DailyBarStat(
    val dayKey: Long,
    val labelAr: String,
    val dayMonth: String,
    val minutes: Int,
)

data class CategoryStat(
    val name: String,
    val colorHex: Long,
    val totalSeconds: Long,
    val sessionsCount: Int,
    val ratio: Float,
)

data class AnalyticsSummary(
    val todaySeconds: Long = 0L,
    val weekSeconds: Long = 0L,
    val totalSeconds: Long = 0L,
    val totalSessions: Int = 0,
    val completedSessionsToday: Int = 0,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val dailyBars: List<DailyBarStat> = emptyList(),
    val heatmapDays: List<Pair<Long, Int>> = emptyList(),
    val categoryStats: List<CategoryStat> = emptyList(),
)

enum class ZenOrientationMode(val labelAr: String) {
    PORTRAIT("شاقولي"),
    LANDSCAPE("أفقي"),
}

@Immutable
data class TimerUiState(
    val mode: TimerMode = TimerMode.POMODORO,
    val phase: TimerPhase = TimerPhase.FOCUS,
    val isRunning: Boolean = false,
    val hasStarted: Boolean = false,
    val displayMillis: Long = 25 * 60_000L,
    val targetMillis: Long = 25 * 60_000L,
    val currentRound: Int = 1,
    val totalRounds: Int = 4,
    val flowEarnedBreakMillis: Long = 0L,
    val isFlowBreakPhase: Boolean = false,
    val laps: List<LapRecord> = emptyList(),
    val selectedTaskId: Long? = null,
    val selectedTaskTitle: String? = null,
    val selectedCategoryName: String = "الدراسة",
    val selectedCategoryColorHex: Long = 0xFF0F6B5B,
    val ambientSound: AmbientSoundType = AmbientSoundType.OFF,
    val isZenMode: Boolean = false,
    val zenOrientation: ZenOrientationMode = ZenOrientationMode.PORTRAIT,
    val strictLeftAppWarning: Boolean = false,
    val sessionJustFinishedPulse: Int = 0,
    val recoveredSessionBanner: Boolean = false,
)

sealed interface UiMessage {
    data class Snack(val text: String) : UiMessage
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = StudentHubDatabase.getInstance(application)
    private val repository = StudentHubRepository(database.dao())
    private val preferences = UserPreferencesRepository(application)
    private val audioEngine = AmbientAudioEngine()

    private val _messages = MutableSharedFlow<UiMessage>()
    val messages = _messages.asSharedFlow()

    val settings: StateFlow<UserSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val categories: StateFlow<List<CategoryTag>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val presets: StateFlow<List<TimerPreset>> = repository.presets
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val tasks: StateFlow<List<FocusTask>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sessions: StateFlow<List<FocusSession>> = repository.sessions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val analytics: StateFlow<AnalyticsSummary> = sessions
        .combine(settings) { list, _ -> computeAnalytics(list) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AnalyticsSummary())

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private var tickerJob: Job? = null
    private var lastAnchorRealtime: Long = 0L
    private var baseElapsedMillis: Long = 0L
    private var currentSessionStartWall: Long = 0L
    private var appWentBackgroundAt: Long? = null
    private var lastDisplayedSecond: Long = -1L
    private var lastNotifiedSecond: Long = -1L
    private var lastWidgetPushWall: Long = 0L
    private var initializedFromPrefs = false

    private val safeIoHandler = CoroutineExceptionHandler { _, _ ->
        // Prevent uncaught background coroutine failures from freezing/crashing the UI
    }

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
            restoreInitialState()
        }
        viewModelScope.launch {
            settings.collect { s ->
                audioEngine.setVolume(s.ambientVolume)
                val st = _timerState.value
                if (initializedFromPrefs && !st.hasStarted && !st.isRunning) {
                    applyIdleDefaultsForCurrentMode(s)
                }
            }
        }
        viewModelScope.launch {
            TimerCommandBus.commands.collect { cmd ->
                when (cmd) {
                    TimerExternalCommand.TOGGLE_PAUSE_RESUME -> startOrPause()
                    TimerExternalCommand.SKIP_PHASE -> skipPhase()
                    TimerExternalCommand.STOP_RESET -> resetTimer()
                    TimerExternalCommand.START_QUICK_FOCUS -> {
                        if (!_timerState.value.isRunning) {
                            startTimer()
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            analytics.collect {
                pushLiveWidgetSnapshot(force = true)
            }
        }
    }

    private suspend fun restoreInitialState() {
        val savedSettings = preferences.settingsFlow.first()
        val lastMode = runCatching { TimerMode.valueOf(savedSettings.lastTimerMode) }
            .getOrDefault(TimerMode.POMODORO)
        _timerState.update {
            it.copy(
                mode = lastMode,
                selectedCategoryName = savedSettings.lastCategoryName,
                selectedCategoryColorHex = savedSettings.lastCategoryColorHex,
            )
        }

        val snap = preferences.loadTimerSnapshot()
        if (snap != null && snap.hasStarted) {
            val mode = runCatching { TimerMode.valueOf(snap.mode) }.getOrDefault(lastMode)
            val phase = runCatching { TimerPhase.valueOf(snap.phase) }.getOrDefault(TimerPhase.FOCUS)
            val extraWall = if (snap.isRunning) {
                (System.currentTimeMillis() - snap.savedAtWallMillis).coerceAtLeast(0L)
            } else {
                0L
            }
            val recoveredElapsed = snap.baseElapsedMillis + extraWall
            baseElapsedMillis = recoveredElapsed
            currentSessionStartWall = snap.sessionStartWallMillis

            val countsDown = mode == TimerMode.POMODORO ||
                mode == TimerMode.COUNTDOWN ||
                mode == TimerMode.INTERVAL ||
                (mode == TimerMode.FLOWMODORO && snap.isFlowBreakPhase)

            val restoredState = TimerUiState(
                mode = mode,
                phase = phase,
                isRunning = snap.isRunning,
                hasStarted = true,
                targetMillis = snap.targetMillis,
                displayMillis = 0L,
                currentRound = snap.currentRound,
                totalRounds = snap.totalRounds,
                isFlowBreakPhase = snap.isFlowBreakPhase,
                flowEarnedBreakMillis = snap.flowEarnedBreakMillis,
                selectedTaskId = snap.taskId,
                selectedTaskTitle = snap.taskTitle,
                selectedCategoryName = snap.categoryName,
                selectedCategoryColorHex = snap.categoryColorHex,
                recoveredSessionBanner = true,
            )

            val display = computeDisplayMillis(restoredState, recoveredElapsed)
            _timerState.value = restoredState.copy(displayMillis = display)
            initializedFromPrefs = true

            if (countsDown && snap.isRunning && display <= 0L) {
                onCountdownReachedZero()
            } else if (snap.isRunning) {
                lastAnchorRealtime = SystemClock.elapsedRealtime()
                launchTicker()
                updateForegroundService(force = true)
                syncDnd(active = true)
                emitSnack("تمت استعادة جلستك الجارية تلقائياً.")
            } else {
                updateForegroundService(force = true)
                emitSnack("تمت استعادة مؤقتك المتوقف تلقائياً.")
            }
        } else {
            initializedFromPrefs = true
            applyIdleDefaultsForCurrentMode(savedSettings)
            pushLiveWidgetSnapshot(force = true)
        }
    }

    private fun persistSnapshot() {
        val st = _timerState.value
        val elapsed = currentElapsedMillis()
        viewModelScope.launch {
            if (!st.hasStarted) {
                preferences.clearTimerSnapshot()
            } else {
                preferences.saveTimerSnapshot(
                    PersistedTimerSnapshot(
                        active = true,
                        mode = st.mode.name,
                        phase = st.phase.name,
                        isRunning = st.isRunning,
                        hasStarted = st.hasStarted,
                        targetMillis = st.targetMillis,
                        baseElapsedMillis = elapsed,
                        savedAtWallMillis = System.currentTimeMillis(),
                        sessionStartWallMillis = if (currentSessionStartWall > 0L) currentSessionStartWall else System.currentTimeMillis(),
                        currentRound = st.currentRound,
                        totalRounds = st.totalRounds,
                        isFlowBreakPhase = st.isFlowBreakPhase,
                        flowEarnedBreakMillis = st.flowEarnedBreakMillis,
                        taskId = st.selectedTaskId,
                        taskTitle = st.selectedTaskTitle,
                        categoryName = st.selectedCategoryName,
                        categoryColorHex = st.selectedCategoryColorHex,
                    )
                )
            }
        }
    }

    private fun applyIdleDefaultsForCurrentMode(s: UserSettings) {
        _timerState.update { state ->
            when (state.mode) {
                TimerMode.POMODORO -> state.copy(
                    phase = TimerPhase.FOCUS,
                    displayMillis = s.pomodoroFocusMinutes * 60_000L,
                    targetMillis = s.pomodoroFocusMinutes * 60_000L,
                    currentRound = 1,
                    totalRounds = s.pomodoroCycles,
                    isFlowBreakPhase = false,
                )
                TimerMode.FLOWMODORO -> state.copy(
                    phase = TimerPhase.FLOW,
                    displayMillis = 0L,
                    targetMillis = 0L,
                    flowEarnedBreakMillis = 0L,
                    isFlowBreakPhase = false,
                )
                TimerMode.COUNTDOWN -> state.copy(
                    phase = TimerPhase.COUNTDOWN,
                    displayMillis = s.lastCountdownSeconds * 1000L,
                    targetMillis = s.lastCountdownSeconds * 1000L,
                )
                TimerMode.STOPWATCH -> state.copy(
                    phase = TimerPhase.STOPWATCH,
                    displayMillis = 0L,
                    targetMillis = 0L,
                )
                TimerMode.INTERVAL -> {
                    val startPhase = if (s.intervalPrepareSeconds > 0) TimerPhase.PREPARE else TimerPhase.WORK
                    val dur = (if (s.intervalPrepareSeconds > 0) s.intervalPrepareSeconds else s.intervalWorkSeconds) * 1000L
                    state.copy(
                        phase = startPhase,
                        displayMillis = dur,
                        targetMillis = dur,
                        currentRound = 1,
                        totalRounds = s.intervalRounds,
                    )
                }
            }
        }
        pushLiveWidgetSnapshot(force = true)
    }

    fun selectMode(mode: TimerMode) {
        if (_timerState.value.mode == mode) return
        stopTicker()
        stopForegroundService()
        syncDnd(active = false)
        baseElapsedMillis = 0L
        currentSessionStartWall = 0L
        val s = settings.value
        _timerState.update {
            it.copy(
                mode = mode,
                isRunning = false,
                hasStarted = false,
                laps = emptyList(),
                isFlowBreakPhase = false,
                flowEarnedBreakMillis = 0L,
                strictLeftAppWarning = false,
                recoveredSessionBanner = false,
            )
        }
        viewModelScope.launch {
            preferences.saveLastMode(mode.name)
            preferences.clearTimerSnapshot()
        }
        applyIdleDefaultsForCurrentMode(s)
        triggerHaptic(light = true)
    }

    fun handleQuickFocusLaunch() {
        val state = _timerState.value
        if (!state.isRunning) {
            startTimer()
        }
    }

    fun startOrPause() {
        val current = _timerState.value
        if (current.isRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    private fun startTimer() {
        val state = _timerState.value
        if (state.isRunning) return
        val nowRealtime = SystemClock.elapsedRealtime()
        lastAnchorRealtime = nowRealtime
        if (!state.hasStarted) {
            currentSessionStartWall = System.currentTimeMillis()
            baseElapsedMillis = 0L
        }
        _timerState.update {
            it.copy(
                isRunning = true,
                hasStarted = true,
                strictLeftAppWarning = false,
                recoveredSessionBanner = false,
            )
        }
        if (state.ambientSound != AmbientSoundType.OFF) {
            audioEngine.playAmbient(state.ambientSound, settings.value.ambientVolume)
        }
        val isFocusPhase = state.phase == TimerPhase.FOCUS ||
            state.phase == TimerPhase.FLOW ||
            state.phase == TimerPhase.COUNTDOWN ||
            state.phase == TimerPhase.WORK
        syncDnd(active = isFocusPhase)
        triggerHaptic(light = true)
        persistSnapshot()
        updateForegroundService(force = true)
        pushLiveWidgetSnapshot(force = true)
        launchTicker()
    }

    private fun pauseTimer() {
        val state = _timerState.value
        if (!state.isRunning) return
        val nowRealtime = SystemClock.elapsedRealtime()
        val delta = (nowRealtime - lastAnchorRealtime).coerceAtLeast(0L)
        baseElapsedMillis += delta
        stopTicker()
        _timerState.update {
            val updatedDisplay = computeDisplayMillis(it, baseElapsedMillis)
            it.copy(isRunning = false, displayMillis = updatedDisplay)
        }
        syncDnd(active = false)
        triggerHaptic(light = true)
        persistSnapshot()
        updateForegroundService(force = true)
        pushLiveWidgetSnapshot(force = true)
    }

    fun resetTimer() {
        stopTicker()
        stopForegroundService()
        syncDnd(active = false)
        baseElapsedMillis = 0L
        currentSessionStartWall = 0L
        val s = settings.value
        _timerState.update {
            it.copy(
                isRunning = false,
                hasStarted = false,
                laps = emptyList(),
                isFlowBreakPhase = false,
                flowEarnedBreakMillis = 0L,
                strictLeftAppWarning = false,
                recoveredSessionBanner = false,
            )
        }
        viewModelScope.launch { preferences.clearTimerSnapshot() }
        applyIdleDefaultsForCurrentMode(s)
        triggerHaptic(light = true)
    }

    fun skipPhase() {
        val state = _timerState.value
        when (state.mode) {
            TimerMode.POMODORO -> advancePomodoroPhase(completedFull = false)
            TimerMode.INTERVAL -> advanceIntervalPhase()
            TimerMode.FLOWMODORO -> {
                if (state.isFlowBreakPhase) resetTimer() else finishFlowAndStartBreak()
            }
            else -> resetTimer()
        }
    }

    fun adjustCountdownMillis(deltaMillis: Long) {
        val state = _timerState.value
        if (state.mode != TimerMode.COUNTDOWN && state.mode != TimerMode.POMODORO) return
        val newTarget = (state.targetMillis + deltaMillis).coerceIn(10_000L, 24 * 3_600_000L)
        val newDisplay = if (state.hasStarted) {
            (state.displayMillis + deltaMillis).coerceIn(5_000L, 24 * 3_600_000L)
        } else {
            newTarget
        }
        _timerState.update {
            it.copy(targetMillis = newTarget, displayMillis = newDisplay)
        }
        if (state.mode == TimerMode.COUNTDOWN && !state.hasStarted) {
            viewModelScope.launch {
                preferences.saveLastCountdownSeconds((newTarget / 1000L).toInt())
            }
        }
        if (state.hasStarted) persistSnapshot()
        updateForegroundService(force = true)
        pushLiveWidgetSnapshot(force = true)
        triggerHaptic(light = true)
    }

    fun setCountdownDurationSeconds(seconds: Int) {
        val safe = seconds.coerceIn(10, 86400)
        stopTicker()
        stopForegroundService()
        syncDnd(active = false)
        baseElapsedMillis = 0L
        currentSessionStartWall = 0L
        viewModelScope.launch {
            preferences.saveLastCountdownSeconds(safe)
            preferences.saveLastMode(TimerMode.COUNTDOWN.name)
            preferences.clearTimerSnapshot()
        }
        _timerState.update {
            it.copy(
                mode = TimerMode.COUNTDOWN,
                phase = TimerPhase.COUNTDOWN,
                isRunning = false,
                hasStarted = false,
                targetMillis = safe * 1000L,
                displayMillis = safe * 1000L,
            )
        }
        pushLiveWidgetSnapshot(force = true)
    }

    fun recordLap() {
        val state = _timerState.value
        if (state.mode != TimerMode.STOPWATCH || !state.hasStarted) return
        val total = currentElapsedMillis()
        val prevTotal = state.laps.firstOrNull()?.totalMillis ?: 0L
        val split = (total - prevTotal).coerceAtLeast(0L)
        val nextNum = state.laps.size + 1
        val lap = LapRecord(number = nextNum, splitMillis = split, totalMillis = total)
        _timerState.update { it.copy(laps = listOf(lap) + it.laps) }
        triggerHaptic(light = true)
    }

    fun finishStopwatchAndSave() {
        val state = _timerState.value
        if (state.mode != TimerMode.STOPWATCH) return
        val elapsedSec = (currentElapsedMillis() / 1000L).coerceAtLeast(0L)
        if (elapsedSec < 5L) {
            emitSnack("المدة قصيرة جداً للحفظ (5 ثوانٍ على الأقل).")
            return
        }
        saveCurrentSession(
            mode = TimerMode.STOPWATCH,
            durationSeconds = elapsedSec,
            targetSeconds = 0L,
            completedFull = true,
        )
        resetTimer()
        emitSnack("تم حفظ جلسة ساعة الإيقاف (${FormatUtils.formatCompactDuration(elapsedSec)}).")
    }

    fun finishFlowAndStartBreak() {
        val state = _timerState.value
        if (state.mode != TimerMode.FLOWMODORO || state.isFlowBreakPhase) return
        val elapsedMillis = currentElapsedMillis()
        val elapsedSec = elapsedMillis / 1000L
        if (elapsedSec >= 5L) {
            saveCurrentSession(
                mode = TimerMode.FLOWMODORO,
                durationSeconds = elapsedSec,
                targetSeconds = 0L,
                completedFull = true,
            )
        }

        val divisor = settings.value.flowBreakDivisor.coerceIn(3, 6)
        val earnedBreakMillis = ((elapsedMillis / divisor).coerceAtLeast(60_000L)).coerceAtMost(60 * 60_000L)

        stopTicker()
        syncDnd(active = false)
        baseElapsedMillis = 0L
        currentSessionStartWall = System.currentTimeMillis()
        val autoStart = settings.value.autoStartBreak
        _timerState.update {
            it.copy(
                phase = TimerPhase.SHORT_BREAK,
                isFlowBreakPhase = true,
                flowEarnedBreakMillis = earnedBreakMillis,
                targetMillis = earnedBreakMillis,
                displayMillis = earnedBreakMillis,
                isRunning = autoStart,
                hasStarted = autoStart,
                sessionJustFinishedPulse = it.sessionJustFinishedPulse + 1,
            )
        }
        persistSnapshot()
        if (autoStart) {
            lastAnchorRealtime = SystemClock.elapsedRealtime()
            launchTicker()
            updateForegroundService(force = true)
        } else {
            stopForegroundService()
        }
        emitSnack("أحسنت! استراحتك المكتسبة: ${FormatUtils.formatCompactDuration(earnedBreakMillis / 1000L)}")
        playChime(isBreakStarting = true)
        triggerHaptic(light = false)
    }

    private fun currentElapsedMillis(): Long {
        val state = _timerState.value
        return if (state.isRunning) {
            baseElapsedMillis + (SystemClock.elapsedRealtime() - lastAnchorRealtime).coerceAtLeast(0L)
        } else {
            baseElapsedMillis
        }
    }

    private fun computeDisplayMillis(state: TimerUiState, elapsed: Long): Long {
        return when (state.mode) {
            TimerMode.STOPWATCH -> elapsed
            TimerMode.FLOWMODORO -> if (state.isFlowBreakPhase) {
                (state.targetMillis - elapsed).coerceAtLeast(0L)
            } else {
                elapsed
            }
            TimerMode.POMODORO, TimerMode.COUNTDOWN, TimerMode.INTERVAL -> {
                (state.targetMillis - elapsed).coerceAtLeast(0L)
            }
        }
    }

    private fun launchTicker() {
        tickerJob?.cancel()
        lastDisplayedSecond = -1L
        lastNotifiedSecond = -1L
        tickerJob = viewModelScope.launch(Dispatchers.Default + safeIoHandler) {
            while (isActive) {
                val state = _timerState.value
                if (!state.isRunning) break
                val elapsed = baseElapsedMillis + (SystemClock.elapsedRealtime() - lastAnchorRealtime).coerceAtLeast(0L)
                val display = computeDisplayMillis(state, elapsed)
                val isStopwatch = state.mode == TimerMode.STOPWATCH
                val currentSec = display / 1000L

                // Anti-lag optimization: only push UI state updates when the displayed unit changes
                if (isStopwatch || currentSec != lastDisplayedSecond || display <= 0L) {
                    lastDisplayedSecond = currentSec
                    _timerState.update { it.copy(displayMillis = display) }
                }

                if (currentSec != lastNotifiedSecond) {
                    lastNotifiedSecond = currentSec
                    updateForegroundService(force = false)
                    val now = System.currentTimeMillis()
                    if (now - lastWidgetPushWall >= 30_000L) {
                        pushLiveWidgetSnapshot(force = false)
                    }
                }

                val countsDown = state.mode == TimerMode.POMODORO ||
                    state.mode == TimerMode.COUNTDOWN ||
                    state.mode == TimerMode.INTERVAL ||
                    (state.mode == TimerMode.FLOWMODORO && state.isFlowBreakPhase)

                if (countsDown && display <= 0L) {
                    viewModelScope.launch(Dispatchers.Main.immediate) {
                        onCountdownReachedZero()
                    }
                    break
                }
                delay(if (isStopwatch) 50L else 200L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun updateForegroundService(force: Boolean) {
        val state = _timerState.value
        if (!state.hasStarted && !state.isRunning) {
            if (force) stopForegroundService()
            return
        }
        if (!settings.value.notificationsEnabled) return
        val titleSuffix = state.selectedTaskTitle ?: state.selectedCategoryName
        val title = "${state.phase.labelAr} • $titleSuffix"
        val timeText = FormatUtils.formatDuration(state.displayMillis, showHoursIfZero = state.displayMillis >= 3_600_000L)
        val progress = if (state.targetMillis > 0L && state.mode != TimerMode.STOPWATCH) {
            val done = ((state.targetMillis - state.displayMillis).toFloat() / state.targetMillis.toFloat())
            (done * 100f).toInt().coerceIn(0, 100)
        } else -1
        val showSkip = state.mode == TimerMode.POMODORO || state.mode == TimerMode.INTERVAL || state.mode == TimerMode.FLOWMODORO
        val app = getApplication<Application>()

        viewModelScope.launch(Dispatchers.IO + safeIoHandler) {
            TimerForegroundService.startOrUpdate(
                context = app,
                title = title,
                text = timeText,
                isRunning = state.isRunning,
                progress = progress,
                showSkip = showSkip,
                forceStartService = force,
            )
        }
    }

    private fun stopForegroundService() {
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO + safeIoHandler) {
            TimerForegroundService.stop(app)
        }
    }

    private fun pushLiveWidgetSnapshot(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - lastWidgetPushWall < 15_000L) return
        lastWidgetPushWall = now
        val state = _timerState.value
        val live = LiveWidgetState(
            isRunning = state.isRunning,
            phaseLabel = if (state.hasStarted) state.phase.labelAr else "جاهز للتركيز",
            timeText = FormatUtils.formatDuration(state.displayMillis, showHoursIfZero = state.displayMillis >= 3_600_000L),
            todayMinutes = (analytics.value.todaySeconds / 60L).toInt(),
        )
        TimerCommandBus.updateLiveState(live)
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO + safeIoHandler) {
            StudentHubWidgetProvider.updateAllWidgets(app, live)
        }
    }

    private fun syncDnd(active: Boolean) {
        val ctx = getApplication<Application>()
        val shouldEnable = active && settings.value.autoDndEnabled
        viewModelScope.launch(Dispatchers.IO + safeIoHandler) {
            DndHelper.setFocusDnd(ctx, shouldEnable)
        }
    }

    private fun onCountdownReachedZero() {
        stopTicker()
        syncDnd(active = false)
        baseElapsedMillis = 0L
        val state = _timerState.value
        val s = settings.value
        val ctx = getApplication<Application>()

        when (state.mode) {
            TimerMode.POMODORO -> {
                if (state.phase == TimerPhase.FOCUS) {
                    saveCurrentSession(
                        mode = TimerMode.POMODORO,
                        durationSeconds = state.targetMillis / 1000L,
                        targetSeconds = state.targetMillis / 1000L,
                        completedFull = true,
                    )
                    playChime(isBreakStarting = true)
                    if (s.notificationsEnabled) {
                        NotificationHelper.showCompletionNotification(
                            ctx,
                            ctx.getString(R.string.notification_focus_done_title),
                            "أتممت ${FormatUtils.formatCompactDuration(state.targetMillis / 1000L)} بنجاح.",
                        )
                    }
                    advancePomodoroPhase(completedFull = true)
                } else {
                    playChime(isBreakStarting = false)
                    if (s.notificationsEnabled) {
                        NotificationHelper.showCompletionNotification(
                            ctx,
                            ctx.getString(R.string.notification_break_done_title),
                            ctx.getString(R.string.notification_break_done_body),
                        )
                    }
                    advancePomodoroPhase(completedFull = true)
                }
            }
            TimerMode.COUNTDOWN -> {
                saveCurrentSession(
                    mode = TimerMode.COUNTDOWN,
                    durationSeconds = state.targetMillis / 1000L,
                    targetSeconds = state.targetMillis / 1000L,
                    completedFull = true,
                )
                playChime(isBreakStarting = false)
                if (s.notificationsEnabled) {
                    NotificationHelper.showCompletionNotification(
                        ctx,
                        ctx.getString(R.string.notification_countdown_done_title),
                        "انتهى المؤقت (${FormatUtils.formatCompactDuration(state.targetMillis / 1000L)}).",
                    )
                }
                stopForegroundService()
                viewModelScope.launch { preferences.clearTimerSnapshot() }
                _timerState.update {
                    it.copy(
                        isRunning = false,
                        hasStarted = false,
                        displayMillis = it.targetMillis,
                        sessionJustFinishedPulse = it.sessionJustFinishedPulse + 1,
                    )
                }
                pushLiveWidgetSnapshot(force = true)
                emitSnack("اكتمل المؤقت التنازلي وتم تسجيل الجلسة.")
            }
            TimerMode.FLOWMODORO -> {
                playChime(isBreakStarting = false)
                if (s.notificationsEnabled) {
                    NotificationHelper.showCompletionNotification(
                        ctx,
                        ctx.getString(R.string.notification_break_done_title),
                        ctx.getString(R.string.notification_break_done_body),
                    )
                }
                resetTimer()
                emitSnack("انتهت استراحة التدفق. مستعد لجولة جديدة؟")
            }
            TimerMode.INTERVAL -> advanceIntervalPhase()
            TimerMode.STOPWATCH -> Unit
        }
        triggerHaptic(light = false)
    }

    private fun advancePomodoroPhase(completedFull: Boolean) {
        val state = _timerState.value
        val s = settings.value
        stopTicker()
        baseElapsedMillis = 0L

        if (state.phase == TimerPhase.FOCUS) {
            val isLong = state.currentRound >= state.totalRounds
            val nextPhase = if (isLong) TimerPhase.LONG_BREAK else TimerPhase.SHORT_BREAK
            val nextDur = (if (isLong) s.pomodoroLongBreakMinutes else s.pomodoroShortBreakMinutes) * 60_000L
            val autoStart = s.autoStartBreak && completedFull
            currentSessionStartWall = System.currentTimeMillis()
            syncDnd(active = false)
            _timerState.update {
                it.copy(
                    phase = nextPhase,
                    targetMillis = nextDur,
                    displayMillis = nextDur,
                    isRunning = autoStart,
                    hasStarted = autoStart,
                    sessionJustFinishedPulse = if (completedFull) it.sessionJustFinishedPulse + 1 else it.sessionJustFinishedPulse,
                )
            }
            if (autoStart) {
                lastAnchorRealtime = SystemClock.elapsedRealtime()
                launchTicker()
                updateForegroundService(force = true)
            } else {
                stopForegroundService()
            }
        } else {
            val nextRound = if (state.phase == TimerPhase.LONG_BREAK || state.currentRound >= state.totalRounds) {
                1
            } else {
                state.currentRound + 1
            }
            val nextDur = s.pomodoroFocusMinutes * 60_000L
            val autoStart = s.autoStartNextFocus && completedFull
            currentSessionStartWall = System.currentTimeMillis()
            _timerState.update {
                it.copy(
                    phase = TimerPhase.FOCUS,
                    currentRound = nextRound,
                    targetMillis = nextDur,
                    displayMillis = nextDur,
                    isRunning = autoStart,
                    hasStarted = autoStart,
                )
            }
            if (autoStart) {
                syncDnd(active = true)
                lastAnchorRealtime = SystemClock.elapsedRealtime()
                launchTicker()
                updateForegroundService(force = true)
            } else {
                stopForegroundService()
            }
        }
        persistSnapshot()
        pushLiveWidgetSnapshot(force = true)
    }

    private fun advanceIntervalPhase() {
        val state = _timerState.value
        val s = settings.value
        val ctx = getApplication<Application>()
        baseElapsedMillis = 0L

        when (state.phase) {
            TimerPhase.PREPARE -> {
                val dur = s.intervalWorkSeconds * 1000L
                _timerState.update {
                    it.copy(phase = TimerPhase.WORK, targetMillis = dur, displayMillis = dur, isRunning = true, hasStarted = true)
                }
                if (s.soundEnabled) audioEngine.playIntervalTick(isGo = true)
                lastAnchorRealtime = SystemClock.elapsedRealtime()
                launchTicker()
                persistSnapshot()
            }
            TimerPhase.WORK -> {
                if (state.currentRound >= state.totalRounds) {
                    val totalWorkSec = (s.intervalWorkSeconds * state.totalRounds).toLong()
                    saveCurrentSession(
                        mode = TimerMode.INTERVAL,
                        durationSeconds = totalWorkSec,
                        targetSeconds = totalWorkSec,
                        completedFull = true,
                    )
                    playChime(isBreakStarting = false)
                    if (s.notificationsEnabled) {
                        NotificationHelper.showCompletionNotification(
                            ctx,
                            ctx.getString(R.string.notification_interval_done_title),
                            "أكملت ${state.totalRounds} جولات بإجمالي ${FormatUtils.formatCompactDuration(totalWorkSec)}.",
                        )
                    }
                    _timerState.update { it.copy(sessionJustFinishedPulse = it.sessionJustFinishedPulse + 1) }
                    resetTimer()
                    emitSnack("اكتملت جميع الفترات (${state.totalRounds} جولات) وتم الحفظ!")
                } else {
                    val dur = s.intervalRestSeconds * 1000L
                    _timerState.update {
                        it.copy(phase = TimerPhase.REST, targetMillis = dur, displayMillis = dur, isRunning = true, hasStarted = true)
                    }
                    if (s.soundEnabled) audioEngine.playIntervalTick(isGo = false)
                    lastAnchorRealtime = SystemClock.elapsedRealtime()
                    launchTicker()
                    persistSnapshot()
                }
            }
            TimerPhase.REST -> {
                val dur = s.intervalWorkSeconds * 1000L
                _timerState.update {
                    it.copy(
                        phase = TimerPhase.WORK,
                        currentRound = it.currentRound + 1,
                        targetMillis = dur,
                        displayMillis = dur,
                        isRunning = true,
                        hasStarted = true,
                    )
                }
                if (s.soundEnabled) audioEngine.playIntervalTick(isGo = true)
                lastAnchorRealtime = SystemClock.elapsedRealtime()
                launchTicker()
                persistSnapshot()
            }
            else -> resetTimer()
        }
    }

    private fun saveCurrentSession(
        mode: TimerMode,
        durationSeconds: Long,
        targetSeconds: Long,
        completedFull: Boolean,
    ) {
        if (durationSeconds < 5L) return
        val state = _timerState.value
        val endedAt = System.currentTimeMillis()
        val startedAt = if (currentSessionStartWall > 0L) currentSessionStartWall else endedAt - (durationSeconds * 1000L)
        viewModelScope.launch {
            repository.recordSession(
                FocusSession(
                    mode = mode.name,
                    durationSeconds = durationSeconds,
                    targetSeconds = targetSeconds,
                    categoryName = state.selectedCategoryName,
                    categoryColorHex = state.selectedCategoryColorHex,
                    taskId = state.selectedTaskId,
                    taskTitle = state.selectedTaskTitle,
                    completedFull = completedFull,
                    startedAt = startedAt,
                    endedAt = endedAt,
                )
            )
            state.selectedTaskId?.let { taskId ->
                repository.incrementTaskSession(taskId)
            }
        }
    }

    fun addManualSession(minutes: Int, category: CategoryTag, note: String) {
        if (minutes <= 0) return
        val now = System.currentTimeMillis()
        val secs = minutes * 60L
        viewModelScope.launch {
            repository.recordSession(
                FocusSession(
                    mode = TimerMode.COUNTDOWN.name,
                    durationSeconds = secs,
                    targetSeconds = secs,
                    categoryName = category.name,
                    categoryColorHex = category.colorHex,
                    note = note.trim(),
                    completedFull = true,
                    startedAt = now - secs * 1000L,
                    endedAt = now,
                )
            )
            emitSnack("تمت إضافة جلسة يدوية (${minutes} د).")
        }
    }

    fun deleteSession(session: FocusSession) {
        viewModelScope.launch {
            repository.deleteSession(session)
            emitSnack("تم حذف الجلسة من السجل.")
        }
    }

    fun selectCategory(category: CategoryTag) {
        _timerState.update {
            it.copy(
                selectedCategoryName = category.name,
                selectedCategoryColorHex = category.colorHex,
            )
        }
        viewModelScope.launch {
            preferences.saveLastCategory(category.name, category.colorHex)
        }
    }

    fun addCategory(name: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addCategory(name, colorHex)
            emitSnack("تمت إضافة التصنيف: ${name.trim()}")
        }
    }

    fun deleteCategory(category: CategoryTag) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }

    fun selectTaskForFocus(task: FocusTask?) {
        _timerState.update {
            if (task == null) {
                it.copy(selectedTaskId = null, selectedTaskTitle = null)
            } else {
                it.copy(
                    selectedTaskId = task.id,
                    selectedTaskTitle = task.title,
                    selectedCategoryName = task.categoryName,
                    selectedCategoryColorHex = task.categoryColorHex,
                )
            }
        }
        if (task != null) {
            viewModelScope.launch {
                preferences.saveLastCategory(task.categoryName, task.categoryColorHex)
            }
        }
    }

    fun addTask(
        title: String,
        notes: String,
        category: CategoryTag,
        priority: TaskPriority,
        targetSessions: Int,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(
                FocusTask(
                    title = title.trim(),
                    notes = notes.trim(),
                    categoryName = category.name,
                    categoryColorHex = category.colorHex,
                    priority = priority.name,
                    targetSessions = targetSessions.coerceIn(1, 30),
                )
            )
            emitSnack("تمت إضافة المهمة بنجاح.")
        }
    }

    fun toggleTaskCompleted(task: FocusTask) {
        viewModelScope.launch {
            val nowDone = !task.isCompleted
            repository.updateTask(
                task.copy(
                    isCompleted = nowDone,
                    completedAt = if (nowDone) System.currentTimeMillis() else null,
                )
            )
            if (nowDone && _timerState.value.selectedTaskId == task.id) {
                selectTaskForFocus(null)
            }
        }
    }

    fun deleteTask(task: FocusTask) {
        viewModelScope.launch {
            if (_timerState.value.selectedTaskId == task.id) {
                selectTaskForFocus(null)
            }
            repository.deleteTask(task)
            emitSnack("تم حذف المهمة.")
        }
    }

    fun applyPreset(preset: TimerPreset) {
        viewModelScope.launch {
            when (preset.mode) {
                "POMODORO" -> {
                    preferences.savePomodoroConfig(
                        preset.focusMinutes,
                        preset.shortBreakMinutes,
                        preset.longBreakMinutes,
                        preset.cyclesBeforeLongBreak,
                    )
                    preferences.saveLastMode(TimerMode.POMODORO.name)
                    stopTicker()
                    stopForegroundService()
                    syncDnd(active = false)
                    baseElapsedMillis = 0L
                    _timerState.update {
                        it.copy(
                            mode = TimerMode.POMODORO,
                            phase = TimerPhase.FOCUS,
                            isRunning = false,
                            hasStarted = false,
                            displayMillis = preset.focusMinutes * 60_000L,
                            targetMillis = preset.focusMinutes * 60_000L,
                            currentRound = 1,
                            totalRounds = preset.cyclesBeforeLongBreak,
                        )
                    }
                }
                "INTERVAL" -> {
                    preferences.saveIntervalConfig(
                        preset.prepareSeconds,
                        preset.workSeconds,
                        preset.restSeconds,
                        preset.intervalRounds,
                    )
                    preferences.saveLastMode(TimerMode.INTERVAL.name)
                    stopTicker()
                    stopForegroundService()
                    syncDnd(active = false)
                    baseElapsedMillis = 0L
                    val firstPhase = if (preset.prepareSeconds > 0) TimerPhase.PREPARE else TimerPhase.WORK
                    val firstDur = (if (preset.prepareSeconds > 0) preset.prepareSeconds else preset.workSeconds) * 1000L
                    _timerState.update {
                        it.copy(
                            mode = TimerMode.INTERVAL,
                            phase = firstPhase,
                            isRunning = false,
                            hasStarted = false,
                            displayMillis = firstDur,
                            targetMillis = firstDur,
                            currentRound = 1,
                            totalRounds = preset.intervalRounds,
                        )
                    }
                }
            }
            preferences.clearTimerSnapshot()
            pushLiveWidgetSnapshot(force = true)
            emitSnack("تم تطبيق القالب: ${preset.name}")
        }
    }

    fun saveCustomPreset(
        name: String,
        mode: String,
        focusMin: Int,
        shortBreakMin: Int,
        longBreakMin: Int,
        cycles: Int,
        prepareSec: Int,
        workSec: Int,
        restSec: Int,
        rounds: Int,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.savePreset(
                TimerPreset(
                    name = name.trim(),
                    mode = mode,
                    focusMinutes = focusMin.coerceIn(1, 180),
                    shortBreakMinutes = shortBreakMin.coerceIn(1, 60),
                    longBreakMinutes = longBreakMin.coerceIn(1, 90),
                    cyclesBeforeLongBreak = cycles.coerceIn(2, 12),
                    prepareSeconds = prepareSec.coerceIn(0, 60),
                    workSeconds = workSec.coerceIn(5, 3600),
                    restSeconds = restSec.coerceIn(5, 1800),
                    intervalRounds = rounds.coerceIn(1, 50),
                    isBuiltIn = false,
                )
            )
            emitSnack("تم حفظ القالب المخصص.")
        }
    }

    fun deletePreset(preset: TimerPreset) {
        viewModelScope.launch {
            repository.deletePreset(preset)
            emitSnack("تم حذف القالب.")
        }
    }

    fun setAmbientSound(type: AmbientSoundType) {
        _timerState.update { it.copy(ambientSound = type) }
        if (type == AmbientSoundType.OFF) {
            audioEngine.stopAmbient()
        } else {
            audioEngine.playAmbient(type, settings.value.ambientVolume)
        }
    }

    fun setAmbientVolume(volume: Float) {
        audioEngine.setVolume(volume)
        viewModelScope.launch {
            preferences.setAmbientVolume(volume)
        }
    }

    fun toggleZenMode(enabled: Boolean) {
        _timerState.update {
            it.copy(
                isZenMode = enabled,
                zenOrientation = if (enabled) it.zenOrientation else ZenOrientationMode.PORTRAIT,
            )
        }
    }

    fun toggleZenOrientation() {
        _timerState.update {
            val next = if (it.zenOrientation == ZenOrientationMode.PORTRAIT) {
                ZenOrientationMode.LANDSCAPE
            } else {
                ZenOrientationMode.PORTRAIT
            }
            it.copy(zenOrientation = next)
        }
    }

    fun setZenOrientation(mode: ZenOrientationMode) {
        _timerState.update { it.copy(zenOrientation = mode) }
    }

    fun dismissStrictWarning() {
        _timerState.update { it.copy(strictLeftAppWarning = false) }
    }

    fun onAppBackgrounded() {
        if (_timerState.value.hasStarted) {
            persistSnapshot()
        }
        if (_timerState.value.isRunning && settings.value.strictFocusAlert) {
            appWentBackgroundAt = SystemClock.elapsedRealtime()
        }
    }

    fun onAppForegrounded() {
        val leftAt = appWentBackgroundAt ?: return
        appWentBackgroundAt = null
        val awayMs = SystemClock.elapsedRealtime() - leftAt
        if (awayMs > 4000L && _timerState.value.isRunning && settings.value.strictFocusAlert) {
            _timerState.update { it.copy(strictLeftAppWarning = true) }
        }
    }

    // Settings updates
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { preferences.setThemeMode(mode) }
    fun setDailyGoalMinutes(minutes: Int) = viewModelScope.launch { preferences.setDailyGoalMinutes(minutes) }
    fun setAutoStartBreak(enabled: Boolean) = viewModelScope.launch { preferences.setAutoStartBreak(enabled) }
    fun setAutoStartNextFocus(enabled: Boolean) = viewModelScope.launch { preferences.setAutoStartNextFocus(enabled) }
    fun setKeepScreenOn(enabled: Boolean) = viewModelScope.launch { preferences.setKeepScreenOn(enabled) }
    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setSoundEnabled(enabled) }
    fun setHapticEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setHapticEnabled(enabled) }
    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setNotificationsEnabled(enabled)
        if (!enabled) stopForegroundService()
    }
    fun setStrictFocusAlert(enabled: Boolean) = viewModelScope.launch { preferences.setStrictFocusAlert(enabled) }
    fun setHideSecondsInFocus(enabled: Boolean) = viewModelScope.launch { preferences.setHideSecondsInFocus(enabled) }
    fun setAutoDndEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setAutoDndEnabled(enabled)
        if (!enabled) {
            DndHelper.setFocusDnd(getApplication(), false)
        } else if (_timerState.value.isRunning) {
            syncDnd(active = true)
        }
    }
    fun setFlowBreakDivisor(divisor: Int) = viewModelScope.launch { preferences.setFlowBreakDivisor(divisor) }

    fun updateIntervalConfig(prepare: Int, work: Int, rest: Int, rounds: Int) {
        viewModelScope.launch {
            preferences.saveIntervalConfig(prepare, work, rest, rounds)
            if (_timerState.value.mode == TimerMode.INTERVAL && !_timerState.value.isRunning) {
                val firstPhase = if (prepare > 0) TimerPhase.PREPARE else TimerPhase.WORK
                val firstDur = (if (prepare > 0) prepare else work) * 1000L
                _timerState.update {
                    it.copy(
                        phase = firstPhase,
                        hasStarted = false,
                        targetMillis = firstDur,
                        displayMillis = firstDur,
                        currentRound = 1,
                        totalRounds = rounds,
                    )
                }
            }
        }
    }

    fun exportSessionsCsv() {
        viewModelScope.launch {
            val all = repository.getAllSessionsOnce()
            if (all.isEmpty()) {
                emitSnack("لا توجد جلسات مسجلة للتصدير حالياً.")
                return@launch
            }
            val ok = CsvExporter.exportAndShare(getApplication(), all)
            if (!ok) {
                emitSnack("تعذر تصدير الملف، يرجى المحاولة مرة أخرى.")
            }
        }
    }

    fun clearAllSessions() {
        viewModelScope.launch {
            repository.clearSessions()
            emitSnack("تم مسح سجل الجلسات بالكامل.")
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            stopForegroundService()
            DndHelper.setFocusDnd(getApplication(), false)
            repository.clearAllUserData()
            preferences.clearAll()
            resetTimer()
            emitSnack("تمت إعادة التطبيق إلى حالته الأولى النظيفة.")
        }
    }

    private fun playChime(isBreakStarting: Boolean) {
        if (settings.value.soundEnabled) {
            audioEngine.playCompletionChime(isBreakStarting)
        }
    }

    private fun triggerHaptic(light: Boolean) {
        if (!settings.value.hapticEnabled) return
        val ctx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.Default + safeIoHandler) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    ctx.getSystemService(Application.VIBRATOR_SERVICE) as? Vibrator
                } ?: return@runCatching

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = if (light) {
                        VibrationEffect.createOneShot(20L, VibrationEffect.DEFAULT_AMPLITUDE)
                    } else {
                        VibrationEffect.createWaveform(longArrayOf(0, 70, 60, 120, 60, 180), -1)
                    }
                    vibrator.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(if (light) 20L else 220L)
                }
            }
        }
    }

    private fun emitSnack(text: String) {
        viewModelScope.launch {
            _messages.emit(UiMessage.Snack(text))
        }
    }

    private fun computeAnalytics(sessions: List<FocusSession>): AnalyticsSummary {
        val now = System.currentTimeMillis()
        val todayKey = FormatUtils.dayKey(now)
        val dayMs = 86_400_000L
        val weekAgoKey = todayKey - 6L * dayMs

        val secondsByDay = mutableMapOf<Long, Long>()
        val categoryMap = mutableMapOf<String, Triple<Long, Long, Int>>()
        var todaySec = 0L
        var weekSec = 0L
        var totalSec = 0L
        var todayCount = 0

        for (s in sessions) {
            val key = FormatUtils.dayKey(s.endedAt)
            secondsByDay[key] = (secondsByDay[key] ?: 0L) + s.durationSeconds
            totalSec += s.durationSeconds
            if (key == todayKey) {
                todaySec += s.durationSeconds
                todayCount++
            }
            if (key >= weekAgoKey) {
                weekSec += s.durationSeconds
            }
            val existing = categoryMap[s.categoryName]
            if (existing == null) {
                categoryMap[s.categoryName] = Triple(s.categoryColorHex, s.durationSeconds, 1)
            } else {
                categoryMap[s.categoryName] = Triple(existing.first, existing.second + s.durationSeconds, existing.third + 1)
            }
        }

        val cal = Calendar.getInstance()
        val dailyBars = (6 downTo 0).map { offset ->
            val dayStart = todayKey - offset * dayMs
            cal.timeInMillis = dayStart
            DailyBarStat(
                dayKey = dayStart,
                labelAr = FormatUtils.arabicDayInitial(cal.get(Calendar.DAY_OF_WEEK)),
                dayMonth = FormatUtils.formatDayMonth(dayStart),
                minutes = ((secondsByDay[dayStart] ?: 0L) / 60L).toInt(),
            )
        }

        val heatmap = (69 downTo 0).map { offset ->
            val dayStart = todayKey - offset * dayMs
            dayStart to ((secondsByDay[dayStart] ?: 0L) / 60L).toInt()
        }

        var streak = 0
        var checkDay = if ((secondsByDay[todayKey] ?: 0L) > 0L) todayKey else todayKey - dayMs
        while ((secondsByDay[checkDay] ?: 0L) > 0L) {
            streak++
            checkDay -= dayMs
        }

        var best = 0
        val sortedDays = secondsByDay.keys.sorted()
        var running = 0
        var prevDay: Long? = null
        for (d in sortedDays) {
            if (prevDay != null && d - prevDay in (dayMs - 3_600_000L)..(dayMs + 3_600_000L)) {
                running++
            } else {
                running = 1
            }
            if (running > best) best = running
            prevDay = d
        }

        val catStats = categoryMap.entries
            .sortedByDescending { it.value.second }
            .map { (name, triple) ->
                CategoryStat(
                    name = name,
                    colorHex = triple.first,
                    totalSeconds = triple.second,
                    sessionsCount = triple.third,
                    ratio = if (totalSec > 0L) triple.second.toFloat() / totalSec.toFloat() else 0f,
                )
            }

        return AnalyticsSummary(
            todaySeconds = todaySec,
            weekSeconds = weekSec,
            totalSeconds = totalSec,
            totalSessions = sessions.size,
            completedSessionsToday = todayCount,
            currentStreakDays = streak,
            bestStreakDays = best,
            dailyBars = dailyBars,
            heatmapDays = heatmap,
            categoryStats = catStats,
        )
    }

    override fun onCleared() {
        super.onCleared()
        if (_timerState.value.hasStarted) {
            persistSnapshot()
        }
        stopTicker()
        audioEngine.release()
    }
}
