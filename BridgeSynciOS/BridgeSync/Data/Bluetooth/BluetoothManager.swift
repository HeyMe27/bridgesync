import CoreBluetooth
import Combine
import os.log

/// Bluetooth Manager for BridgeSync iOS
/// 
/// Acts as BLE Central connecting to Galaxy Watch's GATT server.
/// Handles scanning, connection, service discovery, and health data sync.
@MainActor
class BluetoothManager: NSObject, ObservableObject {
    
    // MARK: - Published State
    
    @Published private(set) var connectionState: ConnectionState = .disconnected
    @Published private(set) var discoveredWatches: [DiscoveredWatch] = []
    @Published private(set) var latestHealthSnapshot: HealthSnapshot?
    @Published private(set) var bluetoothState: CBManagerState = .unknown
    @Published private(set) var lastCommunication: Date?
    
    // MARK: - Private Properties
    
    private var centralManager: CBCentralManager!
    private var connectedPeripheral: CBPeripheral?
    private var scanTimer: Timer?
    private var connectionTimer: Timer?
    
    private let logger = Logger(subsystem: "com.bridgesync.ios", category: "Bluetooth")
    
    // Characteristics cache
    private var protocolVersionChar: CBCharacteristic?
    private var healthSnapshotChar: CBCharacteristic?
    private var syncCursorChar: CBCharacteristic?
    private var commandChar: CBCharacteristic?
    private var responseChar: CBCharacteristic?
    private var findDeviceChar: CBCharacteristic?
    
    // State restoration identifier
    private static let restorationIdentifier = "BridgeSyncCentral"
    
    // MARK: - Bridge Feature Managers
    
    let phoneStatusManager = PhoneStatusManager()
    let cameraRemoteManager = CameraRemoteManager()
    let navigationManager = NavigationManager()
    
    // MARK: - Initialization
    
    override init() {
        super.init()
        
        let options: [String: Any] = [
            CBCentralManagerOptionRestoreIdentifierKey: Self.restorationIdentifier,
            CBCentralManagerOptionShowPowerAlertKey: true
        ]
        
        centralManager = CBCentralManager(
            delegate: self,
            queue: nil,
            options: options
        )
        
        // Setup callbacks for managers
        setupManagerCallbacks()
    }
    
    private func setupManagerCallbacks() {
        phoneStatusManager.onStatusUpdate = { [weak self] data in
            self?.sendData(data)
        }
        
        cameraRemoteManager.onStatusUpdate = { [weak self] data in
            self?.sendData(data)
        }
        
        navigationManager.onNavigationUpdate = { [weak self] data in
            self?.sendData(data)
        }
    }
    
    // MARK: - Public API
    
    /// Start scanning for Galaxy Watch devices
    func startScanning() {
        guard bluetoothState == .poweredOn else {
            connectionState = .error(message: "Bluetooth is not available")
            return
        }
        
        logger.info("Starting scan for BridgeSync watches")
        discoveredWatches = []
        connectionState = .scanning
        
        // Scan for devices advertising our custom service
        centralManager.scanForPeripherals(
            withServices: [BleConstants.bridgeSyncServiceUUID],
            options: [CBCentralManagerScanOptionAllowDuplicatesKey: false]
        )
        
        // Also scan for all devices and filter by name
        centralManager.scanForPeripherals(
            withServices: nil,
            options: [CBCentralManagerScanOptionAllowDuplicatesKey: false]
        )
        
        // Set scan timeout
        scanTimer?.invalidate()
        scanTimer = Timer.scheduledTimer(withTimeInterval: BleConstants.scanTimeout, repeats: false) { [weak self] _ in
            Task { @MainActor in
                guard let self = self else { return }
                
                // Only act if still scanning (user might have manually stopped or connected)
                guard case .scanning = self.connectionState else {
                    return
                }
                
                self.stopScanning()
                if self.discoveredWatches.isEmpty {
                    self.connectionState = .error(message: "No watch found")
                }
            }
        }
    }
    
    /// Stop scanning
    func stopScanning() {
        logger.info("Stopping scan")
        scanTimer?.invalidate()
        scanTimer = nil
        centralManager.stopScan()
        
        // Only update state if still scanning (avoid overwriting other states)
        if case .scanning = connectionState {
            connectionState = .disconnected
        }
    }
    
