package com.bridgesync.watch.data.ble

import android.util.Log
import java.io.ByteArrayOutputStream

/**
 * ANCS Data Source Fragment Assembler
 * 
 * ANCS Data Source responses can be fragmented across multiple BLE packets.
 * This class handles reassembly of fragmented attribute responses.
 * 
 * Based on Apple ANCS Specification and k97/WearBridge patterns (MIT License)
 */
class AncsDataAssembler {
    
    companion object {
        private const val TAG = "AncsDataAssembler"
        private const val ASSEMBLY_TIMEOUT_MS = 10_000L
        private const val MAX_BUFFER_SIZE = 4096
    }

    // Current assembly state
    private var assemblyBuffer: ByteArrayOutputStream? = null
    private var expectedUid: Long? = null
    private var assemblyStartTime: Long = 0
    private var commandId: Byte? = null

    /**
     * Add a fragment to the assembly buffer
     * 
     * @param data Raw data from Data Source characteristic
     * @return Complete assembled data if message is complete, null otherwise
     */
    @Synchronized
    fun addFragment(data: ByteArray): ByteArray? {
        if (data.isEmpty()) return null

        val now = System.currentTimeMillis()

        // Check for timeout on existing assembly
        if (assemblyBuffer != null && now - assemblyStartTime > ASSEMBLY_TIMEOUT_MS) {
            Log.w(TAG, "Assembly timeout, discarding ${assemblyBuffer?.size()} bytes")
            reset()
        }

        // First fragment detection
        if (assemblyBuffer == null) {
            // New message - first fragment must have command ID and UID
            if (data.size < 5) {
                Log.w(TAG, "First fragment too short: ${data.size} bytes")
                return null
            }

            val cmd = data[0]
            val uid = bytesToUInt32(data, 1)

            commandId = cmd
            expectedUid = uid
            assemblyBuffer = ByteArrayOutputStream(MAX_BUFFER_SIZE)
            assemblyStartTime = now

            Log.d(TAG, "Started assembly for UID $uid, cmd=$cmd")
        }

        // Write fragment to buffer
        try {
            assemblyBuffer?.write(data)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write fragment", e)
            reset()
            return null
        }

        // Check buffer size limit
        if ((assemblyBuffer?.size() ?: 0) > MAX_BUFFER_SIZE) {
            Log.w(TAG, "Assembly buffer overflow")
            reset()
            return null
        }

        // Try to determine if message is complete
        val currentData = assemblyBuffer?.toByteArray() ?: return null
        if (isMessageComplete(currentData)) {
            Log.d(TAG, "Message complete: ${currentData.size} bytes")
            val result = currentData
            reset()
            return result
        }

        return null
    }

    /**
     * Check if the assembled message is complete
     * 
     * For GetNotificationAttributes response, we need to verify all requested
     * attributes have been received by checking for valid attribute structure.
     */
    private fun isMessageComplete(data: ByteArray): Boolean {
        if (data.size < 5) return false

        val cmd = data[0]
        if (cmd != BleConstants.ANCS_CMD_GET_NOTIFICATION_ATTRIBUTES) {
            // For other commands, assume single packet
            return true
        }

        // Parse through attributes to check completeness
        // Format: [CommandID:1][UID:4][AttributeID:1][Length:2][Data:Length]...
        var offset = 5 // Skip command ID and UID

        while (offset < data.size) {
            // Need at least 3 bytes for attribute header
            if (offset + 3 > data.size) {
                // Incomplete attribute header - need more data
                return false
            }

            val attrId = data[offset]
            val attrLength = (data[offset + 1].toInt() and 0xFF) or
                           ((data[offset + 2].toInt() and 0xFF) shl 8)

            // Validate attribute ID is in expected range
            if (attrId < 0 || attrId > BleConstants.ANCS_ATTR_NEGATIVE_ACTION_LABEL) {
                // Unknown attribute or corrupted data - consider complete
                Log.w(TAG, "Unknown attribute ID: $attrId at offset $offset")
                return true
            }

            offset += 3 // Move past header

            if (offset + attrLength > data.size) {
                // Incomplete attribute data - need more fragments
                return false
            }

            offset += attrLength
        }

        // All attributes parsed successfully
        return true
    }

    /**
     * Reset the assembler state
     */
    @Synchronized
    fun reset() {
        assemblyBuffer?.reset()
        assemblyBuffer = null
        expectedUid = null
        commandId = null
        assemblyStartTime = 0
    }

    /**
     * Convert bytes to unsigned 32-bit integer (little-endian)
     */
    private fun bytesToUInt32(data: ByteArray, offset: Int): Long {
        return ((data[offset].toLong() and 0xFF)) or
               ((data[offset + 1].toLong() and 0xFF) shl 8) or
               ((data[offset + 2].toLong() and 0xFF) shl 16) or
               ((data[offset + 3].toLong() and 0xFF) shl 24)
    }
}
