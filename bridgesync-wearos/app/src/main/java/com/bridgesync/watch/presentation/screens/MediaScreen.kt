package com.bridgesync.watch.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.wear.compose.material.*
import com.bridgesync.watch.domain.model.MediaState
import com.bridgesync.watch.domain.model.PlaybackState
import com.bridgesync.watch.presentation.theme.BridgeSyncBlue
import com.bridgesync.watch.presentation.theme.BridgeSyncGreen
import com.bridgesync.watch.presentation.viewmodel.MediaViewModel

/**
 * Media Screen - Now Playing UI with media controls
 */
@Composable
fun MediaScreen(
    onNavigateBack: () -> Unit,
    viewModel: MediaViewModel = hiltViewModel()
) {
    val mediaState by viewModel.mediaState.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()

    Scaffold(
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        timeText = { TimeText() }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (!isConnected) {
                NotConnectedView()
            } else if (!mediaState.hasTrackInfo) {
                NoMediaPlayingView()
            } else {
                NowPlayingView(
                    mediaState = mediaState,
                    onPlayPause = { viewModel.togglePlayPause() },
                    onNext = { viewModel.nextTrack() },
                    onPrevious = { viewModel.previousTrack() },
                    onVolumeUp = { viewModel.volumeUp() },
                    onVolumeDown = { viewModel.volumeDown() }
                )
            }
        }
    }
}

@Composable
private fun NotConnectedView() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = androidx.compose.material.icons.Icons.Default.BluetoothDisabled,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = Color.Gray
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Not Connected",
            style = MaterialTheme.typography.body1,
            color = Color.Gray
        )
        Text(
            text = "Connect to iPhone first",
            style = MaterialTheme.typography.caption2,
            color = Color.Gray.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun NoMediaPlayingView() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = androidx.compose.material.icons.Icons.Default.MusicNote,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = Color.Gray
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "No Media Playing",
            style = MaterialTheme.typography.body1,
            color = Color.Gray
        )
        Text(
            text = "Play something on iPhone",
            style = MaterialTheme.typography.caption2,
            color = Color.Gray.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun NowPlayingView(
    mediaState: MediaState,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onVolumeUp: () -> Unit,
    onVolumeDown: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Player name
        mediaState.playerName?.let { player ->
            Text(
                text = player,
                style = MaterialTheme.typography.caption2,
                color = BridgeSyncBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        // Track title
        Text(
            text = mediaState.title ?: "Unknown Track",
            style = MaterialTheme.typography.title3,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        // Artist
        mediaState.artist?.let { artist ->
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = artist,
                style = MaterialTheme.typography.body2,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Album
        mediaState.album?.let { album ->
            Text(
                text = album,
                style = MaterialTheme.typography.caption2,
                color = Color.Gray.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Progress bar
        if (mediaState.duration > 0) {
            ProgressIndicator(
                progress = mediaState.getProgress(),
                elapsedTime = mediaState.formatElapsedTime(),
                duration = mediaState.formatDuration()
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Playback controls
        PlaybackControls(
            isPlaying = mediaState.isPlaying,
            onPlayPause = onPlayPause,
            onNext = onNext,
            onPrevious = onPrevious
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Volume controls
        VolumeControls(
            onVolumeUp = onVolumeUp,
            onVolumeDown = onVolumeDown
        )
    }
}

@Composable
private fun ProgressIndicator(
    progress: Float,
    elapsedTime: String,
    duration: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.Gray.copy(alpha = 0.3f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(BridgeSyncBlue)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Time labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = elapsedTime,
                style = MaterialTheme.typography.caption2,
                color = Color.Gray
            )
            Text(
                text = duration,
                style = MaterialTheme.typography.caption2,
                color = Color.Gray
            )
        }
    }
}

@Composable
private fun PlaybackControls(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Previous button
        Button(
            onClick = onPrevious,
            modifier = Modifier.size(40.dp),
            colors = ButtonDefaults.secondaryButtonColors()
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.SkipPrevious,
                contentDescription = "Previous",
                modifier = Modifier.size(24.dp)
            )
        }

        // Play/Pause button (larger)
        Button(
            onClick = onPlayPause,
            modifier = Modifier.size(52.dp),
            colors = ButtonDefaults.primaryButtonColors(
                backgroundColor = BridgeSyncBlue
            )
        ) {
            Icon(
                imageVector = if (isPlaying) {
                    androidx.compose.material.icons.Icons.Default.Pause
                } else {
                    androidx.compose.material.icons.Icons.Default.PlayArrow
                },
                contentDescription = if (isPlaying) "Pause" else "Play",
                modifier = Modifier.size(32.dp)
            )
        }

        // Next button
        Button(
            onClick = onNext,
            modifier = Modifier.size(40.dp),
            colors = ButtonDefaults.secondaryButtonColors()
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.SkipNext,
                contentDescription = "Next",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun VolumeControls(
    onVolumeUp: () -> Unit,
    onVolumeDown: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Volume down
        CompactButton(
            onClick = onVolumeDown,
            colors = ButtonDefaults.secondaryButtonColors()
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.VolumeDown,
                contentDescription = "Volume Down",
                modifier = Modifier.size(20.dp)
            )
        }

        // Volume label
        Text(
            text = "Volume",
            style = MaterialTheme.typography.caption2,
            color = Color.Gray
        )

        // Volume up
        CompactButton(
            onClick = onVolumeUp,
            colors = ButtonDefaults.secondaryButtonColors()
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.VolumeUp,
                contentDescription = "Volume Up",
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
