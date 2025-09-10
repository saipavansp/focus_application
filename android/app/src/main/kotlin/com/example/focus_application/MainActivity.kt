package com.example.focus_application

import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import android.app.usage.UsageStatsManager
import android.app.usage.UsageStats
import android.content.Context
import android.content.pm.PackageManager
import android.app.AlarmManager
import android.content.Intent
import android.os.SystemClock
import android.os.Build
import android.provider.Settings
import android.Manifest
import android.app.AppOpsManager
import android.app.NotificationManager
import androidx.core.app.NotificationManagerCompat
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Base64
import java.io.ByteArrayOutputStream

class MainActivity: FlutterActivity() {
    private val channelName = "com.discipline.os/lock"

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, channelName).setMethodCallHandler { call, result ->
            when (call.method) {
                "requestPermissions" -> {
                    // Open Accessibility and Usage Access settings; request notifications on T+
                    try {
                        val acc = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        acc.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(acc)
                    } catch (_: Exception) {}
                    try {
                        val usage = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                        usage.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(usage)
                    } catch (_: Exception) {}
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        try {
                            val exact = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                            exact.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            startActivity(exact)
                        } catch (_: Exception) {}
                    }
                    if (Build.VERSION.SDK_INT >= 33) {
                        try {
                            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
                        } catch (_: Exception) {}
                    }
                    try {
                        startService(Intent(this, GuardService::class.java))
                    } catch (_: Exception) {}
                    result.success(true)
                }
                "getDeviceInfo" -> {
                    val info = mapOf(
                        "platform" to "android",
                        "brand" to Build.BRAND,
                        "manufacturer" to Build.MANUFACTURER,
                        "model" to Build.MODEL,
                        "sdkInt" to Build.VERSION.SDK_INT
                    )
                    result.success(info)
                }
                "getPermissionsStatus" -> {
                    val status = mapOf(
                        "accessibilityEnabled" to isAccessibilityEnabled(),
                        "usageAccessGranted" to hasUsageAccess(),
                        "exactAlarmsGranted" to hasExactAlarmsPermission(),
                        "notificationsEnabled" to notificationsEnabled()
                    )
                    result.success(status)
                }
                "openPermission" -> {
                    val args = call.arguments as? Map<*, *>
                    val type = args?.get("type") as? String ?: ""
                    try {
                        when (type) {
                            "accessibility" -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            "usage" -> startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            "exact_alarm" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            "notifications" -> {
                                if (Build.VERSION.SDK_INT >= 33) {
                                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1002)
                                } else {
                                    val intent = Intent()
                                    intent.action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    intent.putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                                    startActivity(intent)
                                }
                            }
                            "miui_autostart" -> {
                                if (!(tryStart("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
                                            || tryStart("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity"))) {
                                    result.success(false); return@setMethodCallHandler
                                }
                            }
                            "miui_battery" -> {
                                if (!(tryStart("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")
                                            || tryStart("com.miui.securitycenter", "com.miui.powercenter.PowerSettings"))) {
                                    result.success(false); return@setMethodCallHandler
                                }
                            }
                            "miui_popups" -> {
                                if (!(tryStart("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                                            || tryStart("com.miui.securitycenter", "com.miui.appmanager.AppManagerMainActivity"))) {
                                    result.success(false); return@setMethodCallHandler
                                }
                            }
                        }
                        result.success(true)
                    } catch (e: Exception) {
                        result.success(false)
                    }
                }
                "setGuardedApps" -> {
                    val list = call.arguments as? List<*>
                    val pkgs = list?.filterIsInstance<String>() ?: emptyList()
                    GuardedAppsStore.setAll(this, pkgs)
                    result.success(null)
                }
                "liftForMinutes" -> {
                    val args = call.arguments as? Map<*, *>
                    val id = args?.get("id") as? String ?: ""
                    val minutes = (args?.get("minutes") as? Int) ?: 15
                    val store = WhitelistStore(this)
                    val expiry = System.currentTimeMillis() + minutes * 60 * 1000
                    store.setExpiry(id, expiry.toLong())
                    result.success(null)
                }
                "isPlatformReady" -> {
                    val ready = isAccessibilityEnabled() && hasUsageAccess() && hasExactAlarmsPermission() && notificationsEnabled()
                    result.success(ready)
                }
                "getScreenTime" -> {
                    val pkg = call.arguments as? String ?: ""
                    val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                    val end = System.currentTimeMillis()
                    val start = end - 24L * 60L * 60L * 1000L
                    val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                    val total = stats?.filter { it.packageName == pkg }?.sumOf { it.totalTimeInForeground } ?: 0L
                    result.success(total)
                }
                "listInstalledApps" -> {
                    val pm = this.packageManager
                    val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
                        .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
                        .map { appInfo ->
                            val label = pm.getApplicationLabel(appInfo).toString()
                            val iconDrawable = pm.getApplicationIcon(appInfo)
                            val iconB64 = drawableToBase64(iconDrawable)
                            mapOf(
                                "platformId" to appInfo.packageName,
                                "label" to label,
                                "icon" to iconB64
                            )
                        }
                    result.success(apps)
                }
                "scheduleSession" -> {
                    val args = call.arguments as? Map<*, *>
                    val id = args?.get("id") as? String ?: ""
                    val minutes = (args?.get("minutes") as? Int) ?: 5
                    val reminder = args?.get("reminder") as? String ?: ""
                    // Save whitelist expiry
                    val store = WhitelistStore(this)
                    val expiry = System.currentTimeMillis() + minutes * 60 * 1000
                    store.setExpiry(id, expiry)
                    // Schedule alarm
                    val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    val intent = Intent(this, ReminderReceiver::class.java)
                    intent.putExtra("pkg", id)
                    intent.putExtra("reminder", reminder)
                    val pi = android.app.PendingIntent.getBroadcast(
                        this, id.hashCode(), intent, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                    )
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, expiry, pi)
                    result.success(null)
                }
                "setDailyLimit" -> {
                    val args = call.arguments as? Map<*, *>
                    val id = args?.get("id") as? String ?: ""
                    val minutes = (args?.get("minutes") as? Int) ?: 0
                    QuotaStore(this).setDailyLimit(id, minutes)
                    result.success(null)
                }
                "getDailyRemaining" -> {
                    val id = call.arguments as? String ?: ""
                    val rem = QuotaStore(this).getRemaining(id)
                    result.success(rem)
                }
                "addUsage" -> {
                    val args = call.arguments as? Map<*, *>
                    val id = args?.get("id") as? String ?: ""
                    val minutes = (args?.get("minutes") as? Int) ?: 0
                    QuotaStore(this).addUsage(id, minutes)
                    result.success(null)
                }
                "getWhitelistExpiry" -> {
                    val id = call.arguments as? String ?: ""
                    val store = WhitelistStore(this)
                    result.success(store.getExpiry(id))
                }
                "cancelSession" -> {
                    val id = call.arguments as? String ?: ""
                    val store = WhitelistStore(this)
                    store.setExpiry(id, 0)
                    result.success(null)
                }
                "snoozeSession" -> {
                    val args = call.arguments as? Map<*, *>
                    val id = args?.get("id") as? String ?: ""
                    val minutes = (args?.get("minutes") as? Int) ?: 5
                    val reminder = args?.get("reminder") as? String ?: "Time is up"
                    val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    val intent = Intent(this, ReminderReceiver::class.java)
                    intent.putExtra("pkg", id)
                    intent.putExtra("reminder", reminder)
                    val pi = android.app.PendingIntent.getBroadcast(
                        this, id.hashCode(), intent, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                    )
                    val whenAt = System.currentTimeMillis() + minutes * 60 * 1000
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenAt, pi)
                    result.success(null)
                }
                else -> result.notImplemented()
            }
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        return try {
            val accEnabled = Settings.Secure.getInt(contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0) == 1
            val listStr = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
            val entries = listStr.split(":").map { it.trim().lowercase() }
            val expected = ComponentName(packageName, "com.discipline.os.MyAccessibilityService").flattenToString().lowercase()
            val found = entries.any { it == expected || it.endsWith("/com.discipline.os.myaccessibilityservice") }
            accEnabled && found
        } catch (e: Exception) { false }
    }

    private fun hasUsageAccess(): Boolean {
        return try {
            val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName)
            if (mode == AppOpsManager.MODE_ALLOWED) return true
            // Fallback: try querying usage stats (some OEMs return DEFAULT)
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = System.currentTimeMillis()
            val start = end - 60_000L
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            (stats != null && stats.isNotEmpty())
        } catch (e: Exception) { false }
    }

    private fun hasExactAlarmsPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else true
    }

    private fun notificationsEnabled(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= 33) {
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                NotificationManagerCompat.from(this).areNotificationsEnabled()
            }
        } catch (e: Exception) { true }
    }

    private fun drawableToBase64(d: Drawable): String {
        val bmp = when (d) {
            is BitmapDrawable -> d.bitmap
            else -> {
                val width = if (d.intrinsicWidth > 0) d.intrinsicWidth else 96
                val height = if (d.intrinsicHeight > 0) d.intrinsicHeight else 96
                val b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val c = Canvas(b)
                d.setBounds(0, 0, c.width, c.height)
                d.draw(c)
                b
            }
        }
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    private fun tryStart(pkg: String, cls: String): Boolean {
        return try {
            val intent = Intent().setComponent(ComponentName(pkg, cls)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }
}
