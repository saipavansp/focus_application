package com.example.focus_application

import android.content.Context
import java.util.Calendar

class QuotaStore(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("discipline_quota", Context.MODE_PRIVATE)

    private fun todayKey(): String {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(y, m, d)
    }

    fun setDailyLimit(pkg: String, minutes: Int) {
        prefs.edit().putInt("limit_$pkg", minutes).apply()
    }

    fun getDailyLimit(pkg: String): Int = prefs.getInt("limit_$pkg", 0)

    private fun getUsedToday(pkg: String): Int {
        val key = "used_${todayKey()}_$pkg"
        return prefs.getInt(key, 0)
    }

    private fun setUsedToday(pkg: String, minutes: Int) {
        val key = "used_${todayKey()}_$pkg"
        prefs.edit().putInt(key, minutes).apply()
    }

    fun addUsage(pkg: String, minutes: Int) {
        val used = getUsedToday(pkg)
        setUsedToday(pkg, used + minutes)
    }

    fun getRemaining(pkg: String): Int {
        val limit = getDailyLimit(pkg)
        val used = getUsedToday(pkg)
        val rem = limit - used
        return if (rem < 0) 0 else rem
    }
}


