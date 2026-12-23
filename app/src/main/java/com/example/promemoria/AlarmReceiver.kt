package com.example.promemoria

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getIntExtra("id", -1)
        val r = Store.get(c, id) ?: return
        val nm = c.getSystemService(NotificationManager::class.java)
        // suono gestito dal popup stesso: canale senza suono per evitare il doppione
        nm.createNotificationChannel(
            NotificationChannel("promemoria2", "Promemoria", NotificationManager.IMPORTANCE_HIGH)
                .apply { setSound(null, null) }
        )
        val full = PendingIntent.getActivity(
            c, id,
            Intent(c, ReminderActivity::class.java)
                .putExtra("id", id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(c, "promemoria2")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(r.title)
            .setContentText("Promemoria")
            .setCategory(Notification.CATEGORY_ALARM)
            .setFullScreenIntent(full, true)
            .setContentIntent(full)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
    }
}
