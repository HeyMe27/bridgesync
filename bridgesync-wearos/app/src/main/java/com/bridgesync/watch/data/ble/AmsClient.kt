package com.bridgesync.watch.data.ble

import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.os.Build
import android.util.Log
import com.bridgesync.watch.domain.model.MediaState
import com.bridgesync.watch.domain.model.PlaybackState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * AMS Client - Apple Media Service Protocol Implementation
 * 
 * Handles:
 * - Media playback control (play, pause, skip, etc.)
 * - Track metadata subscription
 * - Player state tracking
 * - Self-healing for iOS track metadata bug
 * 
 * Based on Apple AMS Specification and k97/WearBridge patterns (MIT License)
 */
class AmsClient {
    
    companion object {
        private const val TAG = "AmsClient"
        
        // Workaround for iOS AMS bug where track info stops updating
        private const val METADATA_REFRESH_INTERVAL_MS = 30_000L
        private const val TRACK_UPDATE_TIMEOUT_MS = 5_000L
    }

    // Current media state
    private val _mediaState = MutableStateFlow(MediaState())
    val mediaState: StateFlow<MediaState> = _mediaState.asStateFlow()

    // Connection state
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    // GATT references
    private var gatt: BluetoothGatt? = null
    private var remoteCommandCharacteristic: BluetoothGattCharacteristic? = null
    private var entityUpdateCharacteristic: BluetoothGattCharacteristic? = null
    private var entityAttributeCharacteristic: BluetoothGattCharacteristic? = null

    // Self-healing state
    private var lastTrackUpdate: Long = 0
    private var refreshJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Pending entity attribute requests
    private var pendingAttributeEntity: Byte? = null
    private var pendingAttributeId: Byte? = null

    /**
     * Initialize the AMS client with GATT connection and service
     */
    fun initialize(gatt: BluetoothGatt, service: BluetoothGattService) {
        this.gatt = gatt
        
        remoteCommandCharacteristic = service.getCharacteristic(BleConstants.AMS_REMOTE_COMMAND_UUID)
        entityUpdateCharacteristic = service.getCharacteristic(BleConstants.AMS_ENTITY_UPDATE_UUID)
        entityAttributeCharacteristic = service.getCharacteristic(BleConstants.AMS_ENTITY_ATTRIBUTE_UUID)

        _isConnected.value = true
        
        Log.d(TAG, "AMS Client initialized:")
        Log.d(TAG, "  Remote Command: ${remoteCommandCharacteristic != null}")
        Log.d(TAG, "  Entity Update: ${entityUpdateCharacteristic != null}")
        Log.d(TAG, "  Entity Attribute: ${entityAttributeCharacteristic != null}")

        // Subscribe to entity updates
        subscribeToEntityUpdates()

        // Start self-healing refresh
        startMetadataRefresh()
    }

    /**
     * Clean up resources
     */
    fun disconnect() {
        refreshJob?.cancel()
        scope.cancel()
        
        gatt = null
        remoteCommandCharacteristic = null
        entityUpdateCharacteristic = null
        entityAttributeCharacteristic = null
        
        _isConnected.value = false
        _mediaState.value = MediaState()
        
        Log.d(TAG, "AMS Client disconnected")
    }

    // ========================================
    // Remote Commands
    // ========================================

    fun play() = sendRemoteCommand(BleConstants.AMS_CMD_PLAY)
    fun pause() = sendRemoteCommand(BleConstants.AMS_CMD_PAUSE)
    fun togglePlayPause() = sendRemoteCommand(BleConstants.AMS_CMD_TOGGLE_PLAY_PAUSE)
    fun nextTrack() = sendRemoteCommand(BleConstants.AMS_CMD_NEXT_TRACK)
    fun previousTrack() = sendRemoteCommand(BleConstants.AMS_CMD_PREVIOUS_TRACK)
    fun volumeUp() = sendRemoteCommand(BleConstants.AMS_CMD_VOLUME_UP)
    fun volumeDown() = sendRemoteCommand(BleConstants.AMS_CMD_VOLUME_DOWN)

