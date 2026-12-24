package com.example.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TimerExternalCommand {
    TOGGLE_PAUSE_RESUME,
    SKIP_PHASE,
    STOP_RESET,
    START_QUICK_FOCUS,
}

data class LiveWidgetState(
    val isRunning: Boolean = false,
    val phaseLabel: String = "جاهز للتركيز",
    val timeText: String = "25:00",
    val todayMinutes: Int = 0,
)

/**
 * Lightweight in-process bridge syncing Foreground Service, Quick Settings Tile,
 * Home Screen Widget, and active MainViewModel cleanly with zero memory leaks.
 */
object TimerCommandBus {
    private val _commands = MutableSharedFlow<TimerExternalCommand>(extraBufferCapacity = 8)
    val commands = _commands.asSharedFlow()

    private val _liveState = MutableStateFlow(LiveWidgetState())
    val liveState = _liveState.asStateFlow()

    fun dispatch(command: TimerExternalCommand) {
        _commands.tryEmit(command)
    }

    fun updateLiveState(state: LiveWidgetState) {
        _liveState.value = state
    }
}
