package com.bridgesync.watch.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.wear.compose.material.*
import com.bridgesync.watch.domain.model.ConnectionState
import com.bridgesync.watch.presentation.theme.BridgeSyncBlue
import com.bridgesync.watch.presentation.theme.BridgeSyncGreen
import com.bridgesync.watch.presentation.theme.BridgeSyncRed
import com.bridgesync.watch.presentation.viewmodel.HomeViewModel

/**
 * Home Screen - Main entry point showing connection status
 */
@Composable
fun HomeScreen(
    onNavigateToConnection: () -> Unit,
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToMedia: () -> Unit = {},
    onNavigateToHealth: () -> Unit = {},
    onNavigateToSettings: () -> Unit,
    onNavigateToControl: () -> Unit = {},
    onNavigateToRemote: () -> Unit = {},
    onNavigateToNavigation: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val connectionState by viewModel.connectionState.collectAsState()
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
            // App title
            item {
                Text(
                    text = "BridgeSync",
                    style = MaterialTheme.typography.title2,
                    color = BridgeSyncBlue
                )
            }

            // Connection status card
            item {
                ConnectionStatusCard(connectionState)
            }

            // Connect button
            item {
                Chip(
                    onClick = onNavigateToConnection,
                    label = {
                        Text(
                            text = when (connectionState) {
                                is ConnectionState.Connected -> "Connected"
                                is ConnectionState.Disconnected -> "Connect to iPhone"
                                else -> connectionState.statusText()
                            },
                            maxLines = 1
                        )
                    },
                    icon = {
                        ConnectionIcon(connectionState)
                    },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = when (connectionState) {
                            is ConnectionState.Connected -> BridgeSyncGreen.copy(alpha = 0.3f)
                            is ConnectionState.Error -> BridgeSyncRed.copy(alpha = 0.3f)
                            else -> BridgeSyncBlue.copy(alpha = 0.3f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Show features when connected
            if (connectionState is ConnectionState.Connected) {
                val connected = connectionState as ConnectionState.Connected
                
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Features",
                        style = MaterialTheme.typography.caption1,
                        color = Color.Gray
                    )
                }

                item {
                    FeatureChip(
                        label = "Notifications",
                        enabled = connected.ancsAvailable,
                        onClick = onNavigateToNotifications
                    )
                }

                item {
                    FeatureChip(
                        label = "Media Control",
                        enabled = connected.amsAvailable,
                        onClick = onNavigateToMedia
                    )
                }

                item {
                    FeatureChip(
                        label = "Health Sync",
                        enabled = true,
                        onClick = onNavigateToHealth
                    )
                }

                // New feature modules
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Bridge Features",
                        style = MaterialTheme.typography.caption1,
                        color = Color.Gray
                    )
                }

                item {
                    FeatureChip(
                        label = "BridgeControl",
                        enabled = true,
                        onClick = onNavigateToControl,
                        description = "Dashboard & Find Phone"
                    )
                }

                item {
                    FeatureChip(
                        label = "BridgeRemote",
                        enabled = true,
                        onClick = onNavigateToRemote,
                        description = "Camera & Music"
                    )
                }

                item {
                    FeatureChip(
                        label = "BridgeMaps",
                        enabled = true,
                        onClick = onNavigateToNavigation,
                        description = "Turn-by-Turn Nav"
                    )
                }
            }

            // Settings
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Chip(
                    onClick = onNavigateToSettings,
                    label = { Text("Settings") },
                    icon = {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ConnectionStatusCard(state: ConnectionState) {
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
            // Status indicator
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(
                        color = when (state) {
                            is ConnectionState.Connected -> BridgeSyncGreen
                            is ConnectionState.Error -> BridgeSyncRed
                            is ConnectionState.Disconnected -> Color.Gray
                            else -> BridgeSyncBlue // Connecting states
                        },
                        shape = androidx.compose.foundation.shape.CircleShape
                    )
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = state.statusText(),
                style = MaterialTheme.typography.body2,
                textAlign = TextAlign.Center
            )
            
            // Show device name if connected
            if (state is ConnectionState.Connected && state.deviceName != null) {
                Text(
                    text = state.deviceName,
                    style = MaterialTheme.typography.caption2,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun ConnectionIcon(state: ConnectionState) {
    val icon = when (state) {
        is ConnectionState.Connected -> androidx.compose.material.icons.Icons.Default.CheckCircle
        is ConnectionState.Error -> androidx.compose.material.icons.Icons.Default.Error
        is ConnectionState.Scanning -> androidx.compose.material.icons.Icons.Default.Search
        else -> androidx.compose.material.icons.Icons.Default.Bluetooth
    }
    
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = when (state) {
            is ConnectionState.Connected -> BridgeSyncGreen
            is ConnectionState.Error -> BridgeSyncRed
            else -> BridgeSyncBlue
        }
    )
}

@Composable
private fun FeatureChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    description: String? = null
) {
    Chip(
        onClick = onClick,
        enabled = enabled,
        label = { Text(label) },
        secondaryLabel = {
            Text(
                text = description ?: if (enabled) "Available" else "Unavailable",
                color = if (enabled) BridgeSyncGreen else Color.Gray
            )
        },
        colors = ChipDefaults.secondaryChipColors(),
        modifier = Modifier.fillMaxWidth()
    )
}
