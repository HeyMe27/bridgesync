package com.bridgesync.watch.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.bridgesync.watch.data.ble.BleManager
import com.bridgesync.watch.domain.model.ConnectionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/**
 * ViewModel for Home Screen
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val bleManager: BleManager
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = bleManager.connectionState

    fun isBluetoothEnabled(): Boolean = bleManager.isBluetoothEnabled()
}
