import SwiftUI
import MapKit

/// BridgeMaps View - Turn-by-turn navigation
struct BridgeMapsView: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    @State private var searchText = ""
    
    private var navigationManager: NavigationManager {
        bluetoothManager.navigationManager
    }
    
    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                if navigationManager.isNavigating {
                    ActiveNavigationView()
                } else {
                    SearchAndDestinationView(searchText: $searchText)
                }
            }
            .navigationTitle("BridgeMaps")
            .navigationBarTitleDisplayMode(.inline)
            .onAppear {
                navigationManager.requestLocationAuthorization()
            }
        }
    }
}

// MARK: - Active Navigation View

private struct ActiveNavigationView: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    private var session: NavigationSession? {
        bluetoothManager.navigationManager.currentSession
    }
    
    var body: some View {
        VStack(spacing: 16) {
            // Map preview
            MapPreviewSection()
            
            // Current step card
            if let step = session?.currentStep {
                CurrentStepCard(step: step, session: session)
            }
            
            // Progress bar
            NavigationProgressBar(session: session)
            
            // Navigation controls
            NavigationControls()
            
            Spacer()
        }
        .padding()
    }
}

// MARK: - Map Preview Section

private struct MapPreviewSection: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    var body: some View {
        if let session = bluetoothManager.navigationManager.currentSession,
           let route = session.route {
            Map {
                // Show route polyline
                MapPolyline(route.polyline)
                    .stroke(.blue, lineWidth: 5)
                
                // Start marker
                if let start = session.startLocation {
                    Marker("Start", coordinate: start)
                        .tint(.green)
                }
                
                // Destination marker
                if let dest = session.destinationLocation {
                    Marker("Destination", coordinate: dest)
                        .tint(.red)
                }
                
                // Current location
                UserAnnotation()
            }
            .mapStyle(.standard)
            .frame(height: 200)
            .cornerRadius(12)
        } else {
            RoundedRectangle(cornerRadius: 12)
                .fill(Color(.systemGray6))
                .frame(height: 200)
                .overlay {
                    VStack {
                        Image(systemName: "map")
                            .font(.largeTitle)
                            .foregroundColor(.gray)
                        Text("No active route")
                            .font(.caption)
                            .foregroundColor(.gray)
                    }
                }
        }
    }
}

// MARK: - Current Step Card

private struct CurrentStepCard: View {
    let step: NavigationStep
    let session: NavigationSession?
    
    var body: some View {
        VStack(spacing: 12) {
            HStack(alignment: .top, spacing: 16) {
                // Direction arrow
                DirectionArrowView(direction: step.direction)
                    .frame(width: 60, height: 60)
                
                VStack(alignment: .leading, spacing: 4) {
                    // Distance
                    Text(formatDistance(step.distanceMeters))
                        .font(.title)
                        .fontWeight(.bold)
                        .foregroundColor(.blue)
                    
                    // Instruction
                    Text(step.instruction)
                        .font(.subheadline)
                    
                    // Street name
                    if let street = step.streetName {
                        Text(street)
                            .font(.caption)
                            .foregroundColor(.secondary)
                    }
                }
                
                Spacer()
            }
            
            // Paused indicator
            if session?.isPaused == true {
                HStack {
                    Image(systemName: "pause.fill")
                    Text("Navigation Paused")
                }
                .font(.caption)
                .foregroundColor(.orange)
                .padding(.horizontal, 12)
                .padding(.vertical, 6)
                .background(Color.orange.opacity(0.2))
                .cornerRadius(8)
            }
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(12)
    }
    
    private func formatDistance(_ meters: Int) -> String {
        if meters < 1000 {
            return "\(meters) m"
        } else {
            return String(format: "%.1f km", Double(meters) / 1000.0)
        }
    }
}

// MARK: - Direction Arrow View

private struct DirectionArrowView: View {
    let direction: BleConstants.NavDirection
    
    var body: some View {
        ZStack {
            Circle()
                .fill(Color.blue.opacity(0.2))
            
            Image(systemName: iconName)
                .font(.title)
                .foregroundColor(.blue)
                .rotationEffect(rotation)
        }
    }
    
    private var iconName: String {
        switch direction {
        case .arrive: return "mappin.circle.fill"
        case .roundabout: return "arrow.triangle.turn.up.right.circle"
        case .uTurnLeft, .uTurnRight: return "arrow.uturn.down"
        default: return "arrow.up"
        }
    }
    
    private var rotation: Angle {
        switch direction {
        case .straight: return .degrees(0)
        case .slightRight: return .degrees(30)
        case .right: return .degrees(90)
        case .sharpRight: return .degrees(135)
        case .uTurnRight: return .degrees(0)
        case .uTurnLeft: return .degrees(0)
        case .sharpLeft: return .degrees(-135)
        case .left: return .degrees(-90)
        case .slightLeft: return .degrees(-30)
        case .arrive, .roundabout: return .degrees(0)
        }
    }
}

// MARK: - Navigation Progress Bar

private struct NavigationProgressBar: View {
    let session: NavigationSession?
    
