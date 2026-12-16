package com.bridgesync.watch.domain.model

/**
 * Represents the current media playback state from iPhone via AMS
 */
data class MediaState(
    val playerName: String? = null,
    val playbackState: PlaybackState = PlaybackState.UNKNOWN,
    val playbackRate: Float = 0f,
    val volume: Float = 0f,
    val artist: String? = null,
    val album: String? = null,
    val title: String? = null,
    val duration: Long = 0,
    val elapsedTime: Long = 0,
    val timestamp: Long = System.currentTimeMillis()
) {
    /**
     * Check if we have valid track information
     */
    val hasTrackInfo: Boolean
        get() = !title.isNullOrEmpty() || !artist.isNullOrEmpty()

    /**
     * Check if currently playing
     */
    val isPlaying: Boolean
        get() = playbackState == PlaybackState.PLAYING

    /**
     * Get formatted duration string (mm:ss)
     */
    fun formatDuration(): String = formatTime(duration)

    /**
     * Get formatted elapsed time string (mm:ss)
     */
    fun formatElapsedTime(): String = formatTime(elapsedTime)

    /**
     * Get progress percentage (0.0 - 1.0)
     */
    fun getProgress(): Float {
        return if (duration > 0) {
            (elapsedTime.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        } else 0f
    }

    private fun formatTime(seconds: Long): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return "%d:%02d".format(mins, secs)
    }
}

/**
 * AMS Playback States
 */
enum class PlaybackState {
    UNKNOWN,
    PAUSED,
    PLAYING,
    REWINDING,
    FAST_FORWARDING
}
