import SwiftUI

/// Home View - Main dashboard showing connection status
struct HomeView: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    @EnvironmentObject var healthKitManager: HealthKitManager
    
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 20) {
                    // Connection Status Card
                    ConnectionStatusCard(state: bluetoothManager.connectionState)
                    
                    // Features section when connected
                    if bluetoothManager.connectionState.isConnected {
                        FeaturesSection()
                    }
                    
                    // Health Data Card
                    if let snapshot = bluetoothManager.latestHealthSnapshot {
                        HealthDataCard(snapshot: snapshot)
                    }
                    
                    // Quick Actions
                    QuickActionsSection()
                }
                .padding()
            }
            .navigationTitle("BridgeSync")
            .refreshable {
                if bluetoothManager.connectionState.isConnected {
                    bluetoothManager.requestHealthSnapshot()
                }
            }
        }
    }
}

// MARK: - Connection Status Card

struct ConnectionStatusCard: View {
    let state: ConnectionState
    
    var body: some View {
        VStack(spacing: 12) {
            // Status indicator
            Circle()
                .fill(statusColor)
                .frame(width: 16, height: 16)
            
            Text(state.statusText)
                .font(.headline)
            
            // Device name if connected
            if case .connected(let device) = state {
                if let name = device.name {
                    Text(name)
                        .font(.subheadline)
                        .foregroundColor(.secondary)
                }
            }
        }
        .frame(maxWidth: .infinity)
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(12)
    }
    
    private var statusColor: Color {
        switch state {
        case .connected: return .green
        case .error: return .red
        case .disconnected: return .gray
        default: return .blue // Scanning, connecting
        }
    }
}

// MARK: - Features Section

struct FeaturesSection: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Features")
                .font(.headline)
                .foregroundColor(.secondary)
            
            FeatureRow(
                icon: "bell.fill",
                title: "Notifications",
                subtitle: "Handled by iOS automatically",
                status: .available
            )
            
            FeatureRow(
                icon: "heart.fill",
                title: "Health Sync",
                subtitle: "Sync to Apple Health",
                status: .available
            )
            
            FeatureRow(
                icon: "music.note",
                title: "Media Control",
                subtitle: "Via Apple Media Service",
                status: .available
            )
            
            Text("Bridge Features")
                .font(.headline)
                .foregroundColor(.secondary)
                .padding(.top, 8)
            
            NavigationLink {
                BridgeControlView()
            } label: {
                FeatureRowContent(
                    icon: "rectangle.on.rectangle",
                    title: "BridgeControl",
                    subtitle: "Dashboard & Find Phone",
                    status: .available
                )
            }
            
            NavigationLink {
                BridgeRemoteView()
            } label: {
                FeatureRowContent(
                    icon: "camera.fill",
                    title: "BridgeRemote",
                    subtitle: "Camera & Music Remote",
                    status: .available
                )
            }
            
            NavigationLink {
                BridgeMapsView()
            } label: {
                FeatureRowContent(
                    icon: "map.fill",
                    title: "BridgeMaps",
                    subtitle: "Turn-by-Turn Navigation",
                    status: .available
                )
            }
        }
    }
}

struct FeatureRowContent: View {
    let icon: String
    let title: String
    let subtitle: String
    let status: FeatureRow.FeatureStatus
    
    var body: some View {
        HStack {
            Image(systemName: icon)
                .foregroundColor(.blue)
                .frame(width: 30)
            
            VStack(alignment: .leading) {
                Text(title)
                    .font(.subheadline)
                    .foregroundColor(.primary)
                Text(subtitle)
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
            
            Spacer()
            
            Circle()
                .fill(status.color)
                .frame(width: 8, height: 8)
            
            Image(systemName: "chevron.right")
                .font(.caption)
                .foregroundColor(.gray)
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(8)
    }
}

struct FeatureRow: View {
    let icon: String
    let title: String
    let subtitle: String
    let status: FeatureStatus
    
    enum FeatureStatus {
        case available, unavailable, experimental
        
        var color: Color {
            switch self {
            case .available: return .green
            case .unavailable: return .gray
            case .experimental: return .orange
            }
        }
    }
    
    var body: some View {
        HStack {
            Image(systemName: icon)
                .foregroundColor(.blue)
                .frame(width: 30)
            
            VStack(alignment: .leading) {
                Text(title)
                    .font(.subheadline)
                Text(subtitle)
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
            
            Spacer()
            
            Circle()
                .fill(status.color)
                .frame(width: 8, height: 8)
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(8)
    }
}

// MARK: - Health Data Card

struct HealthDataCard: View {
    let snapshot: HealthSnapshot
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("Health Data")
                    .font(.headline)
                
                Spacer()
                
                Text(snapshot.timestamp, style: .time)
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
            
            LazyVGrid(columns: [
                GridItem(.flexible()),
                GridItem(.flexible())
            ], spacing: 12) {
                HealthMetric(icon: "figure.walk", value: "\(snapshot.steps)", label: "Steps")
                HealthMetric(icon: "flame.fill", value: "\(snapshot.calories)", label: "kcal")
                HealthMetric(icon: "arrow.right", value: "\(snapshot.distance)m", label: "Distance")
                HealthMetric(icon: "stairs", value: "\(snapshot.floors)", label: "Floors")
                
                if let hr = snapshot.heartRate {
                    HealthMetric(icon: "heart.fill", value: "\(hr)", label: "BPM")
                }
            }
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(12)
    }
}

struct HealthMetric: View {
    let icon: String
    let value: String
    let label: String
    
    var body: some View {
        VStack(spacing: 4) {
            Image(systemName: icon)
                .foregroundColor(.blue)
            Text(value)
                .font(.title3)
                .fontWeight(.semibold)
            Text(label)
                .font(.caption)
                .foregroundColor(.secondary)
        }
        .padding()
        .frame(maxWidth: .infinity)
        .background(Color(.systemBackground))
        .cornerRadius(8)
    }
}

// MARK: - Quick Actions

struct QuickActionsSection: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Quick Actions")
                .font(.headline)
                .foregroundColor(.secondary)
            
            HStack(spacing: 12) {
                QuickActionButton(
                    icon: "applewatch",
                    label: "Find Watch"
                ) {
                    bluetoothManager.findWatch()
                }
                .disabled(!bluetoothManager.connectionState.isConnected)
                
                QuickActionButton(
                    icon: "arrow.triangle.2.circlepath",
                    label: "Sync Now"
                ) {
                    bluetoothManager.requestHealthSnapshot()
                }
                .disabled(!bluetoothManager.connectionState.isConnected)
            }
        }
    }
}

struct QuickActionButton: View {
    let icon: String
    let label: String
    let action: () -> Void
    
    var body: some View {
        Button(action: action) {
            VStack {
                Image(systemName: icon)
                    .font(.title2)
                Text(label)
                    .font(.caption)
            }
            .frame(maxWidth: .infinity)
            .padding()
            .background(Color(.systemGray6))
            .cornerRadius(8)
        }
    }
}

#Preview {
    HomeView()
        .environmentObject(BluetoothManager())
        .environmentObject(HealthKitManager())
}
