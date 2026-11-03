import SwiftUI

/// Connection View - Scan and connect to Galaxy Watch
struct ConnectionView: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    var body: some View {
        NavigationStack {
            VStack(spacing: 20) {
                // Bluetooth state warning
                if bluetoothManager.bluetoothState != .poweredOn {
                    BluetoothWarningView(state: bluetoothManager.bluetoothState)
                }
                
                // Connection status
                StatusSection(state: bluetoothManager.connectionState)
                
                // Action buttons
                ActionSection(
                    connectionState: bluetoothManager.connectionState,
                    onScan: { bluetoothManager.startScanning() },
                    onStopScan: { bluetoothManager.stopScanning() },
                    onDisconnect: { bluetoothManager.disconnect() }
                )
                
                // Discovered devices
                if !bluetoothManager.discoveredWatches.isEmpty {
                    DiscoveredDevicesSection(
                        devices: bluetoothManager.discoveredWatches,
                        onConnect: { bluetoothManager.connect(to: $0) }
                    )
                } else if bluetoothManager.connectionState.isScanning {
                    ScanningIndicator()
                }
                
                Spacer()
                
                // Instructions
                InstructionsSection()
            }
            .padding()
            .navigationTitle("Connect")
        }
    }
}

// MARK: - Bluetooth Warning

struct BluetoothWarningView: View {
    let state: CBManagerState
    
    var body: some View {
        HStack {
            Image(systemName: "exclamationmark.triangle.fill")
                .foregroundColor(.orange)
            
            Text(warningText)
                .font(.subheadline)
        }
        .padding()
        .frame(maxWidth: .infinity)
        .background(Color.orange.opacity(0.1))
        .cornerRadius(8)
    }
    
    private var warningText: String {
        switch state {
        case .poweredOff:
            return "Bluetooth is turned off"
        case .unauthorized:
            return "Bluetooth permission denied"
        case .unsupported:
            return "Bluetooth not supported"
        default:
            return "Bluetooth unavailable"
        }
    }
}

// MARK: - Status Section

struct StatusSection: View {
    let state: ConnectionState
    
    var body: some View {
        VStack(spacing: 8) {
            Image(systemName: statusIcon)
                .font(.system(size: 48))
                .foregroundColor(statusColor)
            
            Text(state.statusText)
                .font(.headline)
            
            if case .connected(let device) = state {
                if let name = device.name {
                    Text(name)
                        .font(.subheadline)
                        .foregroundColor(.secondary)
                }
                
                Text("Last sync: \(device.lastCommunication, style: .relative) ago")
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
        }
        .padding()
    }
    
    private var statusIcon: String {
        switch state {
        case .connected: return "checkmark.circle.fill"
        case .error: return "exclamationmark.circle.fill"
        case .scanning: return "magnifyingglass"
        case .connecting: return "antenna.radiowaves.left.and.right"
        case .disconnected: return "bluetooth"
        }
    }
    
    private var statusColor: Color {
        switch state {
        case .connected: return .green
        case .error: return .red
        case .disconnected: return .gray
        default: return .blue
        }
    }
}

// MARK: - Action Section

struct ActionSection: View {
    let connectionState: ConnectionState
    let onScan: () -> Void
    let onStopScan: () -> Void
    let onDisconnect: () -> Void
    
    var body: some View {
        Group {
            switch connectionState {
            case .disconnected, .error:
                Button(action: onScan) {
                    Label("Scan for Watch", systemImage: "magnifyingglass")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                
            case .scanning:
                Button(action: onStopScan) {
                    Label("Stop Scanning", systemImage: "stop.fill")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .tint(.red)
                
            case .connecting:
                Button(action: onDisconnect) {
                    Label("Cancel", systemImage: "xmark")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .tint(.red)
                
            case .connected:
                Button(action: onDisconnect) {
                    Label("Disconnect", systemImage: "xmark.circle")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .tint(.red)
            }
        }
    }
}

// MARK: - Discovered Devices

struct DiscoveredDevicesSection: View {
    let devices: [DiscoveredWatch]
    let onConnect: (DiscoveredWatch) -> Void
    
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Found Devices")
                .font(.headline)
                .foregroundColor(.secondary)
            
            ForEach(devices) { device in
                DeviceRow(device: device) {
                    onConnect(device)
                }
            }
        }
    }
}

struct DeviceRow: View {
    let device: DiscoveredWatch
    let onTap: () -> Void
    
    var body: some View {
        Button(action: onTap) {
            HStack {
                Image(systemName: "applewatch")
                    .foregroundColor(.blue)
                    .frame(width: 30)
                
                VStack(alignment: .leading) {
                    Text(device.name ?? "Unknown Watch")
                        .font(.subheadline)
                    Text("Signal: \(device.rssi) dBm")
                        .font(.caption)
                        .foregroundColor(.secondary)
                }
                
                Spacer()
                
                Image(systemName: "chevron.right")
                    .foregroundColor(.secondary)
            }
            .padding()
            .background(Color(.systemGray6))
            .cornerRadius(8)
        }
        .buttonStyle(.plain)
    }
}

// MARK: - Scanning Indicator

struct ScanningIndicator: View {
    var body: some View {
        VStack(spacing: 12) {
            ProgressView()
                .scaleEffect(1.5)
            
            Text("Searching for Galaxy Watch...")
                .font(.subheadline)
                .foregroundColor(.secondary)
        }
        .padding()
    }
}

// MARK: - Instructions

struct InstructionsSection: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Instructions")
                .font(.caption)
                .foregroundColor(.secondary)
            
            Text("1. Open BridgeSync on your Galaxy Watch")
            Text("2. Tap 'Scan for Watch' above")
            Text("3. Select your watch from the list")
            Text("4. Accept the pairing request on both devices")
        }
        .font(.caption)
        .foregroundColor(.secondary)
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(8)
    }
}

import CoreBluetooth

#Preview {
    ConnectionView()
        .environmentObject(BluetoothManager())
}
