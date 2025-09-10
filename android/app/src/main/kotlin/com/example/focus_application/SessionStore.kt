package com.example.focus_application

import android.content.Context

class SessionStore(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("discipline_session", Context.MODE_PRIVATE)

    fun setStart(pkg: String, startMs: Long) {
        prefs.edit().putLong("start_$pkg", startMs).apply()
    }

    fun getStart(pkg: String): Long {
        return prefs.getLong("start_$pkg", 0)
    }

    fun clear(pkg: String) {
        prefs.edit().remove("start_$pkg").apply()
    }
}


