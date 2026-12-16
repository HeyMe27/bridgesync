import Foundation
import AVFoundation
import UIKit
import Photos
import os.log

/// Camera state for remote control
enum CameraState {
    case closed
    case ready
    case capturing
    case processing
    case error(String)
    
    var statusByte: UInt8 {
        switch self {
        case .closed: return BleConstants.CameraStatus.closed.rawValue
        case .ready: return BleConstants.CameraStatus.ready.rawValue
        case .capturing: return BleConstants.CameraStatus.capturing.rawValue
        case .processing: return BleConstants.CameraStatus.processing.rawValue
        case .error: return BleConstants.CameraStatus.error.rawValue
        }
    }
}

/// Manages camera remote control for BridgeRemote
/// Uses AVFoundation for camera capture
@MainActor
class CameraRemoteManager: NSObject, ObservableObject {
    
    // MARK: - Published State
    
    @Published private(set) var cameraState: CameraState = .closed
    @Published private(set) var isUsingFrontCamera: Bool = false
    @Published private(set) var timerSeconds: Int = 0
    @Published private(set) var lastCapturedImage: UIImage?
    @Published private(set) var captureCountdown: Int = 0
    
    // MARK: - Private Properties
    
    private let logger = Logger(subsystem: "com.bridgesync.ios", category: "CameraRemote")
    
    private var captureSession: AVCaptureSession?
    private var photoOutput: AVCapturePhotoOutput?
    private var currentCameraPosition: AVCaptureDevice.Position = .back
    private var countdownTask: Task<Void, Never>?
    
    // MARK: - Callbacks
    
    /// Callback to send camera status to watch
    var onStatusUpdate: ((Data) -> Void)?
    
    // MARK: - Public API
    
    /// Open camera session
    func openCamera() {
        guard cameraState == .closed else {
            logger.warning("Camera already open")
            return
        }
        
        logger.info("Opening camera")
        
        // Check authorization
        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized:
            setupCaptureSession()
            
        case .notDetermined:
            AVCaptureDevice.requestAccess(for: .video) { [weak self] granted in
                Task { @MainActor [weak self] in
                    if granted {
                        self?.setupCaptureSession()
                    } else {
                        self?.cameraState = .error("Camera access denied")
                        self?.sendStatusUpdate()
                    }
                }
            }
            
        default:
            cameraState = .error("Camera access denied")
            sendStatusUpdate()
        }
    }
    
    /// Close camera session
    func closeCamera() {
        logger.info("Closing camera")
        
        // Cancel any pending countdown
        countdownTask?.cancel()
        countdownTask = nil
        captureCountdown = 0
        
        captureSession?.stopRunning()
        captureSession = nil
        photoOutput = nil
        
        cameraState = .closed
        sendStatusUpdate()
    }
    
    /// Capture photo (with optional timer)
    func capturePhoto() {
        guard case .ready = cameraState else {
            logger.warning("Camera not ready for capture")
            return
        }
        
        if timerSeconds > 0 {
            startCaptureTimer()
        } else {
            performCapture()
        }
    }
    
    /// Switch between front and back camera
    func switchCamera() {
        guard case .ready = cameraState else {
            logger.warning("Camera not ready for switch")
            return
        }
        
        logger.info("Switching camera")
        
        let newPosition: AVCaptureDevice.Position = currentCameraPosition == .back ? .front : .back
        
        guard let session = captureSession else { return }
        
        session.beginConfiguration()
        
        // Remove existing input
        if let currentInput = session.inputs.first as? AVCaptureDeviceInput {
            session.removeInput(currentInput)
        }
        
        // Add new input
        guard let camera = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: newPosition),
              let input = try? AVCaptureDeviceInput(device: camera) else {
            logger.error("Could not switch camera")
            session.commitConfiguration()
            return
        }
        
        if session.canAddInput(input) {
            session.addInput(input)
            currentCameraPosition = newPosition
            isUsingFrontCamera = newPosition == .front
        }
        
        session.commitConfiguration()
        sendStatusUpdate()
    }
    
    /// Set capture timer (0 = no timer)
    func setTimer(seconds: Int) {
        timerSeconds = max(0, min(seconds, 10)) // 0-10 seconds
        logger.info("Timer set to \(self.timerSeconds)s")
        sendStatusUpdate()
    }
    
    // MARK: - Private Helpers
    
    private func setupCaptureSession() {
        let session = AVCaptureSession()
        session.sessionPreset = .photo
        
        // Setup camera input
        guard let camera = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: currentCameraPosition),
              let input = try? AVCaptureDeviceInput(device: camera) else {
            cameraState = .error("Camera not available")
            sendStatusUpdate()
            return
        }
        
        if session.canAddInput(input) {
            session.addInput(input)
        }
        
        // Setup photo output
        let output = AVCapturePhotoOutput()
        if session.canAddOutput(output) {
            session.addOutput(output)
            photoOutput = output
        }
        
        captureSession = session
        
        // Start session on background thread
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            session.startRunning()
            
            Task { @MainActor [weak self] in
                self?.cameraState = .ready
                self?.sendStatusUpdate()
                self?.logger.info("Camera ready")
            }
        }
    }
    
    private func startCaptureTimer() {
        captureCountdown = timerSeconds
        cameraState = .capturing
        sendStatusUpdate()
        
        // Cancel any existing countdown
        countdownTask?.cancel()
        
        // Use structured concurrency with Task for proper cancellation
        countdownTask = Task { @MainActor [weak self] in
            guard let self = self else { return }
            
            for i in stride(from: self.timerSeconds - 1, through: 0, by: -1) {
                // Check for cancellation before each tick
                if Task.isCancelled { return }
                
                try? await Task.sleep(nanoseconds: 1_000_000_000)  // 1 second
                
                // Check again after sleep
                if Task.isCancelled { return }
                
                self.captureCountdown = i
                self.sendStatusUpdate()
            }
            
            // Final check before capture
            if !Task.isCancelled {
                self.performCapture()
            }
        }
    }
    
    private func performCapture() {
        guard let output = photoOutput else {
            cameraState = .error("Photo output not ready")
            sendStatusUpdate()
            return
        }
        
        logger.info("Capturing photo")
        cameraState = .capturing
        sendStatusUpdate()
        
        let settings = AVCapturePhotoSettings()
        settings.flashMode = .auto
        
        output.capturePhoto(with: settings, delegate: self)
    }
    
    private func sendStatusUpdate() {
        onStatusUpdate?(getStatusData())
    }
    
    /// Get camera status as Data to send to watch
    func getStatusData() -> Data {
        var data = Data()
        
        // Command ID
        data.append(BleConstants.CommandID.cameraStatus.rawValue)
        
        // Status (1 byte)
        data.append(cameraState.statusByte)
        
        // Using front camera (1 byte)
        data.append(isUsingFrontCamera ? 1 : 0)
        
        // Timer setting (1 byte)
        data.append(UInt8(timerSeconds))
        
        // Countdown remaining (1 byte)
        data.append(UInt8(captureCountdown))
        
        return data
    }
    
    // MARK: - Command Handling
    
    /// Handle incoming command from watch
    func handleCommand(_ data: Data) {
        guard !data.isEmpty else { return }
        
        let commandId = data[0]
        
        switch commandId {
        case BleConstants.CommandID.cameraOpen.rawValue:
            openCamera()
            
        case BleConstants.CommandID.cameraCapture.rawValue:
            capturePhoto()
            
        case BleConstants.CommandID.cameraSwitchLens.rawValue:
            switchCamera()
            
        case BleConstants.CommandID.cameraClose.rawValue:
            closeCamera()
            
        case BleConstants.CommandID.cameraSetTimer.rawValue:
            if data.count > 1 {
                setTimer(seconds: Int(data[1]))
            }
            
        default:
            logger.warning("Unknown camera command: \(commandId)")
        }
    }
}

