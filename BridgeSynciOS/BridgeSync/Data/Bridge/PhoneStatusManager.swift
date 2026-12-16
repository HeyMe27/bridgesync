import Foundation
import UIKit
import AVFoundation
import AudioToolbox
import os.log

/// Manages phone status monitoring and Find Phone functionality for BridgeControl
@MainActor
class PhoneStatusManager: ObservableObject {
    
    // MARK: - Published State
    
    @Published private(set) var batteryLevel: Int = -1
    @Published private(set) var isCharging: Bool = false
    @Published private(set) var isFindingPhone: Bool = false
    
    // MARK: - Private Properties
    
    private let logger = Logger(subsystem: "com.bridgesync.ios", category: "PhoneStatus")
    private var findPhoneTimer: Timer?
    private var findPhoneAudioPlayer: AVAudioPlayer?
    private var findPhoneStartTime: Date?
    
    // Find phone duration limit (60 seconds max)
    private let maxFindDuration: TimeInterval = 60.0
    
    // Store observer tokens for cleanup
    private var batteryLevelObserver: NSObjectProtocol?
    private var batteryStateObserver: NSObjectProtocol?
    
    // MARK: - Callbacks
    
    /// Callback to send phone status to watch
    var onStatusUpdate: ((Data) -> Void)?
    
    // MARK: - Initialization
    
    init() {
        setupBatteryMonitoring()
    }
    
    /// Call this method to clean up resources when the manager is no longer needed
    func cleanup() {
        stopFinding()
        
        // Remove observers
        if let observer = batteryLevelObserver {
            NotificationCenter.default.removeObserver(observer)
            batteryLevelObserver = nil
        }
        if let observer = batteryStateObserver {
            NotificationCenter.default.removeObserver(observer)
            batteryStateObserver = nil
        }
        
        UIDevice.current.isBatteryMonitoringEnabled = false
    }
    
    deinit {
        // Note: cleanup() should be called before deinit for @MainActor class
        // This is a fallback for synchronous cleanup only
        findPhoneTimer?.invalidate()
        findPhoneAudioPlayer?.stop()
    }
    
    // MARK: - Battery Monitoring
    
    private func setupBatteryMonitoring() {
        UIDevice.current.isBatteryMonitoringEnabled = true
        updateBatteryStatus()
        
        // Listen for battery changes with stored observer tokens
        batteryLevelObserver = NotificationCenter.default.addObserver(
            forName: UIDevice.batteryLevelDidChangeNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor [weak self] in
                self?.updateBatteryStatus()
            }
        }
        
        batteryStateObserver = NotificationCenter.default.addObserver(
            forName: UIDevice.batteryStateDidChangeNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor [weak self] in
                self?.updateBatteryStatus()
            }
        }
    }
    
    private func updateBatteryStatus() {
        let level = UIDevice.current.batteryLevel
        batteryLevel = level >= 0 ? Int(level * 100) : -1
        
        let state = UIDevice.current.batteryState
        isCharging = state == .charging || state == .full
        
        logger.debug("Battery: \(self.batteryLevel)%, charging: \(self.isCharging)")
    }
    
    // MARK: - Public API
    
    /// Get phone status as Data to send to watch
    func getStatusData() -> Data {
        var data = Data()
        
        // Command ID
        data.append(BleConstants.CommandID.phoneStatusResponse.rawValue)
        
        // Battery level (1 byte, 0-100 or 255 for unknown)
        data.append(UInt8(batteryLevel >= 0 ? batteryLevel : 255))
        
        // Charging state (1 byte)
        data.append(isCharging ? 1 : 0)
        
        // Signal strength placeholder (1 byte) - not easily available on iOS
        data.append(0xFF)
        
        // Screen state (1 byte) - 0=off, 1=on
        let screenOn: UInt8 = UIApplication.shared.applicationState == .active ? 1 : 0
        data.append(screenOn)
        
        return data
    }
    
    /// Handle phone status request from watch
    func handleStatusRequest() {
        logger.info("Status requested by watch")
        updateBatteryStatus()
        onStatusUpdate?(getStatusData())
    }
    
    // MARK: - Find Phone
    
    /// Start find phone alert (sound + vibration)
    func startFinding() {
        guard !isFindingPhone else { return }
        
        logger.info("Starting Find Phone")
        isFindingPhone = true
        findPhoneStartTime = Date()
        
        // Play alert sound
        playFindPhoneSound()
        
        // Start repeating timer for sound + vibration
        findPhoneTimer?.invalidate()
        findPhoneTimer = Timer.scheduledTimer(withTimeInterval: 1.5, repeats: true) { [weak self] _ in
            Task { @MainActor [weak self] in
                guard let self = self else { return }
                
                // Check duration limit
                if let startTime = self.findPhoneStartTime,
                   Date().timeIntervalSince(startTime) > self.maxFindDuration {
                    self.stopFinding()
                    return
                }
                
                self.playFindPhoneSound()
            }
        }
    }
    
    /// Stop find phone alert
    func stopFinding() {
        guard isFindingPhone else { return }
        
        logger.info("Stopping Find Phone")
        isFindingPhone = false
        findPhoneStartTime = nil
        
        findPhoneTimer?.invalidate()
        findPhoneTimer = nil
        
        findPhoneAudioPlayer?.stop()
        findPhoneAudioPlayer = nil
    }
    
    private func playFindPhoneSound() {
        // Vibrate
        AudioServicesPlaySystemSound(kSystemSoundID_Vibrate)
        
        // Play system alert sound
        AudioServicesPlayAlertSound(SystemSoundID(1005)) // SMS tone
        
        // Alternative: Use AVAudioPlayer for custom sound
        // For now, we'll also try to play the default alarm sound
        if findPhoneAudioPlayer == nil {
            if let soundURL = Bundle.main.url(forResource: "find_phone", withExtension: "wav") {
                do {
                    findPhoneAudioPlayer = try AVAudioPlayer(contentsOf: soundURL)
                    findPhoneAudioPlayer?.numberOfLoops = 0
                    findPhoneAudioPlayer?.volume = 1.0
                } catch {
                    logger.warning("Could not load find phone sound: \(error)")
                }
            }
        }
        
        findPhoneAudioPlayer?.play()
    }
    
    // MARK: - Command Handling
    
    /// Handle incoming command from watch
    func handleCommand(_ data: Data) {
        guard !data.isEmpty else { return }
        
        let commandId = data[0]
        
        switch commandId {
        case BleConstants.CommandID.phoneStatusRequest.rawValue:
            handleStatusRequest()
            
        case BleConstants.CommandID.findPhoneStart.rawValue:
            startFinding()
            
        case BleConstants.CommandID.findPhoneStop.rawValue:
            stopFinding()
            
        default:
            logger.warning("Unknown phone status command: \(commandId)")
        }
    }
}
