import SwiftUI

/// BridgeControl View - Dashboard showing phone/watch status and Find Phone
struct BridgeControlView: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 20) {
                    // Connection Status
                    ConnectionCard()
                    
                    // Device Status Cards
                    HStack(spacing: 16) {
                        iPhoneStatusCard()
                        WatchStatusCard()
                    }
                    
                    // Find Phone Section
                    FindPhoneSection()
                    
                    // Sync Section
                    SyncSection()
                }
                .padding()
            }
            .navigationTitle("BridgeControl")
        }
    }
}

// MARK: - Connection Card

private struct ConnectionCard: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    var body: some View {
        HStack {
            Circle()
                .fill(bluetoothManager.connectionState.isConnected ? Color.green : Color.gray)
                .frame(width: 12, height: 12)
            
            Text(bluetoothManager.connectionState.isConnected ? "Connected" : "Not Connected")
                .font(.subheadline)
                .fontWeight(.medium)
            
            Spacer()
            
            if let time = bluetoothManager.lastCommunication {
                Text("Last: \(time, style: .time)")
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(12)
    }
}

// MARK: - iPhone Status Card

private struct iPhoneStatusCard: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    private var batteryLevel: Int {
        bluetoothManager.phoneStatusManager.batteryLevel
    }
    
    private var isCharging: Bool {
        bluetoothManager.phoneStatusManager.isCharging
    }
    
    var body: some View {
        VStack(spacing: 8) {
            Image(systemName: "iphone")
                .font(.largeTitle)
                .foregroundColor(.blue)
            
            Text("iPhone")
                .font(.caption)
                .foregroundColor(.secondary)
            
            HStack(spacing: 4) {
                Text(batteryLevel >= 0 ? "\(batteryLevel)%" : "--")
                    .font(.title2)
                    .fontWeight(.bold)
                    .foregroundColor(batteryColor)
                
                if isCharging {
                    Image(systemName: "bolt.fill")
                        .foregroundColor(.green)
                }
            }
            
            // Battery bar
            BatteryBar(level: batteryLevel, color: batteryColor)
        }
        .padding()
        .frame(maxWidth: .infinity)
        .background(Color(.systemGray6))
        .cornerRadius(12)
    }
    
    private var batteryColor: Color {
        if batteryLevel < 0 { return .gray }
        if batteryLevel <= 10 { return .red }
        if batteryLevel <= 20 { return .orange }
        return .green
    }
}

// MARK: - Watch Status Card

private struct WatchStatusCard: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    var body: some View {
        VStack(spacing: 8) {
            Image(systemName: "applewatch")
                .font(.largeTitle)
                .foregroundColor(.cyan)
            
            Text("Galaxy Watch")
                .font(.caption)
                .foregroundColor(.secondary)
            
            if bluetoothManager.connectionState.isConnected {
                Text("Connected")
                    .font(.subheadline)
                    .fontWeight(.medium)
                    .foregroundColor(.green)
            } else {
                Text("Disconnected")
                    .font(.subheadline)
                    .foregroundColor(.gray)
            }
            
            // Placeholder for watch battery (would come from watch)
            Text("--")
                .font(.title2)
                .fontWeight(.bold)
                .foregroundColor(.gray)
        }
        .padding()
        .frame(maxWidth: .infinity)
        .background(Color(.systemGray6))
        .cornerRadius(12)
    }
}

// MARK: - Battery Bar

private struct BatteryBar: View {
    let level: Int
    let color: Color
    
    var body: some View {
        GeometryReader { geometry in
            ZStack(alignment: .leading) {
                RoundedRectangle(cornerRadius: 4)
                    .fill(Color(.systemGray4))
                
                if level >= 0 {
                    RoundedRectangle(cornerRadius: 4)
                        .fill(color)
                        .frame(width: geometry.size.width * CGFloat(level) / 100)
                }
            }
        }
        .frame(height: 8)
    }
}

// MARK: - Find Phone Section

private struct FindPhoneSection: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    private var isFinding: Bool {
        bluetoothManager.phoneStatusManager.isFindingPhone
    }
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label("Find Phone", systemImage: "bell.fill")
                .font(.headline)
            
            Text("When triggered from your watch, your iPhone will play a sound and vibrate to help you locate it.")
                .font(.caption)
                .foregroundColor(.secondary)
            
            if isFinding {
                HStack {
                    ProgressView()
                        .progressViewStyle(CircularProgressViewStyle())
                    
                    Text("Finding phone...")
                        .font(.subheadline)
                    
                    Spacer()
                    
                    Button("Stop") {
                        bluetoothManager.phoneStatusManager.stopFinding()
                    }
                    .foregroundColor(.red)
                }
                .padding()
                .background(Color.orange.opacity(0.2))
                .cornerRadius(8)
            }
            
            // Test button
            Button {
                if isFinding {
                    bluetoothManager.phoneStatusManager.stopFinding()
                } else {
                    bluetoothManager.phoneStatusManager.startFinding()
                }
            } label: {
                Label(isFinding ? "Stop Test" : "Test Sound", systemImage: isFinding ? "stop.fill" : "speaker.wave.3.fill")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(isFinding ? .red : .blue)
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(12)
    }
}

// MARK: - Sync Section

private struct SyncSection: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label("Sync", systemImage: "arrow.triangle.2.circlepath")
                .font(.headline)
            
            if let time = bluetoothManager.lastCommunication {
                HStack {
                    Text("Last sync:")
                    Spacer()
                    Text(time, style: .relative)
                        .foregroundColor(.secondary)
                }
                .font(.subheadline)
            }
            
            Button {
                bluetoothManager.requestHealthSnapshot()
            } label: {
                Label("Sync Now", systemImage: "arrow.clockwise")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.bordered)
            .disabled(!bluetoothManager.connectionState.isConnected)
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(12)
    }
}

#Preview {
    BridgeControlView()
        .environmentObject(BluetoothManager())
}
