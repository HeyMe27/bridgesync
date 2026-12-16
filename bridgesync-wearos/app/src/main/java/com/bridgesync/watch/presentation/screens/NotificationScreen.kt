package com.bridgesync.watch.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.wear.compose.material.*
import com.bridgesync.watch.domain.model.AncsCategory
import com.bridgesync.watch.domain.model.AncsNotification
import com.bridgesync.watch.presentation.theme.BridgeSyncBlue
import com.bridgesync.watch.presentation.theme.BridgeSyncGreen
import com.bridgesync.watch.presentation.theme.BridgeSyncRed
import com.bridgesync.watch.presentation.viewmodel.NotificationViewModel

/**
 * Notification Screen - Displays iPhone notifications on the watch
 */
@Composable
fun NotificationScreen(
    onNavigateBack: () -> Unit,
    viewModel: NotificationViewModel = hiltViewModel()
) {
    val notifications by viewModel.notifications.collectAsState()
    val scalingLazyListState = rememberScalingLazyListState()

    Scaffold(
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = scalingLazyListState) },
        timeText = { TimeText() }
    ) {
        if (notifications.isEmpty()) {
            EmptyNotificationsView()
        } else {
            ScalingLazyColumn(
                state = scalingLazyListState,
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(
                    top = 32.dp,
                    start = 8.dp,
                    end = 8.dp,
                    bottom = 32.dp
                )
            ) {
                item {
                    Text(
                        text = "Notifications",
                        style = MaterialTheme.typography.title3,
                        color = BridgeSyncBlue
                    )
                }

                item {
                    Text(
                        text = "${notifications.size} notification${if (notifications.size != 1) "s" else ""}",
                        style = MaterialTheme.typography.caption2,
                        color = Color.Gray
                    )
                }

                items(notifications.size) { index ->
                    NotificationCard(
                        notification = notifications[index],
                        onDismiss = { viewModel.dismissNotification(notifications[index].uid) },
                        onPositiveAction = { viewModel.performPositiveAction(notifications[index].uid) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    CompactChip(
                        onClick = { viewModel.clearAllNotifications() },
                        label = { Text("Clear All") },
                        colors = ChipDefaults.secondaryChipColors()
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyNotificationsView() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.Notifications,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = Color.Gray
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No notifications",
                style = MaterialTheme.typography.body1,
                color = Color.Gray
            )
            Text(
                text = "You're all caught up!",
                style = MaterialTheme.typography.caption2,
                color = Color.Gray.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun NotificationCard(
    notification: AncsNotification,
    onDismiss: () -> Unit,
    onPositiveAction: () -> Unit
) {
    Card(
        onClick = { /* Show notification detail */ },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Header row with app icon and name
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Category indicator
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = getCategoryColor(notification.category),
                            shape = CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                
                // App name
                Text(
                    text = notification.getAppName(),
                    style = MaterialTheme.typography.caption1,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                
                // Time
                notification.date?.let { date ->
                    Text(
                        text = formatNotificationTime(date),
                        style = MaterialTheme.typography.caption2,
                        color = Color.Gray.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Title
            notification.title?.let { title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.body1,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Message preview
            notification.message?.let { message ->
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.caption2,
                    color = Color.Gray,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Action buttons
            if (notification.hasNegativeAction || notification.hasPositiveAction) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (notification.hasNegativeAction) {
                        CompactChip(
                            onClick = onDismiss,
                            label = { 
                                Text(
                                    text = notification.negativeActionLabel ?: "Dismiss",
                                    maxLines = 1
                                )
                            },
                            colors = ChipDefaults.secondaryChipColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    if (notification.hasPositiveAction) {
                        CompactChip(
                            onClick = onPositiveAction,
                            label = { 
                                Text(
                                    text = notification.positiveActionLabel ?: "Open",
                                    maxLines = 1
                                )
                            },
                            colors = ChipDefaults.primaryChipColors(
                                backgroundColor = BridgeSyncBlue
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Get color based on notification category
 */
private fun getCategoryColor(category: AncsCategory): Color {
    return when (category) {
        AncsCategory.INCOMING_CALL -> BridgeSyncGreen
        AncsCategory.MISSED_CALL -> BridgeSyncRed
        AncsCategory.VOICEMAIL -> Color(0xFFFF9800)
        AncsCategory.SOCIAL -> Color(0xFF2196F3)
        AncsCategory.SCHEDULE -> Color(0xFF9C27B0)
        AncsCategory.EMAIL -> Color(0xFF00BCD4)
        AncsCategory.NEWS -> Color(0xFF607D8B)
        AncsCategory.HEALTH -> Color(0xFFE91E63)
        AncsCategory.BUSINESS -> Color(0xFF795548)
        AncsCategory.LOCATION -> Color(0xFF4CAF50)
        AncsCategory.ENTERTAINMENT -> Color(0xFFFF5722)
        AncsCategory.OTHER -> Color.Gray
    }
}

/**
 * Format notification timestamp for display
 */
private fun formatNotificationTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    
    return when {
        diff < 60_000 -> "now"
        diff < 3600_000 -> "${diff / 60_000}m"
        diff < 86400_000 -> "${diff / 3600_000}h"
        else -> "${diff / 86400_000}d"
    }
}
