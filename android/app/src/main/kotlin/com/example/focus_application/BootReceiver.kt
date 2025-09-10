package com.example.focus_application

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver: BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Warm guarded apps in memory so the service has it on first event
        GuardedAppsStore.warmup(context)
    }
}


