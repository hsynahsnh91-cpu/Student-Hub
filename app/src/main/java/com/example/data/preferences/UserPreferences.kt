package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "student_hub_prefs")

data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dailyGoalMinutes: Int = 120,
    val autoStartBreak: Boolean = false,
    val autoStartNextFocus: Boolean = false,
    val keepScreenOn: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val strictFocusAlert: Boolean = false,
    val hideSecondsInFocus: Boolean = false,
    val autoDndEnabled: Boolean = false,
    val flowBreakDivisor: Int = 5, // Earned break = elapsed / divisor (3, 4, 5, 6)
    val ambientVolume: Float = 0.45f,
    val pomodoroFocusMinutes: Int = 25,
    val pomodoroShortBreakMinutes: Int = 5,
    val pomodoroLongBreakMinutes: Int = 15,
    val pomodoroCycles: Int = 4,
    val intervalPrepareSeconds: Int = 5,
    val intervalWorkSeconds: Int = 45,
    val intervalRestSeconds: Int = 15,
    val intervalRounds: Int = 8,
    val lastCountdownSeconds: Int = 1500, // 25m
    val lastTimerMode: String = "POMODORO",
    val lastCategoryName: String = "الدراسة",
    val lastCategoryColorHex: Long = 0xFF0F6B5B,
)

