package com.bridgesync.watch.data.ble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import com.bridgesync.watch.domain.model.ConnectionState
import com.bridgesync.watch.domain.model.DiscoveredDevice
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * BLE Manager - Core Bluetooth Low Energy management for BridgeSync
 * 
 * Handles:
 * - Scanning for iPhone devices
 * - Connection establishment and bonding
 * - ANCS/AMS service discovery and subscription
 * - GATT server for health data (iPhone connects to us)
 * - Automatic reconnection with exponential backoff
 * 
 * Based on patterns from k97/WearBridge (MIT License)
 */
@Singleton
@SuppressLint("MissingPermission")
class BleManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "BleManager"
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private var bluetoothLeScanner: BluetoothLeScanner? = null
    private var bluetoothGatt: BluetoothGatt? = null
    
    // State management
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    // Reconnection state
    private var reconnectAttempt = 0
    private var reconnectJob: Job? = null
    private var targetDeviceAddress: String? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    // Scan timeout job
    private var scanTimeoutJob: Job? = null

    // ========================================
    // Public API
    // ========================================

    /**
     * Check if Bluetooth is enabled
     */
    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    /**
     * Start scanning for iPhone devices
     */
    fun startScan() {
        if (!isBluetoothEnabled()) {
            _connectionState.value = ConnectionState.Error("Bluetooth is disabled")
            return
        }

        if (_isScanning.value) {
            Log.d(TAG, "Already scanning")
            return
        }

        bluetoothLeScanner = bluetoothAdapter?.bluetoothLeScanner
        if (bluetoothLeScanner == null) {
            _connectionState.value = ConnectionState.Error("BLE Scanner not available")
            return
        }

        _discoveredDevices.value = emptyList()
        _connectionState.value = ConnectionState.Scanning
        _isScanning.value = true

        val scanFilters = listOf(
            // Scan for devices advertising ANCS service (indicates iOS)
            ScanFilter.Builder()
                .setServiceUuid(ParcelUuid(BleConstants.ANCS_SERVICE_UUID))
                .build()
        )

        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_BALANCED)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .setMatchMode(ScanSettings.MATCH_MODE_STICKY)
            .build()

        try {
            // First try filtered scan for ANCS devices
            bluetoothLeScanner?.startScan(scanFilters, scanSettings, scanCallback)
            Log.d(TAG, "Started filtered BLE scan for ANCS devices")

            // Also start unfiltered scan to find any iOS devices
            bluetoothLeScanner?.startScan(unfilteredScanCallback)
            Log.d(TAG, "Started unfiltered BLE scan")

            // Set scan timeout
            scanTimeoutJob?.cancel()
            scanTimeoutJob = scope.launch {
                delay(BleConstants.SCAN_TIMEOUT_MS)
                stopScan()
                if (_discoveredDevices.value.isEmpty()) {
                    _connectionState.value = ConnectionState.Error("No iPhone found")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start scan", e)
            _connectionState.value = ConnectionState.Error("Scan failed: ${e.message}")
            _isScanning.value = false
        }
    }

    /**
     * Stop scanning
     */
    fun stopScan() {
        scanTimeoutJob?.cancel()
        scanTimeoutJob = null
        
        try {
            bluetoothLeScanner?.stopScan(scanCallback)
            bluetoothLeScanner?.stopScan(unfilteredScanCallback)
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping scan", e)
        }
        
        _isScanning.value = false
        
        if (_connectionState.value is ConnectionState.Scanning) {
            _connectionState.value = ConnectionState.Disconnected
        }
        
        Log.d(TAG, "Stopped BLE scan")
    }

    /**
     * Connect to a discovered device
     */
    fun connect(device: DiscoveredDevice) {
        stopScan()
        targetDeviceAddress = device.address
        reconnectAttempt = 0
        connectToDevice(device.address, device.name)
    }

    /**
     * Disconnect from current device
     */
    fun disconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
        targetDeviceAddress = null
        reconnectAttempt = 0

        bluetoothGatt?.let { gatt ->
            gatt.disconnect()
            gatt.close()
        }
        bluetoothGatt = null
        
        _connectionState.value = ConnectionState.Disconnected
        Log.d(TAG, "Disconnected")
    }

    /**
     * Cleanup resources
     */
    fun cleanup() {
        stopScan()
        disconnect()
        scope.cancel()
    }

    // ========================================
    // Private Implementation
    // ========================================

    private fun connectToDevice(address: String, name: String?) {
        val device = bluetoothAdapter?.getRemoteDevice(address)
        if (device == null) {
            _connectionState.value = ConnectionState.Error("Device not found")
            return
        }

        _connectionState.value = ConnectionState.Connecting(name)
        Log.d(TAG, "Connecting to $address ($name)")

        // Use TRANSPORT_LE for BLE connection
        bluetoothGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, gattCallback)
        }

        // Set connection timeout
        scope.launch {
            delay(BleConstants.CONNECTION_TIMEOUT_MS)
            if (_connectionState.value is ConnectionState.Connecting) {
                Log.w(TAG, "Connection timeout")
                bluetoothGatt?.disconnect()
                scheduleReconnect()
            }
        }
    }

    private fun scheduleReconnect() {
        val targetAddress = targetDeviceAddress ?: return
        
        if (reconnectAttempt >= BleConstants.MAX_RECONNECT_ATTEMPTS) {
            Log.w(TAG, "Max reconnection attempts reached")
            _connectionState.value = ConnectionState.Error("Connection failed after ${BleConstants.MAX_RECONNECT_ATTEMPTS} attempts")
            return
        }

        reconnectAttempt++
        val delay = minOf(
            BleConstants.RECONNECT_BASE_DELAY_MS * (1 shl (reconnectAttempt - 1)),
            BleConstants.RECONNECT_MAX_DELAY_MS
        )

        _connectionState.value = ConnectionState.Reconnecting(reconnectAttempt, BleConstants.MAX_RECONNECT_ATTEMPTS)
        Log.d(TAG, "Scheduling reconnect attempt $reconnectAttempt in ${delay}ms")

        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(delay)
            val device = bluetoothAdapter?.getRemoteDevice(targetAddress)
            connectToDevice(targetAddress, device?.name)
        }
    }

    // ========================================
    // Scan Callbacks
    // ========================================

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            handleScanResult(result, isAncsDevice = true)
        }

        override fun onBatchScanResults(results: List<ScanResult>) {
            results.forEach { handleScanResult(it, isAncsDevice = true) }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "Filtered scan failed with error: $errorCode")
        }
    }

    private val unfilteredScanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            // Only add if it looks like an iOS device
            val name = result.device.name ?: return
            if (name.contains("iPhone", ignoreCase = true) || 
                name.contains("iPad", ignoreCase = true)) {
                handleScanResult(result, isAncsDevice = false)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "Unfiltered scan failed with error: $errorCode")
        }
    }

    private fun handleScanResult(result: ScanResult, isAncsDevice: Boolean) {
        val device = DiscoveredDevice(
            name = result.device.name,
            address = result.device.address,
            rssi = result.rssi,
            isAncsSupported = isAncsDevice
        )

        val currentList = _discoveredDevices.value.toMutableList()
        val existingIndex = currentList.indexOfFirst { it.address == device.address }
        
        if (existingIndex >= 0) {
            // Update existing device
            currentList[existingIndex] = device.copy(
                isAncsSupported = currentList[existingIndex].isAncsSupported || isAncsDevice
            )
        } else {
            currentList.add(device)
        }

        _discoveredDevices.value = currentList.sortedByDescending { it.rssi }
        Log.d(TAG, "Discovered: ${device.name} (${device.address}) RSSI: ${device.rssi} ANCS: ${device.isAncsSupported}")
    }

    // ========================================
    // GATT Callback
    // ========================================

    private val gattCallback = object : BluetoothGattCallback() {
        
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            val deviceName = gatt.device.name
            
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "Connected to GATT server")
                    reconnectAttempt = 0
                    
                    // Check bond state
                    when (gatt.device.bondState) {
                        BluetoothDevice.BOND_BONDED -> {
                            Log.d(TAG, "Already bonded, discovering services")
                            _connectionState.value = ConnectionState.DiscoveringServices(deviceName)
                            gatt.discoverServices()
                        }
                        BluetoothDevice.BOND_BONDING -> {
                            Log.d(TAG, "Bonding in progress")
                            _connectionState.value = ConnectionState.Bonding(deviceName)
                        }
                        BluetoothDevice.BOND_NONE -> {
                            Log.d(TAG, "Not bonded, initiating bonding")
                            _connectionState.value = ConnectionState.Bonding(deviceName)
                            gatt.device.createBond()
                        }
                    }
                }
                
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "Disconnected from GATT server, status: $status")
                    gatt.close()
                    bluetoothGatt = null
                    
                    if (targetDeviceAddress != null) {
                        scheduleReconnect()
                    } else {
                        _connectionState.value = ConnectionState.Disconnected
                    }
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                Log.e(TAG, "Service discovery failed with status: $status")
                _connectionState.value = ConnectionState.Error("Service discovery failed")
                return
            }

            Log.d(TAG, "Services discovered:")
            gatt.services.forEach { service ->
                Log.d(TAG, "  Service: ${service.uuid}")
                service.characteristics.forEach { char ->
                    Log.d(TAG, "    Characteristic: ${char.uuid}")
                }
            }

            // Check for ANCS and AMS
            val ancsService = gatt.getService(BleConstants.ANCS_SERVICE_UUID)
            val amsService = gatt.getService(BleConstants.AMS_SERVICE_UUID)

            Log.d(TAG, "ANCS available: ${ancsService != null}")
            Log.d(TAG, "AMS available: ${amsService != null}")

            _connectionState.value = ConnectionState.Connected(
                deviceName = gatt.device.name,
                deviceAddress = gatt.device.address,
                ancsAvailable = ancsService != null,
                amsAvailable = amsService != null
            )

            // Subscribe to ANCS notifications if available
            if (ancsService != null) {
                subscribeToAncs(gatt, ancsService)
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            when (characteristic.uuid) {
                BleConstants.ANCS_NOTIFICATION_SOURCE_UUID -> {
                    handleAncsNotificationSource(value)
                }
                BleConstants.ANCS_DATA_SOURCE_UUID -> {
                    handleAncsDataSource(value)
                }
                BleConstants.AMS_ENTITY_UPDATE_UUID -> {
                    handleAmsEntityUpdate(value)
                }
            }
        }

        // Legacy callback for older APIs
        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            characteristic.value?.let { value ->
                onCharacteristicChanged(gatt, characteristic, value)
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "Descriptor write successful for ${descriptor.characteristic.uuid}")
            } else {
                Log.e(TAG, "Descriptor write failed with status: $status")
            }
        }
    }

    // ========================================
    // ANCS Handling
    // ========================================

    private fun subscribeToAncs(gatt: BluetoothGatt, service: BluetoothGattService) {
        // Subscribe to Data Source first (required by ANCS spec)
        val dataSource = service.getCharacteristic(BleConstants.ANCS_DATA_SOURCE_UUID)
        if (dataSource != null) {
            enableNotifications(gatt, dataSource)
            Log.d(TAG, "Subscribed to ANCS Data Source")
        }

        // Then subscribe to Notification Source
        scope.launch {
            delay(500) // Small delay between subscriptions
            val notificationSource = service.getCharacteristic(BleConstants.ANCS_NOTIFICATION_SOURCE_UUID)
            if (notificationSource != null) {
                enableNotifications(gatt, notificationSource)
                Log.d(TAG, "Subscribed to ANCS Notification Source")
            }
        }
    }

    private fun enableNotifications(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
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
    }

    private fun handleAncsNotificationSource(data: ByteArray) {
        if (data.size < 8) return

        val eventId = data[0]
        val eventFlags = data[1]
        val categoryId = data[2]
        val categoryCount = data[3]
        val notificationUid = bytesToUInt32(data, 4)

        Log.d(TAG, "ANCS Notification: event=$eventId, category=$categoryId, uid=$notificationUid")

        // TODO: Request notification attributes via Control Point
        // TODO: Emit notification to UI
    }

    private fun handleAncsDataSource(data: ByteArray) {
        Log.d(TAG, "ANCS Data Source received ${data.size} bytes")
        // TODO: Parse fragmented attribute response
        // TODO: Assemble complete notification and emit to UI
    }

    private fun handleAmsEntityUpdate(data: ByteArray) {
        Log.d(TAG, "AMS Entity Update received ${data.size} bytes")
        // TODO: Parse media state and emit to UI
    }

    // ========================================
    // Utility Functions
    // ========================================

    private fun bytesToUInt32(data: ByteArray, offset: Int): Long {
        return ((data[offset].toLong() and 0xFF)) or
               ((data[offset + 1].toLong() and 0xFF) shl 8) or
               ((data[offset + 2].toLong() and 0xFF) shl 16) or
               ((data[offset + 3].toLong() and 0xFF) shl 24)
    }
}
