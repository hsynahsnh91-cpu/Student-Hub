package com.example.util

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Lightweight anti-lag / anti-double-tap guard preventing accidental rapid clicks
 * from queueing redundant animations, database writes, or navigation transitions.
 */
class ClickDebouncer(private val minIntervalMs: Long = 220L) {
    private var lastClickAt: Long = 0L

    fun tryRun(action: () -> Unit) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastClickAt >= minIntervalMs) {
            lastClickAt = now
            action()
        }
    }
}

@Composable
fun rememberDebouncedAction(minIntervalMs: Long = 200L, action: () -> Unit): () -> Unit {
    val debouncer = remember(minIntervalMs) { ClickDebouncer(minIntervalMs) }
    return remember(debouncer, action) {
        { debouncer.tryRun(action) }
    }
}
