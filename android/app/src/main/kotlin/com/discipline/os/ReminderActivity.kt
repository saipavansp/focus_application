package com.discipline.os

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.WindowManager
import android.content.Intent
import com.example.focus_application.WhitelistStore
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import com.example.focus_application.ReminderReceiver

class ReminderActivity: Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(48, 96, 48, 48)
        container.gravity = Gravity.CENTER

        val title = TextView(this)
        title.text = "Time is up"
        title.textSize = 28f

        val msgView = TextView(this)
        val msg = intent?.getStringExtra("reminder") ?: "Stay on track."
        msgView.text = msg
        msgView.textSize = 18f

        val back = Button(this)
        back.text = "Back to Focus"
        back.setOnClickListener {
            startActivity(Intent(this, com.example.focus_application.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finish()
        }

        val snooze = Button(this)
        snooze.text = "Snooze 5 min"
        snooze.setOnClickListener {
            val pkg = intent?.getStringExtra("pkg") ?: ""
            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val i = Intent(this, ReminderReceiver::class.java)
            i.putExtra("pkg", pkg)
            i.putExtra("reminder", msg)
            val pi = PendingIntent.getBroadcast(this, pkg.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val whenAt = System.currentTimeMillis() + 5 * 60 * 1000
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenAt, pi)
            finish()
        }

        container.addView(title)
        container.addView(msgView)
        container.addView(back)
        container.addView(snooze)
        setContentView(container)
    }
}


