package com.example.promemoria

import android.app.Activity
import android.app.NotificationManager
import android.graphics.Color
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.Bundle
import android.text.format.DateFormat
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class ReminderActivity : Activity() {
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var plays = 0

    /** Suona subito, poi si ripete ogni 8 secondi (max 5 volte) finche' non rispondi. */
    private fun playChime() {
        if (plays >= 5 || isFinishing) return
        plays++
        try {
            player?.release()
            player = MediaPlayer.create(
                this, R.raw.reminder,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
                (getSystemService(AUDIO_SERVICE) as android.media.AudioManager).generateAudioSessionId()
            )
            player?.start()
        } catch (_: Throwable) {
        }
        handler.postDelayed({ playChime() }, 8_000)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        player?.release()
        player = null
        super.onDestroy()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val id = intent.getIntExtra("id", -1)
        val r = Store.get(this, id)
        if (r == null) { finish(); return }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val nm = getSystemService(NotificationManager::class.java)
        val pad = (24 * resources.displayMetrics.density).toInt()

        fun snooze(ms: Long) {
            nm.cancel(id)
            Scheduler.schedule(this, r.copy(time = System.currentTimeMillis() + ms))
            finish()
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(Color.WHITE)
        }
        root.addView(TextView(this).apply {
            text = r.title
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
        })
        root.addView(TextView(this).apply {
            text = DateFormat.format("EEEE d MMMM, HH:mm", r.time)
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, pad / 2, 0, pad)
        })

        fun btn(label: String, action: () -> Unit) = Button(this).apply {
            text = label
            setOnClickListener { action() }
        }

        root.addView(btn("Chiudi (fatto)") {
            nm.cancel(id)
            Store.markDone(this, id)
            Store.remove(this, id)
            finish()
        })
        root.addView(btn("+10 min") { snooze(10 * 60_000L) })
        root.addView(btn("+30 min") { snooze(30 * 60_000L) })
        root.addView(btn("+1 ora") { snooze(60 * 60_000L) })
        root.addView(btn("+1 giorno") { snooze(24 * 60 * 60_000L) })
        setContentView(root)
        playChime()
    }
}
