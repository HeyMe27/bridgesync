package com.bridgesync.watch.presentation.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.*
import com.bridgesync.watch.domain.model.ConnectionState
import com.bridgesync.watch.domain.model.NavigationState
import com.bridgesync.watch.domain.model.TurnDirection
import com.bridgesync.watch.presentation.viewmodel.NavigationViewModel

/**
 * BridgeMaps Navigation Screen
 * 
 * Turn-by-turn card UI with direction arrow, distance, ETA, and progress bar
 */
@Composable
fun NavigationScreen(
    viewModel: NavigationViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val connectionState by viewModel.connectionState.collectAsState()
    val navigationState by viewModel.navigationState.collectAsState()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()

    if (navigationState.isActive) {
        // Active Navigation View
        ActiveNavigationScreen(
            navigationState = navigationState,
            hapticsEnabled = hapticsEnabled,
            onPause = { viewModel.pauseNavigation() },
            onResume = { viewModel.resumeNavigation() },
            onStop = { viewModel.stopNavigation() },
            onToggleHaptics = { viewModel.toggleHaptics() }
        )
    } else {
        // Waiting for Navigation View
        WaitingForNavigationScreen(
            connectionState = connectionState,
            onNavigateBack = onNavigateBack
        )
    }
}

@Composable
private fun ActiveNavigationScreen(
    navigationState: NavigationState,
    hapticsEnabled: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    val listState = rememberScalingLazyListState()

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) }
    ) {
        ScalingLazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 24.dp)
        ) {
            // Main Turn Card
            item {
                TurnCard(navigationState = navigationState)
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Progress Bar
            item {
                NavigationProgressBar(
                    progress = navigationState.progressPercent / 100f,
                    remainingDistance = navigationState.remainingDistanceText,
                    eta = navigationState.etaText
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Control Buttons Row
            item {
                NavigationControls(
                    isPaused = navigationState.isPaused,
                    hapticsEnabled = hapticsEnabled,
                    onPause = onPause,
                    onResume = onResume,
                    onStop = onStop,
                    onToggleHaptics = onToggleHaptics
                )
            }
        }
    }
}

@Composable
private fun TurnCard(navigationState: NavigationState) {
    val currentStep = navigationState.currentStep
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1A1A2E))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Direction Arrow
            DirectionArrow(
                direction = currentStep?.direction ?: TurnDirection.STRAIGHT,
                modifier = Modifier.size(64.dp)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Distance to next turn
            Text(
                text = navigationState.distanceToNextTurnText,
                style = MaterialTheme.typography.display2,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4FC3F7)
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            // Turn instruction
            Text(
                text = currentStep?.instruction ?: "Continue",
                style = MaterialTheme.typography.body1,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            
            // Street name (if available)
            currentStep?.streetName?.let { street ->
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = street,
                    style = MaterialTheme.typography.caption2,
                    color = Color(0xFFB0B0B0),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            // Paused indicator
            if (navigationState.isPaused) {
                Spacer(modifier = Modifier.height(8.dp))
                PausedIndicator()
            }
        }
    }
}

