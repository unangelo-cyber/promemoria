package com.example.promemoria

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

class MainActivity : Activity() {
    private val cal: Calendar = Calendar.getInstance().apply {
        add(Calendar.HOUR_OF_DAY, 1)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    private lateinit var list: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val perms = mutableListOf(Manifest.permission.READ_CALENDAR)
        if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.POST_NOTIFICATIONS)
        requestPermissions(perms.toTypedArray(), 1)
        CalendarSync.scheduleRepeating(this)

        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }

        val title = EditText(this).apply { hint = "Evento" }
        val dateBtn = Button(this)
        val timeBtn = Button(this)
        fun refresh() {
            dateBtn.text = DateFormat.format("EEE d MMM yyyy", cal)
            timeBtn.text = DateFormat.format("HH:mm", cal)
        }
        refresh()

        dateBtn.setOnClickListener {
            DatePickerDialog(this, { _, y, m, d ->
                cal.set(y, m, d); refresh()
            }, cal[Calendar.YEAR], cal[Calendar.MONTH], cal[Calendar.DAY_OF_MONTH]).show()
        }
        timeBtn.setOnClickListener {
            TimePickerDialog(this, { _, h, mi ->
                cal.set(Calendar.HOUR_OF_DAY, h); cal.set(Calendar.MINUTE, mi); refresh()
            }, cal[Calendar.HOUR_OF_DAY], cal[Calendar.MINUTE], true).show()
        }

        val save = Button(this).apply {
            text = "Salva promemoria"
            setOnClickListener {
                val t = title.text.toString().trim()
                when {
                    t.isEmpty() -> toast("Scrivi il nome dell'evento")
                    cal.timeInMillis <= System.currentTimeMillis() -> toast("Scegli un orario futuro")
                    else -> {
                        val id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
                        Scheduler.schedule(this@MainActivity, Reminder(id, cal.timeInMillis, t))
                        title.setText("")
                        toast("Promemoria impostato")
                        showList()
                    }
                }
            }
        }

        val sync = Button(this).apply {
            text = "Sincronizza con il calendario"
            setOnClickListener { CalendarSync.sync(this@MainActivity); showList() }
        }

        val perm = Button(this).apply {
            text = "Abilita popup a schermo intero"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 34) {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                            Uri.parse("package:$packageName")
                        )
                    )
                } else toast("Gia' attivo su questa versione di Android")
            }
        }

        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(title); root.addView(dateBtn); root.addView(timeBtn)
        root.addView(save); root.addView(sync); root.addView(perm)
        root.addView(TextView(this).apply {
            text = "\nProssimi (tocca per eliminare):"
        })
        root.addView(ScrollView(this).apply { addView(list) })
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        CalendarSync.sync(this)
        showList()
        if (Build.VERSION.SDK_INT >= 34 &&
            !getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
        ) toast("Tocca 'Abilita popup a schermo intero'")
    }

    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
        CalendarSync.sync(this)
        showList()
    }

    private fun showList() {
        list.removeAllViews()
        Store.all(this).forEach { r ->
            val mark = if (r.origin > 0) "\uD83D\uDCC5 " else ""
            list.addView(TextView(this).apply {
                text = "$mark${DateFormat.format("d MMM HH:mm", r.time)}  -  ${r.title}"
                textSize = 16f
                setPadding(0, 16, 0, 16)
                setOnClickListener {
                    Scheduler.cancel(this@MainActivity, r.id)
                    Store.markDone(this@MainActivity, r.id)
                    showList()
                }
            })
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
