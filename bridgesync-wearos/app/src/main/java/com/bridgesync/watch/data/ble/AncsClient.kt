package com.bridgesync.watch.data.ble

import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattService
import android.os.Build
import android.util.Log
import com.bridgesync.watch.domain.model.AncsCategory
import com.bridgesync.watch.domain.model.AncsEventId
import com.bridgesync.watch.domain.model.AncsNotification
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * ANCS Client - Apple Notification Center Service Protocol Implementation
 * 
 * Handles:
 * - Parsing Notification Source events
 * - Requesting notification attributes via Control Point
 * - Assembling fragmented Data Source responses
 * - Emitting complete notifications to UI
 * - Notification deduplication
 * 
 * Based on Apple ANCS Specification and k97/WearBridge patterns (MIT License)
 */
class AncsClient(
    private val dataAssembler: AncsDataAssembler = AncsDataAssembler()
) {
    companion object {
        private const val TAG = "AncsClient"
        
        // Attribute request lengths (max lengths for title, subtitle, message)
        private const val MAX_TITLE_LENGTH = 64
        private const val MAX_SUBTITLE_LENGTH = 32
        private const val MAX_MESSAGE_LENGTH = 256
    }

    // Notification events
    private val _notifications = MutableSharedFlow<AncsNotification>(extraBufferCapacity = 64)
    val notifications: SharedFlow<AncsNotification> = _notifications.asSharedFlow()

    // Pending notification requests (UID -> partial notification data)
    private val pendingNotifications = ConcurrentHashMap<Long, PendingNotification>()

    // Recent notifications for deduplication (key -> timestamp)
    private val recentNotifications = ConcurrentHashMap<String, Long>()

    // Connected state
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    // GATT references
    private var gatt: BluetoothGatt? = null
    private var controlPointCharacteristic: BluetoothGattCharacteristic? = null

    /**
     * Initialize the ANCS client with GATT connection and service
     */
    fun initialize(gatt: BluetoothGatt, service: BluetoothGattService) {
        this.gatt = gatt
        this.controlPointCharacteristic = service.getCharacteristic(BleConstants.ANCS_CONTROL_POINT_UUID)
        _isConnected.value = true
        Log.d(TAG, "ANCS Client initialized, Control Point available: ${controlPointCharacteristic != null}")
    }

    /**
     * Clean up resources
     */
    fun disconnect() {
        gatt = null
        controlPointCharacteristic = null
        pendingNotifications.clear()
        _isConnected.value = false
        Log.d(TAG, "ANCS Client disconnected")
    }

    /**
     * Handle Notification Source characteristic notification
     * 
     * Format: [EventID:1][EventFlags:1][CategoryID:1][CategoryCount:1][NotificationUID:4]
     */
    fun handleNotificationSource(data: ByteArray) {
        if (data.size < 8) {
            Log.w(TAG, "Invalid Notification Source data: ${data.size} bytes")
            return
        }

        val eventId = AncsEventId.fromByte(data[0])
        val eventFlags = data[1].toInt() and 0xFF
        val categoryId = AncsCategory.fromByte(data[2])
        val categoryCount = data[3].toInt() and 0xFF
        val notificationUid = bytesToUInt32(data, 4)

        Log.d(TAG, "Notification Source: event=$eventId, flags=$eventFlags, category=$categoryId, count=$categoryCount, uid=$notificationUid")

        when (eventId) {
            AncsEventId.ADDED, AncsEventId.MODIFIED -> {
                // Create pending notification and request attributes
                val pending = PendingNotification(
                    uid = notificationUid,
                    eventId = eventId,
                    category = categoryId,
                    eventFlags = eventFlags,
                    timestamp = System.currentTimeMillis()
                )
                pendingNotifications[notificationUid] = pending
                
                // Request notification attributes
                requestNotificationAttributes(notificationUid)
            }
            
            AncsEventId.REMOVED -> {
                // Emit removal event
                pendingNotifications.remove(notificationUid)
                _notifications.tryEmit(
                    AncsNotification(
                        uid = notificationUid,
                        eventId = AncsEventId.REMOVED,
                        category = categoryId,
                        appIdentifier = null,
                        title = null,
                        subtitle = null,
                        message = null,
                        date = null,
                        positiveActionLabel = null,
                        negativeActionLabel = null
                    )
                )
            }
            
            null -> {
                Log.w(TAG, "Unknown event ID: ${data[0]}")
            }
        }
    }

    /**
     * Handle Data Source characteristic notification (fragmented responses)
     */
    fun handleDataSource(data: ByteArray) {
        if (data.isEmpty()) return

        // First byte is command ID
        val commandId = data[0]
        
        if (commandId == BleConstants.ANCS_CMD_GET_NOTIFICATION_ATTRIBUTES) {
            // Pass to assembler for fragment handling
            val completeData = dataAssembler.addFragment(data)
            if (completeData != null) {
                parseNotificationAttributes(completeData)
            }
        } else if (commandId == BleConstants.ANCS_CMD_GET_APP_ATTRIBUTES) {
            // App attributes response (optional feature)
            Log.d(TAG, "App attributes response received")
        }
    }

    /**
     * Request notification attributes via Control Point
     */
    private fun requestNotificationAttributes(uid: Long) {
        val controlPoint = controlPointCharacteristic ?: run {
            Log.w(TAG, "Control Point not available")
            return
        }
        val gatt = this.gatt ?: return

        // Build the attribute request
        // Format: [CommandID:1][NotificationUID:4][AttributeID:1][MaxLen:2]...
        val request = buildAttributeRequest(uid)
        
        Log.d(TAG, "Requesting attributes for notification $uid (${request.size} bytes)")

        // Write to Control Point
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(
                controlPoint,
                request,
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            )
        } else {
            @Suppress("DEPRECATION")
            controlPoint.value = request
            @Suppress("DEPRECATION")
            controlPoint.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(controlPoint)
        }
    }

    /**
     * Build attribute request packet
     */
    private fun buildAttributeRequest(uid: Long): ByteArray {
        val buffer = mutableListOf<Byte>()
        
        // Command ID
        buffer.add(BleConstants.ANCS_CMD_GET_NOTIFICATION_ATTRIBUTES)
        
        // Notification UID (4 bytes, little-endian)
        buffer.add((uid and 0xFF).toByte())
        buffer.add(((uid shr 8) and 0xFF).toByte())
        buffer.add(((uid shr 16) and 0xFF).toByte())
        buffer.add(((uid shr 24) and 0xFF).toByte())
        
        // Request App Identifier (no max length)
        buffer.add(BleConstants.ANCS_ATTR_APP_IDENTIFIER)
        
        // Request Title with max length
        buffer.add(BleConstants.ANCS_ATTR_TITLE)
        buffer.add((MAX_TITLE_LENGTH and 0xFF).toByte())
        buffer.add(((MAX_TITLE_LENGTH shr 8) and 0xFF).toByte())
        
        // Request Subtitle with max length
        buffer.add(BleConstants.ANCS_ATTR_SUBTITLE)
        buffer.add((MAX_SUBTITLE_LENGTH and 0xFF).toByte())
        buffer.add(((MAX_SUBTITLE_LENGTH shr 8) and 0xFF).toByte())
        
        // Request Message with max length
        buffer.add(BleConstants.ANCS_ATTR_MESSAGE)
        buffer.add((MAX_MESSAGE_LENGTH and 0xFF).toByte())
        buffer.add(((MAX_MESSAGE_LENGTH shr 8) and 0xFF).toByte())
        
        // Request Date (no max length)
        buffer.add(BleConstants.ANCS_ATTR_DATE)
        
        // Request Positive Action Label
        buffer.add(BleConstants.ANCS_ATTR_POSITIVE_ACTION_LABEL)
        buffer.add((32 and 0xFF).toByte())
        buffer.add(((32 shr 8) and 0xFF).toByte())
        
        // Request Negative Action Label
        buffer.add(BleConstants.ANCS_ATTR_NEGATIVE_ACTION_LABEL)
        buffer.add((32 and 0xFF).toByte())
        buffer.add(((32 shr 8) and 0xFF).toByte())
        
        return buffer.toByteArray()
    }

    /**
     * Parse complete notification attributes from Data Source response
     */
    private fun parseNotificationAttributes(data: ByteArray) {
        if (data.size < 5) {
            Log.w(TAG, "Invalid attributes data: too short")
            return
        }

        // Skip command ID (1 byte)
        // Read UID (4 bytes)
        val uid = bytesToUInt32(data, 1)
        
        val pending = pendingNotifications[uid] ?: run {
            Log.w(TAG, "No pending notification for UID $uid")
            return
        }

        // Parse attributes starting at offset 5
        var offset = 5
        var appIdentifier: String? = null
        var title: String? = null
        var subtitle: String? = null
        var message: String? = null
        var date: String? = null
        var positiveLabel: String? = null
        var negativeLabel: String? = null

        while (offset < data.size) {
            if (offset + 3 > data.size) break
            
            val attrId = data[offset]
            val attrLength = (data[offset + 1].toInt() and 0xFF) or 
                           ((data[offset + 2].toInt() and 0xFF) shl 8)
            offset += 3
            
            if (offset + attrLength > data.size) {
                Log.w(TAG, "Truncated attribute data")
                break
            }
            
            val attrValue = if (attrLength > 0) {
                String(data, offset, attrLength, Charsets.UTF_8)
            } else null
            
            offset += attrLength

            when (attrId) {
                BleConstants.ANCS_ATTR_APP_IDENTIFIER -> appIdentifier = attrValue
                BleConstants.ANCS_ATTR_TITLE -> title = attrValue
                BleConstants.ANCS_ATTR_SUBTITLE -> subtitle = attrValue
                BleConstants.ANCS_ATTR_MESSAGE -> message = attrValue
                BleConstants.ANCS_ATTR_DATE -> date = attrValue
                BleConstants.ANCS_ATTR_POSITIVE_ACTION_LABEL -> positiveLabel = attrValue
                BleConstants.ANCS_ATTR_NEGATIVE_ACTION_LABEL -> negativeLabel = attrValue
            }
        }

        Log.d(TAG, "Parsed notification: app=$appIdentifier, title=$title, msg=${message?.take(30)}...")

        // Check for deduplication
        val dedupeKey = "$appIdentifier:$title"
        if (shouldDeduplicate(dedupeKey)) {
            Log.d(TAG, "Deduplicated notification: $dedupeKey")
            pendingNotifications.remove(uid)
            return
        }

        // Create complete notification
        val notification = AncsNotification(
            uid = uid,
            eventId = pending.eventId,
            category = pending.category,
            appIdentifier = appIdentifier,
            title = title,
            subtitle = subtitle,
            message = message,
            date = parseAncsDate(date),
            positiveActionLabel = positiveLabel,
            negativeActionLabel = negativeLabel,
            hasPositiveAction = (pending.eventFlags and 0x02) != 0,
            hasNegativeAction = (pending.eventFlags and 0x04) != 0,
            timestamp = pending.timestamp
        )

        // Remove from pending and emit
        pendingNotifications.remove(uid)
        _notifications.tryEmit(notification)
        
        Log.d(TAG, "Emitted notification: ${notification.getAppName()} - $title")
    }

    /**
     * Perform notification action (positive or negative)
     */
    fun performNotificationAction(uid: Long, isPositive: Boolean) {
        val controlPoint = controlPointCharacteristic ?: return
        val gatt = this.gatt ?: return

        val actionId = if (isPositive) {
            BleConstants.ANCS_ACTION_POSITIVE
        } else {
            BleConstants.ANCS_ACTION_NEGATIVE
        }

        val command = byteArrayOf(
            BleConstants.ANCS_CMD_PERFORM_NOTIFICATION_ACTION,
            (uid and 0xFF).toByte(),
            ((uid shr 8) and 0xFF).toByte(),
            ((uid shr 16) and 0xFF).toByte(),
            ((uid shr 24) and 0xFF).toByte(),
            actionId
        )

        Log.d(TAG, "Performing action $actionId on notification $uid")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(
                controlPoint,
                command,
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            )
        } else {
            @Suppress("DEPRECATION")
            controlPoint.value = command
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(controlPoint)
        }
    }

    /**
     * Check if notification should be deduplicated
     */
    private fun shouldDeduplicate(key: String): Boolean {
        val now = System.currentTimeMillis()
        val lastTime = recentNotifications[key]
        
        // Clean old entries
        recentNotifications.entries.removeIf { now - it.value > BleConstants.NOTIFICATION_DEDUPE_WINDOW_MS }
        
        if (lastTime != null && now - lastTime < BleConstants.NOTIFICATION_DEDUPE_WINDOW_MS) {
            return true
        }
        
        recentNotifications[key] = now
        return false
    }

    /**
     * Parse ANCS date string to timestamp
     * Format: yyyyMMdd'T'HHmmss
     */
    private fun parseAncsDate(dateStr: String?): Long? {
        if (dateStr.isNullOrEmpty()) return null
        
        return try {
            val year = dateStr.substring(0, 4).toInt()
            val month = dateStr.substring(4, 6).toInt()
            val day = dateStr.substring(6, 8).toInt()
            val hour = dateStr.substring(9, 11).toInt()
            val minute = dateStr.substring(11, 13).toInt()
            val second = dateStr.substring(13, 15).toInt()
            
            java.util.Calendar.getInstance().apply {
                set(year, month - 1, day, hour, minute, second)
            }.timeInMillis
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse date: $dateStr", e)
            null
        }
    }

    /**
     * Convert bytes to unsigned 32-bit integer
     */
    private fun bytesToUInt32(data: ByteArray, offset: Int): Long {
        return ((data[offset].toLong() and 0xFF)) or
               ((data[offset + 1].toLong() and 0xFF) shl 8) or
               ((data[offset + 2].toLong() and 0xFF) shl 16) or
               ((data[offset + 3].toLong() and 0xFF) shl 24)
    }

    /**
     * Pending notification data while waiting for attributes
     */
    private data class PendingNotification(
        val uid: Long,
        val eventId: AncsEventId,
        val category: AncsCategory,
        val eventFlags: Int,
        val timestamp: Long
    )
}
