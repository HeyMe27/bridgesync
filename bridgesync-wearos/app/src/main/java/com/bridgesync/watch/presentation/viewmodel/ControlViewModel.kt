package com.bridgesync.watch.presentation.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bridgesync.watch.data.ble.BleManager
import com.bridgesync.watch.data.ble.GattServerManager
import com.bridgesync.watch.domain.model.ConnectionState
import com.bridgesync.watch.domain.model.PhoneStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for BridgeControl Dashboard
 * 
 * Displays iPhone and Watch status, provides Find Phone functionality
 */
@HiltViewModel
class ControlViewModel @Inject constructor(
    application: Application,
    private val bleManager: BleManager,
    private val gattServerManager: GattServerManager
) : AndroidViewModel(application) {

    // Connection state from BLE manager
    val connectionState: StateFlow<ConnectionState> = bleManager.connectionState

    // Phone status received from iPhone
    private val _phoneStatus = MutableStateFlow(PhoneStatus())
    val phoneStatus: StateFlow<PhoneStatus> = _phoneStatus.asStateFlow()

    // Watch battery level
    private val _watchBattery = MutableStateFlow(-1)
    val watchBattery: StateFlow<Int> = _watchBattery.asStateFlow()

    // Watch charging state
    private val _isWatchCharging = MutableStateFlow(false)
    val isWatchCharging: StateFlow<Boolean> = _isWatchCharging.asStateFlow()

    // Find Phone state
    private val _isFindingPhone = MutableStateFlow(false)
    val isFindingPhone: StateFlow<Boolean> = _isFindingPhone.asStateFlow()

    // Last sync timestamp
    private val _lastSyncTime = MutableStateFlow(0L)
    val lastSyncTime: StateFlow<Long> = _lastSyncTime.asStateFlow()

    // Sync in progress
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    // Job references for cancellation
    private var batteryMonitoringJob: kotlinx.coroutines.Job? = null
    private var findPhoneJob: kotlinx.coroutines.Job? = null
    private var syncJob: kotlinx.coroutines.Job? = null

    init {
        startWatchBatteryMonitoring()
        requestPhoneStatus()
        setupPhoneStatusCallback()
    }

    /**
     * Setup callback for phone status updates from GattServerManager
     */
    private fun setupPhoneStatusCallback() {
        gattServerManager.onPhoneStatusReceived = { batteryLevel, isCharging ->
            _phoneStatus.value = PhoneStatus(
                batteryLevel = batteryLevel,
                isCharging = isCharging,
                timestamp = System.currentTimeMillis()
            )
            _lastSyncTime.value = System.currentTimeMillis()
        }
        
        gattServerManager.onSyncComplete = { success ->
            onSyncComplete(success)
        }
    }

    /**
     * Monitor watch battery level
     */
    private fun startWatchBatteryMonitoring() {
        batteryMonitoringJob?.cancel()
        batteryMonitoringJob = viewModelScope.launch {
            while (isActive) {  // Check coroutine is still active
                updateWatchBattery()
                delay(BATTERY_UPDATE_INTERVAL_MS)
            }
        }
    }

    companion object {
        private const val BATTERY_UPDATE_INTERVAL_MS = 60_000L
        private const val FIND_PHONE_TIMEOUT_MS = 30_000L
        private const val SYNC_TIMEOUT_MS = 10_000L
    }

    private fun updateWatchBattery() {
        val context = getApplication<Application>()
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        
        batteryIntent?.let { intent ->
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            
            _watchBattery.value = (level * 100) / scale
            _isWatchCharging.value = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                                     status == BatteryManager.BATTERY_STATUS_FULL
        }
    }

    /**
     * Request phone status from iPhone
     */
    fun requestPhoneStatus() {
        viewModelScope.launch {
            // Send status request via GATT server command
            gattServerManager.sendPhoneStatusRequest()
        }
    }

    /**
     * Update phone status (called when receiving BLE update)
     */
    fun updatePhoneStatus(status: PhoneStatus) {
        _phoneStatus.value = status
        _lastSyncTime.value = System.currentTimeMillis()
    }

    /**
     * Start Find Phone
     */
    fun findPhone() {
        if (_isFindingPhone.value) return
        
        findPhoneJob?.cancel()
        findPhoneJob = viewModelScope.launch {
            _isFindingPhone.value = true
            gattServerManager.sendFindPhoneCommand(start = true)
            
            // Auto-stop after timeout
            delay(FIND_PHONE_TIMEOUT_MS)
            
            // Only stop if still finding (user hasn't manually stopped)
            if (_isFindingPhone.value) {
                stopFindPhoneInternal()
            }
        }
    }

    /**
     * Stop Find Phone
     */
    fun stopFindPhone() {
        findPhoneJob?.cancel()
        findPhoneJob = null
        stopFindPhoneInternal()
    }
    
    private fun stopFindPhoneInternal() {
        if (!_isFindingPhone.value) return
        _isFindingPhone.value = false
        gattServerManager.sendFindPhoneCommand(start = false)
    }

    /**
     * Request manual sync
     */
    fun syncNow() {
        if (_isSyncing.value) return
        
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            _isSyncing.value = true
            gattServerManager.sendSyncRequest()
            
            // Timeout after configured duration
            delay(SYNC_TIMEOUT_MS)
            
            // Only mark as not syncing if still in syncing state
            if (_isSyncing.value) {
                _isSyncing.value = false
            }
        }
    }

    /**
     * Mark sync as complete (called when receiving confirmation)
     */
    fun onSyncComplete(success: Boolean) {
        syncJob?.cancel()
        syncJob = null
        _isSyncing.value = false
        if (success) {
            _lastSyncTime.value = System.currentTimeMillis()
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        batteryMonitoringJob?.cancel()
        findPhoneJob?.cancel()
        syncJob?.cancel()
        
        // Clear callbacks to prevent leaks
        gattServerManager.onPhoneStatusReceived = null
        gattServerManager.onSyncComplete = null
    }

    // Computed properties for UI
    val isConnected: Boolean
        get() = connectionState.value is ConnectionState.Connected

    val connectionStatusText: String
        get() = when (val state = connectionState.value) {
            is ConnectionState.Connected -> "Connected to ${state.deviceName ?: "iPhone"}"
            is ConnectionState.Connecting -> "Connecting..."
            is ConnectionState.Reconnecting -> "Reconnecting (${state.attempt}/${state.maxAttempts})"
            is ConnectionState.Scanning -> "Scanning..."
            is ConnectionState.Disconnected -> "Disconnected"
            is ConnectionState.Error -> state.message
            else -> "Unknown"
        }
}
