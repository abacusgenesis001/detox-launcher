package com.detox.launcher.ui

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.detox.launcher.data.AppInfo
import com.detox.launcher.ui.theme.*
import com.detox.launcher.viewmodel.LauncherUiState
import com.detox.launcher.viewmodel.MAX_FAVORITES
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    onAppClick: (String) -> Unit,
    onToggleFavorite: (String) -> Boolean,
    onRequestUsageAccess: () -> Unit,
    onRefreshMetrics: () -> Unit,
    onOpenTasks: () -> Unit
) {
    val context = LocalContext.current
    var currentTime by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = Date()
            onRefreshMetrics()
            delay(30_000L)
        }
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    val alphabet = remember { ('A'..'Z').toList() }
    var selectedLetter by remember { mutableStateOf<Char?>(null) }
    var showEditFavoritesDialog by remember { mutableStateOf(false) }
    var longPressedApp by remember { mutableStateOf<AppInfo?>(null) }

    fun handleToggleFavorite(app: AppInfo) {
        val wasPinned = uiState.pinnedPackages.contains(app.packageName)
        val success = onToggleFavorite(app.packageName)
        if (!success) {
            Toast.makeText(
                context,
                "Max $MAX_FAVORITES favorites reached. Unpin an app first.",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            val msg = if (wasPinned) "Removed ${app.label} from Favorites" else "Pinned ${app.label} to Favorites"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 28.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = timeFormat.format(currentTime),
                color = TextPrimary,
                fontSize = 48.sp,
                fontWeight = FontWeight.Light
            )
            Text(
                text = dateFormat.format(currentTime).uppercase(),
                color = TextSecondary,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            ScreenTimeCard(
                usedMinutes = uiState.dailyScreenTimeMinutes,
                limitMinutes = uiState.dailyLimitMinutes,
                hasPermission = uiState.hasUsagePermission,
                onGrantClick = onRequestUsageAccess
            )

            Spacer(modifier = Modifier.height(12.dp))

            AwayTimerCard(
                lastAwaySeconds = uiState.lastAwaySeconds,
                totalAwaySecondsToday = uiState.totalAwaySecondsToday
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (selectedLetter != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "APPS STARTING WITH $selectedLetter",
                        color = AccentBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "Back to Favorites",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { selectedLetter = null }
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FAVORITES (${uiState.favoriteApps.size}/$MAX_FAVORITES)",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showEditFavoritesDialog = true }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Favorites",
                            tint = AccentBlue,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Edit",
                            color = AccentBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val displayedApps: List<AppInfo> = if (selectedLetter != null) {
                uiState.allApps.filter {
                    it.label.startsWith(selectedLetter!!, ignoreCase = true)
                }
            } else {
                uiState.favoriteApps
            }

            if (displayedApps.isEmpty() && selectedLetter == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No favorite apps pinned yet.",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { showEditFavoritesDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = PillDark)
                        ) {
                            Text("Pin Favorite Apps", color = TextPrimary)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(displayedApps, key = { it.packageName }) { app ->
                        val isPinned = uiState.pinnedPackages.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        selectedLetter = null
                                        onAppClick(app.packageName)
                                    },
                                    onLongClick = {
                                        longPressedApp = app
                                    }
                                )
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = app.label,
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (selectedLetter != null) {
                                IconButton(
                                    onClick = { handleToggleFavorite(app) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPinned) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = if (isPinned) "Unpin" else "Pin to Favorites",
                                        tint = if (isPinned) AccentBlue else TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        var scrubberHeight by remember { mutableStateOf(1) }
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight(0.75f)
                .width(24.dp)
                .onSizeChanged { scrubberHeight = it.height.coerceAtLeast(1) }
                .pointerInput(alphabet) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, _ ->
                            val ratio = (change.position.y / scrubberHeight).coerceIn(0f, 0.999f)
                            val index = (ratio * alphabet.size).toInt()
                            selectedLetter = alphabet[index]
                        }
                    )
                },
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            alphabet.forEach { letter ->
                val isSelected = selectedLetter == letter
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) TextPrimary else AmoledBlack)
                        .clickable {
                            selectedLetter = if (selectedLetter == letter) null else letter
                        }
                ) {
                    Text(
                        text = letter.toString(),
                        color = if (isSelected) AmoledBlack else TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }

    longPressedApp?.let { app ->
        val isPinned = uiState.pinnedPackages.contains(app.packageName)
        AlertDialog(
            onDismissRequest = { longPressedApp = null },
            containerColor = CardDark,
            title = { Text(app.label, color = TextPrimary) },
            text = {
                Text(
                    text = if (isPinned) "Remove this app from your home screen favorites?" else "Pin this app to your home screen favorites?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        handleToggleFavorite(app)
                        longPressedApp = null
                    }
                ) {
                    Text(
                        text = if (isPinned) "Unpin" else "Pin to Favorites",
                        color = AccentBlue
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { longPressedApp = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showEditFavoritesDialog) {
        EditFavoritesDialog(
            allApps = uiState.allApps,
            pinnedPackages = uiState.pinnedPackages,
            onToggleFavorite = { app -> handleToggleFavorite(app) },
            onDismiss = { showEditFavoritesDialog = false }
        )
    }
}

@Composable
private fun EditFavoritesDialog(
    allApps: List<AppInfo>,
    pinnedPackages: List<String>,
    onToggleFavorite: (AppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredApps = remember(allApps, searchQuery) {
        if (searchQuery.isBlank()) allApps
        else allApps.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = {
            Column {
                Text("Select Favorites", color = TextPrimary, fontSize = 18.sp)
                Text(
                    text = "${pinnedPackages.size} of $MAX_FAVORITES pinned",
                    color = AccentBlue,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            Column(modifier = Modifier.height(380.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search apps...", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isPinned = pinnedPackages.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleFavorite(app) }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = app.label,
                                color = if (isPinned) TextPrimary else TextSecondary,
                                fontSize = 15.sp,
                                fontWeight = if (isPinned) FontWeight.Medium else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (isPinned) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = if (isPinned) "Pinned" else "Not Pinned",
                                tint = if (isPinned) AccentBlue else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        HorizontalDivider(color = DividerDark, thickness = 0.5.dp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = AccentBlue)
            }
        }
    )
}

@Composable
private fun ScreenTimeCard(
    usedMinutes: Int,
    limitMinutes: Int,
    hasPermission: Boolean,
    onGrantClick: () -> Unit
) {
    val progress = if (hasPermission) {
        (usedMinutes.toFloat() / limitMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
    } else 0f
    val hours = usedMinutes / 60
    val mins = usedMinutes % 60
    val limitHours = limitMinutes / 60

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardDark)
            .clickable(enabled = !hasPermission) { onGrantClick() }
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("SCREEN TIME", color = TextSecondary, fontSize = 11.sp, letterSpacing = 0.8.sp)
            Text(
                text = if (hasPermission) "LIMIT ${limitHours}h 00m" else "TAP TO ENABLE",
                color = AccentBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (hasPermission) {
            Text(
                text = "${hours}h ${mins}m",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = AccentBlue,
                trackColor = PillDark
            )
        } else {
            Text(
                text = "Usage Access required",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Tap here to grant Usage Access for live screen time.",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

private fun formatDurationSeconds(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return "0s"
    val hours = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return when {
        hours > 0 -> "${hours}h ${mins}m"
        mins > 0 -> "${mins}m ${secs}s"
        else -> "${secs}s"
    }
}

@Composable
private fun AwayTimerCard(
    lastAwaySeconds: Long,
    totalAwaySecondsToday: Long
) {
    val lastFormatted = formatDurationSeconds(lastAwaySeconds)
    val totalFormatted = formatDurationSeconds(totalAwaySecondsToday)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardDark)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "TIME AWAY FROM PHONE",
                color = TextSecondary,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (lastAwaySeconds > 0L) "$lastFormatted last lock" else "Lock screen to track",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium
            )
            if (totalAwaySecondsToday > 0L) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Today offline: $totalFormatted",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
        Surface(
            color = PillDark,
            shape = RoundedCornerShape(20.dp)
        ) {
            Text(
                text = "Detox Active",
                color = CheckGreen,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}
