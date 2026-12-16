package com.bridgesync.watch.domain.model

/**
 * Camera remote state
 */
data class CameraState(
    val isConnected: Boolean = false,
    val isReady: Boolean = false,
    val isFrontCamera: Boolean = false,
    val timerSeconds: Int = 0,              // 0 = no timer, 3, 5, 10
    val status: CameraStatus = CameraStatus.CLOSED,
    val countdownRemaining: Int = 0,        // Seconds remaining in countdown
    val lastCaptureTime: Long = 0L
)

enum class CameraStatus {
    CLOSED,
    READY,
    CAPTURING,
    COUNTDOWN,
    CAPTURED,
    ERROR
}

/**
 * Camera command sent from watch to iPhone
 */
sealed class CameraCommand {
    object Open : CameraCommand()
    object Close : CameraCommand()
    data class Capture(val timerSeconds: Int = 0) : CameraCommand()
    data class SwitchCamera(val useFront: Boolean) : CameraCommand()
}