    private fun sendRemoteCommand(command: Byte) {
        val characteristic = remoteCommandCharacteristic ?: run {
            Log.w(TAG, "Remote Command characteristic not available")
            return
        }
        val gatt = this.gatt ?: return

        Log.d(TAG, "Sending remote command: $command")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(
                characteristic,
                byteArrayOf(command),
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            )
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = byteArrayOf(command)
            @Suppress("DEPRECATION")
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(characteristic)
        }
    }

    // ========================================
    // Entity Updates Subscription
    // ========================================

    private fun subscribeToEntityUpdates() {
        val characteristic = entityUpdateCharacteristic ?: return
        val gatt = this.gatt ?: return

        // Enable notifications
        gatt.setCharacteristicNotification(characteristic, true)
        
        val descriptor = characteristic.getDescriptor(BleConstants.CCCD_UUID)
        if (descriptor != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                gatt.writeDescriptor(descriptor)
            }
        }

        // Register for all entity updates
        scope.launch {
            delay(500) // Wait for notification enable
            
            // Request player updates
            requestEntityUpdates(BleConstants.AMS_ENTITY_PLAYER)
            delay(200)
            
            // Request track updates
            requestEntityUpdates(BleConstants.AMS_ENTITY_TRACK)
            delay(200)
            
            // Request queue updates (optional)
            requestEntityUpdates(BleConstants.AMS_ENTITY_QUEUE)
        }

        Log.d(TAG, "Subscribed to Entity Updates")
    }

    /**
     * Request updates for a specific entity type
     */
    private fun requestEntityUpdates(entityId: Byte) {
        val characteristic = entityUpdateCharacteristic ?: return
        val gatt = this.gatt ?: return

        // Build entity update registration
        val registration = when (entityId) {
            BleConstants.AMS_ENTITY_PLAYER -> byteArrayOf(
                entityId,
                BleConstants.AMS_PLAYER_ATTR_NAME,
                BleConstants.AMS_PLAYER_ATTR_PLAYBACK_INFO,
                BleConstants.AMS_PLAYER_ATTR_VOLUME
            )
            BleConstants.AMS_ENTITY_TRACK -> byteArrayOf(
                entityId,
                BleConstants.AMS_TRACK_ATTR_ARTIST,
                BleConstants.AMS_TRACK_ATTR_ALBUM,
                BleConstants.AMS_TRACK_ATTR_TITLE,
                BleConstants.AMS_TRACK_ATTR_DURATION
            )
            BleConstants.AMS_ENTITY_QUEUE -> byteArrayOf(
                entityId,
                0 // Index
            )
            else -> return
        }

        Log.d(TAG, "Requesting entity updates for entity $entityId")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(
                characteristic,
                registration,
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            )
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = registration
            @Suppress("DEPRECATION")
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(characteristic)
        }
    }

    /**
     * Handle Entity Update notification
     * Format: [EntityID:1][AttributeID:1][Flags:1][Value:N] (null-terminated string)
     */
    fun handleEntityUpdate(data: ByteArray) {
        if (data.size < 3) {
            Log.w(TAG, "Entity Update too short: ${data.size} bytes")
            return
        }

        val entityId = data[0]
        val attributeId = data[1]
        val flags = data[2]
        
        // Value is null-terminated string starting at offset 3
        val valueBytes = data.drop(3).takeWhile { it != 0.toByte() }.toByteArray()
        val value = String(valueBytes, Charsets.UTF_8)

        Log.d(TAG, "Entity Update: entity=$entityId, attr=$attributeId, flags=$flags, value=$value")

        when (entityId) {
            BleConstants.AMS_ENTITY_PLAYER -> handlePlayerUpdate(attributeId, value)
            BleConstants.AMS_ENTITY_TRACK -> handleTrackUpdate(attributeId, value)
            BleConstants.AMS_ENTITY_QUEUE -> handleQueueUpdate(attributeId, value)
        }

        lastTrackUpdate = System.currentTimeMillis()
    }

    private fun handlePlayerUpdate(attributeId: Byte, value: String) {
        val current = _mediaState.value
        
        _mediaState.value = when (attributeId) {
            BleConstants.AMS_PLAYER_ATTR_NAME -> current.copy(playerName = value)
            BleConstants.AMS_PLAYER_ATTR_PLAYBACK_INFO -> {
                // PlaybackInfo format: "PlaybackState,PlaybackRate,ElapsedTime"
                parsePlaybackInfo(value, current)
            }
            BleConstants.AMS_PLAYER_ATTR_VOLUME -> {
                val volume = value.toFloatOrNull() ?: current.volume
                current.copy(volume = volume)
            }
            else -> current
        }
    }

    private fun handleTrackUpdate(attributeId: Byte, value: String) {
        val current = _mediaState.value
        
        _mediaState.value = when (attributeId) {
            BleConstants.AMS_TRACK_ATTR_ARTIST -> current.copy(artist = value)
            BleConstants.AMS_TRACK_ATTR_ALBUM -> current.copy(album = value)
            BleConstants.AMS_TRACK_ATTR_TITLE -> current.copy(title = value)
            BleConstants.AMS_TRACK_ATTR_DURATION -> {
                val duration = value.toFloatOrNull()?.toLong() ?: current.duration
                current.copy(duration = duration)
            }
            else -> current
        }
    }

    private fun handleQueueUpdate(attributeId: Byte, value: String) {
        // Queue updates contain index, count, shuffle mode, repeat mode
        Log.d(TAG, "Queue update: attr=$attributeId, value=$value")
    }

    /**
     * Parse playback info string
     * Format: "PlaybackState,PlaybackRate,ElapsedTime"
     */
    private fun parsePlaybackInfo(info: String, current: MediaState): MediaState {
        val parts = info.split(",")
        if (parts.size < 3) return current

        val stateCode = parts[0].toIntOrNull() ?: return current
        val rate = parts[1].toFloatOrNull() ?: 0f
        val elapsed = parts[2].toFloatOrNull()?.toLong() ?: 0L

        val playbackState = when (stateCode) {
            0 -> PlaybackState.PAUSED
            1 -> PlaybackState.PLAYING
            2 -> PlaybackState.REWINDING
            3 -> PlaybackState.FAST_FORWARDING
            else -> PlaybackState.UNKNOWN
        }

        return current.copy(
            playbackState = playbackState,
            playbackRate = rate,
            elapsedTime = elapsed
        )
    }

    // ========================================
    // Self-Healing (AMS Bug Workaround)
    // ========================================

    /**
     * iOS has a known bug where AMS stops sending track updates after some time.
     * Workaround: Periodically re-subscribe to entity updates.
     */
    private fun startMetadataRefresh() {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            while (isActive) {
                delay(METADATA_REFRESH_INTERVAL_MS)
                
                val timeSinceUpdate = System.currentTimeMillis() - lastTrackUpdate
                if (timeSinceUpdate > TRACK_UPDATE_TIMEOUT_MS && _isConnected.value) {
                    Log.d(TAG, "No track updates for ${timeSinceUpdate}ms, refreshing subscription")
                    cycleEntityUpdateSubscription()
                }
            }
        }
    }

    /**
     * Cycle the entity update subscription to refresh metadata
     */
    private suspend fun cycleEntityUpdateSubscription() {
        val characteristic = entityUpdateCharacteristic ?: return
        val gatt = this.gatt ?: return

        // Disable notifications
        gatt.setCharacteristicNotification(characteristic, false)
        
        delay(500)
        
        // Re-enable notifications
        gatt.setCharacteristicNotification(characteristic, true)
        
        val descriptor = characteristic.getDescriptor(BleConstants.CCCD_UUID)
        if (descriptor != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                gatt.writeDescriptor(descriptor)
            }
        }

        delay(500)

        // Re-register for updates
        requestEntityUpdates(BleConstants.AMS_ENTITY_PLAYER)
        delay(200)
        requestEntityUpdates(BleConstants.AMS_ENTITY_TRACK)

        Log.d(TAG, "Entity update subscription refreshed")
    }
}
