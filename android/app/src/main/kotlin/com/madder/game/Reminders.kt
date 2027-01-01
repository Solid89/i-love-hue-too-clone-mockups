package com.madder.game

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import madder.*

/** Local reminders only: nothing leaves the phone, and nothing is sent unless the player turned them on. */
object Notifier {
    private const val CHANNEL = "reminders"
    private val days = listOf(1, 3, 7)

    fun canPost(c: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun intent(c: Context, afterDays: Int, title: String, body: String): PendingIntent =
        PendingIntent.getBroadcast(
            c, afterDays,
            Intent(c, ReminderReceiver::class.java).putExtra("title", title).putExtra("body", body),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Replaces whatever is waiting with this plan, counted from today, at [hour] in the evening. */
    fun schedule(c: Context, plan: List<PlannedReminder>, hour: Int = 18, today: LocalDate = LocalDate.now()) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (d in days) am.cancel(intent(c, d, "", ""))
        if (plan.isEmpty() || !canPost(c)) return
        for (r in plan) {
            val at = today.plusDays(r.afterDays.toLong()).atTime(LocalTime.of(hour, 0)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            // Inexact on purpose: a reminder a few minutes late is fine, and it needs no special permission.
            am.set(AlarmManager.RTC, at, intent(c, r.afterDays, r.title, r.body))
        }
    }

    fun show(c: Context, title: String, body: String) {
        if (!canPost(c)) return
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title).setContentText(body)
            .setContentIntent(open).setAutoCancel(true).build()
        nm.notify(title.hashCode(), n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Notifier.show(c, i.getStringExtra("title") ?: return, i.getStringExtra("body") ?: "")
    }
}

/** Alarms do not survive a restart, so the plan is made again from the saved file. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED) return
        try {
            val e = Engine()
            val f = File(c.filesDir, "madder.json")
            if (!f.exists()) return
            val today = dayKey()
            val store = e.decodeStore(f.readText(), today)
            val pl = store.players[store.cur] ?: return
            Notifier.schedule(c, e.reminders(pl, today))
        } catch (_: Exception) {}
    }
}
