package com.detox.launcher.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.detox.launcher.data.AppInfo
import com.detox.launcher.data.AppRepository
import com.detox.launcher.data.TaskItem
import com.detox.launcher.data.TaskTab
import com.detox.launcher.data.UsageStatsHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LauncherUiState(
    val allApps: List<AppInfo> = emptyList(),
    val favoriteApps: List<AppInfo> = emptyList(),
    val dailyScreenTimeMinutes: Int = 0,
    val dailyLimitMinutes: Int = 240,
    val hasUsagePermission: Boolean = false,
    val awayDurationMinutes: Int = 0,
    val tasks: List<TaskItem> = defaultTasks()
)

private fun defaultTasks(): List<TaskItem> = listOf(
    TaskItem(title = "Complete Project Proposal", subtitle = "Work • due 11am", isCompleted = true, tab = TaskTab.TODAYS_PLAN),
    TaskItem(title = "Gym Session", subtitle = "1:30pm", isCompleted = false, tab = TaskTab.TODAYS_PLAN),
    TaskItem(title = "Buy Groceries", subtitle = "Personal", isCompleted = true, tab = TaskTab.TODAYS_PLAN),
    TaskItem(title = "Call Mom", subtitle = "6pm", isCompleted = false, tab = TaskTab.TODAYS_PLAN),
    TaskItem(title = "Review Code", subtitle = "Personal", isCompleted = false, tab = TaskTab.TODAYS_PLAN),
    TaskItem(title = "Schedule Meeting (Tom)", subtitle = "Work", isCompleted = true, tab = TaskTab.TODAYS_PLAN),
    TaskItem(title = "Read 30 mins", subtitle = "Personal", isCompleted = false, tab = TaskTab.TODAYS_PLAN),
    TaskItem(title = "Plan weekend trip", subtitle = "Personal", isCompleted = false, tab = TaskTab.INBOX),
    TaskItem(title = "Renew gym membership", subtitle = "Personal", isCompleted = false, tab = TaskTab.INBOX),
    TaskItem(title = "Update portfolio site", subtitle = "Work", isCompleted = false, tab = TaskTab.INBOX),
    TaskItem(title = "Order desk lamp", subtitle = "Shopping", isCompleted = false, tab = TaskTab.INBOX)
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val prefs = application.getSharedPreferences("detox_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        val ctx = getApplication<Application>()
        val apps = repository.loadInstalledApps()
        val favorites = apps.take(8)
        val hasPermission = UsageStatsHelper.hasUsageStatsPermission(ctx)
        val screenTime = UsageStatsHelper.getTodayScreenTimeMinutes(ctx)

        val lastPauseMs = prefs.getLong("last_pause_ms", System.currentTimeMillis())
        val awayMinutes = ((System.currentTimeMillis() - lastPauseMs) / 60_000L).toInt().coerceAtLeast(0)

        _uiState.update {
            it.copy(
                allApps = apps,
                favoriteApps = favorites,
                hasUsagePermission = hasPermission,
                dailyScreenTimeMinutes = screenTime,
                awayDurationMinutes = awayMinutes
            )
        }
    }

    fun recordPauseTimestamp() {
        prefs.edit().putLong("last_pause_ms", System.currentTimeMillis()).apply()
    }

    fun launchApp(packageName: String) {
        repository.launchApp(packageName)
    }

    fun toggleTask(taskId: String) {
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.map { task ->
                    if (task.id == taskId) task.copy(isCompleted = !task.isCompleted) else task
                }
            )
        }
    }

    fun addTask(title: String, subtitle: String, tab: TaskTab) {
        if (title.isBlank()) return
        val newTask = TaskItem(
            title = title.trim(),
            subtitle = subtitle.trim().ifEmpty { "Personal" },
            isCompleted = false,
            tab = tab
        )
        _uiState.update { state ->
            state.copy(tasks = listOf(newTask) + state.tasks)
        }
    }
}
