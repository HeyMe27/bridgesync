import SwiftUI
import AVFoundation

/// BridgeRemote View - Camera and Music remote control
struct BridgeRemoteView: View {
    var body: some View {
        NavigationStack {
            List {
                NavigationLink {
                    CameraRemoteView()
                } label: {
                    Label {
                        VStack(alignment: .leading) {
                            Text("Camera Remote")
                                .font(.headline)
                            Text("Control your iPhone camera from your watch")
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                    } icon: {
                        Image(systemName: "camera.fill")
                            .foregroundColor(.blue)
                    }
                }
                
                Section {
                    Label {
                        VStack(alignment: .leading) {
                            Text("Music Remote")
                                .font(.headline)
                            Text("Controlled via Apple Media Service (AMS)")
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                    } icon: {
                        Image(systemName: "music.note")
                            .foregroundColor(.pink)
                    }
                } footer: {
                    Text("Music playback is controlled directly through the watch using Apple's Media Service protocol. No additional setup needed.")
                }
            }
            .navigationTitle("BridgeRemote")
        }
    }
}

// MARK: - Camera Remote View

struct CameraRemoteView: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    @State private var selectedTimer: Int = 0
    
    private var cameraManager: CameraRemoteManager {
        bluetoothManager.cameraRemoteManager
    }
    
    var body: some View {
        VStack(spacing: 20) {
            // Camera preview placeholder
            CameraPreviewSection()
            
            // Camera status
            CameraStatusSection()
            
            // Timer selector
            TimerSelector(selectedTimer: $selectedTimer)
            
            // Camera controls
            CameraControls(selectedTimer: selectedTimer)
            
            Spacer()
        }
        .padding()
        .navigationTitle("Camera Remote")
        .navigationBarTitleDisplayMode(.inline)
        .onDisappear {
            cameraManager.closeCamera()
        }
    }
}

// MARK: - Camera Preview Section

private struct CameraPreviewSection: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    var body: some View {
        ZStack {
            // Background
            RoundedRectangle(cornerRadius: 16)
                .fill(Color.black)
                .aspectRatio(4/3, contentMode: .fit)
            
            // Status or last captured image
            if let image = bluetoothManager.cameraRemoteManager.lastCapturedImage {
                Image(uiImage: image)
                    .resizable()
                    .aspectRatio(contentMode: .fill)
                    .clipShape(RoundedRectangle(cornerRadius: 16))
            } else {
                VStack(spacing: 12) {
                    Image(systemName: "camera.viewfinder")
                        .font(.system(size: 50))
                        .foregroundColor(.gray)
                    
                    Text("Open camera to preview")
                        .font(.caption)
                        .foregroundColor(.gray)
                }
            }
            
            // Countdown overlay
            if bluetoothManager.cameraRemoteManager.captureCountdown > 0 {
                Text("\(bluetoothManager.cameraRemoteManager.captureCountdown)")
                    .font(.system(size: 72, weight: .bold))
                    .foregroundColor(.white)
                    .shadow(radius: 10)
            }
        }
    }
}

// MARK: - Camera Status Section

private struct CameraStatusSection: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    
    private var state: CameraState {
        bluetoothManager.cameraRemoteManager.cameraState
    }
    
    var body: some View {
        HStack {
            Circle()
                .fill(statusColor)
                .frame(width: 10, height: 10)
            
            Text(statusText)
                .font(.subheadline)
            
            Spacer()
            
            if bluetoothManager.cameraRemoteManager.isUsingFrontCamera {
                Label("Front", systemImage: "person.crop.circle")
                    .font(.caption)
                    .foregroundColor(.secondary)
            } else {
                Label("Back", systemImage: "camera")
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
        }
        .padding(.horizontal)
    }
    
    private var statusColor: Color {
        switch state {
        case .closed: return .gray
        case .ready: return .green
        case .capturing: return .orange
        case .processing: return .blue
        case .error: return .red
        }
    }
    
    private var statusText: String {
        switch state {
        case .closed: return "Camera Closed"
        case .ready: return "Ready"
        case .capturing: return "Capturing..."
        case .processing: return "Processing..."
        case .error(let msg): return "Error: \(msg)"
        }
    }
}

// MARK: - Timer Selector

private struct TimerSelector: View {
    @Binding var selectedTimer: Int
    
    let timerOptions = [0, 3, 5, 10]
    
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Timer")
                .font(.caption)
                .foregroundColor(.secondary)
            
            HStack(spacing: 12) {
                ForEach(timerOptions, id: \.self) { seconds in
                    Button {
                        selectedTimer = seconds
                    } label: {
                        Text(seconds == 0 ? "Off" : "\(seconds)s")
                            .font(.subheadline)
                            .fontWeight(selectedTimer == seconds ? .bold : .regular)
                            .frame(width: 50, height: 36)
                            .background(selectedTimer == seconds ? Color.blue : Color(.systemGray5))
                            .foregroundColor(selectedTimer == seconds ? .white : .primary)
                            .cornerRadius(8)
                    }
                }
            }
        }
    }
}

// MARK: - Camera Controls

private struct CameraControls: View {
    @EnvironmentObject var bluetoothManager: BluetoothManager
    let selectedTimer: Int
    
    private var cameraManager: CameraRemoteManager {
        bluetoothManager.cameraRemoteManager
    }
    
    private var isCameraOpen: Bool {
        switch cameraManager.cameraState {
        case .closed: return false
        default: return true
        }
    }
    
    private var canCapture: Bool {
        switch cameraManager.cameraState {
        case .ready: return true
        default: return false
        }
    }
    
    var body: some View {
        VStack(spacing: 16) {
            // Open/Close Camera
            Button {
                if isCameraOpen {
                    cameraManager.closeCamera()
                } else {
                    cameraManager.openCamera()
                }
            } label: {
                Label(isCameraOpen ? "Close Camera" : "Open Camera", 
                      systemImage: isCameraOpen ? "xmark.circle" : "camera")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(isCameraOpen ? .red : .blue)
            
            // Control buttons
            HStack(spacing: 20) {
                // Switch camera
                Button {
                    cameraManager.switchCamera()
                } label: {
                    Image(systemName: "arrow.triangle.2.circlepath.camera")
                        .font(.title2)
                        .frame(width: 60, height: 60)
                        .background(Color(.systemGray5))
                        .clipShape(Circle())
                }
                .disabled(!isCameraOpen)
                
                // Capture button
                Button {
                    cameraManager.setTimer(seconds: selectedTimer)
                    cameraManager.capturePhoto()
                } label: {
                    ZStack {
                        Circle()
                            .stroke(Color.white, lineWidth: 4)
                            .frame(width: 70, height: 70)
                        
                        Circle()
                            .fill(Color.white)
                            .frame(width: 60, height: 60)
                    }
                }
                .disabled(!canCapture)
                
                // Placeholder for symmetry
                Color.clear
                    .frame(width: 60, height: 60)
            }
        }
    }
}

#Preview {
    BridgeRemoteView()
        .environmentObject(BluetoothManager())
}
