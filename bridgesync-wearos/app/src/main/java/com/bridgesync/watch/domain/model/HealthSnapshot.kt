package com.bridgesync.watch.domain.model

/**
 * Health data snapshot from the watch
 * 
 * Contains aggregated daily health metrics that can be synced to iPhone.
 * Based on the protocol specification in PROTOCOL_SPECIFICATION.md
 */
data class HealthSnapshot(
    /** Timestamp when this snapshot was taken */
    val timestamp: Long = System.currentTimeMillis(),
    
    /** Total steps for the day */
    val steps: Int = 0,
    
    /** Total distance in meters */
    val distance: Int = 0,
    
    /** Active calories burned (kcal) */
    val calories: Int = 0,
    
    /** Floors climbed */
    val floors: Int = 0,
    
    /** Last measured heart rate (bpm), null if not available */
    val heartRate: Int? = null,
    
    /** Blood oxygen level (%), null if not measured */
    val spO2: Int? = null
) {
    /**
     * Convert to BLE protocol format (21 bytes)
     * 
     * Format:
     * - Offset 0: Timestamp (4 bytes, uint32, LE)
     * - Offset 4: Steps (4 bytes, uint32, LE)
     * - Offset 8: Distance (4 bytes, uint32, LE)
     * - Offset 12: Calories (4 bytes, uint32, LE)
     * - Offset 16: Floors (2 bytes, uint16, LE)
     * - Offset 18: Heart Rate (1 byte, uint8)
     * - Offset 19: SpO2 (1 byte, uint8)
     * - Offset 20: Flags (1 byte, uint8)
     */
    fun toBytes(): ByteArray {
        val buffer = ByteArray(21)
        val timestampSeconds = (timestamp / 1000).toInt()
        
        // Timestamp (4 bytes, little-endian)
        buffer[0] = (timestampSeconds and 0xFF).toByte()
        buffer[1] = ((timestampSeconds shr 8) and 0xFF).toByte()
        buffer[2] = ((timestampSeconds shr 16) and 0xFF).toByte()
        buffer[3] = ((timestampSeconds shr 24) and 0xFF).toByte()
        
        // Steps (4 bytes, little-endian)
        buffer[4] = (steps and 0xFF).toByte()
        buffer[5] = ((steps shr 8) and 0xFF).toByte()
        buffer[6] = ((steps shr 16) and 0xFF).toByte()
        buffer[7] = ((steps shr 24) and 0xFF).toByte()
        
        // Distance (4 bytes, little-endian)
        buffer[8] = (distance and 0xFF).toByte()
        buffer[9] = ((distance shr 8) and 0xFF).toByte()
        buffer[10] = ((distance shr 16) and 0xFF).toByte()
        buffer[11] = ((distance shr 24) and 0xFF).toByte()
        
        // Calories (4 bytes, little-endian)
        buffer[12] = (calories and 0xFF).toByte()
        buffer[13] = ((calories shr 8) and 0xFF).toByte()
        buffer[14] = ((calories shr 16) and 0xFF).toByte()
        buffer[15] = ((calories shr 24) and 0xFF).toByte()
        
        // Floors (2 bytes, little-endian)
        buffer[16] = (floors and 0xFF).toByte()
        buffer[17] = ((floors shr 8) and 0xFF).toByte()
        
        // Heart Rate (1 byte)
        buffer[18] = (heartRate ?: 0).toByte()
        
        // SpO2 (1 byte)
        buffer[19] = (spO2 ?: 0).toByte()
        
        // Flags
        var flags = 0
        if (steps > 0) flags = flags or 0x01
        if (distance > 0) flags = flags or 0x02
        if (calories > 0) flags = flags or 0x04
        if (floors > 0) flags = flags or 0x08
        if (heartRate != null) flags = flags or 0x10
        if (spO2 != null) flags = flags or 0x20
        buffer[20] = flags.toByte()
        
        return buffer
    }

    companion object {
        /**
         * Parse from BLE protocol format
         */
        fun fromBytes(data: ByteArray): HealthSnapshot? {
            if (data.size < 21) return null
            
            val timestamp = readUInt32(data, 0) * 1000L
            val steps = readUInt32(data, 4).toInt()
            val distance = readUInt32(data, 8).toInt()
            val calories = readUInt32(data, 12).toInt()
            val floors = readUInt16(data, 16)
            val hrByte = data[18].toInt() and 0xFF
            val spO2Byte = data[19].toInt() and 0xFF
            val flags = data[20].toInt() and 0xFF
            
            return HealthSnapshot(
                timestamp = timestamp,
                steps = steps,
                distance = distance,
                calories = calories,
                floors = floors,
                heartRate = if ((flags and 0x10) != 0 && hrByte > 0) hrByte else null,
                spO2 = if ((flags and 0x20) != 0 && spO2Byte > 0) spO2Byte else null
            )
        }
        
        private fun readUInt32(data: ByteArray, offset: Int): Long {
            return ((data[offset].toLong() and 0xFF)) or
                   ((data[offset + 1].toLong() and 0xFF) shl 8) or
                   ((data[offset + 2].toLong() and 0xFF) shl 16) or
                   ((data[offset + 3].toLong() and 0xFF) shl 24)
        }
        
        private fun readUInt16(data: ByteArray, offset: Int): Int {
            return ((data[offset].toInt() and 0xFF)) or
                   ((data[offset + 1].toInt() and 0xFF) shl 8)
        }
    }
}

/**
 * Live heart rate data point
 */
data class LiveHeartRate(
    val timestamp: Long,
    val bpm: Int,
    val confidence: Int // 0-100%
) {
    /**
     * Convert to BLE protocol format (6 bytes)
     */
    fun toBytes(): ByteArray {
        val buffer = ByteArray(6)
        val timestampSeconds = (timestamp / 1000).toInt()
        
        buffer[0] = (timestampSeconds and 0xFF).toByte()
        buffer[1] = ((timestampSeconds shr 8) and 0xFF).toByte()
        buffer[2] = ((timestampSeconds shr 16) and 0xFF).toByte()
        buffer[3] = ((timestampSeconds shr 24) and 0xFF).toByte()
        buffer[4] = bpm.toByte()
        buffer[5] = confidence.toByte()
        
        return buffer
    }
}