    var body: some View {
        VStack(spacing: 8) {
            // Progress bar
            GeometryReader { geometry in
                ZStack(alignment: .leading) {
                    RoundedRectangle(cornerRadius: 4)
                        .fill(Color(.systemGray4))
                    
                    RoundedRectangle(cornerRadius: 4)
                        .fill(Color.blue)
                        .frame(width: geometry.size.width * CGFloat(session?.progressPercent ?? 0) / 100)
                }
            }
            .frame(height: 8)
            
            // Distance and ETA
            HStack {
                VStack(alignment: .leading) {
                    Text(formatDistance(session?.remainingDistanceMeters ?? 0))
                        .font(.caption)
                        .fontWeight(.semibold)
                    Text("remaining")
                        .font(.caption2)
                        .foregroundColor(.secondary)
                }
                
                Spacer()
                
                VStack(alignment: .trailing) {
                    Text(formatTime(session?.remainingTimeSeconds ?? 0))
                        .font(.caption)
                        .fontWeight(.semibold)
                        .foregroundColor(.green)
                    Text("ETA")
                        .font(.caption2)
                        .foregroundColor(.secondary)
                }
            }
        }
    }
    
    private func formatDistance(_ meters: Int) -> String {
        if meters < 1000 {
            return "\(meters) m"
        } else {
            return String(format: "%.1f km", Double(meters) / 1000.0)
        }
    }
    
    private func formatTime(_ seconds: Int) -> String {
        let minutes = seconds / 60
        if minutes < 1 { return "<1 min" }
        if minutes < 60 { return "\(minutes) min" }
        let hours = minutes / 60
        let mins = minutes % 60
        return "\(hours)h \(mins)m"
    }
}

// MARK: - Navigation Controls

private struct NavigationControls: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    private var navigationManager: NavigationManager {
        bluetoothManager.navigationManager
    }
    
    private var isPaused: Bool {
        navigationManager.currentSession?.isPaused ?? false
    }
    
    var body: some View {
        HStack(spacing: 20) {
            // Stop button
            Button {
                navigationManager.stopNavigation()
            } label: {
                Image(systemName: "xmark")
                    .font(.title2)
                    .foregroundColor(.white)
                    .frame(width: 50, height: 50)
                    .background(Color.red)
                    .clipShape(Circle())
            }
            
            // Pause/Resume button
            Button {
                if isPaused {
                    navigationManager.resumeNavigation()
                } else {
                    navigationManager.pauseNavigation()
                }
            } label: {
                Image(systemName: isPaused ? "play.fill" : "pause.fill")
                    .font(.title)
                    .foregroundColor(.white)
                    .frame(width: 60, height: 60)
                    .background(isPaused ? Color.green : Color.orange)
                    .clipShape(Circle())
            }
            
            // Spacer for symmetry
            Color.clear
                .frame(width: 50, height: 50)
        }
    }
}

// MARK: - Search and Destination View

private struct SearchAndDestinationView: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    @Binding var searchText: String
    
    private var navigationManager: NavigationManager {
        bluetoothManager.navigationManager
    }
    
    var body: some View {
        VStack(spacing: 16) {
            // Search bar
            HStack {
                Image(systemName: "magnifyingglass")
                    .foregroundColor(.gray)
                
                TextField("Search destination", text: $searchText)
                    .textFieldStyle(.plain)
                    .onSubmit {
                        Task {
                            await navigationManager.searchDestination(query: searchText)
                        }
                    }
                
                if !searchText.isEmpty {
                    Button {
                        searchText = ""
                        navigationManager.clearSearchResults()
                    } label: {
                        Image(systemName: "xmark.circle.fill")
                            .foregroundColor(.gray)
                    }
                }
            }
            .padding()
            .background(Color(.systemGray6))
            .cornerRadius(12)
            .padding(.horizontal)
            
            // Search results
            if !navigationManager.searchResults.isEmpty {
                List(navigationManager.searchResults, id: \.self) { item in
                    Button {
                        Task {
                            await navigationManager.startNavigation(to: item)
                        }
                    } label: {
                        VStack(alignment: .leading) {
                            Text(item.name ?? "Unknown")
                                .font(.headline)
                            
                            if let address = item.placemark.title {
                                Text(address)
                                    .font(.caption)
                                    .foregroundColor(.secondary)
                            }
                        }
                    }
                }
                .listStyle(.plain)
            } else {
                // Instructions
                VStack(spacing: 20) {
                    Spacer()
                    
                    Image(systemName: "map")
                        .font(.system(size: 60))
                        .foregroundColor(.blue.opacity(0.6))
                    
                    Text("Turn-by-Turn Navigation")
                        .font(.title2)
                        .fontWeight(.semibold)
                    
                    Text("Search for a destination above.\nDirections will be sent to your watch.")
                        .font(.subheadline)
                        .foregroundColor(.secondary)
                        .multilineTextAlignment(.center)
                    
                    // Watch info
                    HStack(spacing: 8) {
                        Image(systemName: "applewatch")
                        Text(bluetoothManager.connectionState.isConnected ? "Watch connected" : "Watch not connected")
                    }
                    .font(.caption)
                    .foregroundColor(bluetoothManager.connectionState.isConnected ? .green : .gray)
                    .padding(.top)
                    
                    Spacer()
                }
                .padding()
            }
            
            // Error message
            if let error = navigationManager.errorMessage {
                Text(error)
                    .font(.caption)
                    .foregroundColor(.red)
                    .padding()
            }
        }
    }
}

#Preview {
    BridgeMapsView()
        .environmentObject(BluetoothManager())
}
