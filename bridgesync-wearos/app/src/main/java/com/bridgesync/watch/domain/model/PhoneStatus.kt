package com.bridgesync.watch.domain.model

/**
 * iPhone status information received from iOS companion app
 */
data class PhoneStatus(
    val batteryLevel: Int = -1,          // 0-100, -1 = unknown
    val isCharging: Boolean = false,
    val timestamp: Long = 0L,            // Last update timestamp
    val deviceName: String? = null
) {
    val isBatteryAvailable: Boolean get() = batteryLevel >= 0
    
    val batteryLevelText: String get() = when {
        batteryLevel < 0 -> "--"
        else -> "$batteryLevel%"
    }
    
    val isLowBattery: Boolean get() = batteryLevel in 1..20
    val isCriticalBattery: Boolean get() = batteryLevel in 1..10
    
    fun toBytes(): ByteArray {
        return byteArrayOf(
            batteryLevel.toByte(),
            if (isCharging) 1 else 0,
            (timestamp and 0xFF).toByte(),
            ((timestamp shr 8) and 0xFF).toByte(),
            ((timestamp shr 16) and 0xFF).toByte(),
            ((timestamp shr 24) and 0xFF).toByte()
        )
    }
    
    companion object {
        fun fromBytes(data: ByteArray): PhoneStatus? {
            if (data.size < 6) return null
            
            val battery = data[0].toInt() and 0xFF
            val charging = data[1] == 1.toByte()
            val timestamp = (data[2].toLong() and 0xFF) or
                          ((data[3].toLong() and 0xFF) shl 8) or
                          ((data[4].toLong() and 0xFF) shl 16) or
                          ((data[5].toLong() and 0xFF) shl 24)
            
            return PhoneStatus(
                batteryLevel = if (battery == 0xFF) -1 else battery,
                isCharging = charging,
                timestamp = timestamp * 1000 // Convert to milliseconds
            )
        }
    }
}
