package com.discipline.os

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.content.Intent
import android.content.pm.PackageManager
import android.view.KeyEvent
import com.example.focus_application.GuardedAppsStore
import com.example.focus_application.WhitelistStore
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.os.Build
import androidx.core.app.NotificationCompat

class MyAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return

        // Ensure guarded list is loaded after process restarts
        GuardedAppsStore.warmup(this)

        val pkg = event.packageName?.toString() ?: return
        val pm: PackageManager = applicationContext.packageManager
        try { pm.getApplicationInfo(pkg, 0) } catch (_: Exception) { return }

        val now = System.currentTimeMillis()
        val wl = WhitelistStore(this)
        val expiry = wl.getExpiry(pkg)
        val guarded = GuardedAppsStore.isGuarded(this, pkg)
        try {
            val diag = getSharedPreferences("discipline_diag", MODE_PRIVATE).edit()
            diag.putString("last_pkg", pkg)
            diag.putLong("last_ts", now)
            diag.putBoolean("last_guarded", guarded)
            diag.putLong("last_expiry", expiry)
            diag.apply()
        } catch (_: Exception) {}
        if (guarded && (expiry <= now)) {
            // Use full-screen notification to reliably surface the lock UI on OEMs that block background starts
            val channelId = "focus_gate"
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(
                    NotificationChannel(channelId, "Focus Gate", NotificationManager.IMPORTANCE_HIGH)
                )
            }
            val intent = Intent(this, LockActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            intent.putExtra("pkg", pkg)
            val pi = PendingIntent.getActivity(
                this, pkg.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("Focus gate")
                .setContentText("$pkg is locked")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setFullScreenIntent(pi, true)
                .build()
            nm.notify(pkg.hashCode(), notif)
        }
        // If app moved to background while a session was active, stop counting immediately
        if (guarded && (expiry > now)) {
            val top = pkg
            val start = com.example.focus_application.SessionStore(this).getStart(pkg)
            if (start > 0) {
                // If current event indicates this app lost window (content changed from another pkg), clear start
                val currentTop = event.packageName?.toString() ?: ""
                if (currentTop != top) {
                    com.example.focus_application.SessionStore(this).clear(pkg)
                    // Reduce whitelist to now so remaining time isn't counted while in recents
                    com.example.focus_application.WhitelistStore(this).setExpiry(pkg, now)
                }
            }
        }
    }

    override fun onInterrupt() {}

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        return super.onKeyEvent(event)
    }
}


