package com.discipline.os

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.content.Intent
import android.provider.Settings
import android.app.usage.UsageStatsManager
import android.app.usage.UsageEvents
import android.os.Build
import android.content.Context
import android.content.pm.PackageManager
import android.view.KeyEvent
import android.content.Intent

class MyAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val pm: PackageManager = applicationContext.packageManager
        try {
            pm.getApplicationInfo(pkg, 0)
        } catch (e: Exception) {
            return
        }
        val now = System.currentTimeMillis()
        val wl = com.example.focus_application.WhitelistStore(this)
        val expiry = wl.getExpiry(pkg)
        val guarded = com.example.focus_application.GuardedAppsStore.isGuarded(this, pkg)
        if (guarded && (expiry <= now)) {
            val i = Intent(this, LockActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            i.putExtra("pkg", pkg)
            startActivity(i)
        }
    }

    override fun onInterrupt() {}

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        // Re-check guarded state on back/home
        if (event?.keyCode == KeyEvent.KEYCODE_BACK || event?.keyCode == KeyEvent.KEYCODE_HOME) {
            // No-op; LockActivity will reopen if still guarded
        }
        return super.onKeyEvent(event)
    }
}
