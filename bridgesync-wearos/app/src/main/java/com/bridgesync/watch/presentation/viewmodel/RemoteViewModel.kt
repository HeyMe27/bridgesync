package com.bridgesync.watch.presentation.viewmodel

import android.app.Application
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Build
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bridgesync.watch.data.ble.BleConstants
import com.bridgesync.watch.data.ble.BleManager
import com.bridgesync.watch.data.ble.GattServerManager
import com.bridgesync.watch.domain.model.CameraState
import com.bridgesync.watch.domain.model.CameraStatus
import com.bridgesync.watch.domain.model.ConnectionState
import com.bridgesync.watch.domain.model.MediaState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for BridgeRemote (Camera & Music)
 */
@HiltViewModel
class RemoteViewModel @Inject constructor(
    application: Application,
    private val bleManager: BleManager,
    private val gattServerManager: GattServerManager
) : AndroidViewModel(application) {

    // Connection state
    val connectionState: StateFlow<ConnectionState> = bleManager.connectionState

    // Media state from AMS (already implemented!)
    val mediaState: StateFlow<MediaState> = bleManager.mediaState

    // Camera state
    private val _cameraState = MutableStateFlow(CameraState())
    val cameraState: StateFlow<CameraState> = _cameraState.asStateFlow()

    // Selected timer for camera
    private val _selectedTimer = MutableStateFlow(0)
    val selectedTimer: StateFlow<Int> = _selectedTimer.asStateFlow()
    
    // Countdown job for cancellation
    private var countdownJob: kotlinx.coroutines.Job? = null

    init {
        setupCameraStatusCallback()
    }
    
    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
        gattServerManager.onCameraStatusReceived = null
    }

    private fun setupCameraStatusCallback() {
        gattServerManager.onCameraStatusReceived = { status, countdown ->
            val cameraStatus = when (status) {
                BleConstants.CAMERA_STATUS_READY -> CameraStatus.READY
                BleConstants.CAMERA_STATUS_CAPTURING -> CameraStatus.CAPTURING
                BleConstants.CAMERA_STATUS_CAPTURED -> CameraStatus.CAPTURED
                BleConstants.CAMERA_STATUS_ERROR -> CameraStatus.ERROR
                BleConstants.CAMERA_STATUS_CLOSED -> CameraStatus.CLOSED
                else -> CameraStatus.CLOSED
            }
            
            _cameraState.update { 
                it.copy(
                    status = cameraStatus,
                    countdownRemaining = countdown,
                    isReady = cameraStatus == CameraStatus.READY,
                    lastCaptureTime = if (cameraStatus == CameraStatus.CAPTURED) 
                        System.currentTimeMillis() else it.lastCaptureTime
                )
            }
            
            // Haptic feedback on capture
            if (cameraStatus == CameraStatus.CAPTURED) {
                vibrateSuccess()
            }
        }
    }

    // ========================================
    // Camera Controls
    // ========================================

    fun openCamera() {
        if (!isConnected) return
        gattServerManager.sendCameraOpen()
        _cameraState.update { it.copy(isConnected = true, status = CameraStatus.CLOSED) }
    }

    fun closeCamera() {
        countdownJob?.cancel()
        countdownJob = null
        gattServerManager.sendCameraClose()
        _cameraState.update { it.copy(isConnected = false, status = CameraStatus.CLOSED) }
    }

    fun capturePhoto() {
        if (!isConnected) return
        
        val timer = _selectedTimer.value
        gattServerManager.sendCameraCapture(timer)
        
        if (timer > 0) {
            _cameraState.update { it.copy(status = CameraStatus.COUNTDOWN, countdownRemaining = timer) }
            // Start countdown display with proper cancellation
            countdownJob?.cancel()
            countdownJob = viewModelScope.launch {
                for (i in timer downTo 1) {
                    if (!isActive) break  // Check for cancellation
                    _cameraState.update { it.copy(countdownRemaining = i) }
                    vibrateCountdown()
                    delay(1000)
                }
                if (isActive) {
                    _cameraState.update { it.copy(status = CameraStatus.CAPTURING) }
                }
            }
        } else {
            _cameraState.update { it.copy(status = CameraStatus.CAPTURING) }
        }
    }

    fun switchCamera() {
        if (!isConnected) return
        val useFront = !_cameraState.value.isFrontCamera
        gattServerManager.sendCameraSwitch(useFront)
        _cameraState.update { it.copy(isFrontCamera = useFront) }
    }

    fun setTimer(seconds: Int) {
        _selectedTimer.value = seconds
    }

    // ========================================
    // Music Controls (delegating to BleManager)
    // ========================================

    fun playPause() {
        bleManager.togglePlayPause()
        vibrateLight()
    }

    fun nextTrack() {
        bleManager.nextTrack()
        vibrateLight()
    }

    fun previousTrack() {
        bleManager.previousTrack()
        vibrateLight()
    }

    // ========================================
    // Haptic Feedback
    // ========================================

    private fun vibrateLight() {
        vibrate(longArrayOf(0, 50))
    }

    private fun vibrateSuccess() {
        vibrate(longArrayOf(0, 100, 50, 100))
    }

    private fun vibrateCountdown() {
        vibrate(longArrayOf(0, 30))
    }

    private fun vibrate(pattern: LongArray) {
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

    // Helper properties
    val isConnected: Boolean
        get() = connectionState.value is ConnectionState.Connected
}
