package com.bridgesync.watch.presentation.viewmodel

import android.app.Application
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bridgesync.watch.data.ble.BleConstants
import com.bridgesync.watch.data.ble.BleManager
import com.bridgesync.watch.data.ble.GattServerManager
import com.bridgesync.watch.domain.model.ConnectionState
import com.bridgesync.watch.domain.model.NavigationState
import com.bridgesync.watch.domain.model.NavigationStep
import com.bridgesync.watch.domain.model.TurnDirection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for BridgeMaps Navigation
 */
@HiltViewModel
class NavigationViewModel @Inject constructor(
    application: Application,
    private val bleManager: BleManager,
    private val gattServerManager: GattServerManager
) : AndroidViewModel(application) {

    // Connection state
    val connectionState: StateFlow<ConnectionState> = bleManager.connectionState

    // Navigation state
    private val _navigationState = MutableStateFlow(NavigationState())
    val navigationState: StateFlow<NavigationState> = _navigationState.asStateFlow()

    // Haptic feedback enabled
    private val _hapticsEnabled = MutableStateFlow(true)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    // Last haptic distance (to avoid repeated haptics)
    private var lastHapticDistance: Int = Int.MAX_VALUE

    init {
        setupNavigationCallback()
    }
    
    override fun onCleared() {
        super.onCleared()
        // Clear callback to prevent memory leak
        gattServerManager.onNavigationUpdateReceived = null
    }

    private fun setupNavigationCallback() {
        gattServerManager.onNavigationUpdateReceived = { data ->
            parseNavigationUpdate(data)
        }
    }

    /**
     * Parse navigation update from iPhone
     * 
     * Format:
     * Byte 0: Command (NAV_START or NAV_UPDATE)
     * Byte 1-4: Session ID
     * Byte 5: Current step index
     * Byte 6-9: Distance to next turn (meters)
     * Byte 10-13: Remaining distance (meters)
     * Byte 14-17: Remaining time (seconds)
     * Byte 18: Progress percent (0-100)
     * Byte 19: Direction enum
     * Byte 20: Street name length
     * Byte 21+: Street name (UTF-8)
     */
    private fun parseNavigationUpdate(data: ByteArray) {
        if (data.isEmpty()) return

        try {
            val commandId = data[0]
            
            when (commandId) {
                BleConstants.CMD_NAV_START -> parseNavStart(data)
                BleConstants.CMD_NAV_UPDATE -> parseNavUpdate(data)
                BleConstants.CMD_NAV_STOP -> handleNavStop()
            }
        } catch (e: Exception) {
            android.util.Log.e("NavigationViewModel", "Error parsing navigation data", e)
        }
    }

    private fun parseNavStart(data: ByteArray) {
        if (data.size < 10) return

        val sessionId = readUInt32(data, 1)
        val totalDistance = readUInt32(data, 5).toInt()
        val totalTime = readUInt32(data, 9).toInt()
        val stepCount = if (data.size > 13) data[13].toInt() and 0xFF else 0

        // Parse steps if present
        val steps = mutableListOf<NavigationStep>()
        var offset = 14
        
        repeat(stepCount.coerceAtMost(20)) { // Max 20 steps
            if (offset + 4 <= data.size) {
                val direction = TurnDirection.fromByte(data[offset])
                val distance = ((data[offset + 1].toInt() and 0xFF) or 
                               ((data[offset + 2].toInt() and 0xFF) shl 8))
                val nameLength = data[offset + 3].toInt() and 0xFF
                offset += 4
                
                val streetName = if (nameLength > 0 && offset + nameLength <= data.size) {
                    String(data, offset, nameLength, Charsets.UTF_8).also {
                        offset += nameLength
                    }
                } else null
                
                steps.add(NavigationStep(
                    direction = direction,
                    distanceMeters = distance,
                    instruction = direction.displayName,
                    streetName = streetName
                ))
            }
        }

        _navigationState.value = NavigationState(
            isActive = true,
            isPaused = false,
            sessionId = sessionId,
            remainingDistance = totalDistance,
            remainingTimeSeconds = totalTime,
            totalSteps = steps.size,
            allSteps = steps,
            currentStep = steps.firstOrNull(),
            currentStepIndex = 0,
            progressPercent = 0
        )

        lastHapticDistance = Int.MAX_VALUE
        vibrateNavStart()
    }

    private fun parseNavUpdate(data: ByteArray) {
        if (data.size < 20) return

        val currentStepIndex = data[5].toInt() and 0xFF
        val distanceToTurn = readUInt32(data, 6).toInt()
        val remainingDistance = readUInt32(data, 10).toInt()
        val remainingTime = readUInt32(data, 14).toInt()
        val progress = data[18].toInt() and 0xFF
        val direction = TurnDirection.fromByte(data[19])
        
        val streetName = if (data.size > 21) {
            val nameLength = data[20].toInt() and 0xFF
            if (nameLength > 0 && data.size >= 21 + nameLength) {
                String(data, 21, nameLength, Charsets.UTF_8)
            } else null
        } else null

        val currentStep = NavigationStep(
            direction = direction,
            distanceMeters = distanceToTurn,
            instruction = direction.displayName,
            streetName = streetName
        )

        _navigationState.update { state ->
            state.copy(
                currentStepIndex = currentStepIndex,
                distanceToNextTurn = distanceToTurn,
                remainingDistance = remainingDistance,
                remainingTimeSeconds = remainingTime,
                progressPercent = progress,
                currentStep = currentStep
            )
        }

        // Haptic feedback at turn approach distances
        checkTurnHaptics(distanceToTurn)
    }

    private fun handleNavStop() {
        _navigationState.value = NavigationState()
        vibrateNavEnd()
    }

    private fun checkTurnHaptics(distanceToTurn: Int) {
        if (!_hapticsEnabled.value) return

        // Vibrate at 200m, 100m, 50m, 20m
        val hapticDistances = listOf(200, 100, 50, 20)
        
        for (threshold in hapticDistances) {
            if (distanceToTurn <= threshold && lastHapticDistance > threshold) {
                vibrateTurnApproach(threshold)
                lastHapticDistance = threshold
                break
            }
        }

        // Reset if distance increases (new turn)
        if (distanceToTurn > lastHapticDistance + 50) {
            lastHapticDistance = Int.MAX_VALUE
        }
    }

    // ========================================
    // User Actions
    // ========================================

    fun pauseNavigation() {
        gattServerManager.sendNavigationPause()
        _navigationState.update { it.copy(isPaused = true) }
    }

    fun resumeNavigation() {
        gattServerManager.sendNavigationResume()
        _navigationState.update { it.copy(isPaused = false) }
    }

    fun stopNavigation() {
        gattServerManager.sendNavigationStop()
        _navigationState.value = NavigationState()
    }

    fun toggleHaptics() {
        _hapticsEnabled.value = !_hapticsEnabled.value
    }

    // ========================================
    // Haptic Feedback
    // ========================================

    private fun vibrateNavStart() {
        vibrate(longArrayOf(0, 200, 100, 200))
    }

    private fun vibrateNavEnd() {
        vibrate(longArrayOf(0, 300, 100, 300, 100, 300))
    }

    private fun vibrateTurnApproach(distance: Int) {
        val pattern = when (distance) {
            200 -> longArrayOf(0, 100)
            100 -> longArrayOf(0, 100, 50, 100)
            50 -> longArrayOf(0, 150, 50, 150)
            20 -> longArrayOf(0, 200, 50, 200, 50, 200)
            else -> longArrayOf(0, 100)
        }
        vibrate(pattern)
    }

    private fun vibrate(pattern: LongArray) {
        if (!_hapticsEnabled.value) return
        
        try {
            val context = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        } catch (e: Exception) {
            // Ignore vibration errors
        }
    }

    // Helper to read 4-byte unsigned int
    private fun readUInt32(data: ByteArray, offset: Int): Long {
        return ((data[offset].toLong() and 0xFF)) or
               ((data[offset + 1].toLong() and 0xFF) shl 8) or
               ((data[offset + 2].toLong() and 0xFF) shl 16) or
               ((data[offset + 3].toLong() and 0xFF) shl 24)
    }

    val isConnected: Boolean
        get() = connectionState.value is ConnectionState.Connected
}
