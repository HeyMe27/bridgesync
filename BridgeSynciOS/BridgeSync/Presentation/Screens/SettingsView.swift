import SwiftUI

/// Settings View - App configuration and information
struct SettingsView: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    var body: some View {
        NavigationStack {
            List {
                // Notifications Section
                Section("Notifications") {
                    NavigationLink {
                        NotificationInfoView()
                    } label: {
                        Label("How Notifications Work", systemImage: "bell.fill")
                    }
                }
                
                // Connection Section
                Section("Connection") {
                    if bluetoothManager.connectionState.isConnected {
                        LabeledContent("Status") {
                            HStack {
                                Circle()
                                    .fill(.green)
                                    .frame(width: 8, height: 8)
                                Text("Connected")
                            }
                        }
                        
                        if let lastComm = bluetoothManager.lastCommunication {
                            LabeledContent("Last Communication") {
                                Text(lastComm, style: .relative)
                            }
                        }
                    } else {
                        LabeledContent("Status") {
                            Text("Disconnected")
                                .foregroundColor(.secondary)
                        }
                    }
                }
                
                // Data Section
                Section("Data") {
                    Button(role: .destructive) {
                        bluetoothManager.disconnect()
                    } label: {
                        Label("Forget Watch", systemImage: "trash")
                    }
                    .disabled(!bluetoothManager.connectionState.isConnected)
                }
                
                // About Section
                Section("About") {
                    LabeledContent("Version") {
                        Text(Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.0.0")
                    }
                    
                    LabeledContent("Protocol") {
                        Text("BridgeSync v1.0")
                    }
                    
                    NavigationLink {
                        AboutView()
                    } label: {
                        Text("About BridgeSync")
                    }
                }
                
                // Support Section
                Section("Support") {
                    NavigationLink {
                        TroubleshootingView()
                    } label: {
                        Label("Troubleshooting", systemImage: "wrench.and.screwdriver")
                    }
                    
                    Link(destination: URL(string: "https://github.com/HeyMe27/bridgesync")!) {
                        Label("View on GitHub", systemImage: "link")
                    }
                }
            }
            .navigationTitle("Settings")
        }
    }
}

// MARK: - Notification Info View

struct NotificationInfoView: View {
    var body: some View {
        List {
            Section {
                VStack(alignment: .leading, spacing: 12) {
                    Text("How Notifications Work")
                        .font(.headline)
                    
                    Text("Your iPhone shares notifications with your Galaxy Watch automatically through Apple's Notification Center Service (ANCS).")
                        .font(.subheadline)
                        .foregroundColor(.secondary)
                }
                .padding(.vertical, 8)
            }
            
            Section("What This App Does") {
                InfoRow(icon: "checkmark.circle.fill", color: .green,
                       text: "Facilitates Bluetooth pairing")
                InfoRow(icon: "checkmark.circle.fill", color: .green,
                       text: "Syncs health data to Apple Health")
                InfoRow(icon: "checkmark.circle.fill", color: .green,
                       text: "Provides connection status")
            }
            
            Section("What iOS Handles Automatically") {
                InfoRow(icon: "bell.fill", color: .blue,
                       text: "Notification delivery via ANCS")
                InfoRow(icon: "music.note", color: .blue,
                       text: "Media control via AMS")
                InfoRow(icon: "phone.fill", color: .blue,
                       text: "Call notifications")
            }
            
            Section("Important") {
                VStack(alignment: .leading, spacing: 8) {
                    Text("⚠️ This app does NOT read your notifications")
                        .font(.subheadline)
                        .fontWeight(.medium)
                    
                    Text("iOS shares notifications directly with bonded Bluetooth accessories. BridgeSync only provides the connection - iOS handles notification delivery automatically.")
                        .font(.caption)
                        .foregroundColor(.secondary)
                }
            }
        }
        .navigationTitle("Notifications")
    }
}

// MARK: - About View

