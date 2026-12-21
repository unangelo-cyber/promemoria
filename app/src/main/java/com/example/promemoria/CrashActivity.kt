package com.example.promemoria

import android.app.Activity
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView

class CrashActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val tv = TextView(this).apply {
            text = "ERRORE (fai uno screenshot):\n\n" + intent.getStringExtra("trace")
            textSize = 11f
            setTextIsSelectable(true)
            setPadding(24, 80, 24, 24)
        }
        setContentView(ScrollView(this).apply { addView(tv) })
    }
}
