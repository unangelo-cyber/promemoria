package com.example.promemoria

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SyncReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = CalendarSync.sync(c)
}
