package com.discipline.os

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.app.AlertDialog
import com.example.focus_application.WhitelistStore
import com.example.focus_application.ReminderReceiver
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

class LockActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = intent?.getStringExtra("pkg") ?: ""
        val options = arrayOf("5 minutes", "10 minutes", "15 minutes", "20 minutes")
        val values = intArrayOf(5, 10, 15, 20)
        var sel = 0
        val input = android.widget.EditText(this)
        input.hint = "Reminder text"
        AlertDialog.Builder(this)
            .setTitle("$pkg is locked")
            .setSingleChoiceItems(options, sel) { _, which -> sel = which }
            .setView(input)
            .setPositiveButton("Start") { _, _ ->
                val minutes = values[sel]
                val reminder = input.text?.toString() ?: "Time is up"
                val store = WhitelistStore(this)
                val expiry = System.currentTimeMillis() + minutes * 60 * 1000
                store.setExpiry(pkg, expiry)
                val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val intent = Intent(this, ReminderReceiver::class.java)
                intent.putExtra("pkg", pkg)
                intent.putExtra("reminder", reminder)
                val pi = PendingIntent.getBroadcast(
                    this, pkg.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, expiry, pi)
                finish()
            }
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }

    override fun onResume() {
        super.onResume()
        val pkg = intent?.getStringExtra("pkg") ?: return
        val wl = WhitelistStore(this)
        val now = System.currentTimeMillis()
        val expiry = wl.getExpiry(pkg)
        if (expiry > now) {
            finish()
        } else {
            handler.postDelayed({ onResume() }, 500)
        }
    }

    override fun onBackPressed() {
        // Block back to prevent bypass
    }
}


