package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.service.LiveWidgetState
import com.example.service.TimerCommandBus

class StudentHubWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val state = TimerCommandBus.liveState.value
        appWidgetIds.forEach { appWidgetId ->
            updateWidget(context, appWidgetManager, appWidgetId, state)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context, state: LiveWidgetState) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, StudentHubWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                ids.forEach { id ->
                    updateWidget(context, manager, id, state)
                }
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            state: LiveWidgetState,
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_student_hub)
            views.setTextViewText(R.id.widget_time, state.timeText)
            val statusText = if (state.isRunning) {
                "${state.phaseLabel} • اليوم ${state.todayMinutes} د"
            } else {
                "اليوم ${state.todayMinutes} د • ${state.phaseLabel}"
            }
            views.setTextViewText(R.id.widget_status, statusText)
            views.setTextViewText(R.id.widget_action_btn, if (state.isRunning) "فتح" else "ابدأ")

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                appWidgetId * 2,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val quickStartIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_QUICK_FOCUS, !state.isRunning)
            }
            val startPi = PendingIntent.getActivity(
                context,
                appWidgetId * 2 + 1,
                quickStartIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            views.setOnClickPendingIntent(R.id.widget_root, openPi)
            views.setOnClickPendingIntent(R.id.widget_action_btn, startPi)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
