package com.example.promemoria

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object Scheduler {
    private fun alarmIntent(c: Context, id: Int) = PendingIntent.getBroadcast(
        c, id, Intent(c, AlarmReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun schedule(c: Context, r: Reminder) {
        Store.save(c, r)
        val am = c.getSystemService(AlarmManager::class.java)
        val show = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        // setAlarmClock e' preciso e non richiede permessi speciali
        try {
            am.setAlarmClock(AlarmManager.AlarmClockInfo(r.time, show), alarmIntent(c, r.id))
        } catch (e: SecurityException) {
            // permesso allarmi esatti negato: ripiego con allarme non esatto
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.time, alarmIntent(c, r.id))
        }
    }

    fun cancel(c: Context, id: Int) {
        c.getSystemService(AlarmManager::class.java).cancel(alarmIntent(c, id))
        Store.remove(c, id)
    }
}
