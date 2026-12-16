package com.bridgesync.watch.data.ble

import java.util.UUID

/**
 * BLE Constants for BridgeSync
 * 
 * Contains all UUIDs for Apple services (ANCS, AMS, BAS) and custom BridgeSync services.
 * 
 * IMPORTANT: Apple service UUIDs are fixed and defined by Apple.
 * Custom BridgeSync UUIDs can be modified if needed.
 */
object BleConstants {

    // ========================================
    // Apple Notification Center Service (ANCS)
    // Reference: https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/
    // ========================================
    
    /** ANCS Service UUID - Exposed by iOS when bonded */
    val ANCS_SERVICE_UUID: UUID = UUID.fromString("7905F431-B5CE-4E99-A40F-4B1E122D00D0")
    
    /** Notifies when notifications are added/modified/removed */
    val ANCS_NOTIFICATION_SOURCE_UUID: UUID = UUID.fromString("9FBF120D-6301-42D9-8C58-25E699A21DBD")
    
    /** Write point for requesting notification attributes */
    val ANCS_CONTROL_POINT_UUID: UUID = UUID.fromString("69D1D8F3-45E1-49A8-9821-9BBDFDAAD9D9")
    
    /** Returns requested notification data */
    val ANCS_DATA_SOURCE_UUID: UUID = UUID.fromString("22EAC6E9-24D6-4BB5-BE44-B36ACE7C7BFB")

    // ANCS Command IDs
    const val ANCS_CMD_GET_NOTIFICATION_ATTRIBUTES: Byte = 0
    const val ANCS_CMD_GET_APP_ATTRIBUTES: Byte = 1
    const val ANCS_CMD_PERFORM_NOTIFICATION_ACTION: Byte = 2

    // ANCS Event IDs
    const val ANCS_EVENT_NOTIFICATION_ADDED: Byte = 0
    const val ANCS_EVENT_NOTIFICATION_MODIFIED: Byte = 1
    const val ANCS_EVENT_NOTIFICATION_REMOVED: Byte = 2

    // ANCS Category IDs
    const val ANCS_CATEGORY_OTHER: Byte = 0
    const val ANCS_CATEGORY_INCOMING_CALL: Byte = 1
    const val ANCS_CATEGORY_MISSED_CALL: Byte = 2
    const val ANCS_CATEGORY_VOICEMAIL: Byte = 3
    const val ANCS_CATEGORY_SOCIAL: Byte = 4
    const val ANCS_CATEGORY_SCHEDULE: Byte = 5
    const val ANCS_CATEGORY_EMAIL: Byte = 6
    const val ANCS_CATEGORY_NEWS: Byte = 7
    const val ANCS_CATEGORY_HEALTH: Byte = 8
    const val ANCS_CATEGORY_BUSINESS: Byte = 9
    const val ANCS_CATEGORY_LOCATION: Byte = 10
    const val ANCS_CATEGORY_ENTERTAINMENT: Byte = 11

    // ANCS Notification Attribute IDs
    const val ANCS_ATTR_APP_IDENTIFIER: Byte = 0
    const val ANCS_ATTR_TITLE: Byte = 1
    const val ANCS_ATTR_SUBTITLE: Byte = 2
    const val ANCS_ATTR_MESSAGE: Byte = 3
    const val ANCS_ATTR_MESSAGE_SIZE: Byte = 4
    const val ANCS_ATTR_DATE: Byte = 5
    const val ANCS_ATTR_POSITIVE_ACTION_LABEL: Byte = 6
    const val ANCS_ATTR_NEGATIVE_ACTION_LABEL: Byte = 7

    // ANCS Action IDs
    const val ANCS_ACTION_POSITIVE: Byte = 0
    const val ANCS_ACTION_NEGATIVE: Byte = 1

    // ========================================
    // Apple Media Service (AMS)
    // Reference: https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleMediaService_Specification/
    // ========================================
    
    /** AMS Service UUID - Exposed by iOS when bonded */
    val AMS_SERVICE_UUID: UUID = UUID.fromString("89D3502B-0F36-433A-8EF4-C502AD55F8DC")
    
