package com.example.focus_application

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import android.view.WindowManager

class ReminderActivity: Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        val tv = TextView(this)
        val msg = intent?.getStringExtra("reminder") ?: "Time is up"
        tv.text = msg
        tv.textSize = 24f
        tv.setPadding(32, 32, 32, 32)
        setContentView(tv)
    }
}


