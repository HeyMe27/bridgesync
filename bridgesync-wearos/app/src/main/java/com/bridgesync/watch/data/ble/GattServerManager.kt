package com.bridgesync.watch.data.ble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import android.os.Build
import android.util.Log
import com.bridgesync.watch.domain.model.HealthSnapshot
import com.bridgesync.watch.domain.model.LiveHeartRate
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * GATT Server Manager - Exposes BridgeSync service for iPhone to connect
 * 
 * The watch runs as a GATT server for health data synchronization.
 * iPhone connects to this service as a central to read health data.
 * 
 * Services exposed:
 * - BridgeSync Service (custom) - Health data, commands, state
 */
@Singleton
@SuppressLint("MissingPermission")
class GattServerManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "GattServerManager"
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private var gattServer: BluetoothGattServer? = null
    
    // Connected iPhone devices
    private val _connectedDevices = MutableStateFlow<Set<BluetoothDevice>>(emptySet())
    val connectedDevices: StateFlow<Set<BluetoothDevice>> = _connectedDevices.asStateFlow()
    
    // Server running state
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    
    // Current health data - thread-safe access
    @Volatile
    private var currentHealthSnapshot: HealthSnapshot = HealthSnapshot()
    private val healthSnapshotLock = Any()
    private var syncCursor: Long = 0L
    
    // Feature flags (what this watch supports)
    private val supportedFeatures: Int = 
        0x0001 or  // Steps
        0x0002 or  // Heart Rate
        0x0004 or  // Calories
        0x0008 or  // Distance
        0x0010 or  // Floors
        0x0080 or  // Live HR streaming
        0x0100 or  // Find Watch
        0x0200 or  // Find Phone
        0x0400 or  // ANCS
        0x0800     // AMS

    // Characteristics references for notifications
    private var healthSnapshotChar: BluetoothGattCharacteristic? = null
    private var heartRateChar: BluetoothGattCharacteristic? = null
    private var connectionStateChar: BluetoothGattCharacteristic? = null
    private var responseChar: BluetoothGattCharacteristic? = null
    private var findDeviceChar: BluetoothGattCharacteristic? = null
    
    // Callback for find device command
    var onFindPhoneRequested: (() -> Unit)? = null

    /**
     * Start the GATT server
     */
    fun start(): Boolean {
        if (_isRunning.value) {
            Log.d(TAG, "GATT server already running")
            return true
        }

        try {
            gattServer = bluetoothManager.openGattServer(context, gattServerCallback)
            if (gattServer == null) {
                Log.e(TAG, "Failed to open GATT server")
                return false
            }

            // Add BridgeSync service
            val service = createBridgeSyncService()
            val added = gattServer?.addService(service) == true
            
            if (added) {
                _isRunning.value = true
                Log.d(TAG, "GATT server started with BridgeSync service")
            } else {
                Log.e(TAG, "Failed to add BridgeSync service")
                gattServer?.close()
                gattServer = null
            }
            
            return added
        } catch (e: Exception) {
            Log.e(TAG, "Error starting GATT server", e)
            return false
        }
    }

    /**
     * Stop the GATT server
     */
    fun stop() {
        gattServer?.close()
        gattServer = null
        _connectedDevices.value = emptySet()
        _isRunning.value = false
        Log.d(TAG, "GATT server stopped")
    }

    /**
     * Update the current health snapshot
     */
    fun updateHealthSnapshot(snapshot: HealthSnapshot) {
        synchronized(healthSnapshotLock) {
            currentHealthSnapshot = snapshot
        }
        
        // Notify connected devices
        healthSnapshotChar?.let { char ->
            char.value = snapshot.toBytes()
            notifyAllDevices(char)
        }
        
        Log.d(TAG, "Health snapshot updated: ${snapshot.steps} steps, ${snapshot.calories} kcal")
    }
    
    /**
     * Get current health snapshot thread-safely
     */
    private fun getHealthSnapshotBytes(): ByteArray {
        synchronized(healthSnapshotLock) {
            return currentHealthSnapshot.toBytes()
        }
    }

    /**
     * Send live heart rate notification
     */
    fun notifyHeartRate(heartRate: LiveHeartRate) {
        heartRateChar?.let { char ->
            char.value = heartRate.toBytes()
            notifyAllDevices(char)
        }
    }

    /**
     * Update connection state and notify
     */
    fun updateConnectionState(stateCode: Byte, errorCode: Byte = 0) {
        connectionStateChar?.let { char ->
            val timestamp = (System.currentTimeMillis() / 1000).toInt()
            char.value = byteArrayOf(
                stateCode,
                (timestamp and 0xFF).toByte(),
                ((timestamp shr 8) and 0xFF).toByte(),
                ((timestamp shr 16) and 0xFF).toByte(),
                ((timestamp shr 24) and 0xFF).toByte(),
                errorCode
            )
            notifyAllDevices(char)
        }
    }

    private fun notifyAllDevices(characteristic: BluetoothGattCharacteristic) {
        val devices = _connectedDevices.value
        for (device in devices) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gattServer?.notifyCharacteristicChanged(device, characteristic, false, characteristic.value)
                } else {
                    @Suppress("DEPRECATION")
                    gattServer?.notifyCharacteristicChanged(device, characteristic, false)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to notify device ${device.address}", e)
            }
        }
    }

    /**
     * Create the BridgeSync GATT service
     */
    private fun createBridgeSyncService(): BluetoothGattService {
        val service = BluetoothGattService(
            BleConstants.BRIDGESYNC_SERVICE_UUID,
            BluetoothGattService.SERVICE_TYPE_PRIMARY
        )

        // Protocol Version - Read only
        val protocolVersion = BluetoothGattCharacteristic(
            BleConstants.BRIDGESYNC_PROTOCOL_VERSION_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED
        )
        protocolVersion.value = byteArrayOf(
            BleConstants.PROTOCOL_VERSION_MAJOR,
            BleConstants.PROTOCOL_VERSION_MINOR,
            BleConstants.PROTOCOL_VERSION_PATCH
        )
        service.addCharacteristic(protocolVersion)

        // Connection State - Read + Notify
        connectionStateChar = BluetoothGattCharacteristic(
            BleConstants.BRIDGESYNC_CONNECTION_STATE_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED
        ).also {
            it.addDescriptor(createCCCD())
        }
        service.addCharacteristic(connectionStateChar!!)

        // Supported Features - Read only
        val features = BluetoothGattCharacteristic(
            BleConstants.BRIDGESYNC_FEATURES_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED
        )
        features.value = byteArrayOf(
            (supportedFeatures and 0xFF).toByte(),
            ((supportedFeatures shr 8) and 0xFF).toByte(),
            ((supportedFeatures shr 16) and 0xFF).toByte(),
            ((supportedFeatures shr 24) and 0xFF).toByte()
        )
        service.addCharacteristic(features)

        // Command - Write only
        val command = BluetoothGattCharacteristic(
            BleConstants.BRIDGESYNC_COMMAND_UUID,
            BluetoothGattCharacteristic.PROPERTY_WRITE,
            BluetoothGattCharacteristic.PERMISSION_WRITE_ENCRYPTED
        )
        service.addCharacteristic(command)

        // Response - Notify only
        responseChar = BluetoothGattCharacteristic(
            BleConstants.BRIDGESYNC_RESPONSE_UUID,
            BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED
        ).also {
            it.addDescriptor(createCCCD())
        }
        service.addCharacteristic(responseChar!!)

        // Health Snapshot - Read + Notify
        healthSnapshotChar = BluetoothGattCharacteristic(
            BleConstants.BRIDGESYNC_HEALTH_SNAPSHOT_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED
        ).also {
            it.addDescriptor(createCCCD())
            it.value = currentHealthSnapshot.toBytes()
        }
        service.addCharacteristic(healthSnapshotChar!!)

        // Live Heart Rate - Notify only
        heartRateChar = BluetoothGattCharacteristic(
            BleConstants.BRIDGESYNC_HEART_RATE_UUID,
            BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED
        ).also {
            it.addDescriptor(createCCCD())
        }
        service.addCharacteristic(heartRateChar!!)

        // Sync Cursor - Read + Write
        val syncCursorChar = BluetoothGattCharacteristic(
            BleConstants.BRIDGESYNC_SYNC_CURSOR_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_WRITE,
            BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED or BluetoothGattCharacteristic.PERMISSION_WRITE_ENCRYPTED
        )
        service.addCharacteristic(syncCursorChar)

        // Find Device - Write + Notify
        findDeviceChar = BluetoothGattCharacteristic(
            BleConstants.BRIDGESYNC_FIND_DEVICE_UUID,
            BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_WRITE_ENCRYPTED or BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED
        ).also {
            it.addDescriptor(createCCCD())
        }
        service.addCharacteristic(findDeviceChar!!)

        return service
    }

    private fun createCCCD(): BluetoothGattDescriptor {
        return BluetoothGattDescriptor(
            BleConstants.CCCD_UUID,
            BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE
        ).apply {
            value = BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
        }
    }

    // ========================================
    // GATT Server Callback
    // ========================================

    private val gattServerCallback = object : BluetoothGattServerCallback() {
        
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            Log.d(TAG, "Connection state change: device=${device.address}, status=$status, state=$newState")
            
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    _connectedDevices.value = _connectedDevices.value + device
                    Log.d(TAG, "iPhone connected: ${device.address}")
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    _connectedDevices.value = _connectedDevices.value - device
                    Log.d(TAG, "iPhone disconnected: ${device.address}")
                }
            }
        }

        override fun onCharacteristicReadRequest(
            device: BluetoothDevice,
            requestId: Int,
            offset: Int,
            characteristic: BluetoothGattCharacteristic
        ) {
            Log.d(TAG, "Read request: ${characteristic.uuid}")
            
            val value = when (characteristic.uuid) {
                BleConstants.BRIDGESYNC_HEALTH_SNAPSHOT_UUID -> getHealthSnapshotBytes()
                BleConstants.BRIDGESYNC_SYNC_CURSOR_UUID -> {
                    val timestamp = (syncCursor / 1000).toInt()
                    byteArrayOf(
                        (timestamp and 0xFF).toByte(),
                        ((timestamp shr 8) and 0xFF).toByte(),
                        ((timestamp shr 16) and 0xFF).toByte(),
                        ((timestamp shr 24) and 0xFF).toByte()
                    )
                }
                else -> characteristic.value
            }
            
            val responseValue = if (offset > 0 && value != null && offset < value.size) {
                value.copyOfRange(offset, value.size)
            } else {
                value
            }
            
            gattServer?.sendResponse(
                device,
                requestId,
                BluetoothGatt.GATT_SUCCESS,
                offset,
                responseValue
            )
        }

        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            characteristic: BluetoothGattCharacteristic,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?
        ) {
            Log.d(TAG, "Write request: ${characteristic.uuid}, value=${value?.size} bytes")
            
            when (characteristic.uuid) {
                BleConstants.BRIDGESYNC_COMMAND_UUID -> {
                    value?.let { handleCommand(device, it) }
                }
                BleConstants.BRIDGESYNC_SYNC_CURSOR_UUID -> {
                    value?.let {
                        if (it.size >= 4) {
                            syncCursor = readUInt32(it, 0) * 1000L
                            Log.d(TAG, "Sync cursor updated: $syncCursor")
                        }
                    }
                }
                BleConstants.BRIDGESYNC_FIND_DEVICE_UUID -> {
                    // Find watch command received
                    value?.let { handleFindWatch(it) }
                }
            }
            
            if (responseNeeded) {
                gattServer?.sendResponse(
                    device,
                    requestId,
                    BluetoothGatt.GATT_SUCCESS,
                    0,
                    null
                )
            }
        }

        override fun onDescriptorReadRequest(
            device: BluetoothDevice,
            requestId: Int,
            offset: Int,
            descriptor: BluetoothGattDescriptor
        ) {
            if (descriptor.uuid == BleConstants.CCCD_UUID) {
                gattServer?.sendResponse(
                    device,
                    requestId,
                    BluetoothGatt.GATT_SUCCESS,
                    0,
                    descriptor.value ?: BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
                )
            }
        }

        override fun onDescriptorWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            descriptor: BluetoothGattDescriptor,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?
        ) {
            if (descriptor.uuid == BleConstants.CCCD_UUID) {
                descriptor.value = value
                Log.d(TAG, "CCCD written for ${descriptor.characteristic.uuid}: ${value?.contentToString()}")
            }
            
            if (responseNeeded) {
                gattServer?.sendResponse(
                    device,
                    requestId,
                    BluetoothGatt.GATT_SUCCESS,
                    0,
                    null
                )
            }
        }

        override fun onMtuChanged(device: BluetoothDevice?, mtu: Int) {
            Log.d(TAG, "MTU changed: $mtu")
        }
    }

    private fun handleCommand(device: BluetoothDevice, data: ByteArray) {
        if (data.isEmpty()) return
        
        val commandId = data[0]
        val sequenceNumber = if (data.size >= 3) {
            (data[1].toInt() and 0xFF) or ((data[2].toInt() and 0xFF) shl 8)
        } else 0
        
        Log.d(TAG, "Command received: id=$commandId, seq=$sequenceNumber")
        
        when (commandId.toInt()) {
            0x01 -> { // PING
                sendResponse(device, commandId, sequenceNumber, 0x00, null)
            }
            0x02 -> { // REQUEST_HEALTH_SNAPSHOT
                sendResponse(device, commandId, sequenceNumber, 0x00, currentHealthSnapshot.toBytes())
            }
            0x05 -> { // FIND_WATCH
                val duration = if (data.size > 4) data[4].toInt() and 0xFF else 5
                handleFindWatch(byteArrayOf(duration.toByte()))
                sendResponse(device, commandId, sequenceNumber, 0x00, null)
            }
            0x06 -> { // FIND_PHONE
                onFindPhoneRequested?.invoke()
                sendResponse(device, commandId, sequenceNumber, 0x00, null)
            }
            else -> {
                sendResponse(device, commandId, sequenceNumber, 0x01, null) // Unknown command
            }
        }
    }

    private fun sendResponse(
        device: BluetoothDevice,
        commandId: Byte,
        sequenceNumber: Int,
        status: Byte,
        payload: ByteArray?
    ) {
        responseChar?.let { char ->
            val payloadSize = payload?.size ?: 0
            val response = ByteArray(5 + payloadSize)
            response[0] = commandId
            response[1] = (sequenceNumber and 0xFF).toByte()
            response[2] = ((sequenceNumber shr 8) and 0xFF).toByte()
            response[3] = status
            response[4] = payloadSize.toByte()
            payload?.copyInto(response, 5)
            
            char.value = response
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gattServer?.notifyCharacteristicChanged(device, char, false, response)
            } else {
                @Suppress("DEPRECATION")
                gattServer?.notifyCharacteristicChanged(device, char, false)
            }
        }
    }

    private fun handleFindWatch(data: ByteArray) {
        val duration = if (data.isNotEmpty()) data[0].toInt() and 0xFF else 5
        Log.d(TAG, "Find watch triggered: duration=${duration}s")
        
        // Trigger vibration
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val pattern = longArrayOf(0, 500, 200, 500, 200, 500)
                vibrator.vibrate(android.os.VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 500, 200, 500, 200, 500), -1)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to vibrate", e)
        }
    }

    private fun readUInt32(data: ByteArray, offset: Int): Long {
        return ((data[offset].toLong() and 0xFF)) or
               ((data[offset + 1].toLong() and 0xFF) shl 8) or
               ((data[offset + 2].toLong() and 0xFF) shl 16) or
               ((data[offset + 3].toLong() and 0xFF) shl 24)
    }

    // ========================================
    // BridgeControl Commands
    // ========================================

    // Callbacks for received data
    var onPhoneStatusReceived: ((batteryLevel: Int, isCharging: Boolean) -> Unit)? = null
    var onCameraStatusReceived: ((status: Byte, countdown: Int) -> Unit)? = null
    var onNavigationUpdateReceived: ((data: ByteArray) -> Unit)? = null
    var onSyncComplete: ((success: Boolean) -> Unit)? = null

    /**
     * Request phone status from iPhone
     */
    fun sendPhoneStatusRequest() {
        val devices = _connectedDevices.value
        if (devices.isEmpty()) return
        
        val command = byteArrayOf(BleConstants.CMD_PHONE_STATUS_REQUEST)
        sendCommandToAllDevices(command)
        Log.d(TAG, "Sent phone status request")
    }

    /**
     * Send Find Phone command
     */
    fun sendFindPhoneCommand(start: Boolean) {
        val devices = _connectedDevices.value
        if (devices.isEmpty()) return
        
        val commandId = if (start) BleConstants.CMD_FIND_PHONE_START else BleConstants.CMD_FIND_PHONE_STOP
        val command = byteArrayOf(commandId)
        sendCommandToAllDevices(command)
        Log.d(TAG, "Sent find phone command: start=$start")
    }

    /**
     * Send sync request
     */
    fun sendSyncRequest() {
        val devices = _connectedDevices.value
        if (devices.isEmpty()) return
        
        val command = byteArrayOf(BleConstants.CMD_SYNC_REQUEST)
        sendCommandToAllDevices(command)
        Log.d(TAG, "Sent sync request")
    }

    // ========================================
    // BridgeRemote Commands (Camera)
    // ========================================

    /**
     * Open camera on iPhone
     */
    fun sendCameraOpen() {
        val command = byteArrayOf(BleConstants.CMD_CAMERA_OPEN)
        sendCommandToAllDevices(command)
        Log.d(TAG, "Sent camera open")
    }

    /**
     * Capture photo
     */
    fun sendCameraCapture(timerSeconds: Int = 0) {
        val command = byteArrayOf(BleConstants.CMD_CAMERA_CAPTURE, timerSeconds.toByte())
        sendCommandToAllDevices(command)
        Log.d(TAG, "Sent camera capture, timer=$timerSeconds")
    }

    /**
     * Switch camera front/back
     */
    fun sendCameraSwitch(useFront: Boolean) {
        val command = byteArrayOf(BleConstants.CMD_CAMERA_SWITCH, if (useFront) 1 else 0)
        sendCommandToAllDevices(command)
        Log.d(TAG, "Sent camera switch, front=$useFront")
    }

    /**
     * Close camera
     */
    fun sendCameraClose() {
        val command = byteArrayOf(BleConstants.CMD_CAMERA_CLOSE)
        sendCommandToAllDevices(command)
        Log.d(TAG, "Sent camera close")
    }

    // ========================================
    // BridgeMaps Commands (Navigation)
    // ========================================

    /**
     * Stop navigation
     */
    fun sendNavigationStop() {
        val command = byteArrayOf(BleConstants.CMD_NAV_STOP)
        sendCommandToAllDevices(command)
        Log.d(TAG, "Sent navigation stop")
    }

    /**
     * Pause navigation
     */
    fun sendNavigationPause() {
        val command = byteArrayOf(BleConstants.CMD_NAV_PAUSE)
        sendCommandToAllDevices(command)
        Log.d(TAG, "Sent navigation pause")
    }

    /**
     * Resume navigation
     */
    fun sendNavigationResume() {
        val command = byteArrayOf(BleConstants.CMD_NAV_RESUME)
        sendCommandToAllDevices(command)
        Log.d(TAG, "Sent navigation resume")
    }

    /**
     * Send command to all connected devices
     */
    private fun sendCommandToAllDevices(command: ByteArray) {
        responseChar?.let { char ->
            char.value = command
            notifyAllDevices(char)
        }
    }

    /**
     * Handle incoming data from iPhone
     */
    fun handleIncomingData(commandId: Byte, data: ByteArray) {
        when (commandId) {
            BleConstants.CMD_PHONE_STATUS_UPDATE -> {
                if (data.size >= 2) {
                    val battery = data[0].toInt() and 0xFF
                    val charging = data[1] == 1.toByte()
                    onPhoneStatusReceived?.invoke(battery, charging)
                    Log.d(TAG, "Phone status: battery=$battery%, charging=$charging")
                }
            }
            BleConstants.CMD_CAMERA_STATUS -> {
                if (data.size >= 2) {
                    val status = data[0]
                    val countdown = data[1].toInt() and 0xFF
                    onCameraStatusReceived?.invoke(status, countdown)
                    Log.d(TAG, "Camera status: $status, countdown=$countdown")
                }
            }
            BleConstants.CMD_NAV_UPDATE -> {
                onNavigationUpdateReceived?.invoke(data)
                Log.d(TAG, "Navigation update received: ${data.size} bytes")
            }
            BleConstants.CMD_SYNC_STATUS -> {
                if (data.isNotEmpty()) {
                    val success = data[0] == 0x00.toByte()
                    onSyncComplete?.invoke(success)
                    Log.d(TAG, "Sync complete: success=$success")
                }
            }
        }
    }
}
