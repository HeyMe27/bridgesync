package com.bridgesync.watch.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme

/**
 * BridgeSync color palette
 */
val BridgeSyncBlue = Color(0xFF2196F3)
val BridgeSyncGreen = Color(0xFF4CAF50)
val BridgeSyncRed = Color(0xFFF44336)
val BridgeSyncOrange = Color(0xFFFF9800)
val BridgeSyncGray = Color(0xFF9E9E9E)

/**
 * Wear OS color scheme for BridgeSync
 */
private val BridgeSyncColorPalette = Colors(
    primary = BridgeSyncBlue,
    primaryVariant = Color(0xFF1976D2),
    secondary = BridgeSyncGreen,
    secondaryVariant = Color(0xFF388E3C),
    error = BridgeSyncRed,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onError = Color.White,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF1A1A1A),
    onSurface = Color.White,
    onSurfaceVariant = BridgeSyncGray
)

/**
 * BridgeSync theme wrapper
 */
@Composable
fun BridgeSyncTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colors = BridgeSyncColorPalette,
        content = content
    )
}
