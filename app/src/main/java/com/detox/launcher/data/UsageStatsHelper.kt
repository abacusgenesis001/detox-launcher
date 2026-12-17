package com.detox.launcher.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.util.Calendar

data class UsageSummary(
    val screenTimeMinutes: Int,
    val lastAwaySecondsFromEvents: Long,
    val totalAwaySecondsTodayFromEvents: Long
)

object UsageStatsHelper {

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        try {
            val directIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(directIntent)
        } catch (_: Exception) {
            val fallbackIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
        }
    }

    fun getTodayUsageSummary(context: Context): UsageSummary {
        if (!hasUsageStatsPermission(context)) {
            return UsageSummary(0, 0L, 0L)
        }
        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        var totalForegroundMs = 0L
        var lastAwayMs = 0L
        var totalAwayMs = 0L

        try {
            val usageEvents = usageStatsManager.queryEvents(startTime, endTime)
            val event = UsageEvents.Event()
            val activeStarts = mutableMapOf<String, Long>()
            var screenOffStart: Long? = null

            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(event)
                val pkg = event.packageName ?: ""
                val ts = event.timeStamp

                when (event.eventType) {
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        if (pkg.isNotEmpty() && pkg != context.packageName && pkg != "com.android.systemui") {
                            activeStarts[pkg] = ts
                        }
                    }
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        val started = activeStarts.remove(pkg)
                        if (started != null && ts > started) {
                            totalForegroundMs += (ts - started)
                        }
                    }
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                        // Close any open foreground app sessions when screen turns off
                        activeStarts.values.forEach { started ->
                            if (ts > started) totalForegroundMs += (ts - started)
                        }
                        activeStarts.clear()
                        screenOffStart = ts
                    }
                    UsageEvents.Event.SCREEN_INTERACTIVE -> {
                        val offStart = screenOffStart
                        if (offStart != null && ts > offStart) {
                            val awayDur = ts - offStart
                            lastAwayMs = awayDur
                            totalAwayMs += awayDur
                        }
                        screenOffStart = null
                    }
                }
            }

            // Include any currently active app session up to now
            activeStarts.values.forEach { started ->
                if (endTime > started) totalForegroundMs += (endTime - started)
            }
        } catch (_: Exception) {
            totalForegroundMs = 0L
        }

        // Fallback to aggregated stats if queryEvents returned 0
        if (totalForegroundMs == 0L) {
            try {
                val aggregated = usageStatsManager.queryAndAggregateUsageStats(startTime, endTime)
                if (!aggregated.isNullOrEmpty()) {
                    totalForegroundMs = aggregated.values
                        .filter { it.packageName != context.packageName && it.packageName != "com.android.systemui" }
                        .sumOf { it.totalTimeInForeground }
                }
            } catch (_: Exception) {
                // Keep 0
            }
        }

        return UsageSummary(
            screenTimeMinutes = (totalForegroundMs / 60_000L).toInt().coerceAtLeast(0),
            lastAwaySecondsFromEvents = (lastAwayMs / 1_000L).coerceAtLeast(0L),
            totalAwaySecondsTodayFromEvents = (totalAwayMs / 1_000L).coerceAtLeast(0L)
        )
    }
}
