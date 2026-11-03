import Foundation

/// Connection state between iPhone and Galaxy Watch
enum ConnectionState: Equatable {
    case disconnected
    case scanning
    case connecting(deviceName: String?)
    case connected(device: ConnectedWatch)
    case error(message: String)
    
    var statusText: String {
        switch self {
        case .disconnected:
            return "Disconnected"
        case .scanning:
            return "Scanning for watch..."
        case .connecting(let name):
            return "Connecting to \(name ?? "watch")..."
        case .connected(let device):
            return "Connected to \(device.name ?? "Galaxy Watch")"
        case .error(let message):
            return "Error: \(message)"
        }
    }
    
    var isConnected: Bool {
        if case .connected = self { return true }
        return false
    }
    
    var isScanning: Bool {
        if case .scanning = self { return true }
        return false
    }
}

/// Discovered watch during scanning
struct DiscoveredWatch: Identifiable, Equatable {
    let id: UUID
    let name: String?
    let rssi: Int
    let identifier: UUID
    
    static func == (lhs: DiscoveredWatch, rhs: DiscoveredWatch) -> Bool {
        lhs.identifier == rhs.identifier
    }
}

/// Connected watch information
struct ConnectedWatch: Equatable {
    let identifier: UUID
    let name: String?
    let protocolVersion: String?
    let supportedFeatures: UInt32
    let lastCommunication: Date
    
    var supportsHealthSync: Bool {
        supportedFeatures & 0x01 != 0
    }
    
    var supportsNotificationFilter: Bool {
        supportedFeatures & 0x02 != 0
    }
    
    var supportsFindWatch: Bool {
        supportedFeatures & 0x04 != 0
    }
}

/// Health snapshot received from watch
struct HealthSnapshot: Equatable {
    let timestamp: Date
    let steps: Int
    let distance: Int // meters
    let calories: Int // kcal
    let floors: Int
    let heartRate: Int? // bpm, nil if not available
    let spO2: Int? // percentage, nil if not available
}
