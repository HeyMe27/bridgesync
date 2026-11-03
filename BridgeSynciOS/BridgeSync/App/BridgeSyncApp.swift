import SwiftUI

/// BridgeSync iOS Application
/// 
/// Main entry point for the iOS companion app.
/// Connects to Galaxy Watch via BLE for health sync.
@main
struct BridgeSyncApp: App {
    
    @StateObject private var bluetoothManager = BluetoothManager()
    @StateObject private var healthKitManager = HealthKitManager()
    
    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(bluetoothManager)
                .environmentObject(healthKitManager)
        }
    }
}

/// Root content view with tab navigation
struct ContentView: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    var body: some View {
        TabView {
            HomeView()
                .tabItem {
                    Label("Home", systemImage: "house.fill")
                }
            
            ConnectionView()
                .tabItem {
                    Label("Connect", systemImage: "bluetooth")
                }
            
            HealthSyncView()
                .tabItem {
                    Label("Health", systemImage: "heart.fill")
                }
            
            SettingsView()
                .tabItem {
                    Label("Settings", systemImage: "gear")
                }
        }
        .tint(.blue)
    }
}

#Preview {
    ContentView()
        .environmentObject(BluetoothManager())
        .environmentObject(HealthKitManager())
}
