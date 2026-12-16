package com.bridgesync.watch.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bridgesync.watch.data.ble.BleManager
import com.bridgesync.watch.domain.model.AncsEventId
import com.bridgesync.watch.domain.model.AncsNotification
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for Notification Screen
 * 
 * Manages the list of active notifications received via ANCS
 */
@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val bleManager: BleManager
) : ViewModel() {

    // Active notifications list
    private val _notifications = MutableStateFlow<List<AncsNotification>>(emptyList())
    val notifications: StateFlow<List<AncsNotification>> = _notifications.asStateFlow()

    init {
        // Collect incoming notifications from BleManager
        viewModelScope.launch {
            bleManager.notifications.collect { notification ->
                handleNotification(notification)
            }
        }
    }

    /**
     * Handle incoming notification event
     */
    private fun handleNotification(notification: AncsNotification) {
        when (notification.eventId) {
            AncsEventId.ADDED -> {
                // Add new notification to the beginning of the list
                _notifications.value = listOf(notification) + _notifications.value.filter { 
                    it.uid != notification.uid 
                }
            }
            
            AncsEventId.MODIFIED -> {
                // Update existing notification
                _notifications.value = _notifications.value.map { 
                    if (it.uid == notification.uid) notification else it 
                }
            }
            
            AncsEventId.REMOVED -> {
                // Remove notification from list
                _notifications.value = _notifications.value.filter { 
                    it.uid != notification.uid 
                }
            }
        }
    }

    /**
     * Dismiss a notification (negative action)
     */
    fun dismissNotification(uid: Long) {
        bleManager.performNegativeAction(uid)
        // Optimistically remove from list
        _notifications.value = _notifications.value.filter { it.uid != uid }
    }

    /**
     * Perform positive action on notification
     */
    fun performPositiveAction(uid: Long) {
        bleManager.performPositiveAction(uid)
    }

    /**
     * Clear all notifications from the watch display
     * Note: This only clears locally, doesn't dismiss on iPhone
     */
    fun clearAllNotifications() {
        _notifications.value = emptyList()
    }
}
