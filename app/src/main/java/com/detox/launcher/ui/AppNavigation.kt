package com.detox.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
                    onOpenTasks = { currentDest = BottomDest.TASKS }
                )
                BottomDest.TASKS -> TasksScreen(
                    tasks = uiState.tasks,
                    onToggleTask = { viewModel.toggleTask(it) },
                    onAddTask = { title, sub, tab -> viewModel.addTask(title, sub, tab) }
                )
                BottomDest.CALENDAR -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AmoledBlack),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Calendar view coming soon", color = TextSecondary)
                }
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
                            "Usage Access: Granted"
                        else
                            "Usage Access: Not Granted (Required for live Daily Screen Time)",
                        color = if (uiState.hasUsagePermission) CheckGreen else TextSecondary,
                        fontSize = 14.sp
                    )
                    Button(
                        onClick = { UsageStatsHelper.openUsageAccessSettings(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = PillDark)
                    ) {
                        Text("Open Usage Access Settings", color = TextPrimary)
                    }
                }
            }
        }
    }
}