    /// Connect to a discovered watch
    func connect(to watch: DiscoveredWatch) {
        stopScanning()
        
        guard let peripheral = getPeripheral(for: watch) else {
            connectionState = .error(message: "Device not found")
            return
        }
        
        logger.info("Connecting to \(watch.name ?? "watch")")
        connectionState = .connecting(deviceName: watch.name)
        
        centralManager.connect(peripheral, options: [
            CBConnectPeripheralOptionNotifyOnConnectionKey: true,
            CBConnectPeripheralOptionNotifyOnDisconnectionKey: true
        ])
        
        // Set connection timeout
        connectionTimer?.invalidate()
        connectionTimer = Timer.scheduledTimer(withTimeInterval: BleConstants.connectionTimeout, repeats: false) { [weak self] _ in
            Task { @MainActor in
                self?.logger.warning("Connection timeout")
                self?.disconnect()
                self?.connectionState = .error(message: "Connection timeout")
            }
        }
    }
    
    /// Disconnect from current watch
    func disconnect() {
        logger.info("Disconnecting")
        connectionTimer?.invalidate()
        connectionTimer = nil
        
        if let peripheral = connectedPeripheral {
            centralManager.cancelPeripheralConnection(peripheral)
        }
        
        clearState()
        connectionState = .disconnected
    }
    
    /// Request health snapshot from watch
    func requestHealthSnapshot() {
        guard let char = commandChar else {
            logger.warning("Command characteristic not available")
            return
        }
        
        let command = buildCommand(id: .requestHealthSnapshot)
        connectedPeripheral?.writeValue(command, for: char, type: .withResponse)
        logger.info("Requested health snapshot")
    }
    
    /// Send find watch command (makes watch vibrate)
    func findWatch() {
        guard let char = findDeviceChar ?? commandChar else {
            logger.warning("Find device characteristic not available")
            return
        }
        
        // Duration: 5 seconds
        let command = buildCommand(id: .findWatch, payload: Data([5]))
        connectedPeripheral?.writeValue(command, for: char, type: .withResponse)
        logger.info("Sent find watch command")
    }
    
    // MARK: - Private Helpers
    
    private func getPeripheral(for watch: DiscoveredWatch) -> CBPeripheral? {
        let peripherals = centralManager.retrievePeripherals(withIdentifiers: [watch.identifier])
        return peripherals.first
    }
    
    private func clearState() {
        connectedPeripheral = nil
        protocolVersionChar = nil
        healthSnapshotChar = nil
        syncCursorChar = nil
        commandChar = nil
        responseChar = nil
        findDeviceChar = nil
    }
    
    private func buildCommand(id: BleConstants.CommandID, payload: Data = Data()) -> Data {
        var data = Data()
        data.append(id.rawValue)
        data.append(contentsOf: [0x00, 0x01]) // Sequence number (little-endian)
        data.append(UInt8(payload.count))
        data.append(payload)
        return data
    }
    
    /// Send raw data to watch via response characteristic
    private func sendData(_ data: Data) {
        guard let char = responseChar ?? commandChar else {
            logger.warning("No characteristic available to send data")
            return
        }
        
        connectedPeripheral?.writeValue(data, for: char, type: .withResponse)
        logger.debug("Sent \(data.count) bytes to watch")
    }
    
    /// Handle incoming command from watch
    private func handleIncomingCommand(_ data: Data) {
        guard !data.isEmpty else { return }
        
        let commandId = data[0]
        
        // Route to appropriate manager based on command ID
        switch commandId {
        // Phone Status commands (0x20-0x2F)
        case 0x20...0x2F:
            phoneStatusManager.handleCommand(data)
            
        // Camera commands (0x30-0x3F)
        case 0x30...0x3F:
            cameraRemoteManager.handleCommand(data)
            
        // Navigation commands (0x40-0x4F)
        case 0x40...0x4F:
            navigationManager.handleCommand(data)
            
        default:
            logger.debug("Unhandled command: \(commandId)")
        }
    }
    