@Composable
private fun DirectionArrow(
    direction: TurnDirection,
    modifier: Modifier = Modifier
) {
    val arrowColor = when (direction) {
        TurnDirection.ARRIVE -> Color(0xFF4CAF50)
        TurnDirection.U_TURN_LEFT, TurnDirection.U_TURN_RIGHT -> Color(0xFFFF9800)
        else -> Color(0xFF4FC3F7)
    }

    Canvas(modifier = modifier) {
        val centerX = size.width / 2
        val centerY = size.height / 2
        val arrowSize = size.minDimension * 0.4f

        // Rotate based on direction
        val rotation = when (direction) {
            TurnDirection.STRAIGHT -> 0f
            TurnDirection.SLIGHT_RIGHT -> 30f
            TurnDirection.RIGHT -> 90f
            TurnDirection.SHARP_RIGHT -> 135f
            TurnDirection.U_TURN_RIGHT -> 180f
            TurnDirection.U_TURN_LEFT -> 180f
            TurnDirection.SHARP_LEFT -> -135f
            TurnDirection.LEFT -> -90f
            TurnDirection.SLIGHT_LEFT -> -30f
            TurnDirection.ROUNDABOUT -> 0f
            TurnDirection.ARRIVE -> 0f
            TurnDirection.UNKNOWN -> 0f
        }

        rotate(rotation, Offset(centerX, centerY)) {
            when (direction) {
                TurnDirection.ARRIVE -> {
                    // Destination marker (circle with dot)
                    drawCircle(
                        color = arrowColor,
                        radius = arrowSize * 0.8f,
                        center = Offset(centerX, centerY),
                        style = Stroke(width = 4.dp.toPx())
                    )
                    drawCircle(
                        color = arrowColor,
                        radius = arrowSize * 0.3f,
                        center = Offset(centerX, centerY),
                        style = Fill
                    )
                }
                TurnDirection.ROUNDABOUT -> {
                    // Roundabout symbol
                    drawCircle(
                        color = arrowColor,
                        radius = arrowSize * 0.6f,
                        center = Offset(centerX, centerY),
                        style = Stroke(width = 3.dp.toPx())
                    )
                    // Arrow on the circle
                    val arrowPath = Path().apply {
                        moveTo(centerX + arrowSize * 0.5f, centerY - arrowSize * 0.3f)
                        lineTo(centerX + arrowSize * 0.7f, centerY)
                        lineTo(centerX + arrowSize * 0.5f, centerY + arrowSize * 0.3f)
                    }
                    drawPath(arrowPath, arrowColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                }
                TurnDirection.U_TURN_LEFT, TurnDirection.U_TURN_RIGHT -> {
                    // U-turn arrow
                    val path = Path().apply {
                        moveTo(centerX - arrowSize * 0.3f, centerY + arrowSize)
                        lineTo(centerX - arrowSize * 0.3f, centerY - arrowSize * 0.3f)
                        // Arc
                        arcTo(
                            rect = androidx.compose.ui.geometry.Rect(
                                centerX - arrowSize * 0.3f,
                                centerY - arrowSize,
                                centerX + arrowSize * 0.3f,
                                centerY - arrowSize * 0.3f
                            ),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = -180f,
                            forceMoveTo = false
                        )
                        lineTo(centerX + arrowSize * 0.3f, centerY + arrowSize * 0.5f)
                    }
                    drawPath(path, arrowColor, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
                    
                    // Arrow head
                    val arrowHead = Path().apply {
                        moveTo(centerX, centerY + arrowSize * 0.5f)
                        lineTo(centerX + arrowSize * 0.3f, centerY + arrowSize * 0.5f)
                        lineTo(centerX + arrowSize * 0.15f, centerY + arrowSize * 0.8f)
                        close()
                    }
                    drawPath(arrowHead, arrowColor)
                }
                else -> {
                    // Standard arrow pointing up (rotated as needed)
                    val arrowPath = Path().apply {
                        // Arrow head
                        moveTo(centerX, centerY - arrowSize)
                        lineTo(centerX - arrowSize * 0.5f, centerY)
                        lineTo(centerX - arrowSize * 0.2f, centerY)
                        lineTo(centerX - arrowSize * 0.2f, centerY + arrowSize)
                        lineTo(centerX + arrowSize * 0.2f, centerY + arrowSize)
                        lineTo(centerX + arrowSize * 0.2f, centerY)
                        lineTo(centerX + arrowSize * 0.5f, centerY)
                        close()
                    }
                    drawPath(arrowPath, arrowColor)
                }
            }
        }
    }
}

@Composable
private fun NavigationProgressBar(
    progress: Float,
    remainingDistance: String,
    eta: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF333344))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF4FC3F7))
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Distance and ETA row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Remaining distance
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = remainingDistance,
                    style = MaterialTheme.typography.caption1,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "remaining",
                    style = MaterialTheme.typography.caption2,
                    color = Color.Gray
                )
            }

            // ETA
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = eta,
                    style = MaterialTheme.typography.caption1,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4CAF50)
                )
                Text(
                    text = "ETA",
                    style = MaterialTheme.typography.caption2,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun PausedIndicator() {
    // Pulsing animation for paused state
    val infiniteTransition = rememberInfiniteTransition(label = "paused")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFFF9800).copy(alpha = alpha * 0.3f))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "⏸",
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "PAUSED",
            style = MaterialTheme.typography.caption2,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFF9800)
        )
    }
}