// MARK: - AVCapturePhotoCaptureDelegate

extension CameraRemoteManager: AVCapturePhotoCaptureDelegate {
    
    nonisolated func photoOutput(_ output: AVCapturePhotoOutput,
                                  didFinishProcessingPhoto photo: AVCapturePhoto,
                                  error: Error?) {
        Task { @MainActor in
            if let error = error {
                logger.error("Photo capture failed: \(error.localizedDescription)")
                cameraState = .error("Capture failed")
                sendStatusUpdate()
                return
            }
            
            cameraState = .processing
            sendStatusUpdate()
            
            guard let imageData = photo.fileDataRepresentation(),
                  let image = UIImage(data: imageData) else {
                logger.error("Could not process photo")
                cameraState = .error("Processing failed")
                sendStatusUpdate()
                return
            }
            
            // Save to photo library
            PHPhotoLibrary.requestAuthorization(for: .addOnly) { [weak self] status in
                Task { @MainActor [weak self] in
                    guard let self = self else { return }
                    
                    if status == .authorized || status == .limited {
                        PHPhotoLibrary.shared().performChanges {
                            PHAssetChangeRequest.creationRequestForAsset(from: image)
                        } completionHandler: { [weak self] success, error in
                            Task { @MainActor [weak self] in
                                guard let self = self else { return }
                                
                                if success {
                                    self.logger.info("Photo saved to library")
                                    self.lastCapturedImage = image
                                } else {
                                    self.logger.warning("Could not save photo: \(error?.localizedDescription ?? "unknown")")
                                }
                                
                                self.cameraState = .ready
                                self.sendStatusUpdate()
                            }
                        }
                    } else {
                        self.logger.warning("Photo library access denied")
                        self.lastCapturedImage = image // Keep in memory at least
                        self.cameraState = .ready
                        self.sendStatusUpdate()
                    }
                }
            }
        }
    }
}
