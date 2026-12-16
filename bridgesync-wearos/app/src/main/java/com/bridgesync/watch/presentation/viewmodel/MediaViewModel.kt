package com.bridgesync.watch.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bridgesync.watch.data.ble.BleManager
import com.bridgesync.watch.domain.model.ConnectionState
import com.bridgesync.watch.domain.model.MediaState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * ViewModel for Media Screen
 * 
 * Exposes media state and control functions for the Now Playing UI
 */
@HiltViewModel
class MediaViewModel @Inject constructor(
    private val bleManager: BleManager
) : ViewModel() {

    // Media state from AMS
    val mediaState: StateFlow<MediaState> = bleManager.mediaState

    // Connection state (simplified to boolean for AMS availability)
    val isConnected: StateFlow<Boolean> = bleManager.connectionState
        .map { state ->
            state is ConnectionState.Connected && state.amsAvailable
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    /**
     * Toggle play/pause
     */
    fun togglePlayPause() {
        bleManager.togglePlayPause()
    }

    /**
     * Skip to next track
     */
    fun nextTrack() {
        bleManager.nextTrack()
    }

    /**
     * Go to previous track
     */
    fun previousTrack() {
        bleManager.previousTrack()
    }

    /**
     * Increase volume
     */
    fun volumeUp() {
        bleManager.volumeUp()
    }

    /**
     * Decrease volume
     */
    fun volumeDown() {
        bleManager.volumeDown()
    }

    /**
     * Play media
     */
    fun play() {
        bleManager.playMedia()
    }

    /**
     * Pause media
     */
    fun pause() {
        bleManager.pauseMedia()
    }
}
