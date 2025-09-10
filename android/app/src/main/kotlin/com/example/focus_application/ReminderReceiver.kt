package com.example.focus_application

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat

class ReminderReceiver: BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pkg = intent.getStringExtra("pkg") ?: return
        val reminder = intent.getStringExtra("reminder") ?: "Time is up"
        val warn = intent.getBooleanExtra("warn", false)

        // Show a heads-up notification
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "focus_reminders"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(channelId, "Focus Reminders", NotificationManager.IMPORTANCE_HIGH))
        }
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(if (warn) "1 minute remaining" else "Focus reminder")
            .setContentText(reminder)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        nm.notify(pkg.hashCode() + if (warn) 1 else 0, notif)

        // Optionally launch a full-screen activity to block
        val full = Intent(context, com.discipline.os.ReminderActivity::class.java)
        full.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        full.putExtra("pkg", pkg)
        full.putExtra("reminder", reminder)
        if (!warn) context.startActivity(full)

        // Clear whitelist so the app re-locks at end, not for warnings
        if (!warn) {
            val store = WhitelistStore(context)
            store.setExpiry(pkg, 0)
        }
    }
}


