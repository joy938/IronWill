package com.joy.ironwill

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class IronWillWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context)
    }

    companion object {
        fun updateAll(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, IronWillWidgetProvider::class.java))
                if (ids == null || ids.isEmpty()) return

                val days = WillStore.currentDays(context)
                val rank = WillStore.currentRank(days)?.name ?: "Starting..."
                val rv = RemoteViews(context.packageName, R.layout.widget_ironwill)
                rv.setTextViewText(R.id.tvIwWidgetDays, WillStore.formatDaysLabel(days))
                rv.setTextViewText(R.id.tvIwWidgetRank, rank)

                val pi = PendingIntent.getActivity(
                    context, 71, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                rv.setOnClickPendingIntent(R.id.iwWidgetRoot, pi)
                for (id in ids) mgr.updateAppWidget(id, rv)
            } catch (_: Exception) {}
        }
    }
}
