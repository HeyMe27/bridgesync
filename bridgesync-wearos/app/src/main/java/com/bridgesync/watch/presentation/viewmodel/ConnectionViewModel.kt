package com.bridgesync.watch.presentation.viewmodel

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import com.bridgesync.watch.data.ble.BleManager
import com.bridgesync.watch.domain.model.ConnectionState
import com.bridgesync.watch.domain.model.DiscoveredDevice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * ViewModel for Connection Screen
 */
@HiltViewModel
class ConnectionViewModel @Inject constructor(
    application: Application,
    private val bleManager: BleManager
) : AndroidViewModel(application) {

    val connectionState: StateFlow<ConnectionState> = bleManager.connectionState
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = bleManager.discoveredDevices
    val isScanning: StateFlow<Boolean> = bleManager.isScanning

    private val _permissionsGranted = MutableStateFlow(false)
    val permissionsGranted: StateFlow<Boolean> = _permissionsGranted.asStateFlow()

    init {
        checkPermissions()
    }

    private fun checkPermissions() {
        val context = getApplication<Application>()
        
        val requiredPermissions = buildList {
            add(Manifest.permission.BLUETOOTH_SCAN)
            add(Manifest.permission.BLUETOOTH_CONNECT)
            add(Manifest.permission.BLUETOOTH_ADVERTISE)  // Required for GATT server
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.BODY_SENSORS)  // Required for health data
        }

        _permissionsGranted.value = requiredPermissions.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun onPermissionsResult(permissions: Map<String, Boolean>) {
        _permissionsGranted.value = permissions.values.all { it }
    }

    fun startScan() {
        if (_permissionsGranted.value) {
            bleManager.startScan()
        }
    }

    fun stopScan() {
        bleManager.stopScan()
    }

    fun connect(device: DiscoveredDevice) {
        bleManager.connect(device)
    }

    fun disconnect() {
        bleManager.disconnect()
    }

    override fun onCleared() {
        super.onCleared()
        bleManager.stopScan()
    }
}
