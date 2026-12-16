package com.bridgesync.watch.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bridgesync.watch.data.ble.GattServerManager
import com.bridgesync.watch.data.health.HealthServicesManager
import com.bridgesync.watch.domain.model.HealthSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for Health Screen
 */
@HiltViewModel
class HealthViewModel @Inject constructor(
    private val healthServicesManager: HealthServicesManager,
    private val gattServerManager: GattServerManager
) : ViewModel() {

    val healthSnapshot: StateFlow<HealthSnapshot> = healthServicesManager.currentSnapshot

    val isHeartRateMonitoring: StateFlow<Boolean> = healthServicesManager.isHeartRateMonitoring

    private val _lastSyncTime = MutableStateFlow<Long?>(null)
    val lastSyncTime: StateFlow<Long?> = _lastSyncTime.asStateFlow()

    init {
        // Initialize health services
        viewModelScope.launch {
            healthServicesManager.initialize()
            healthServicesManager.startPassiveCollection()
        }

        // Forward health data to GATT server
        viewModelScope.launch {
            healthServicesManager.currentSnapshot.collect { snapshot ->
                gattServerManager.updateHealthSnapshot(snapshot)
            }
        }

        // Forward live heart rate to GATT server
        viewModelScope.launch {
            healthServicesManager.liveHeartRate.collect { heartRate ->
                gattServerManager.notifyHeartRate(heartRate)
            }
        }
    }

    fun startHeartRateMonitoring() {
        viewModelScope.launch {
            healthServicesManager.startHeartRateMonitoring()
        }
    }

    fun stopHeartRateMonitoring() {
        viewModelScope.launch {
            healthServicesManager.stopHeartRateMonitoring()
        }
    }

    fun requestSync() {
        // Update the GATT server with current health data
        val snapshot = healthServicesManager.getCurrentHealthData()
        gattServerManager.updateHealthSnapshot(snapshot)
        _lastSyncTime.value = System.currentTimeMillis()
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            healthServicesManager.cleanup()
        }
    }
}