data class PersistedTimerSnapshot(
    val active: Boolean,
    val mode: String,
    val phase: String,
    val isRunning: Boolean,
    val hasStarted: Boolean,
    val targetMillis: Long,
    val baseElapsedMillis: Long,
    val savedAtWallMillis: Long,
    val sessionStartWallMillis: Long,
    val currentRound: Int,
    val totalRounds: Int,
    val isFlowBreakPhase: Boolean,
    val flowEarnedBreakMillis: Long,
    val taskId: Long?,
    val taskTitle: String?,
    val categoryName: String,
    val categoryColorHex: Long,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val AUTO_START_BREAK = booleanPreferencesKey("auto_start_break")
        val AUTO_START_NEXT_FOCUS = booleanPreferencesKey("auto_start_next_focus")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val STRICT_FOCUS_ALERT = booleanPreferencesKey("strict_focus_alert")
        val HIDE_SECONDS_IN_FOCUS = booleanPreferencesKey("hide_seconds_in_focus")
        val AUTO_DND_ENABLED = booleanPreferencesKey("auto_dnd_enabled")
        val FLOW_BREAK_DIVISOR = intPreferencesKey("flow_break_divisor")
        val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
        val POMO_FOCUS = intPreferencesKey("pomo_focus")
        val POMO_SHORT = intPreferencesKey("pomo_short")
        val POMO_LONG = intPreferencesKey("pomo_long")
        val POMO_CYCLES = intPreferencesKey("pomo_cycles")
        val INT_PREPARE = intPreferencesKey("int_prepare")
        val INT_WORK = intPreferencesKey("int_work")
        val INT_REST = intPreferencesKey("int_rest")
        val INT_ROUNDS = intPreferencesKey("int_rounds")
        val LAST_COUNTDOWN = intPreferencesKey("last_countdown")
        val LAST_MODE = stringPreferencesKey("last_mode")
        val LAST_CATEGORY_NAME = stringPreferencesKey("last_category_name")
        val LAST_CATEGORY_COLOR = longPreferencesKey("last_category_color")

        // Timer Recovery Snapshot
        val SNAP_ACTIVE = booleanPreferencesKey("snap_active")
        val SNAP_MODE = stringPreferencesKey("snap_mode")
        val SNAP_PHASE = stringPreferencesKey("snap_phase")
        val SNAP_RUNNING = booleanPreferencesKey("snap_running")
        val SNAP_STARTED = booleanPreferencesKey("snap_started")
        val SNAP_TARGET = longPreferencesKey("snap_target")
        val SNAP_ELAPSED = longPreferencesKey("snap_elapsed")
        val SNAP_SAVED_AT = longPreferencesKey("snap_saved_at")
        val SNAP_SESSION_START = longPreferencesKey("snap_session_start")
        val SNAP_ROUND = intPreferencesKey("snap_round")
        val SNAP_TOTAL_ROUNDS = intPreferencesKey("snap_total_rounds")
        val SNAP_FLOW_BREAK = booleanPreferencesKey("snap_flow_break")
        val SNAP_FLOW_EARNED = longPreferencesKey("snap_flow_earned")
        val SNAP_TASK_ID = longPreferencesKey("snap_task_id")
        val SNAP_TASK_TITLE = stringPreferencesKey("snap_task_title")
        val SNAP_CAT_NAME = stringPreferencesKey("snap_cat_name")
        val SNAP_CAT_COLOR = longPreferencesKey("snap_cat_color")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name
        val themeMode = runCatching { AppThemeMode.valueOf(themeStr) }.getOrDefault(AppThemeMode.SYSTEM)
        UserSettings(
            themeMode = themeMode,
            dailyGoalMinutes = (prefs[Keys.DAILY_GOAL_MINUTES] ?: 120).coerceIn(15, 720),
            autoStartBreak = prefs[Keys.AUTO_START_BREAK] ?: false,
            autoStartNextFocus = prefs[Keys.AUTO_START_NEXT_FOCUS] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            strictFocusAlert = prefs[Keys.STRICT_FOCUS_ALERT] ?: false,
            hideSecondsInFocus = prefs[Keys.HIDE_SECONDS_IN_FOCUS] ?: false,
            autoDndEnabled = prefs[Keys.AUTO_DND_ENABLED] ?: false,
            flowBreakDivisor = (prefs[Keys.FLOW_BREAK_DIVISOR] ?: 5).coerceIn(3, 6),
            ambientVolume = (prefs[Keys.AMBIENT_VOLUME] ?: 0.45f).coerceIn(0.05f, 1.0f),
            pomodoroFocusMinutes = (prefs[Keys.POMO_FOCUS] ?: 25).coerceIn(1, 180),
            pomodoroShortBreakMinutes = (prefs[Keys.POMO_SHORT] ?: 5).coerceIn(1, 60),
            pomodoroLongBreakMinutes = (prefs[Keys.POMO_LONG] ?: 15).coerceIn(1, 90),
            pomodoroCycles = (prefs[Keys.POMO_CYCLES] ?: 4).coerceIn(2, 12),
            intervalPrepareSeconds = (prefs[Keys.INT_PREPARE] ?: 5).coerceIn(0, 60),
            intervalWorkSeconds = (prefs[Keys.INT_WORK] ?: 45).coerceIn(5, 3600),
            intervalRestSeconds = (prefs[Keys.INT_REST] ?: 15).coerceIn(5, 1800),
            intervalRounds = (prefs[Keys.INT_ROUNDS] ?: 8).coerceIn(1, 50),
            lastCountdownSeconds = (prefs[Keys.LAST_COUNTDOWN] ?: 1500).coerceIn(10, 86400),
            lastTimerMode = prefs[Keys.LAST_MODE] ?: "POMODORO",
            lastCategoryName = prefs[Keys.LAST_CATEGORY_NAME] ?: "الدراسة",
            lastCategoryColorHex = prefs[Keys.LAST_CATEGORY_COLOR] ?: 0xFF0F6B5B,
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setDailyGoalMinutes(minutes: Int) = context.dataStore.edit { it[Keys.DAILY_GOAL_MINUTES] = minutes.coerceIn(15, 720) }
    suspend fun setAutoStartBreak(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_START_BREAK] = enabled }
    suspend fun setAutoStartNextFocus(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_START_NEXT_FOCUS] = enabled }
    suspend fun setKeepScreenOn(enabled: Boolean) = context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    suspend fun setSoundEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    suspend fun setHapticEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    suspend fun setNotificationsEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    suspend fun setStrictFocusAlert(enabled: Boolean) = context.dataStore.edit { it[Keys.STRICT_FOCUS_ALERT] = enabled }
    suspend fun setHideSecondsInFocus(enabled: Boolean) = context.dataStore.edit { it[Keys.HIDE_SECONDS_IN_FOCUS] = enabled }
    suspend fun setAutoDndEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_DND_ENABLED] = enabled }
    suspend fun setFlowBreakDivisor(divisor: Int) = context.dataStore.edit { it[Keys.FLOW_BREAK_DIVISOR] = divisor.coerceIn(3, 6) }
    suspend fun setAmbientVolume(volume: Float) = context.dataStore.edit { it[Keys.AMBIENT_VOLUME] = volume.coerceIn(0.05f, 1.0f) }

    suspend fun saveLastMode(mode: String) = context.dataStore.edit { it[Keys.LAST_MODE] = mode }
    suspend fun saveLastCategory(name: String, colorHex: Long) = context.dataStore.edit {
        it[Keys.LAST_CATEGORY_NAME] = name
        it[Keys.LAST_CATEGORY_COLOR] = colorHex
    }

    suspend fun savePomodoroConfig(focus: Int, shortBreak: Int, longBreak: Int, cycles: Int) =
        context.dataStore.edit {
            it[Keys.POMO_FOCUS] = focus.coerceIn(1, 180)
            it[Keys.POMO_SHORT] = shortBreak.coerceIn(1, 60)
            it[Keys.POMO_LONG] = longBreak.coerceIn(1, 90)
            it[Keys.POMO_CYCLES] = cycles.coerceIn(2, 12)
        }

    suspend fun saveIntervalConfig(prepare: Int, work: Int, rest: Int, rounds: Int) =
        context.dataStore.edit {
            it[Keys.INT_PREPARE] = prepare.coerceIn(0, 60)
            it[Keys.INT_WORK] = work.coerceIn(5, 3600)
            it[Keys.INT_REST] = rest.coerceIn(5, 1800)
            it[Keys.INT_ROUNDS] = rounds.coerceIn(1, 50)
        }

    suspend fun saveLastCountdownSeconds(seconds: Int) = context.dataStore.edit {
        it[Keys.LAST_COUNTDOWN] = seconds.coerceIn(10, 86400)
    }

    suspend fun saveTimerSnapshot(snap: PersistedTimerSnapshot) = context.dataStore.edit {
        it[Keys.SNAP_ACTIVE] = snap.active
        it[Keys.SNAP_MODE] = snap.mode
        it[Keys.SNAP_PHASE] = snap.phase
        it[Keys.SNAP_RUNNING] = snap.isRunning
        it[Keys.SNAP_STARTED] = snap.hasStarted
        it[Keys.SNAP_TARGET] = snap.targetMillis
        it[Keys.SNAP_ELAPSED] = snap.baseElapsedMillis
        it[Keys.SNAP_SAVED_AT] = snap.savedAtWallMillis
        it[Keys.SNAP_SESSION_START] = snap.sessionStartWallMillis
        it[Keys.SNAP_ROUND] = snap.currentRound
        it[Keys.SNAP_TOTAL_ROUNDS] = snap.totalRounds
        it[Keys.SNAP_FLOW_BREAK] = snap.isFlowBreakPhase
        it[Keys.SNAP_FLOW_EARNED] = snap.flowEarnedBreakMillis
        if (snap.taskId != null) it[Keys.SNAP_TASK_ID] = snap.taskId else it.remove(Keys.SNAP_TASK_ID)
        if (snap.taskTitle != null) it[Keys.SNAP_TASK_TITLE] = snap.taskTitle else it.remove(Keys.SNAP_TASK_TITLE)
        it[Keys.SNAP_CAT_NAME] = snap.categoryName
        it[Keys.SNAP_CAT_COLOR] = snap.categoryColorHex
    }

    suspend fun loadTimerSnapshot(): PersistedTimerSnapshot? {
        val prefs = context.dataStore.data.first()
        if (prefs[Keys.SNAP_ACTIVE] != true) return null
        return PersistedTimerSnapshot(
            active = true,
            mode = prefs[Keys.SNAP_MODE] ?: return null,
            phase = prefs[Keys.SNAP_PHASE] ?: return null,
            isRunning = prefs[Keys.SNAP_RUNNING] ?: false,
            hasStarted = prefs[Keys.SNAP_STARTED] ?: false,
            targetMillis = prefs[Keys.SNAP_TARGET] ?: 0L,
            baseElapsedMillis = prefs[Keys.SNAP_ELAPSED] ?: 0L,
            savedAtWallMillis = prefs[Keys.SNAP_SAVED_AT] ?: System.currentTimeMillis(),
            sessionStartWallMillis = prefs[Keys.SNAP_SESSION_START] ?: System.currentTimeMillis(),
            currentRound = prefs[Keys.SNAP_ROUND] ?: 1,
            totalRounds = prefs[Keys.SNAP_TOTAL_ROUNDS] ?: 4,
            isFlowBreakPhase = prefs[Keys.SNAP_FLOW_BREAK] ?: false,
            flowEarnedBreakMillis = prefs[Keys.SNAP_FLOW_EARNED] ?: 0L,
            taskId = prefs[Keys.SNAP_TASK_ID],
            taskTitle = prefs[Keys.SNAP_TASK_TITLE],
            categoryName = prefs[Keys.SNAP_CAT_NAME] ?: "الدراسة",
            categoryColorHex = prefs[Keys.SNAP_CAT_COLOR] ?: 0xFF0F6B5B,
        )
    }

    suspend fun clearTimerSnapshot() = context.dataStore.edit {
        it[Keys.SNAP_ACTIVE] = false
        it.remove(Keys.SNAP_TASK_ID)
        it.remove(Keys.SNAP_TASK_TITLE)
    }

    suspend fun clearAll() = context.dataStore.edit { it.clear() }
}
