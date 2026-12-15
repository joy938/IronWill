package com.joy.ironwill

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MilestoneReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!WillStore.isNotifEnabled(context)) return
        val days = WillStore.currentDays(context)
        val rank = WillStore.currentRank(days) ?: return
        if (rank.daysRequired > WillStore.getLastRankNotified(context)) {
            WillStore.setLastRankNotified(context, rank.daysRequired)
            val mgr = context.getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel("iw_rank_ch", "Rank Milestones", NotificationManager.IMPORTANCE_DEFAULT)
            mgr.createNotificationChannel(ch)

            val openPi = PendingIntent.getActivity(
                context, 91, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val n = Notification.Builder(context, "iw_rank_ch")
                .setSmallIcon(android.R.drawable.btn_star_big_on)
                .setContentTitle("New Rank Unlocked: ${rank.name}!")
                .setContentText("You reached ${WillStore.formatDaysLabel(days)} in Iron Will.")
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .build()
            mgr.notify(901, n)
        }
        scheduleNext(context)
    }

    companion object {
        fun scheduleNext(ctx: Context) {
            if (!WillStore.isNotifEnabled(ctx)) return
            val days = WillStore.currentDays(ctx)
            val next = WillStore.nextRank(days) ?: return
            val targetMs = WillStore.getStartMs(ctx) + next.daysRequired * 86400000L
            if (targetMs <= System.currentTimeMillis()) return
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = PendingIntent.getBroadcast(
                ctx, 92, Intent(ctx, MilestoneReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetMs, pi)
        }
    }
}
