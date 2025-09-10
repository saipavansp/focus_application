package com.discipline.os

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import io.flutter.embedding.android.FlutterActivity
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.example.focus_application.R

class LockActivity : Activity() {
    private var gateLaunched = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Show session duration picker and reminder text
        val pkg = intent?.getStringExtra("pkg") ?: ""
        val quota = com.example.focus_application.QuotaStore(this)
        val remaining = quota.getRemaining(pkg)
        if (remaining <= 0) {
            android.app.AlertDialog.Builder(this)
                .setTitle("Daily limit reached")
                .setMessage("Come back tomorrow.")
                .setPositiveButton("OK") { _, _ -> finish() }
                .setCancelable(false)
                .show()
            return
        }
        val baseOptions = intArrayOf(1, 5, 10, 15)
        val values = baseOptions.filter { it <= remaining }.toIntArray()

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(48, 96, 48, 48)
        container.gravity = Gravity.CENTER

        val title = TextView(this)
        title.text = "$pkg is locked"
        title.textSize = 24f

        val subtitle = TextView(this)
        subtitle.text = "Choose session length"
        subtitle.textSize = 16f

        val input = EditText(this)
        input.hint = "Reminder text (optional)"

        container.addView(title)
        container.addView(subtitle)
        container.addView(input)

        fun startMinutes(minutes: Int) {
            val reminder = input.text?.toString() ?: "Time is up"
            val store = com.example.focus_application.WhitelistStore(this)
            val expiry = System.currentTimeMillis() + minutes * 60 * 1000
            store.setExpiry(pkg, expiry)
            com.example.focus_application.SessionStore(this).setStart(pkg, System.currentTimeMillis())
            val am = getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
            val intent = android.content.Intent(this, com.example.focus_application.ReminderReceiver::class.java)
            intent.putExtra("pkg", pkg)
            intent.putExtra("reminder", reminder)
            val pi = android.app.PendingIntent.getBroadcast(
                this, pkg.hashCode(), intent, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, expiry, pi)
            // Schedule 1-minute remaining warning if applicable
            if (minutes >= 2) {
                val warnIntent = android.content.Intent(this, com.example.focus_application.ReminderReceiver::class.java)
                warnIntent.putExtra("pkg", pkg)
                warnIntent.putExtra("reminder", "Wrap up this session.")
                warnIntent.putExtra("warn", true)
                val warnPi = android.app.PendingIntent.getBroadcast(
                    this, pkg.hashCode() + 1, warnIntent, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                )
                val warnAt = System.currentTimeMillis() + (minutes - 1) * 60 * 1000
                am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, warnAt, warnPi)
            }
            com.example.focus_application.QuotaStore(this).addUsage(pkg, minutes)
            finish()
        }

        values.forEach { mins ->
            val btn = Button(this)
            btn.text = "$mins min"
            btn.setOnClickListener { startMinutes(mins) }
            container.addView(btn)
        }

        setContentView(container)
    }

    override fun onResume() {
        super.onResume()
        // If still not whitelisted, ensure gate is showing; else close
        val pkg = intent?.getStringExtra("pkg") ?: return
        val wl = com.example.focus_application.WhitelistStore(this)
        val now = System.currentTimeMillis()
        val expiry = wl.getExpiry(pkg)
        if (expiry > now) {
            finish()
        } else {
            maybeLaunchGate()
            // recheck periodically
            handler.postDelayed({ onResume() }, 500)
        }
    }

    private fun maybeLaunchGate() { /* unused in session flow */ }

    override fun onBackPressed() {
        // Block back to prevent bypass
    }
}
