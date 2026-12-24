package com.example.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity

/**
 * Android Quick Settings Tile allowing users to start or jump straight into
 * an active Student Hub focus session from the notification shade.
 */
class FocusQuickSettingsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val live = TimerCommandBus.liveState.value
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_QUICK_FOCUS, !live.isRunning)
        }

        if (live.isRunning) {
            TimerCommandBus.dispatch(TimerExternalCommand.TOGGLE_PAUSE_RESUME)
        } else {
            TimerCommandBus.dispatch(TimerExternalCommand.START_QUICK_FOCUS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pi = PendingIntent.getActivity(
                    this,
                    44,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                runCatching { startActivityAndCollapse(pi) }
            } else {
                @Suppress("DEPRECATION")
                runCatching { startActivityAndCollapse(launchIntent) }
            }
        }
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val live = TimerCommandBus.liveState.value
        tile.label = if (live.isRunning) "Student Hub • ${live.timeText}" else "Student Hub"
        tile.state = if (live.isRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (live.isRunning) live.phaseLabel else "ابدأ جلسة تركيز"
        }
        tile.updateTile()
    }
}
