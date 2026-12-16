package com.bridgesync.watch.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.*
import com.bridgesync.watch.domain.model.ConnectionState
import com.bridgesync.watch.presentation.viewmodel.ControlViewModel
import java.text.SimpleDateFormat
import java.util.*

/**
 * BridgeControl Dashboard Screen
 * 
 * Shows iPhone and Watch status, Find Phone, Sync controls
 */
@Composable
fun ControlScreen(
    viewModel: ControlViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val connectionState by viewModel.connectionState.collectAsState()
    val phoneStatus by viewModel.phoneStatus.collectAsState()
    val watchBattery by viewModel.watchBattery.collectAsState()
    val isWatchCharging by viewModel.isWatchCharging.collectAsState()
    val isFindingPhone by viewModel.isFindingPhone.collectAsState()
    val lastSyncTime by viewModel.lastSyncTime.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()

    val listState = rememberScalingLazyListState()

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) }
    ) {
        ScalingLazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 32.dp)
        ) {
            // Title
            item {
                Text(
                    text = "BridgeControl",
                    style = MaterialTheme.typography.title2,
                    color = Color(0xFF4FC3F7),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Connection Status
            item {
                ConnectionStatusCard(connectionState)
                Spacer(modifier = Modifier.height(8.dp))
            }

            // iPhone Status Card
            item {
                BatteryCard(
                    title = "iPhone",
                    batteryLevel = phoneStatus.batteryLevel,
                    isCharging = phoneStatus.isCharging,
                    isConnected = connectionState is ConnectionState.Connected
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Watch Status Card
            item {
                BatteryCard(
                    title = "Watch",
                    batteryLevel = watchBattery,
                    isCharging = isWatchCharging,
                    isConnected = true
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Find Phone Button
            item {
                FindPhoneButton(
                    isFinding = isFindingPhone,
                    isConnected = connectionState is ConnectionState.Connected,
                    onFindPhone = { viewModel.findPhone() },
                    onStopFinding = { viewModel.stopFindPhone() }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Sync Now Button
            item {
                SyncButton(
                    isSyncing = isSyncing,
                    lastSyncTime = lastSyncTime,
                    isConnected = connectionState is ConnectionState.Connected,
                    onSync = { viewModel.syncNow() }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Refresh Status Button
            item {
                CompactChip(
                    onClick = { viewModel.requestPhoneStatus() },
                    label = { Text("Refresh Status") },
                    enabled = connectionState is ConnectionState.Connected
                )
            }
        }
    }
}

@Composable
private fun ConnectionStatusCard(connectionState: ConnectionState) {
    val (statusText, statusColor) = when (connectionState) {
        is ConnectionState.Connected -> "Connected" to Color(0xFF4CAF50)
        is ConnectionState.Connecting -> "Connecting..." to Color(0xFFFF9800)
        is ConnectionState.Reconnecting -> "Reconnecting..." to Color(0xFFFF9800)
        is ConnectionState.Scanning -> "Scanning..." to Color(0xFF2196F3)
        is ConnectionState.Disconnected -> "Disconnected" to Color(0xFFF44336)
        is ConnectionState.Error -> "Error" to Color(0xFFF44336)
        else -> "Unknown" to Color.Gray
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1A1A2E))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Status indicator dot
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(statusColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.body1,
            color = Color.White
        )
    }
}

@Composable
private fun BatteryCard(
    title: String,
    batteryLevel: Int,
    isCharging: Boolean,
    isConnected: Boolean
) {
    val batteryColor = when {
        batteryLevel < 0 -> Color.Gray
        batteryLevel <= 10 -> Color(0xFFF44336)
        batteryLevel <= 20 -> Color(0xFFFF9800)
        else -> Color(0xFF4CAF50)
    }

    val batteryText = when {
        !isConnected && title == "iPhone" -> "--"
        batteryLevel < 0 -> "--"
        else -> "$batteryLevel%"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1A1A2E))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.caption1,
                color = Color.Gray
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = batteryText,
                    style = MaterialTheme.typography.title3,
                    fontWeight = FontWeight.Bold,
                    color = batteryColor
                )
                if (isCharging && batteryLevel >= 0) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "⚡",
                        fontSize = 14.sp
                    )
                }
            }
        }
        
        // Battery icon representation
        BatteryIndicator(level = batteryLevel, color = batteryColor)
    }
}

@Composable
private fun BatteryIndicator(level: Int, color: Color) {
    val fillPercent = (level.coerceIn(0, 100) / 100f).coerceIn(0f, 1f)
    
    Box(
        modifier = Modifier
            .width(32.dp)
            .height(16.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF333344))
    ) {
        if (level >= 0) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fillPercent)
                    .background(color)
            )
        }
    }
}

@Composable
private fun FindPhoneButton(
    isFinding: Boolean,
    isConnected: Boolean,
    onFindPhone: () -> Unit,
    onStopFinding: () -> Unit
) {
    Button(
        onClick = { if (isFinding) onStopFinding() else onFindPhone() },
        enabled = isConnected,
        colors = ButtonDefaults.buttonColors(
            backgroundColor = if (isFinding) Color(0xFFF44336) else Color(0xFF4FC3F7)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = if (isFinding) "Stop Finding" else "📱 Find iPhone",
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SyncButton(
    isSyncing: Boolean,
    lastSyncTime: Long,
    isConnected: Boolean,
    onSync: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Button(
            onClick = onSync,
            enabled = isConnected && !isSyncing,
            colors = ButtonDefaults.buttonColors(
                backgroundColor = Color(0xFF2196F3)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isSyncing) "Syncing..." else "🔄 Sync Now",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
        
        if (lastSyncTime > 0) {
            val dateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            Text(
                text = "Last: ${dateFormat.format(Date(lastSyncTime))}",
                style = MaterialTheme.typography.caption2,
                color = Color.Gray
            )
        }
    }
}