struct AboutView: View {
    var body: some View {
        List {
            Section {
                VStack(spacing: 16) {
                    Image(systemName: "applewatch.and.arrow.and.person")
                        .font(.system(size: 64))
                        .foregroundColor(.blue)
                    
                    Text("BridgeSync")
                        .font(.title)
                        .fontWeight(.bold)
                    
                    Text("Connect your Samsung Galaxy Watch with iPhone")
                        .font(.subheadline)
                        .foregroundColor(.secondary)
                        .multilineTextAlignment(.center)
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical)
            }
            
            Section("Features") {
                FeatureInfoRow(title: "Notification Mirroring", description: "See iPhone notifications on your watch")
                FeatureInfoRow(title: "Health Sync", description: "Sync watch health data to Apple Health")
                FeatureInfoRow(title: "Media Control", description: "Control iPhone music from your watch")
                FeatureInfoRow(title: "Find Watch", description: "Make your watch vibrate to find it")
            }
            
            Section("Technical") {
                LabeledContent("Protocol") {
                    Text("BLE + ANCS + AMS")
                }
                LabeledContent("Watch OS") {
                    Text("Wear OS 3+")
                }
                LabeledContent("Requires") {
                    Text("iOS 16.0+")
                }
            }
            
            Section("Open Source") {
                Text("BridgeSync is an open-source project. View the source code and contribute on GitHub.")
                    .font(.caption)
                    .foregroundColor(.secondary)
                
                Link("github.com/HeyMe27/bridgesync", destination: URL(string: "https://github.com/HeyMe27/bridgesync")!)
            }
        }
        .navigationTitle("About")
    }
}

// MARK: - Troubleshooting View

struct TroubleshootingView: View {
    var body: some View {
        List {
            Section("Connection Issues") {
                TroubleshootItem(
                    problem: "Watch not found",
                    solutions: [
                        "Ensure Bluetooth is enabled on both devices",
                        "Keep watch close to iPhone during pairing",
                        "Restart BridgeSync app on both devices",
                        "Try restarting Bluetooth on iPhone"
                    ]
                )
                
                TroubleshootItem(
                    problem: "Connection drops frequently",
                    solutions: [
                        "Keep devices within 10 meters",
                        "Avoid interference from other Bluetooth devices",
                        "Ensure watch battery is not critically low"
                    ]
                )
            }
            
            Section("Notification Issues") {
                TroubleshootItem(
                    problem: "Notifications not appearing on watch",
                    solutions: [
                        "Go to iPhone Settings → Bluetooth",
                        "Find your watch and tap the (i) icon",
                        "Enable 'Share System Notifications'",
                        "Try forgetting and re-pairing the watch"
                    ]
                )
            }
            
            Section("Health Sync Issues") {
                TroubleshootItem(
                    problem: "Health data not syncing",
                    solutions: [
                        "Grant HealthKit permissions in Settings",
                        "Ensure watch is connected",
                        "Tap 'Sync Now' in Health tab"
                    ]
                )
            }
        }
        .navigationTitle("Troubleshooting")
    }
}

// MARK: - Helper Views

struct InfoRow: View {
    let icon: String
    let color: Color
    let text: String
    
    var body: some View {
        HStack {
            Image(systemName: icon)
                .foregroundColor(color)
            Text(text)
                .font(.subheadline)
        }
    }
}

struct FeatureInfoRow: View {
    let title: String
    let description: String
    
    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.subheadline)
            Text(description)
                .font(.caption)
                .foregroundColor(.secondary)
        }
    }
}

struct TroubleshootItem: View {
    let problem: String
    let solutions: [String]
    
    var body: some View {
        DisclosureGroup(problem) {
            VStack(alignment: .leading, spacing: 8) {
                ForEach(solutions, id: \.self) { solution in
                    HStack(alignment: .top) {
                        Text("•")
                        Text(solution)
                    }
                    .font(.caption)
                    .foregroundColor(.secondary)
                }
            }
            .padding(.vertical, 4)
        }
    }
}

#Preview {
    SettingsView()
        .environmentObject(BluetoothManager())
}
