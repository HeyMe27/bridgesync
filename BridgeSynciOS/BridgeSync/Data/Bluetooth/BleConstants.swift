import CoreBluetooth

/// BLE Constants for BridgeSync
/// 
/// Contains all UUIDs for custom BridgeSync services.
/// Note: ANCS and AMS are handled by iOS automatically - the iPhone app
/// does NOT need to implement these as the watch connects to iOS directly.
enum BleConstants {
    
    // MARK: - BridgeSync Custom Service
    // Watch exposes this service, iPhone connects as central
    
    /// BridgeSync custom service UUID
    static let bridgeSyncServiceUUID = CBUUID(string: "B5E30001-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /// Protocol version (Read)
    static let protocolVersionUUID = CBUUID(string: "B5E30002-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /// Connection state (Read, Notify)
    static let connectionStateUUID = CBUUID(string: "B5E30003-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /// Supported features bitmask (Read)
    static let featuresUUID = CBUUID(string: "B5E30004-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /// Command input (Write)
    static let commandUUID = CBUUID(string: "B5E30005-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /// Command response (Notify)
    static let responseUUID = CBUUID(string: "B5E30006-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /// Health snapshot (Read, Notify)
    static let healthSnapshotUUID = CBUUID(string: "B5E30010-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /// Live heart rate (Notify)
    static let heartRateUUID = CBUUID(string: "B5E30011-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /// Sync cursor timestamp (Read, Write)
    static let syncCursorUUID = CBUUID(string: "B5E30012-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /// Find device (Write, Notify)
    static let findDeviceUUID = CBUUID(string: "B5E30020-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    /// Notification filter (Write)
    static let notificationFilterUUID = CBUUID(string: "B5E30030-7F1A-4D9C-B8E2-3A6F8C124D70")
    
    // MARK: - Protocol Constants
    
    static let protocolVersionMajor: UInt8 = 1
    static let protocolVersionMinor: UInt8 = 0
    static let protocolVersionPatch: UInt8 = 0
    
    // MARK: - Timeouts
    
    static let scanTimeout: TimeInterval = 30.0
    static let connectionTimeout: TimeInterval = 30.0
    
    // MARK: - Command IDs
    
    enum CommandID: UInt8 {
        // Basic commands
        case ping = 0x01
        case requestHealthSnapshot = 0x02
        case startHeartRateStreaming = 0x03
        case stopHeartRateStreaming = 0x04
        case findWatch = 0x05
        case findPhone = 0x06
        case setNotificationFilter = 0x10
        case getNotificationFilter = 0x11
        
        // BridgeControl - Phone Status (0x20-0x2F)
        case phoneStatusRequest = 0x20
        case phoneStatusResponse = 0x21
        case findPhoneStart = 0x22
        case findPhoneStop = 0x23
        case findPhoneAck = 0x24
        
        // BridgeRemote - Camera (0x30-0x3F)
        case cameraOpen = 0x30
        case cameraCapture = 0x31
        case cameraSwitchLens = 0x32
        case cameraClose = 0x33
        case cameraSetTimer = 0x34
        case cameraStatus = 0x35
        
        // BridgeMaps - Navigation (0x40-0x4F)
        case navStart = 0x40
        case navUpdate = 0x41
        case navPause = 0x42
        case navResume = 0x43
        case navStop = 0x44
    }
    
    // MARK: - Status Codes
    
    enum StatusCode: UInt8 {
        case success = 0x00
        case unknownCommand = 0x01
        case invalidParams = 0x02
        case notReady = 0x03
        case timeout = 0x04
        case busy = 0x05
        case notSupported = 0x06
        case error = 0xFF
    }
    
    // MARK: - Camera Status
    
    enum CameraStatus: UInt8 {
        case closed = 0x00
        case ready = 0x01
        case capturing = 0x02
        case processing = 0x03
        case error = 0xFF
    }
    
    // MARK: - Navigation Directions
    
    enum NavDirection: UInt8 {
        case straight = 0
        case slightRight = 1
        case right = 2
        case sharpRight = 3
        case uTurnRight = 4
        case uTurnLeft = 5
        case sharpLeft = 6
        case left = 7
        case slightLeft = 8
        case arrive = 9
        case roundabout = 10
    }
}
