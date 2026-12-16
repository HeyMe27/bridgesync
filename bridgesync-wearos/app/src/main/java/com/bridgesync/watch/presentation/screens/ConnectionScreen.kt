package com.bridgesync.watch.presentation.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.bridgesync.watch.domain.model.DiscoveredDevice
import com.bridgesync.watch.presentation.theme.BridgeSyncBlue
import com.bridgesync.watch.presentation.theme.BridgeSyncGreen
import com.bridgesync.watch.presentation.theme.BridgeSyncRed
import com.bridgesync.watch.presentation.viewmodel.ConnectionViewModel

/**
 * Connection Screen - Scan for and connect to iPhone
 */
@Composable
fun ConnectionScreen(
    onNavigateBack: () -> Unit,
    viewModel: ConnectionViewModel = hiltViewModel()
) {
    val connectionState by viewModel.connectionState.collectAsState()
    val discoveredDevices by viewModel.discoveredDevices.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val permissionsGranted by viewModel.permissionsGranted.collectAsState()

    val scalingLazyListState = rememberScalingLazyListState()

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        viewModel.onPermissionsResult(permissions)
    }

    // Request permissions on first launch
    LaunchedEffect(Unit) {
        if (!permissionsGranted) {
            val permissions = buildList {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            permissionLauncher.launch(permissions.toTypedArray())
        }
    }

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
                    text = "Connect",
                    style = MaterialTheme.typography.title2,
                    color = BridgeSyncBlue
                )
            }

            // Status
            item {
                Text(
                    text = connectionState.statusText(),
                    style = MaterialTheme.typography.body2,
                    textAlign = TextAlign.Center,
                    color = when (connectionState) {
                        is ConnectionState.Connected -> BridgeSyncGreen
                        is ConnectionState.Error -> BridgeSyncRed
                        else -> Color.White
                    }
                )
            }

            // Show appropriate content based on state
            when {
                !permissionsGranted -> {
                    item {
                        Text(
                            text = "Bluetooth permissions required",
                            style = MaterialTheme.typography.body2,
                            textAlign = TextAlign.Center,
                            color = BridgeSyncRed
                        )
                    }
                    item {
                        Button(
                            onClick = {
                                val permissions = buildList {
                                    add(Manifest.permission.BLUETOOTH_SCAN)
                                    add(Manifest.permission.BLUETOOTH_CONNECT)
                                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                                }
                                permissionLauncher.launch(permissions.toTypedArray())
                            }
                        ) {
                            Text("Grant Permissions")
                        }
                    }
                }

                connectionState is ConnectionState.Connected -> {
                    val connected = connectionState as ConnectionState.Connected
                    item {
                        ConnectedDeviceCard(connected)
                    }
                    item {
                        Button(
                            onClick = { viewModel.disconnect() },
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = BridgeSyncRed
                            )
                        ) {
                            Text("Disconnect")
                        }
                    }
                }

                connectionState is ConnectionState.Connecting ||
                connectionState is ConnectionState.Bonding ||
                connectionState is ConnectionState.DiscoveringServices -> {
                    item {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            indicatorColor = BridgeSyncBlue
                        )
                    }
                    item {
                        Button(
                            onClick = { viewModel.disconnect() },
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = BridgeSyncRed
                            )
                        ) {
                            Text("Cancel")
                        }
                    }
                }

                connectionState is ConnectionState.Reconnecting -> {
                    val reconnecting = connectionState as ConnectionState.Reconnecting
                    item {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            indicatorColor = BridgeSyncBlue
                        )
                    }
                    item {
                        Text(
                            text = "Attempt ${reconnecting.attempt}/${reconnecting.maxAttempts}",
                            style = MaterialTheme.typography.caption1,
                            color = Color.Gray
                        )
                    }
                    item {
                        Button(
                            onClick = { viewModel.disconnect() },
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = BridgeSyncRed
                            )
                        ) {
                            Text("Cancel")
                        }
                    }
                }

                else -> {
                    // Scan/Idle state
                    item {
                        if (isScanning) {
                            Button(
                                onClick = { viewModel.stopScan() },
                                colors = ButtonDefaults.buttonColors(
                                    backgroundColor = BridgeSyncRed
                                )
                            ) {
                                Text("Stop Scanning")
                            }
                        } else {
                            Button(
                                onClick = { viewModel.startScan() }
                            ) {
                                Text("Scan for iPhone")
                            }
                        }
                    }

                    // Show discovered devices
                    if (discoveredDevices.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Found Devices",
                                style = MaterialTheme.typography.caption1,
                                color = Color.Gray
                            )
                        }

                        items(discoveredDevices.size) { index ->
                            val device = discoveredDevices[index]
                            DeviceChip(
                                device = device,
                                onClick = { viewModel.connect(device) }
                            )
                        }
                    } else if (isScanning) {
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            CircularProgressIndicator(
                                modifier = Modifier.size(32.dp),
                                indicatorColor = BridgeSyncBlue
                            )
                        }
                        item {
                            Text(
                                text = "Searching...",
                                style = MaterialTheme.typography.caption1,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectedDeviceCard(state: ConnectionState.Connected) {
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
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = BridgeSyncGreen
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = state.deviceName ?: "iPhone",
                style = MaterialTheme.typography.body1
            )
            
            Text(
                text = state.deviceAddress,
                style = MaterialTheme.typography.caption2,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FeatureBadge("ANCS", state.ancsAvailable)
                FeatureBadge("AMS", state.amsAvailable)
            }
        }
    }
}

@Composable
private fun FeatureBadge(label: String, available: Boolean) {
    Text(
        text = label,
        style = MaterialTheme.typography.caption2,
        color = if (available) BridgeSyncGreen else Color.Gray,
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun DeviceChip(
    device: DiscoveredDevice,
    onClick: () -> Unit
) {
    Chip(
        onClick = onClick,
        label = {
            Text(
                text = device.name ?: "Unknown Device",
                maxLines = 1
            )
        },
        secondaryLabel = {
            Text(
                text = "Signal: ${device.rssi} dBm",
                color = Color.Gray
            )
        },
        icon = {
            Icon(
                imageVector = if (device.isAncsSupported) {
                    androidx.compose.material.icons.Icons.Default.PhoneIphone
                } else {
                    androidx.compose.material.icons.Icons.Default.Bluetooth
                },
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = if (device.isAncsSupported) BridgeSyncGreen else BridgeSyncBlue
            )
        },
        colors = ChipDefaults.secondaryChipColors(),
        modifier = Modifier.fillMaxWidth()
    )
}