    /** Send playback commands (play, pause, skip, etc.) */
    val AMS_REMOTE_COMMAND_UUID: UUID = UUID.fromString("9B3C81D8-57B1-4A8A-B8DF-0E56F7CA51C2")
    
    /** Notifies of entity (player, track, queue) updates */
    val AMS_ENTITY_UPDATE_UUID: UUID = UUID.fromString("2F7CABCE-808D-411F-9A0C-BB92BA96C102")
    
    /** Read/write entity attributes */
    val AMS_ENTITY_ATTRIBUTE_UUID: UUID = UUID.fromString("C6B2F38C-23AB-46D8-A6AB-A3A870BBD5D7")

    // AMS Remote Commands
    const val AMS_CMD_PLAY: Byte = 0
    const val AMS_CMD_PAUSE: Byte = 1
    const val AMS_CMD_TOGGLE_PLAY_PAUSE: Byte = 2
    const val AMS_CMD_NEXT_TRACK: Byte = 3
    const val AMS_CMD_PREVIOUS_TRACK: Byte = 4
    const val AMS_CMD_VOLUME_UP: Byte = 5
    const val AMS_CMD_VOLUME_DOWN: Byte = 6

    // AMS Entity IDs
    const val AMS_ENTITY_PLAYER: Byte = 0
    const val AMS_ENTITY_QUEUE: Byte = 1
    const val AMS_ENTITY_TRACK: Byte = 2

    // AMS Player Attributes
    const val AMS_PLAYER_ATTR_NAME: Byte = 0
    const val AMS_PLAYER_ATTR_PLAYBACK_INFO: Byte = 1
    const val AMS_PLAYER_ATTR_VOLUME: Byte = 2

    // AMS Track Attributes
    const val AMS_TRACK_ATTR_ARTIST: Byte = 0
    const val AMS_TRACK_ATTR_ALBUM: Byte = 1
    const val AMS_TRACK_ATTR_TITLE: Byte = 2
    const val AMS_TRACK_ATTR_DURATION: Byte = 3

    // ========================================
    // Bluetooth Battery Service (BAS)
    // Standard Bluetooth SIG profile
    // ========================================
    
    /** Battery Service UUID */
    val BAS_SERVICE_UUID: UUID = UUID.fromString("0000180F-0000-1000-8000-00805F9B34FB")
    
    /** Battery Level characteristic (0-100%) */
    val BAS_BATTERY_LEVEL_UUID: UUID = UUID.fromString("00002A19-0000-1000-8000-00805F9B34FB")

    // ========================================
    // BridgeSync Custom Service
    // For health data sync and custom commands
    // ========================================
    
