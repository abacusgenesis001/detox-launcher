package com.detox.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.detox.launcher.data.AppInfo
import com.detox.launcher.ui.theme.*
import com.detox.launcher.viewmodel.LauncherUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    onAppClick: (String) -> Unit,
    onOpenTasks: () -> Unit
) {
    var currentTime by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = Date()
            delay(15_000L)
        }
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    val alphabet = remember { ('A'..'Z').toList() }
    var selectedLetter by remember { mutableStateOf<Char?>(null) }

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

            // Clock & Date Header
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

            // Daily Screen Time Card
            ScreenTimeCard(
                usedMinutes = uiState.dailyScreenTimeMinutes,
                limitMinutes = uiState.dailyLimitMinutes
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Away Timer Card (Time spent away from phone)
            AwayTimerCard(awayMinutes = uiState.awayDurationMinutes)

            Spacer(modifier = Modifier.height(24.dp))

            // Favorites or Filtered Alphabetical Apps
            val displayedApps: List<AppInfo> = if (selectedLetter != null) {
                uiState.allApps.filter {
                    it.label.startsWith(selectedLetter!!, ignoreCase = true)
                }
            } else {
                uiState.favoriteApps
            }

            if (selectedLetter != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "APPS STARTING WITH ${selectedLetter}",
                        color = AccentBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Clear",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { selectedLetter = null }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(displayedApps, key = { it.packageName }) { app ->
                    Text(
                        text = app.label,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedLetter = null
                                onAppClick(app.packageName)
                            }
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }

        // Niagara-Style Right-Edge A-Z Scrubber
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
}

@Composable
private fun ScreenTimeCard(usedMinutes: Int, limitMinutes: Int) {
    val progress = (usedMinutes.toFloat() / limitMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
    val hours = usedMinutes / 60
    val mins = usedMinutes % 60
    val limitHours = limitMinutes / 60

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardDark)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("SCREEN TIME", color = TextSecondary, fontSize = 11.sp, letterSpacing = 0.8.sp)
            Text("LIMIT ${limitHours}h 00m", color = AccentBlue, fontSize = 11.sp)
        }
        Spacer(modifier = Modifier.height(6.dp))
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
    }
}

@Composable
private fun AwayTimerCard(awayMinutes: Int) {
    val hours = awayMinutes / 60
    val mins = awayMinutes % 60
    val formatted = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardDark)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "TIME AWAY FROM PHONE",
                color = TextSecondary,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$formatted offline",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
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
