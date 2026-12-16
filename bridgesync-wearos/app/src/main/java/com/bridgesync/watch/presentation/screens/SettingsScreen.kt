package com.bridgesync.watch.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.*
import com.bridgesync.watch.BuildConfig
import com.bridgesync.watch.presentation.theme.BridgeSyncBlue

/**
 * Settings Screen
 */
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit
) {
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
                    text = "Settings",
                    style = MaterialTheme.typography.title2,
                    color = BridgeSyncBlue
                )
            }

            // Notification settings
            item {
                Chip(
                    onClick = { /* TODO */ },
                    label = { Text("Notifications") },
                    secondaryLabel = { Text("Configure which apps notify") },
                    icon = {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Notifications,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Health sync settings
            item {
                Chip(
                    onClick = { /* TODO */ },
                    label = { Text("Health Sync") },
                    secondaryLabel = { Text("Configure health data") },
                    icon = {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // About section
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "About",
                    style = MaterialTheme.typography.caption1,
                    color = Color.Gray
                )
            }

            item {
                Card(
                    onClick = { },
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "BridgeSync",
                            style = MaterialTheme.typography.body1
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.caption2,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Connect your Galaxy Watch\nwith iPhone",
                            style = MaterialTheme.typography.caption2,
                            color = Color.Gray
                        )
                    }
                }
            }

            // Protocol info
            item {
                Card(
                    onClick = { },
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Protocol",
                            style = MaterialTheme.typography.caption1,
                            color = Color.Gray
                        )
                        Text(
                            text = "ANCS • AMS • Custom Health",
                            style = MaterialTheme.typography.caption2
                        )
                    }
                }
            }
        }
    }
}