    /** BridgeSync custom service UUID */
    val BRIDGESYNC_SERVICE_UUID: UUID = UUID.fromString("B5E30001-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /** Protocol version (Read) */
    val BRIDGESYNC_PROTOCOL_VERSION_UUID: UUID = UUID.fromString("B5E30002-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /** Connection state (Read, Notify) */
    val BRIDGESYNC_CONNECTION_STATE_UUID: UUID = UUID.fromString("B5E30003-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /** Supported features bitmask (Read) */
    val BRIDGESYNC_FEATURES_UUID: UUID = UUID.fromString("B5E30004-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /** Command input (Write) */
    val BRIDGESYNC_COMMAND_UUID: UUID = UUID.fromString("B5E30005-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /** Command response (Notify) */
    val BRIDGESYNC_RESPONSE_UUID: UUID = UUID.fromString("B5E30006-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /** Health snapshot (Read, Notify) */
    val BRIDGESYNC_HEALTH_SNAPSHOT_UUID: UUID = UUID.fromString("B5E30010-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /** Live heart rate (Notify) */
    val BRIDGESYNC_HEART_RATE_UUID: UUID = UUID.fromString("B5E30011-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /** Sync cursor timestamp (Read, Write) */
    val BRIDGESYNC_SYNC_CURSOR_UUID: UUID = UUID.fromString("B5E30012-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /** Find device (Write, Notify) */
    val BRIDGESYNC_FIND_DEVICE_UUID: UUID = UUID.fromString("B5E30020-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /** Notification filter (Write) */
    val BRIDGESYNC_NOTIFICATION_FILTER_UUID: UUID = UUID.fromString("B5E30030-7F1A-4D9C-B8E2-3A6F8C124D70")

    // ========================================
    // Standard BLE Descriptors
    // ========================================
    
    /** Client Characteristic Configuration Descriptor (for enabling notifications) */
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    // ========================================
    // Protocol Constants
    // ========================================
    
    const val PROTOCOL_VERSION_MAJOR: Byte = 1
    const val PROTOCOL_VERSION_MINOR: Byte = 0
    const val PROTOCOL_VERSION_PATCH: Byte = 0

    // Connection timeouts
    const val SCAN_TIMEOUT_MS = 30_000L
    const val CONNECTION_TIMEOUT_MS = 30_000L
    const val BONDING_TIMEOUT_MS = 60_000L
    const val SERVICE_DISCOVERY_TIMEOUT_MS = 10_000L

    // Reconnection settings
    const val MAX_RECONNECT_ATTEMPTS = 10
    const val RECONNECT_BASE_DELAY_MS = 1_000L
    const val RECONNECT_MAX_DELAY_MS = 60_000L

    // Notification deduplication
    const val NOTIFICATION_DEDUPE_WINDOW_MS = 60_000L

    // ========================================
    // BridgeControl Commands (Phone Status & Control)
    // ========================================
    
    const val CMD_PHONE_STATUS_REQUEST: Byte = 0x20
    const val CMD_PHONE_STATUS_UPDATE: Byte = 0x21
    const val CMD_FIND_PHONE_START: Byte = 0x22
    const val CMD_FIND_PHONE_STOP: Byte = 0x23
    const val CMD_SYNC_REQUEST: Byte = 0x25
    const val CMD_SYNC_STATUS: Byte = 0x26

    // ========================================
    // BridgeRemote Commands (Camera & Music)
    // ========================================
    
    const val CMD_CAMERA_OPEN: Byte = 0x30
    const val CMD_CAMERA_CAPTURE: Byte = 0x31
    const val CMD_CAMERA_SWITCH: Byte = 0x32
    const val CMD_CAMERA_TIMER: Byte = 0x33
    const val CMD_CAMERA_STATUS: Byte = 0x34
    const val CMD_CAMERA_CLOSE: Byte = 0x35

    // ========================================
    // BridgeMaps Commands (Navigation)
    // ========================================
    
    const val CMD_NAV_START: Byte = 0x40
    const val CMD_NAV_UPDATE: Byte = 0x41
    const val CMD_NAV_STOP: Byte = 0x42
    const val CMD_NAV_PAUSE: Byte = 0x43
    const val CMD_NAV_RESUME: Byte = 0x44

    // ========================================
    // Camera Status Codes
    // ========================================
    
    const val CAMERA_STATUS_READY: Byte = 0x00
    const val CAMERA_STATUS_CAPTURING: Byte = 0x01
    const val CAMERA_STATUS_CAPTURED: Byte = 0x02
    const val CAMERA_STATUS_ERROR: Byte = 0x03
    const val CAMERA_STATUS_CLOSED: Byte = 0x04

    // ========================================
    // Navigation Turn Directions
    // ========================================
    
    const val NAV_DIRECTION_STRAIGHT: Byte = 0
    const val NAV_DIRECTION_SLIGHT_RIGHT: Byte = 1
    const val NAV_DIRECTION_RIGHT: Byte = 2
    const val NAV_DIRECTION_SHARP_RIGHT: Byte = 3
    const val NAV_DIRECTION_U_TURN_RIGHT: Byte = 4
    const val NAV_DIRECTION_U_TURN_LEFT: Byte = 5
    const val NAV_DIRECTION_SHARP_LEFT: Byte = 6
    const val NAV_DIRECTION_LEFT: Byte = 7
    const val NAV_DIRECTION_SLIGHT_LEFT: Byte = 8
    const val NAV_DIRECTION_ARRIVE: Byte = 9
    const val NAV_DIRECTION_ROUNDABOUT: Byte = 10
}
