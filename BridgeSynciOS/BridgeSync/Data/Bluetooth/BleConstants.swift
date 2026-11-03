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
        case ping = 0x01
        case requestHealthSnapshot = 0x02
        case startHeartRateStreaming = 0x03
        case stopHeartRateStreaming = 0x04
        case findWatch = 0x05
        case findPhone = 0x06
        case setNotificationFilter = 0x10
        case getNotificationFilter = 0x11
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
}
