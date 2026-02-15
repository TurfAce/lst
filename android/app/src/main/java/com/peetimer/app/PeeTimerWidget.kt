package com.peetimer.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews

class PeeTimerWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_layout)

            // Get last record
            val lastRecord = PeeDataStore.getLastRecord(context)

            if (lastRecord != null) {
                val elapsed = System.currentTimeMillis() - lastRecord
                val hours = elapsed / 3600000.0
                views.setTextViewText(R.id.widget_elapsed_time, PeeDataStore.formatElapsed(elapsed))

                // Red color if > 8 hours
                if (hours >= 8) {
                    views.setTextColor(R.id.widget_elapsed_time, Color.parseColor("#e85d5d"))
                } else {
                    views.setTextColor(R.id.widget_elapsed_time, Color.parseColor("#ffd073"))
                }

                // Format last record time
                val cal = java.util.Calendar.getInstance()
                cal.timeInMillis = lastRecord
                val timeStr = String.format(
                    "%d/%d %02d:%02d",
                    cal.get(java.util.Calendar.MONTH) + 1,
                    cal.get(java.util.Calendar.DAY_OF_MONTH),
                    cal.get(java.util.Calendar.HOUR_OF_DAY),
                    cal.get(java.util.Calendar.MINUTE)
                )
                views.setTextViewText(R.id.widget_last_time, "最終: $timeStr")
            } else {
                views.setTextViewText(R.id.widget_elapsed_time, "--")
                views.setTextColor(R.id.widget_elapsed_time, Color.parseColor("#6e6578"))
                views.setTextViewText(R.id.widget_last_time, "記録なし")
            }

            // Record button intent
            val recordIntent = Intent(context, PeeRecordReceiver::class.java).apply {
                action = "com.peetimer.app.ACTION_RECORD_PEE"
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, 0, recordIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_record_btn, pendingIntent)

            // Open app on tap anywhere else
            val openAppIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context, 1, openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_container, openPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, PeeTimerWidget::class.java)
            )
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }
    }
}