    private func parseHealthSnapshot(_ data: Data) -> HealthSnapshot? {
        guard data.count >= 21 else { return nil }
        
        let timestamp = Date(timeIntervalSince1970: TimeInterval(data.readUInt32(at: 0)))
        let steps = Int(data.readUInt32(at: 4))
        let distance = Int(data.readUInt32(at: 8))
        let calories = Int(data.readUInt32(at: 12))
        let floors = Int(data.readUInt16(at: 16))
        let heartRateByte = data[18]
        let spO2Byte = data[19]
        let flags = data[20]
        
        return HealthSnapshot(
            timestamp: timestamp,
            steps: steps,
            distance: distance,
            calories: calories,
            floors: floors,
            heartRate: (flags & 0x10 != 0) ? Int(heartRateByte) : nil,
            spO2: (flags & 0x20 != 0) ? Int(spO2Byte) : nil
        )
    }
}

// MARK: - CBCentralManagerDelegate

extension BluetoothManager: CBCentralManagerDelegate {
    
    nonisolated func centralManagerDidUpdateState(_ central: CBCentralManager) {
        Task { @MainActor in
            bluetoothState = central.state
            logger.info("Bluetooth state: \(central.state.rawValue)")
            
            if central.state != .poweredOn {
                connectionState = .disconnected
            }
        }
    }
    
    nonisolated func centralManager(_ central: CBCentralManager, 
                                    willRestoreState dict: [String: Any]) {
        Task { @MainActor in
            logger.info("Restoring Bluetooth state")
            
            if let peripherals = dict[CBCentralManagerRestoredStatePeripheralsKey] as? [CBPeripheral] {
                for peripheral in peripherals {
                    if peripheral.state == .connected {
                        connectedPeripheral = peripheral
                        peripheral.delegate = self
                        
                        // Re-discover services to restore characteristic references
                        peripheral.discoverServices([BleConstants.bridgeSyncServiceUUID])
                        
                        // Set temporary connected state - will be updated after service discovery
                        connectionState = .connecting(deviceName: peripheral.name)
                        logger.info("Restoring connection to \(peripheral.name ?? "watch"), rediscovering services...")
                    }
                }
            }
        }
    }
    
    nonisolated func centralManager(_ central: CBCentralManager,
                                    didDiscover peripheral: CBPeripheral,
                                    advertisementData: [String: Any],
                                    rssi RSSI: NSNumber) {
        Task { @MainActor in
            // Filter for Galaxy Watch or BridgeSync service
            let name = peripheral.name ?? advertisementData[CBAdvertisementDataLocalNameKey] as? String
            
            let isGalaxyWatch = name?.lowercased().contains("galaxy") == true ||
                                name?.lowercased().contains("watch") == true
            let hasBridgeSyncService = (advertisementData[CBAdvertisementDataServiceUUIDsKey] as? [CBUUID])?
                .contains(BleConstants.bridgeSyncServiceUUID) == true
            
            guard isGalaxyWatch || hasBridgeSyncService else { return }
            
            let watch = DiscoveredWatch(
                id: UUID(),
                name: name,
                rssi: RSSI.intValue,
                identifier: peripheral.identifier
            )
            
            // Update or add to discovered list
            if let index = discoveredWatches.firstIndex(where: { $0.identifier == watch.identifier }) {
                discoveredWatches[index] = watch
            } else {
                discoveredWatches.append(watch)
                logger.info("Discovered: \(watch.name ?? "Unknown") RSSI: \(watch.rssi)")
            }
            
            // Sort by signal strength
            discoveredWatches.sort { $0.rssi > $1.rssi }
        }
    }
    
    nonisolated func centralManager(_ central: CBCentralManager,
                                    didConnect peripheral: CBPeripheral) {
        Task { @MainActor in
            logger.info("Connected to \(peripheral.name ?? "watch")")
            connectionTimer?.invalidate()
            connectionTimer = nil
            
            connectedPeripheral = peripheral
            peripheral.delegate = self
            
            // Discover BridgeSync service
            peripheral.discoverServices([BleConstants.bridgeSyncServiceUUID])
        }
    }
    
    nonisolated func centralManager(_ central: CBCentralManager,
                                    didDisconnectPeripheral peripheral: CBPeripheral,
                                    error: Error?) {
        Task { @MainActor in
            logger.info("Disconnected from \(peripheral.name ?? "watch")")
            clearState()
            connectionState = .disconnected
        }
    }
    
