import SwiftUI

/// Health Sync View - Configure and monitor health data synchronization
struct HealthSyncView: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    @EnvironmentObject var healthKitManager: HealthKitManager
    
    var body: some View {
        NavigationStack {
            List {
                // Authorization Section
                Section("Apple Health") {
                    AuthorizationRow(isAuthorized: healthKitManager.isAuthorized) {
                        Task {
                            await healthKitManager.requestAuthorization()
                        }
                    }
                }
                
                // Sync Status Section
                Section("Sync Status") {
                    if let lastSync = healthKitManager.lastSyncDate {
                        LabeledContent("Last Sync") {
                            Text(lastSync, style: .relative)
                        }
                    } else {
                        LabeledContent("Last Sync") {
                            Text("Never")
                                .foregroundColor(.secondary)
                        }
                    }
                    
                    if let error = healthKitManager.syncError {
                        HStack {
                            Image(systemName: "exclamationmark.triangle.fill")
                                .foregroundColor(.red)
                            Text(error)
                                .font(.caption)
                                .foregroundColor(.red)
                        }
                    }
                }
                
                // Latest Data Section
                if let snapshot = bluetoothManager.latestHealthSnapshot {
                    Section("Latest Data from Watch") {
                        HealthDataRow(icon: "figure.walk", label: "Steps", value: "\(snapshot.steps)")
                        HealthDataRow(icon: "flame.fill", label: "Calories", value: "\(snapshot.calories) kcal")
                        HealthDataRow(icon: "arrow.right", label: "Distance", value: "\(snapshot.distance) m")
                        HealthDataRow(icon: "stairs", label: "Floors", value: "\(snapshot.floors)")
                        
                        if let hr = snapshot.heartRate {
                            HealthDataRow(icon: "heart.fill", label: "Heart Rate", value: "\(hr) bpm")
                        }
                    }
                }
                
                // Sync Actions
                Section {
                    Button {
                        bluetoothManager.requestHealthSnapshot()
                    } label: {
                        Label("Sync Now", systemImage: "arrow.triangle.2.circlepath")
                    }
                    .disabled(!bluetoothManager.connectionState.isConnected)
                    
                    if let snapshot = bluetoothManager.latestHealthSnapshot {
                        Button {
                            Task {
                                await healthKitManager.writeHealthSnapshot(snapshot)
                            }
                        } label: {
                            Label("Write to Apple Health", systemImage: "heart.text.square")
                        }
                        .disabled(!healthKitManager.isAuthorized)
                    }
                }
                
                // Info Section
                Section {
                    DisclosureGroup("How Health Sync Works") {
                        VStack(alignment: .leading, spacing: 8) {
                            Text("1. Your Galaxy Watch collects health data")
                            Text("2. BridgeSync receives data via Bluetooth")
                            Text("3. Data is written to Apple Health")
                            Text("4. View your combined health data in the Health app")
                        }
                        .font(.caption)
                        .foregroundColor(.secondary)
                    }
                }
            }
            .navigationTitle("Health Sync")
        }
    }
}

// MARK: - Authorization Row

struct AuthorizationRow: View {
    let isAuthorized: Bool
    let onAuthorize: () -> Void
    
    var body: some View {
        HStack {
            Image(systemName: isAuthorized ? "checkmark.circle.fill" : "xmark.circle.fill")
                .foregroundColor(isAuthorized ? .green : .red)
            
            VStack(alignment: .leading) {
                Text("HealthKit Access")
                Text(isAuthorized ? "Authorized" : "Not Authorized")
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
            
            Spacer()
            
            if !isAuthorized {
                Button("Authorize", action: onAuthorize)
                    .buttonStyle(.bordered)
            }
        }
    }
}

// MARK: - Health Data Row

struct HealthDataRow: View {
    let icon: String
    let label: String
    let value: String
    
    var body: some View {
        HStack {
            Image(systemName: icon)
                .foregroundColor(.blue)
                .frame(width: 24)
            
            Text(label)
            
            Spacer()
            
            Text(value)
                .foregroundColor(.secondary)
        }
    }
}

#Preview {
    HealthSyncView()
        .environmentObject(BluetoothManager())
        .environmentObject(HealthKitManager())
}