@Composable
private fun NavigationControls(
    isPaused: Boolean,
    hapticsEnabled: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Stop Button
        Button(
            onClick = onStop,
            colors = ButtonDefaults.buttonColors(
                backgroundColor = Color(0xFFF44336)
            ),
            modifier = Modifier.size(40.dp)
        ) {
            Text("✕", fontSize = 16.sp)
        }

        // Pause/Resume Button
        Button(
            onClick = { if (isPaused) onResume() else onPause() },
            colors = ButtonDefaults.buttonColors(
                backgroundColor = if (isPaused) Color(0xFF4CAF50) else Color(0xFFFF9800)
            ),
            modifier = Modifier.size(48.dp)
        ) {
            Text(
                text = if (isPaused) "▶" else "⏸",
                fontSize = 18.sp
            )
        }

        // Haptics Toggle Button
        Button(
            onClick = onToggleHaptics,
            colors = ButtonDefaults.buttonColors(
                backgroundColor = if (hapticsEnabled) Color(0xFF4FC3F7) else Color(0xFF555555)
            ),
            modifier = Modifier.size(40.dp)
        ) {
            Text(
                text = if (hapticsEnabled) "📳" else "🔇",
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun WaitingForNavigationScreen(
    connectionState: ConnectionState,
    onNavigateBack: () -> Unit
) {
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
                    text = "BridgeMaps",
                    style = MaterialTheme.typography.title2,
                    color = Color(0xFF4FC3F7),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Connection Status
            item {
                val isConnected = connectionState is ConnectionState.Connected
                ConnectionIndicator(isConnected = isConnected)
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Navigation icon
            item {
                NavigationWaitingIcon()
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Instructions
            item {
                Text(
                    text = when (connectionState) {
                        is ConnectionState.Connected -> "Start navigation on your iPhone"
                        else -> "Connect to iPhone first"
                    },
                    style = MaterialTheme.typography.body1,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            item {
                Text(
                    text = when (connectionState) {
                        is ConnectionState.Connected -> "Turn-by-turn directions will appear here"
                        else -> "Swipe right to go back"
                    },
                    style = MaterialTheme.typography.caption2,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ConnectionIndicator(isConnected: Boolean) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1A1A2E))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (isConnected) Color(0xFF4CAF50) else Color(0xFFF44336))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (isConnected) "iPhone Connected" else "Not Connected",
            style = MaterialTheme.typography.caption1,
            color = Color.White
        )
    }
}

@Composable
private fun NavigationWaitingIcon() {
    // Pulsing animation
    val infiniteTransition = rememberInfiniteTransition(label = "waiting")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .size((64 * scale).dp)
            .clip(CircleShape)
            .background(Color(0xFF1A1A2E)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(40.dp)) {
            val centerX = size.width / 2
            val centerY = size.height / 2
            val arrowSize = size.minDimension * 0.4f

            // Draw navigation arrow
            val arrowPath = Path().apply {
                moveTo(centerX, centerY - arrowSize)
                lineTo(centerX - arrowSize * 0.5f, centerY + arrowSize * 0.5f)
                lineTo(centerX, centerY + arrowSize * 0.2f)
                lineTo(centerX + arrowSize * 0.5f, centerY + arrowSize * 0.5f)
                close()
            }
            drawPath(arrowPath, Color(0xFF4FC3F7))
        }
    }
}
