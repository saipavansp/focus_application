package com.example.focus_application

import android.content.Context
import java.util.concurrent.ConcurrentHashMap

object GuardedAppsStore {
    private val guarded = ConcurrentHashMap.newKeySet<String>()
    private const val PREFS = "discipline_guarded"
    private const val KEY = "apps"

    private fun load(ctx: Context) {
        val set = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY, emptySet()) ?: emptySet()
        guarded.clear()
        guarded.addAll(set)
    }

    fun warmup(ctx: Context) { load(ctx) }

    fun setAll(ctx: Context, pkgs: List<String>) {
        guarded.clear()
        guarded.addAll(pkgs)
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY, pkgs.toSet()).apply()
    }

    fun isGuarded(ctx: Context, pkg: String): Boolean {
        if (guarded.isEmpty()) load(ctx)
        return guarded.contains(pkg)
    }
}

class WhitelistStore(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("discipline_whitelist", Context.MODE_PRIVATE)

    fun setExpiry(pkg: String, epochMs: Long) { prefs.edit().putLong(pkg, epochMs).apply() }
    fun getExpiry(pkg: String): Long = prefs.getLong(pkg, 0)
    fun clear(pkg: String) { prefs.edit().remove(pkg).apply() }
}


