package com.detox.launcher.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.detox.launcher.data.UsageStatsHelper
import com.detox.launcher.ui.theme.*
import com.detox.launcher.viewmodel.LauncherViewModel

enum class BottomDest(val label: String) {
    TASKS("Tasks"),
    HOME("Home"),
    CALENDAR("Calendar"),
    SETTINGS("Settings")
}

@Composable
fun AppNavigation(viewModel: LauncherViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var currentDest by remember { mutableStateOf(BottomDest.HOME) }
    val context = LocalContext.current

    var showUsagePrompt by remember { mutableStateOf(false) }
    var hasPromptedOnLaunch by remember { mutableStateOf(false) }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshAll()
        if (!UsageStatsHelper.hasUsageStatsPermission(context)) {
            showUsagePrompt = true
        }
    }

    // Automatically request required permissions on launch
    LaunchedEffect(Unit) {
        if (!hasPromptedOnLaunch) {
            hasPromptedOnLaunch = true
            if (!uiState.hasCalendarPermission) {
                calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
            } else if (!uiState.hasUsagePermission) {
                showUsagePrompt = true
            }
        }
    }

    // Auto-dismiss Usage Access dialog once granted
    LaunchedEffect(uiState.hasUsagePermission) {
        if (uiState.hasUsagePermission) {
            showUsagePrompt = false
        }
    }

    Scaffold(
        containerColor = AmoledBlack,
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceDark,
                tonalElevation = 0.dp
            ) {
                val items = listOf(
                    BottomDest.TASKS to Icons.Default.FormatListBulleted,
                    BottomDest.HOME to Icons.Default.Home,
                    BottomDest.CALENDAR to Icons.Default.CalendarToday,
                    BottomDest.SETTINGS to Icons.Default.Settings
                )
                items.forEach { (dest, icon) ->
                    val selected = currentDest == dest
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentDest = dest },
                        icon = { Icon(icon, contentDescription = dest.label) },
                        label = { Text(dest.label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentBlue,
                            selectedTextColor = AccentBlue,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = AmoledBlack
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentDest) {
                BottomDest.HOME -> HomeScreen(
                    uiState = uiState,
                    onAppClick = { viewModel.launchApp(it) },
                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                    onRequestUsageAccess = { UsageStatsHelper.openUsageAccessSettings(context) },
                    onRefreshMetrics = { viewModel.refreshAll() },
                    onOpenTasks = { currentDest = BottomDest.TASKS }
                )
                BottomDest.TASKS -> TasksScreen(
                    tasks = uiState.tasks,
                    onToggleTask = { viewModel.toggleTask(it) },
                    onAddTask = { title, sub, tab -> viewModel.addTask(title, sub, tab) }
                )
                BottomDest.CALENDAR -> CalendarScreen(
                    uiState = uiState,
                    onMonthChanged = { viewModel.loadCalendarMonth(it) },
                    onAddEvent = { title, dateIso, timeLabel, notes ->
                        viewModel.addLocalCalendarEvent(title, dateIso, timeLabel, notes)
                    },
                    onDeleteEvent = { viewModel.deleteLocalCalendarEvent(it) }
                )
                BottomDest.SETTINGS -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AmoledBlack)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Settings", color = TextPrimary, fontSize = 22.sp)
                    Text(
                        text = if (uiState.hasUsagePermission)
                            "Usage Access (Screen Time): Granted"
                        else
                            "Usage Access (Screen Time): Not Granted",
                        color = if (uiState.hasUsagePermission) CheckGreen else TextSecondary,
                        fontSize = 14.sp
                    )
                    Button(
                        onClick = { UsageStatsHelper.openUsageAccessSettings(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = PillDark)
                    ) {
                        Text(
                            text = if (uiState.hasUsagePermission) "Manage Usage Access" else "Grant Usage Access",
                            color = TextPrimary
                        )
                    }

                    HorizontalDivider(color = DividerDark)

                    Text(
                        text = if (uiState.hasCalendarPermission)
                            "Calendar Sync: Granted"
                        else
                            "Calendar Sync: Not Granted",
                        color = if (uiState.hasCalendarPermission) CheckGreen else TextSecondary,
                        fontSize = 14.sp
                    )
                    if (!uiState.hasCalendarPermission) {
                        Button(
                            onClick = {
                                calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PillDark)
                        ) {
                            Text("Grant Calendar Permission", color = TextPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showUsagePrompt && !uiState.hasUsagePermission) {
        AlertDialog(
            onDismissRequest = { showUsagePrompt = false },
            containerColor = CardDark,
            title = { Text("Enable Screen Time Tracking", color = TextPrimary) },
            text = {
                Text(
                    text = "Android requires special Usage Access permission to display your live Daily Screen Time and Time Away from Phone.

Tap 'Grant Usage Access', select Detox Launcher, and toggle Permit usage access ON.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUsagePrompt = false
                        UsageStatsHelper.openUsageAccessSettings(context)
                    }
                ) {
                    Text("Grant Usage Access", color = AccentBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUsagePrompt = false }) {
                    Text("Later", color = TextSecondary)
                }
            }
        )
    }
}
