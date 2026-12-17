package com.detox.launcher.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.detox.launcher.data.AppInfo
import com.detox.launcher.data.AppRepository
import com.detox.launcher.data.CalendarEventItem
import com.detox.launcher.data.CalendarHelper
import com.detox.launcher.data.TaskItem
import com.detox.launcher.data.TaskTab
import com.detox.launcher.data.UsageStatsHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

const val MAX_FAVORITES = 8

data class LauncherUiState(
    val allApps: List<AppInfo> = emptyList(),
    val favoriteApps: List<AppInfo> = emptyList(),
    val pinnedPackages: List<String> = emptyList(),
    val dailyScreenTimeMinutes: Int = 0,
    val dailyLimitMinutes: Int = 240,
    val hasUsagePermission: Boolean = false,
    val hasCalendarPermission: Boolean = false,
    val lastAwaySeconds: Long = 0L,
    val totalAwaySecondsToday: Long = 0L,
    val tasks: List<TaskItem> = defaultTasks(),
    val localCalendarEvents: List<CalendarEventItem> = emptyList(),
    val deviceCalendarEvents: List<CalendarEventItem> = emptyList()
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
    private var loadedCalendarMonth: YearMonth = YearMonth.now()

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    private fun ensureAwayDayCurrent() {
        val today = LocalDate.now().toString()
        val savedDay = prefs.getString("away_day_iso", null)
        if (savedDay != today) {
            prefs.edit()
                .putString("away_day_iso", today)
                .putLong("total_away_today_sec", 0L)
                .putLong("last_away_sec", 0L)
                .apply()
        }
    }

    fun onScreenTurnedOff() {
        ensureAwayDayCurrent()
        prefs.edit()
            .putLong("screen_off_ms", System.currentTimeMillis())
            .apply()
    }

    fun onScreenTurnedOn() {
        ensureAwayDayCurrent()
        val offMs = prefs.getLong("screen_off_ms", 0L)
        if (offMs > 0L) {
            val elapsedSec = ((System.currentTimeMillis() - offMs) / 1_000L).coerceAtLeast(0L)
            val prevTotal = prefs.getLong("total_away_today_sec", 0L)
            prefs.edit()
                .putLong("screen_off_ms", 0L)
                .putLong("last_away_sec", elapsedSec)
                .putLong("total_away_today_sec", prevTotal + elapsedSec)
                .apply()
        }
        refreshAll()
    }

    private fun loadPinnedPackages(installedApps: List<AppInfo>): List<String> {
        val initialized = prefs.getBoolean("favorites_initialized", false)
        return if (!initialized) {
            val initial = installedApps.take(MAX_FAVORITES).map { it.packageName }
            savePinnedPackages(initial)
            initial
        } else {
            val raw = prefs.getString("pinned_favorites_ordered", "") ?: ""
            if (raw.isBlank()) emptyList() else raw.split(",").filter { it.isNotBlank() }
        }
    }

    private fun savePinnedPackages(packages: List<String>) {
        prefs.edit()
            .putBoolean("favorites_initialized", true)
            .putString("pinned_favorites_ordered", packages.joinToString(","))
            .apply()
    }

    private fun resolveFavorites(allApps: List<AppInfo>, pinnedPackages: List<String>): List<AppInfo> {
        val appMap = allApps.associateBy { it.packageName }
        return pinnedPackages.mapNotNull { appMap[it] }
    }

    private fun loadLocalEvents(): List<CalendarEventItem> {
        val raw = prefs.getString("local_calendar_events_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<CalendarEventItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    CalendarEventItem(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        dateIso = obj.optString("dateIso"),
                        timeLabel = obj.optString("timeLabel", "All day"),
                        notes = obj.optString("notes", ""),
                        isDeviceEvent = false
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveLocalEvents(events: List<CalendarEventItem>) {
        val arr = JSONArray()
        events.forEach { e ->
            val obj = JSONObject().apply {
                put("id", e.id)
                put("title", e.title)
                put("dateIso", e.dateIso)
                put("timeLabel", e.timeLabel)
                put("notes", e.notes)
            }
            arr.put(obj)
        }
        prefs.edit().putString("local_calendar_events_json", arr.toString()).apply()
    }

    fun refreshAll() {
        ensureAwayDayCurrent()
        val ctx = getApplication<Application>()
        val apps = repository.loadInstalledApps()
        val pinned = loadPinnedPackages(apps)
        val favorites = resolveFavorites(apps, pinned)
        val hasUsagePerm = UsageStatsHelper.hasUsageStatsPermission(ctx)
        val usageSummary = UsageStatsHelper.getTodayUsageSummary(ctx)
        val hasCalPerm = CalendarHelper.hasCalendarPermission(ctx)
        val deviceEvents = CalendarHelper.loadDeviceEventsForMonth(ctx, loadedCalendarMonth)
        val localEvents = loadLocalEvents()

        val savedLastAway = prefs.getLong("last_away_sec", 0L)
        val savedTotalAway = prefs.getLong("total_away_today_sec", 0L)

        // Prefer real system UsageEvents if available and larger, otherwise use BroadcastReceiver measurements
        val effectiveLastAway = if (usageSummary.lastAwaySecondsFromEvents > 0L) {
            maxOf(savedLastAway, usageSummary.lastAwaySecondsFromEvents)
        } else {
            savedLastAway
        }
        val effectiveTotalAway = maxOf(savedTotalAway, usageSummary.totalAwaySecondsTodayFromEvents)

        _uiState.update {
            it.copy(
                allApps = apps,
                pinnedPackages = pinned,
                favoriteApps = favorites,
                hasUsagePermission = hasUsagePerm,
                hasCalendarPermission = hasCalPerm,
                dailyScreenTimeMinutes = usageSummary.screenTimeMinutes,
                lastAwaySeconds = effectiveLastAway,
                totalAwaySecondsToday = effectiveTotalAway,
                localCalendarEvents = localEvents,
                deviceCalendarEvents = deviceEvents
            )
        }
    }

    fun loadCalendarMonth(yearMonth: YearMonth) {
        loadedCalendarMonth = yearMonth
        val ctx = getApplication<Application>()
        val hasCalPerm = CalendarHelper.hasCalendarPermission(ctx)
        val deviceEvents = CalendarHelper.loadDeviceEventsForMonth(ctx, yearMonth)
        _uiState.update {
            it.copy(
                hasCalendarPermission = hasCalPerm,
                deviceCalendarEvents = deviceEvents
            )
        }
    }

    fun addLocalCalendarEvent(title: String, dateIso: String, timeLabel: String, notes: String) {
        if (title.isBlank()) return
        val newEvent = CalendarEventItem(
            title = title.trim(),
            dateIso = dateIso,
            timeLabel = timeLabel.trim().ifEmpty { "All day" },
            notes = notes.trim(),
            isDeviceEvent = false
        )
        val updated = _uiState.value.localCalendarEvents + newEvent
        saveLocalEvents(updated)
        _uiState.update { it.copy(localCalendarEvents = updated) }
    }

    fun deleteLocalCalendarEvent(eventId: String) {
        val updated = _uiState.value.localCalendarEvents.filterNot { it.id == eventId }
        saveLocalEvents(updated)
        _uiState.update { it.copy(localCalendarEvents = updated) }
    }

    fun toggleFavorite(packageName: String): Boolean {
        val currentPinned = _uiState.value.pinnedPackages.toMutableList()
        if (currentPinned.contains(packageName)) {
            currentPinned.remove(packageName)
        } else {
            if (currentPinned.size >= MAX_FAVORITES) {
                return false
            }
            currentPinned.add(packageName)
        }
        savePinnedPackages(currentPinned)
        _uiState.update { state ->
            state.copy(
                pinnedPackages = currentPinned,
                favoriteApps = resolveFavorites(state.allApps, currentPinned)
            )
        }
        return true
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
