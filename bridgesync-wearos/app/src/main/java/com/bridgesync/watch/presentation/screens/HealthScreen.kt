package com.bridgesync.watch.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.wear.compose.material.*
import com.bridgesync.watch.domain.model.HealthSnapshot
import com.bridgesync.watch.presentation.theme.BridgeSyncBlue
import com.bridgesync.watch.presentation.theme.BridgeSyncGreen
import com.bridgesync.watch.presentation.theme.BridgeSyncRed
import com.bridgesync.watch.presentation.viewmodel.HealthViewModel
import java.text.NumberFormat

/**
 * Health Screen - Shows current health data and sync status
 */
@Composable
fun HealthScreen(
    onNavigateBack: () -> Unit,
    viewModel: HealthViewModel = hiltViewModel()
) {
    val healthSnapshot by viewModel.healthSnapshot.collectAsState()
    val isHeartRateMonitoring by viewModel.isHeartRateMonitoring.collectAsState()
    val lastSyncTime by viewModel.lastSyncTime.collectAsState()
    val scalingLazyListState = rememberScalingLazyListState()

    Scaffold(
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = scalingLazyListState) },
        timeText = { TimeText() }
    ) {
        ScalingLazyColumn(
            state = scalingLazyListState,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(
                top = 32.dp,
                start = 16.dp,
                end = 16.dp,
                bottom = 32.dp
            )
        ) {
            // Title
            item {
                Text(
                    text = "Health Data",
                    style = MaterialTheme.typography.title2,
                    color = BridgeSyncBlue
                )
            }

            // Steps
            item {
                HealthMetricCard(
                    icon = "👟",
                    label = "Steps",
                    value = NumberFormat.getInstance().format(healthSnapshot.steps),
                    unit = null
                )
            }

            // Heart Rate
            item {
                HealthMetricCard(
                    icon = "❤️",
                    label = "Heart Rate",
                    value = healthSnapshot.heartRate?.toString() ?: "--",
                    unit = "bpm",
                    highlight = isHeartRateMonitoring
                )
            }

            // Calories
            item {
                HealthMetricCard(
                    icon = "🔥",
                    label = "Calories",
                    value = NumberFormat.getInstance().format(healthSnapshot.calories),
                    unit = "kcal"
                )
            }

            // Distance
            item {
                HealthMetricCard(
                    icon = "📍",
                    label = "Distance",
                    value = formatDistance(healthSnapshot.distance),
                    unit = if (healthSnapshot.distance >= 1000) "km" else "m"
                )
            }

            // Floors
            item {
                HealthMetricCard(
                    icon = "🏢",
                    label = "Floors",
                    value = healthSnapshot.floors.toString(),
                    unit = null
                )
            }

            // Heart Rate Toggle
            item {
                Spacer(modifier = Modifier.height(8.dp))
                ToggleChip(
                    checked = isHeartRateMonitoring,
                    onCheckedChange = { checked ->
                        if (checked) {
                            viewModel.startHeartRateMonitoring()
                        } else {
                            viewModel.stopHeartRateMonitoring()
                        }
                    },
                    label = { Text("Live Heart Rate") },
                    toggleControl = {
                        Icon(
                            imageVector = ToggleChipDefaults.switchIcon(checked = isHeartRateMonitoring),
                            contentDescription = null
                        )
                    },
                    colors = ToggleChipDefaults.toggleChipColors(
                        checkedStartBackgroundColor = BridgeSyncRed.copy(alpha = 0.5f),
                        checkedEndBackgroundColor = BridgeSyncRed.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Sync status
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = lastSyncTime?.let { "Last sync: ${formatTime(it)}" } ?: "Not synced yet",
                    style = MaterialTheme.typography.caption2,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }

            // Manual sync button
            item {
                Chip(
                    onClick = { viewModel.requestSync() },
                    label = { Text("Sync Now") },
                    icon = {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    colors = ChipDefaults.chipColors(backgroundColor = BridgeSyncBlue.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun HealthMetricCard(
    icon: String,
    label: String,
    value: String,
    unit: String?,
    highlight: Boolean = false
) {
    Card(
        onClick = { },
        enabled = false,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = icon,
                style = MaterialTheme.typography.title2
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.caption2,
                    color = Color.Gray
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.title3,
                        color = if (highlight) BridgeSyncRed else Color.White
                    )
                    if (unit != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.caption2,
                            color = Color.Gray
                        )
                    }
                }
            }
        }
    }
}

private fun formatDistance(meters: Int): String {
    return if (meters >= 1000) {
        String.format("%.1f", meters / 1000.0)
    } else {
        meters.toString()
    }
}

private fun formatTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val minutes = diff / 60000
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        else -> "${minutes / 60}h ago"
    }
}
