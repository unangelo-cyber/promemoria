package com.example.promemoria

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val now = System.currentTimeMillis()
        Store.all(c).forEach {
            // se scaduto durante lo spegnimento, ripresenta subito
            Scheduler.schedule(c, it.copy(time = maxOf(it.time, now + 5_000)))
        }
        CalendarSync.scheduleRepeating(c)
        CalendarSync.sync(c)
    }
}
