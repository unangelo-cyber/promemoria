package com.example.promemoria

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract.Instances

object CalendarSync {
    private const val DAYS = 30L

    /** Legge gli eventi dei prossimi 30 giorni e crea un promemoria per ciascuno. */
    fun sync(c: Context) {
        if (c.checkSelfPermission(Manifest.permission.READ_CALENDAR)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val now = System.currentTimeMillis()
        val end = now + DAYS * 86_400_000L
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, now)
            ContentUris.appendId(it, end)
        }.build()

        val seen = HashSet<Int>()
        val cursor = c.contentResolver.query(
            uri,
            arrayOf(Instances.EVENT_ID, Instances.TITLE, Instances.BEGIN, Instances.ALL_DAY),
            null, null, "${Instances.BEGIN} ASC"
        ) ?: return

        cursor.use { cur ->
            while (cur.moveToNext()) {
                if (cur.getInt(3) == 1) continue          // salta eventi "tutto il giorno"
                val begin = cur.getLong(2)
                if (begin <= now) continue
                val id = ("${cur.getLong(0)}:$begin").hashCode() and 0x7fffffff
                seen.add(id)
                if (Store.get(c, id) != null || Store.isDone(c, id)) continue
                val title = cur.getString(1)?.ifBlank { null } ?: "(senza titolo)"
                Scheduler.schedule(c, Reminder(id, begin, title, begin))
            }
        }

        // evento spostato o cancellato nel calendario: elimina il vecchio promemoria
        Store.all(c).filter { it.origin > now && it.id !in seen }
            .forEach { Scheduler.cancel(c, it.id) }
    }

    /** Risincronizza automaticamente ogni 12 ore circa. */
    fun scheduleRepeating(c: Context) {
        val pi = PendingIntent.getBroadcast(
            c, 999_999, Intent(c, SyncReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        c.getSystemService(AlarmManager::class.java).setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + AlarmManager.INTERVAL_HALF_DAY,
            AlarmManager.INTERVAL_HALF_DAY, pi
        )
    }
}
