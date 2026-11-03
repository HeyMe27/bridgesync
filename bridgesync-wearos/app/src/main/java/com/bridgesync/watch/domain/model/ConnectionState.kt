package com.bridgesync.watch.domain.model

/**
 * Represents the current BLE connection state
 */
sealed class ConnectionState {
    /** No connection, waiting for user action */
    data object Disconnected : ConnectionState()
    
    /** Actively scanning for iPhone */
    data object Scanning : ConnectionState()
    
    /** Found device, establishing connection */
    data class Connecting(val deviceName: String?) : ConnectionState()
    
    /** Connected, performing pairing/bonding */
    data class Bonding(val deviceName: String?) : ConnectionState()
    
    /** Bonded, discovering services */
    data class DiscoveringServices(val deviceName: String?) : ConnectionState()
    
    /** Fully connected and ready */
    data class Connected(
        val deviceName: String?,
        val deviceAddress: String,
        val ancsAvailable: Boolean = false,
        val amsAvailable: Boolean = false
    ) : ConnectionState()
    
    /** Connection failed */
    data class Error(val message: String) : ConnectionState()
    
    /** Reconnecting after disconnection */
    data class Reconnecting(val attempt: Int, val maxAttempts: Int) : ConnectionState()

    /**
     * Human-readable status text
     */
    fun statusText(): String = when (this) {
        is Disconnected -> "Disconnected"
        is Scanning -> "Scanning for iPhone..."
        is Connecting -> "Connecting${deviceName?.let { " to $it" } ?: ""}..."
        is Bonding -> "Pairing${deviceName?.let { " with $it" } ?: ""}..."
        is DiscoveringServices -> "Setting up..."
        is Connected -> "Connected${deviceName?.let { " to $it" } ?: ""}"
        is Error -> "Error: $message"
        is Reconnecting -> "Reconnecting ($attempt/$maxAttempts)..."
    }

    /**
     * Whether we're in a connected or connecting state
     */
    fun isConnectedOrConnecting(): Boolean = when (this) {
        is Connecting, is Bonding, is DiscoveringServices, is Connected -> true
        else -> false
    }
}

/**
 * Device information discovered during scanning
 */
data class DiscoveredDevice(
    val name: String?,
    val address: String,
    val rssi: Int,
    val isAncsSupported: Boolean = false
)

/**
 * Connected iPhone information
 */
data class ConnectediPhone(
    val name: String?,
    val address: String,
    val batteryLevel: Int? = null,
    val ancsSubscribed: Boolean = false,
    val amsSubscribed: Boolean = false,
    val lastCommunication: Long = System.currentTimeMillis()
)
