package com.example.promemoria

import android.content.Context

/** origin = orario originale dell'evento del calendario (0 se creato a mano) */
data class Reminder(val id: Int, val time: Long, val title: String, val origin: Long = 0L)

object Store {
    private fun prefs(c: Context) =
        c.getSharedPreferences("reminders", Context.MODE_PRIVATE)

    fun save(c: Context, r: Reminder) {
        prefs(c).edit().putString("r_${r.id}", "${r.time}|${r.origin}|${r.title}").apply()
    }

    fun remove(c: Context, id: Int) {
        prefs(c).edit().remove("r_$id").apply()
    }

    fun get(c: Context, id: Int): Reminder? {
        val s = prefs(c).getString("r_$id", null) ?: return null
        return parse(id, s)
    }

    fun all(c: Context): List<Reminder> =
        prefs(c).all.mapNotNull { (k, v) ->
            if (!k.startsWith("r_") || v !is String) null
            else parse(k.removePrefix("r_").toInt(), v)
        }.sortedBy { it.time }

    /** Promemoria gia' evaso: la sincronizzazione non lo ricrea piu' */
    fun markDone(c: Context, id: Int) {
        prefs(c).edit().putBoolean("d_$id", true).apply()
    }

    fun isDone(c: Context, id: Int) = prefs(c).getBoolean("d_$id", false)

    private fun parse(id: Int, s: String): Reminder {
        val a = s.indexOf('|')
        val b = s.indexOf('|', a + 1)
        return Reminder(id, s.substring(0, a).toLong(), s.substring(b + 1), s.substring(a + 1, b).toLong())
    }
}
