package com.detox.launcher.data

import java.util.UUID

data class AppInfo(
    val label: String,
    val packageName: String
)

enum class TaskTab {
    TODAYS_PLAN,
    INBOX
}

data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String,
    val isCompleted: Boolean = false,
    val tab: TaskTab = TaskTab.TODAYS_PLAN
)

data class CalendarEventItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val dateIso: String, // YYYY-MM-DD
    val timeLabel: String,
    val notes: String = "",
    val isDeviceEvent: Boolean = false
)