    nonisolated func centralManager(_ central: CBCentralManager,
                                    didFailToConnect peripheral: CBPeripheral,
                                    error: Error?) {
        Task { @MainActor in
            logger.error("Failed to connect: \(error?.localizedDescription ?? "unknown")")
            clearState()
            connectionState = .error(message: error?.localizedDescription ?? "Connection failed")
        }
    }
}

// MARK: - CBPeripheralDelegate

extension BluetoothManager: CBPeripheralDelegate {
    
    nonisolated func peripheral(_ peripheral: CBPeripheral,
                                didDiscoverServices error: Error?) {
        Task { @MainActor in
            guard error == nil else {
                logger.error("Service discovery failed: \(error!.localizedDescription)")
                connectionState = .error(message: "Service discovery failed")
                return
            }
            
            logger.info("Services discovered: \(peripheral.services?.count ?? 0)")
            
            for service in peripheral.services ?? [] {
                logger.info("  Service: \(service.uuid)")
                
                if service.uuid == BleConstants.bridgeSyncServiceUUID {
                    peripheral.discoverCharacteristics(nil, for: service)
                }
            }
        }
    }
    
    nonisolated func peripheral(_ peripheral: CBPeripheral,
                                didDiscoverCharacteristicsFor service: CBService,
                                error: Error?) {
        Task { @MainActor in
            guard error == nil else {
                logger.error("Characteristic discovery failed: \(error!.localizedDescription)")
                return
            }
            
            logger.info("Characteristics discovered for \(service.uuid)")
            
            for characteristic in service.characteristics ?? [] {
                logger.info("  Characteristic: \(characteristic.uuid)")
                
                switch characteristic.uuid {
                case BleConstants.protocolVersionUUID:
                    protocolVersionChar = characteristic
                    peripheral.readValue(for: characteristic)
                    
                case BleConstants.healthSnapshotUUID:
                    healthSnapshotChar = characteristic
                    peripheral.setNotifyValue(true, for: characteristic)
                    
                case BleConstants.syncCursorUUID:
                    syncCursorChar = characteristic
                    
                case BleConstants.commandUUID:
                    commandChar = characteristic
                    
                case BleConstants.responseUUID:
                    responseChar = characteristic
                    peripheral.setNotifyValue(true, for: characteristic)
                    
                case BleConstants.findDeviceUUID:
                    findDeviceChar = characteristic
                    
                default:
                    break
                }
            }
            
            // Update connection state
            connectionState = .connected(device: ConnectedWatch(
                identifier: peripheral.identifier,
                name: peripheral.name,
                protocolVersion: nil,
                supportedFeatures: 0xFF, // TODO: Read from characteristic
                lastCommunication: Date()
            ))
            
            lastCommunication = Date()
        }
    }
    
    nonisolated func peripheral(_ peripheral: CBPeripheral,
                                didUpdateValueFor characteristic: CBCharacteristic,
                                error: Error?) {
        Task { @MainActor in
            guard error == nil, let data = characteristic.value else {
                logger.error("Read failed: \(error?.localizedDescription ?? "no data")")
                return
            }
            
            lastCommunication = Date()
            
            switch characteristic.uuid {
            case BleConstants.protocolVersionUUID:
                if data.count >= 3 {
                    let version = "\(data[0]).\(data[1]).\(data[2])"
                    logger.info("Protocol version: \(version)")
                }
                
            case BleConstants.healthSnapshotUUID:
                if let snapshot = parseHealthSnapshot(data) {
                    logger.info("Health snapshot: \(snapshot.steps) steps, \(snapshot.calories) kcal")
                    latestHealthSnapshot = snapshot
                }
                
            case BleConstants.responseUUID:
                logger.info("Command received: \(data.count) bytes")
                handleIncomingCommand(data)
                
            default:
                break
            }
        }
    }
}

// MARK: - Data Extension

private extension Data {
    func readUInt32(at offset: Int) -> UInt32 {
        guard offset + 4 <= count else { return 0 }
        return UInt32(self[offset]) |
               (UInt32(self[offset + 1]) << 8) |
               (UInt32(self[offset + 2]) << 16) |
               (UInt32(self[offset + 3]) << 24)
    }
    
    func readUInt16(at offset: Int) -> UInt16 {
        guard offset + 2 <= count else { return 0 }
        return UInt16(self[offset]) | (UInt16(self[offset + 1]) << 8)
    }
}
