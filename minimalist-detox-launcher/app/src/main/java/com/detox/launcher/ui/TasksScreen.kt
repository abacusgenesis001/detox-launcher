package com.detox.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.detox.launcher.data.TaskItem
import com.detox.launcher.data.TaskTab
import com.detox.launcher.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun TasksScreen(
    tasks: List<TaskItem>,
    onToggleTask: (String) -> Unit,
    onAddTask: (String, String, TaskTab) -> Unit
) {
    var selectedTab by remember { mutableStateOf(TaskTab.TODAYS_PLAN) }
    var showAddDialog by remember { mutableStateOf(false) }

    val dateHeader = remember {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()).uppercase()
    }
    val inboxCount = tasks.count { it.tab == TaskTab.INBOX && !it.isCompleted }
    val filteredTasks = tasks.filter { it.tab == selectedTab }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Text(
                text = "DAILY TASKS - $dateHeader",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp)
            )

            // Two-Tab Row: TODAY'S PLAN | INBOX (n)
            val tabIndex = if (selectedTab == TaskTab.TODAYS_PLAN) 0 else 1
            TabRow(
                selectedTabIndex = tabIndex,
                containerColor = AmoledBlack,
                contentColor = AccentBlue,
                indicator = { tabPositions ->
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[tabIndex]),
                        color = AccentBlue
                    )
                },
                divider = { HorizontalDivider(color = DividerDark) }
            ) {
                Tab(
                    selected = selectedTab == TaskTab.TODAYS_PLAN,
                    onClick = { selectedTab = TaskTab.TODAYS_PLAN },
                    text = {
                        Text(
                            text = "TODAY'S PLAN",
                            color = if (selectedTab == TaskTab.TODAYS_PLAN) AccentBlue else TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                )
                Tab(
                    selected = selectedTab == TaskTab.INBOX,
                    onClick = { selectedTab = TaskTab.INBOX },
                    text = {
                        Text(
                            text = "INBOX ($inboxCount)",
                            color = if (selectedTab == TaskTab.INBOX) AccentBlue else TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                )
            }

            // Task List
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
            ) {
                items(filteredTasks, key = { it.id }) { task ->
                    TaskRow(task = task, onToggle = { onToggleTask(task.id) })
                    HorizontalDivider(color = DividerDark, thickness = 0.7.dp)
                }
            }
        }

        // Floating Action Pill (+ AddTask)
        ExtendedFloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = PillDark,
            contentColor = TextPrimary,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
            icon = { Icon(Icons.Default.Add, contentDescription = "Add Task") },
            text = { Text("AddTask", fontSize = 15.sp, fontWeight = FontWeight.Medium) }
        )
    }

    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { title, subtitle ->
                onAddTask(title, subtitle, selectedTab)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun TaskRow(task: TaskItem, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (task.isCompleted) CheckGreen else Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = if (task.isCompleted) CheckGreen else TextSecondary,
                    shape = CircleShape
                )
        ) {
            if (task.isCompleted) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Completed",
                    tint = AmoledBlack,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column {
            Text(
                text = task.title,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = task.subtitle,
                color = TextSecondary,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = { Text("New Task", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Category or due time (e.g. Work • 3pm)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title, subtitle) }) {
                Text("Add", color = AccentBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
