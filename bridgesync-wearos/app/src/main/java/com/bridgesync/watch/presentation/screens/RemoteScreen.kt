package com.bridgesync.watch.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.*
import com.bridgesync.watch.domain.model.CameraStatus
import com.bridgesync.watch.domain.model.ConnectionState
import com.bridgesync.watch.domain.model.MediaState
import com.bridgesync.watch.presentation.viewmodel.RemoteViewModel

/**
 * BridgeRemote Home Screen
 * 
 * Entry point to Camera Remote and Music Remote
 */
@Composable
fun RemoteHomeScreen(
    viewModel: RemoteViewModel = hiltViewModel(),
    onNavigateToCamera: () -> Unit = {},
    onNavigateToMusic: () -> Unit = {},
    onNavigateBack: () -> Unit = {}
) {
    val connectionState by viewModel.connectionState.collectAsState()
    val mediaState by viewModel.mediaState.collectAsState()
    val isConnected = connectionState is ConnectionState.Connected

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
                    text = "BridgeRemote",
                    style = MaterialTheme.typography.title2,
                    color = Color(0xFF4FC3F7),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Camera Remote Card
            item {
                RemoteCard(
                    title = "Camera",
                    icon = "📸",
                    subtitle = if (isConnected) "Tap to control" else "Not connected",
                    color = Color(0xFFE91E63),
                    enabled = isConnected,
                    onClick = onNavigateToCamera
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Music Remote Card
            item {
                RemoteCard(
                    title = "Music",
                    icon = "🎵",
                    subtitle = if (mediaState.isPlaying) "▶ ${mediaState.trackTitle ?: "Playing"}" 
                              else "⏸ ${mediaState.trackTitle ?: "Paused"}",
                    color = Color(0xFF9C27B0),
                    enabled = isConnected,
                    onClick = onNavigateToMusic
                )
            }

            // Connection status
            if (!isConnected) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Connect to iPhone to use remotes",
                        style = MaterialTheme.typography.caption2,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoteCard(
    title: String,
    icon: String,
    subtitle: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) Color(0xFF1A1A2E) else Color(0xFF0D0D15))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = if (enabled) 0.2f else 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = icon,
                    fontSize = 24.sp
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.title3,
                    color = if (enabled) Color.White else Color.Gray,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.caption2,
                    color = if (enabled) color else Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Camera Remote Screen
 */
@Composable
fun CameraRemoteScreen(
    viewModel: RemoteViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val cameraState by viewModel.cameraState.collectAsState()
    val selectedTimer by viewModel.selectedTimer.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val isConnected = connectionState is ConnectionState.Connected

    // Open camera on screen entry
    LaunchedEffect(Unit) {
        viewModel.openCamera()
    }

    // Close camera on screen exit
    DisposableEffect(Unit) {
        onDispose {
            viewModel.closeCamera()
        }
    }

    Scaffold(
        timeText = { TimeText() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Status text
            Text(
                text = when (cameraState.status) {
                    CameraStatus.CLOSED -> "Opening camera..."
                    CameraStatus.READY -> "Ready"
                    CameraStatus.COUNTDOWN -> "${cameraState.countdownRemaining}"
                    CameraStatus.CAPTURING -> "Capturing..."
                    CameraStatus.CAPTURED -> "✓ Captured!"
                    CameraStatus.ERROR -> "Error"
                },
                style = if (cameraState.status == CameraStatus.COUNTDOWN) 
                    MaterialTheme.typography.display1 
                else 
                    MaterialTheme.typography.title3,
                color = when (cameraState.status) {
                    CameraStatus.CAPTURED -> Color(0xFF4CAF50)
                    CameraStatus.ERROR -> Color(0xFFF44336)
                    CameraStatus.COUNTDOWN -> Color(0xFFFF9800)
                    else -> Color.White
                },
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Large Shutter Button
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE91E63))
                    .border(4.dp, Color.White, CircleShape)
                    .clickable(
                        enabled = isConnected && cameraState.status != CameraStatus.CAPTURING
                    ) {
                        viewModel.capturePhoto()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "📷",
                    fontSize = 32.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Timer Selection Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimerButton(seconds = 0, selected = selectedTimer == 0) {
                    viewModel.setTimer(0)
                }
                TimerButton(seconds = 3, selected = selectedTimer == 3) {
                    viewModel.setTimer(3)
                }
                TimerButton(seconds = 5, selected = selectedTimer == 5) {
                    viewModel.setTimer(5)
                }
                TimerButton(seconds = 10, selected = selectedTimer == 10) {
                    viewModel.setTimer(10)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Switch Camera Button
            CompactChip(
                onClick = { viewModel.switchCamera() },
                label = { 
                    Text(
                        text = if (cameraState.isFrontCamera) "🔄 Back" else "🔄 Front",
                        fontSize = 12.sp
                    ) 
                },
                enabled = isConnected
            )
        }
    }
}

@Composable
private fun TimerButton(
    seconds: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (selected) Color(0xFF4FC3F7) else Color(0xFF333344))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (seconds == 0) "⚡" else "${seconds}s",
            fontSize = 12.sp,
            color = if (selected) Color.Black else Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Music Remote Screen
 */
@Composable
fun MusicRemoteScreen(
    viewModel: RemoteViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val mediaState by viewModel.mediaState.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val isConnected = connectionState is ConnectionState.Connected

    Scaffold(
        timeText = { TimeText() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Track info
            Text(
                text = mediaState.trackTitle ?: "No track",
                style = MaterialTheme.typography.title3,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = mediaState.artist ?: "Unknown artist",
                style = MaterialTheme.typography.caption1,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Playback controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Previous
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF333344))
                        .clickable(enabled = isConnected) { viewModel.previousTrack() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "⏮", fontSize = 20.sp)
                }

                // Play/Pause
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF9C27B0))
                        .clickable(enabled = isConnected) { viewModel.playPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (mediaState.isPlaying) "⏸" else "▶",
                        fontSize = 28.sp
                    )
                }

                // Next
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF333344))
                        .clickable(enabled = isConnected) { viewModel.nextTrack() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "⏭", fontSize = 20.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // App name
            if (mediaState.appName != null) {
                Text(
                    text = "Playing from ${mediaState.appName}",
                    style = MaterialTheme.typography.caption2,
                    color = Color(0xFF666666)
                )
            }

            // Connection status
            if (!isConnected) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Not connected",
                    style = MaterialTheme.typography.caption2,
                    color = Color(0xFFF44336)
                )
            }
        }
    }
}
