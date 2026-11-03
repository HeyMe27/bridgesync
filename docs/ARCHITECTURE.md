# BRIDGE SYNC - System Architecture

**Version:** 1.0.0  
**Date:** November 3, 2026  
**Status:** Draft - Awaiting Approval

---

## 1. HIGH-LEVEL ARCHITECTURE

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              BRIDGE SYNC SYSTEM                             │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│   ┌─────────────────────────────┐      ┌─────────────────────────────┐     │
│   │   SAMSUNG GALAXY WATCH 4    │      │         iPHONE 13           │     │
│   │        (Wear OS)            │      │          (iOS)              │     │
│   │                             │      │                             │     │
│   │  ┌───────────────────────┐  │      │  ┌───────────────────────┐  │     │
│   │  │   BridgeSync Watch    │  │      │  │   BridgeSync iOS      │  │     │
│   │  │        App            │  │      │  │        App            │  │     │
│   │  └───────────┬───────────┘  │      │  └───────────┬───────────┘  │     │
│   │              │              │      │              │              │     │
│   │  ┌───────────┴───────────┐  │      │  ┌───────────┴───────────┐  │     │
│   │  │                       │  │      │  │                       │  │     │
│   │  │  ┌─────────────────┐  │  │      │  │  ┌─────────────────┐  │  │     │
│   │  │  │ BLE Central     │  │◄─┼──────┼──┤  │ ANCS/AMS/BAS   │  │  │     │
│   │  │  │ (ANCS/AMS)      │  │  │ BLE  │  │  │ (Auto-exposed) │  │  │     │
│   │  │  └─────────────────┘  │  │      │  │  └─────────────────┘  │  │     │
│   │  │                       │  │      │  │                       │  │     │
│   │  │  ┌─────────────────┐  │  │      │  │  ┌─────────────────┐  │  │     │
│   │  │  │ GATT Server     │──┼──┼──────┼──┼─►│ BLE Central     │  │  │     │
│   │  │  │ (Health Data)   │  │  │ BLE  │  │  │ (CoreBluetooth) │  │  │     │
│   │  │  └─────────────────┘  │  │      │  │  └─────────────────┘  │  │     │
│   │  │                       │  │      │  │                       │  │     │
│   │  └───────────────────────┘  │      │  └───────────────────────┘  │     │
│   │              │              │      │              │              │     │
│   │  ┌───────────┴───────────┐  │      │  ┌───────────┴───────────┐  │     │
│   │  │  Health Services API  │  │      │  │      HealthKit        │  │     │
│   │  │  (Wear OS)            │  │      │  │                       │  │     │
│   │  └───────────────────────┘  │      │  └───────────────────────┘  │     │
│   │                             │      │                             │     │
│   └─────────────────────────────┘      └─────────────────────────────┘     │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 2. WATCH APPLICATION ARCHITECTURE

### 2.1 Module Structure

```
bridgesync-wearos/
├── app/
│   ├── src/main/
│   │   ├── java/com/bridgesync/watch/
│   │   │   ├── BridgeSyncApplication.kt
│   │   │   ├── MainActivity.kt
│   │   │   │
│   │   │   ├── presentation/          # UI Layer
│   │   │   │   ├── screens/
│   │   │   │   │   ├── HomeScreen.kt
│   │   │   │   │   ├── ConnectionScreen.kt
│   │   │   │   │   ├── HealthScreen.kt
│   │   │   │   │   ├── NotificationScreen.kt
│   │   │   │   │   ├── MediaScreen.kt
│   │   │   │   │   └── SettingsScreen.kt
│   │   │   │   ├── components/
│   │   │   │   ├── theme/
│   │   │   │   └── navigation/
│   │   │   │
│   │   │   ├── domain/                # Business Logic
│   │   │   │   ├── model/
│   │   │   │   │   ├── ConnectionState.kt
│   │   │   │   │   ├── HealthSnapshot.kt
│   │   │   │   │   ├── Notification.kt
│   │   │   │   │   └── MediaState.kt
│   │   │   │   ├── usecase/
│   │   │   │   │   ├── ConnectToiPhoneUseCase.kt
│   │   │   │   │   ├── SyncHealthDataUseCase.kt
│   │   │   │   │   └── FindPhoneUseCase.kt
│   │   │   │   └── repository/
│   │   │   │       ├── ConnectionRepository.kt
│   │   │   │       └── HealthRepository.kt
│   │   │   │
│   │   │   ├── data/                  # Data Layer
│   │   │   │   ├── ble/
│   │   │   │   │   ├── BleManager.kt
│   │   │   │   │   ├── GattServerManager.kt
│   │   │   │   │   ├── AncsClient.kt
│   │   │   │   │   ├── AmsClient.kt
│   │   │   │   │   └── BatteryServiceClient.kt
│   │   │   │   ├── health/
│   │   │   │   │   ├── HealthServicesManager.kt
│   │   │   │   │   └── HealthDataCollector.kt
│   │   │   │   ├── protocol/
│   │   │   │   │   ├── ProtocolConstants.kt
│   │   │   │   │   ├── MessageEncoder.kt
│   │   │   │   │   ├── MessageDecoder.kt
│   │   │   │   │   └── CommandHandler.kt
│   │   │   │   └── local/
│   │   │   │       ├── PreferencesManager.kt
│   │   │   │       └── HealthDatabase.kt
│   │   │   │
│   │   │   ├── service/               # Background Services
│   │   │   │   ├── BridgeSyncService.kt
│   │   │   │   └── NotificationListenerService.kt
│   │   │   │
│   │   │   └── di/                    # Dependency Injection
│   │   │       └── AppModule.kt
│   │   │
│   │   ├── res/
│   │   └── AndroidManifest.xml
│   │
│   └── build.gradle.kts
│
├── shared/                            # Shared Protocol Code
│   └── protocol/
│       ├── Uuids.kt
│       ├── Commands.kt
│       └── DataFormats.kt
│
└── build.gradle.kts
```

### 2.2 Component Diagram

```
┌────────────────────────────────────────────────────────────────────┐
│                        WATCH APPLICATION                           │
├────────────────────────────────────────────────────────────────────┤
│                                                                    │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                     PRESENTATION LAYER                        │  │
│  │  ┌────────────┐  ┌────────────┐  ┌────────────┐              │  │
│  │  │HomeScreen  │  │MediaScreen │  │SettingsUI  │   ...        │  │
│  │  └─────┬──────┘  └─────┬──────┘  └─────┬──────┘              │  │
│  │        │               │               │                      │  │
│  │        └───────────────┼───────────────┘                      │  │
│  │                        │                                      │  │
│  │                  ┌─────┴─────┐                                │  │
│  │                  │ ViewModels│                                │  │
│  │                  └─────┬─────┘                                │  │
│  └────────────────────────┼──────────────────────────────────────┘  │
│                           │                                        │
│  ┌────────────────────────┼──────────────────────────────────────┐  │
│  │                     DOMAIN LAYER                              │  │
│  │                        │                                      │  │
│  │  ┌─────────────────────┴─────────────────────────┐           │  │
│  │  │                  UseCases                      │           │  │
│  │  │  • ConnectToiPhone  • SyncHealth  • FindPhone │           │  │
│  │  └─────────────────────┬─────────────────────────┘           │  │
│  │                        │                                      │  │
│  │  ┌─────────────────────┴─────────────────────────┐           │  │
│  │  │               Repositories (interfaces)        │           │  │
│  │  └─────────────────────┬─────────────────────────┘           │  │
│  └────────────────────────┼──────────────────────────────────────┘  │
│                           │                                        │
│  ┌────────────────────────┼──────────────────────────────────────┐  │
│  │                      DATA LAYER                               │  │
│  │                        │                                      │  │
│  │  ┌─────────────────────┴─────────────────────────┐           │  │
│  │  │               Repository Implementations       │           │  │
│  │  └────┬────────────────┬─────────────────┬───────┘           │  │
│  │       │                │                 │                    │  │
│  │  ┌────┴────┐    ┌──────┴──────┐    ┌────┴─────┐             │  │
│  │  │BleManager│    │HealthServices│   │LocalStore│             │  │
│  │  └────┬────┘    └──────┬──────┘    └──────────┘             │  │
│  │       │                │                                      │  │
│  │  ┌────┴────────────────┴────────────────────────┐            │  │
│  │  │              BridgeSyncService               │            │  │
│  │  │        (Foreground Service - Always On)      │            │  │
│  │  └──────────────────────────────────────────────┘            │  │
│  └───────────────────────────────────────────────────────────────┘  │
│                                                                    │
└────────────────────────────────────────────────────────────────────┘
```

### 2.3 Key Classes

**BleManager.kt** - Coordinates all BLE operations
```kotlin
class BleManager(context: Context) {
    // Central role for ANCS/AMS
    fun startScanning()
    fun connectToiPhone(address: String)
    fun bond()
    
    // Peripheral role for health data
    fun startGattServer()
    fun stopGattServer()
    
    // State
    val connectionState: StateFlow<ConnectionState>
}
```

**AncsClient.kt** - Apple Notification Center Service client
```kotlin
class AncsClient(bleManager: BleManager) {
    fun subscribeToNotifications()
    fun getNotificationAttributes(uid: UInt)
    fun performNotificationAction(uid: UInt, action: AncsAction)
    
    val notifications: SharedFlow<AncsNotification>
}
```

**GattServerManager.kt** - GATT server for health data
```kotlin
class GattServerManager(context: Context) {
    fun start()
    fun stop()
    fun updateHealthSnapshot(data: HealthSnapshot)
    fun notifyHeartRate(bpm: Int, confidence: Int)
    
    val connectedDevices: StateFlow<Set<BluetoothDevice>>
}
```

---

## 3. iOS APPLICATION ARCHITECTURE

### 3.1 Module Structure

```
BridgeSynciOS/
├── BridgeSync/
│   ├── App/
│   │   ├── BridgeSyncApp.swift
│   │   └── AppDelegate.swift
│   │
│   ├── Presentation/              # UI Layer (SwiftUI)
│   │   ├── Screens/
│   │   │   ├── OnboardingView.swift
│   │   │   ├── HomeView.swift
│   │   │   ├── ConnectionView.swift
│   │   │   ├── HealthSyncView.swift
│   │   │   ├── NotificationConfigView.swift    # NEW
│   │   │   ├── MediaControlView.swift          # NEW
│   │   │   ├── DiagnosticsView.swift           # NEW
│   │   │   ├── SettingsView.swift
│   │   │   └── TroubleshootingView.swift
│   │   ├── Components/
│   │   │   ├── ConnectionStatusCard.swift
│   │   │   ├── HealthMetricRow.swift
│   │   │   ├── FeatureToggle.swift
│   │   │   └── FeatureStateIndicator.swift     # NEW - shows supported/experimental/unavailable
│   │   └── ViewModels/
│   │       ├── HomeViewModel.swift
│   │       ├── ConnectionViewModel.swift
│   │       ├── HealthSyncViewModel.swift
│   │       ├── NotificationConfigViewModel.swift  # NEW
│   │       └── DiagnosticsViewModel.swift         # NEW
│   │
│   ├── Domain/                    # Business Logic
│   │   ├── Models/
│   │   │   ├── ConnectionState.swift
│   │   │   ├── HealthSnapshot.swift
│   │   │   ├── WatchInfo.swift
│   │   │   ├── SyncStatus.swift
│   │   │   ├── NotificationFilter.swift       # NEW
│   │   │   ├── MediaState.swift               # NEW
│   │   │   └── DiagnosticInfo.swift           # NEW
│   │   ├── UseCases/
│   │   │   ├── ConnectToWatchUseCase.swift
│   │   │   ├── SyncHealthDataUseCase.swift
│   │   │   ├── SyncNotificationFilterUseCase.swift  # NEW
│   │   │   └── FindWatchUseCase.swift
│   │   └── Repositories/
│   │       ├── WatchConnectionRepository.swift
│   │       ├── HealthSyncRepository.swift
│   │       └── NotificationConfigRepository.swift  # NEW
│   │
│   ├── Data/                      # Data Layer
│   │   ├── Bluetooth/
│   │   │   ├── BluetoothManager.swift
│   │   │   ├── WatchPeripheralDelegate.swift
│   │   │   ├── GattCharacteristics.swift
│   │   │   └── ConnectionVerifier.swift       # NEW - prevents false-positive states
│   │   ├── Protocol/
│   │   │   ├── ProtocolConstants.swift
│   │   │   ├── MessageEncoder.swift
│   │   │   ├── MessageDecoder.swift
│   │   │   └── CommandHandler.swift
│   │   ├── HealthKit/
│   │   │   ├── HealthKitManager.swift
│   │   │   └── HealthDataWriter.swift
│   │   └── Persistence/
│   │       ├── UserDefaultsManager.swift
│   │       └── SyncCursorStore.swift
│   │
│   ├── Security/                  # NEW - Security Layer
│   │   ├── KeychainManager.swift              # Secure storage for bonding info
│   │   └── MessageValidator.swift             # Validate incoming BLE messages
│   │
│   ├── Notifications/             # NEW - Notification Configuration (NOT reading)
│   │   ├── NotificationFilterManager.swift    # Manages filter list
│   │   └── NotificationFilterSync.swift       # Syncs filter to watch
│   │
│   ├── Media/                     # NEW - Media Control
│   │   └── MediaStateManager.swift            # Receives media state from watch
│   │
│   ├── Diagnostics/               # NEW - Diagnostics
│   │   ├── DiagnosticsManager.swift           # Collects diagnostic info
│   │   └── DiagnosticsExporter.swift          # Privacy-safe export
│   │
│   ├── Utilities/                 # NEW - Utilities
│   │   ├── Logger.swift                       # Privacy-respecting logger
│   │   └── Extensions.swift                   # Swift extensions
│   │
│   ├── Resources/
│   │   ├── Assets.xcassets
│   │   ├── Localizable.strings
│   │   └── Info.plist
│   │
│   └── Supporting/
│       └── Entitlements.plist
│
├── BridgeSyncTests/
│   ├── ProtocolTests/
│   │   ├── MessageEncoderTests.swift
│   │   ├── MessageDecoderTests.swift
│   │   └── VersionNegotiationTests.swift      # NEW
│   ├── HealthKitTests/
│   │   └── HealthDataMappingTests.swift       # NEW
│   ├── BluetoothTests/
│   │   ├── ConnectionStateTests.swift         # NEW
│   │   └── ReconnectionTests.swift            # NEW
│   └── SecurityTests/
│       ├── MessageValidatorTests.swift        # NEW
│       └── InvalidMessageTests.swift          # NEW
│
├── BridgeSyncUITests/
│
└── project.yml                    # XcodeGen config
```

### 3.2 Component Diagram

```
┌────────────────────────────────────────────────────────────────────┐
│                         iOS APPLICATION                            │
├────────────────────────────────────────────────────────────────────┤
│                                                                    │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                     PRESENTATION LAYER                        │  │
│  │                                                               │  │
│  │  ┌────────────┐  ┌────────────┐  ┌────────────┐              │  │
│  │  │OnboardingUI│  │  HomeView  │  │SettingsUI  │   ...        │  │
│  │  └─────┬──────┘  └─────┬──────┘  └─────┬──────┘              │  │
│  │        └───────────────┼───────────────┘                      │  │
│  │                        │                                      │  │
│  │                  ┌─────┴─────┐                                │  │
│  │                  │ViewModels │  @Observable                   │  │
│  │                  └─────┬─────┘                                │  │
│  └────────────────────────┼──────────────────────────────────────┘  │
│                           │                                        │
│  ┌────────────────────────┼──────────────────────────────────────┐  │
│  │                     DOMAIN LAYER                              │  │
│  │                        │                                      │  │
│  │  ┌─────────────────────┴─────────────────────────┐           │  │
│  │  │                  UseCases                      │           │  │
│  │  │  • ConnectToWatch  • SyncHealth  • FindWatch  │           │  │
│  │  └─────────────────────┬─────────────────────────┘           │  │
│  │                        │                                      │  │
│  │  ┌─────────────────────┴─────────────────────────┐           │  │
│  │  │             Repositories (protocols)           │           │  │
│  │  └─────────────────────┬─────────────────────────┘           │  │
│  └────────────────────────┼──────────────────────────────────────┘  │
│                           │                                        │
│  ┌────────────────────────┼──────────────────────────────────────┐  │
│  │                      DATA LAYER                               │  │
│  │                        │                                      │  │
│  │  ┌─────────────────────┴─────────────────────────┐           │  │
│  │  │              Repository Implementations        │           │  │
│  │  └────┬────────────────┬─────────────────┬───────┘           │  │
│  │       │                │                 │                    │  │
│  │  ┌────┴─────────┐  ┌───┴────────┐  ┌────┴─────┐             │  │
│  │  │BluetoothMgr  │  │HealthKitMgr│  │UserDefaults│            │  │
│  │  │(CoreBluetooth)│  │            │  │           │            │  │
│  │  └──────────────┘  └────────────┘  └───────────┘             │  │
│  └───────────────────────────────────────────────────────────────┘  │
│                                                                    │
└────────────────────────────────────────────────────────────────────┘
```

### 3.3 Key Classes

**BluetoothManager.swift** - CoreBluetooth coordination
```swift
@Observable
class BluetoothManager: NSObject {
    // Connection state
    var connectionState: ConnectionState = .disconnected
    var discoveredWatch: CBPeripheral?
    
    // Authorization and diagnostics
    var bluetoothAuthorizationStatus: CBManagerAuthorization {
        CBCentralManager.authorization
    }
    var lastSuccessfulCommunication: Date?
    var lastError: BluetoothError?
    var protocolVersion: String?
    
    // Connection timeout handling
    private let connectionTimeout: TimeInterval = 30.0
    private var connectionTimeoutTimer: Timer?
    
    // Discovery and connection
    func startScanning()
    func stopScanning()
    func connect(to peripheral: CBPeripheral)
    func disconnect()
    
    // Connection verification (prevents false-positive states)
    func verifyConnection() async -> Bool {
        // Reads protocol version to confirm actual connectivity
    }
    
    // GATT operations
    func readHealthSnapshot() async throws -> HealthSnapshot
    func subscribeToHeartRate()
    func sendFindWatchCommand()
    func syncNotificationFilter(_ filter: NotificationFilter) async throws
    
    // Recovery
    func attemptReconnection()
    
    // Diagnostics
    func exportDiagnostics() -> DiagnosticInfo
}
```

**HealthKitManager.swift** - HealthKit operations
```swift
class HealthKitManager {
    // Authorization
    func requestAuthorization() async throws
    var authorizationStatus: HKAuthorizationStatus
    
    // Write operations with validation
    func writeSteps(_ count: Int, date: Date, externalUUID: UUID) async throws
    func writeHeartRate(_ bpm: Int, date: Date, externalUUID: UUID) async throws
    func writeActiveCalories(_ kcal: Int, date: Date, externalUUID: UUID) async throws
    func writeDistance(_ meters: Int, date: Date, externalUUID: UUID) async throws
    func writeFloors(_ count: Int, date: Date, externalUUID: UUID) async throws
    
    // Duplicate prevention
    func isDuplicate(externalUUID: UUID, type: HKQuantityType) async -> Bool
    
    // Error handling
    func handleAuthorizationFailure(_ error: Error)
}
```

**KeychainManager.swift** - Secure storage (NEW)
```swift
class KeychainManager {
    func storeBondingInfo(_ info: BondingInfo) throws
    func retrieveBondingInfo() throws -> BondingInfo?
    func deleteBondingInfo() throws
    func deleteAllData() throws  // For "data deletion" feature
}
```

**MessageValidator.swift** - Security validation (NEW)
```swift
class MessageValidator {
    func validate(_ data: Data, expectedType: MessageType) -> Result<ValidatedMessage, ValidationError>
    func validateHealthSnapshot(_ data: Data) -> Result<HealthSnapshot, ValidationError>
    func sanitize(_ text: String) -> String  // Remove potentially harmful content
}
```

**DiagnosticsManager.swift** - Diagnostic collection (NEW)
```swift
class DiagnosticsManager {
    func collectDiagnostics() -> DiagnosticInfo
    func exportForSupport() -> URL  // Privacy-safe export, no notification content
    
    var bluetoothState: CBManagerState
    var connectionState: ConnectionState
    var protocolVersion: String?
    var lastCommunication: Date?
    var lastError: String?
    var supportedFeatures: UInt32?
}
```

---

## 4. DATA FLOW DIAGRAMS

### 4.1 Pairing Flow

```
    Watch                                    iPhone
      │                                        │
      │  ──────────── Advertising ──────────►  │
      │                                        │
      │  ◄─────────── Scan Response ─────────  │
      │                                        │
      │  ◄───────── Connect Request ─────────  │
      │                                        │
      │  ──────────── Connected ────────────►  │
      │                                        │
      │  ◄─────── Pairing Request ───────────  │
      │                                        │
      │  ──────── PIN Display ─────────────►   │
      │                                        │
      │  (User confirms PIN on both devices)   │
      │                                        │
      │  ◄──────── Bonding Complete ─────────  │
      │                                        │
      │  ◄──── Service Discovery ────────────  │
      │                                        │
      │  ──── BridgeSync Service Found ─────►  │
      │                                        │
      │  ◄──── Read Protocol Version ────────  │
      │                                        │
      │  ──── Version: 1.0.0 ───────────────►  │
      │                                        │
      │  ◄──── Read Supported Features ──────  │
      │                                        │
      │  ──── Features: 0x000003AF ─────────►  │
      │                                        │
      │  ◄──── Subscribe to Notifications ───  │
      │                                        │
      │             READY STATE                │
      │                                        │
```

### 4.2 Health Data Sync Flow

```
    Watch                                    iPhone
      │                                        │
      │  (Health data collected locally)       │
      │  Health Services API → Local DB        │
      │                                        │
      │  ◄──── Read Sync Cursor ─────────────  │
      │                                        │
      │  ──── Cursor: 1730620800 ───────────►  │
      │                                        │
      │  ◄──── Request Health Snapshot ──────  │
      │                                        │
      │  (Query data after cursor timestamp)   │
      │                                        │
      │  ──── Health Snapshot ──────────────►  │
      │                                        │
      │           (iPhone processes data)      │
      │           HealthKitManager.write()     │
      │                                        │
      │  ◄──── Write New Sync Cursor ────────  │
      │                                        │
      │  ──── Cursor Updated ───────────────►  │
      │                                        │
```

### 4.3 Notification Flow (ANCS)

```
    Watch                                    iPhone
      │                                        │
      │  ◄─── ANCS Notification Source ──────  │
      │       (New notification event)         │
      │                                        │
      │  ──── Get Notification Attributes ──►  │
      │       (UID, Title, Message, App)       │
      │                                        │
      │  ◄─── Data Source Response ──────────  │
      │       (Full notification content)      │
      │                                        │
      │  (Display notification on watch)       │
      │                                        │
      │  (User dismisses on watch)             │
      │                                        │
      │  ──── Perform Negative Action ──────►  │
      │                                        │
      │  (Notification dismissed on iPhone)    │
      │                                        │
```

### 4.4 Media Control Flow (AMS)

```
    Watch                                    iPhone
      │                                        │
      │  ◄─── AMS Entity Update ─────────────  │
      │       (Player: Playing, Track: ...)    │
      │                                        │
      │  (Display Now Playing UI)              │
      │                                        │
      │  (User taps Pause)                     │
      │                                        │
      │  ──── Remote Command: Pause ─────────► │
      │                                        │
      │  (Media pauses on iPhone)              │
      │                                        │
      │  ◄─── AMS Entity Update ─────────────  │
      │       (Player: Paused)                 │
      │                                        │
```

---

## 5. SECURITY ARCHITECTURE

### 5.1 BLE Security

```
┌─────────────────────────────────────────────────────────────────┐
│                     BLE SECURITY MODEL                          │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  Pairing Method: Just Works (with numeric comparison optional)  │
│  Bonding: Yes (keys stored for reconnection)                    │
│  Encryption: AES-CCM (BLE standard)                             │
│  Security Mode: Mode 1, Level 2 (Encrypted, Unauthenticated)    │
│                                                                 │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │                 Characteristic Security                  │   │
│  ├─────────────────────────────────────────────────────────┤   │
│  │  Protocol Version    │ Read          │ Encrypted       │   │
│  │  Connection State    │ Read, Notify  │ Encrypted       │   │
│  │  Health Snapshot     │ Read, Notify  │ Encrypted       │   │
│  │  Heart Rate Live     │ Notify        │ Encrypted       │   │
│  │  Command             │ Write         │ Encrypted       │   │
│  │  Response            │ Notify        │ Encrypted       │   │
│  └─────────────────────────────────────────────────────────┘   │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

### 5.2 Data Protection

| Data | Storage | Protection |
|------|---------|------------|
| Bonding keys | Android Keystore / iOS Keychain | Hardware-backed |
| Health data (watch) | Room DB (encrypted) | App sandbox |
| Health data (iPhone) | HealthKit | iOS data protection |
| Sync cursor | SharedPreferences / UserDefaults | App sandbox |
| User preferences | SharedPreferences / UserDefaults | App sandbox |

### 5.3 Privacy Principles

1. **No cloud** - All data stays on devices
2. **No accounts** - No user registration required
3. **Minimal data** - Only collect what's needed for features
4. **No logging** - Never log notification content or health values
5. **User control** - Easy disconnect and data deletion

---

## 6. TECHNOLOGY STACK

### 6.1 Watch (Wear OS)

| Category | Technology |
|----------|------------|
| Language | Kotlin 1.9+ |
| UI | Jetpack Compose for Wear OS |
| Architecture | MVVM + Clean Architecture |
| DI | Hilt |
| BLE | Android Bluetooth API |
| Health | Wear OS Health Services |
| Database | Room |
| Async | Kotlin Coroutines + Flow |
| Testing | JUnit, Mockk, Turbine |
| Build | Gradle (Kotlin DSL) |
| Min SDK | API 30 (Android 11) |
| Target SDK | API 34 (Android 14) |

### 6.2 iPhone (iOS)

| Category | Technology |
|----------|------------|
| Language | Swift 5.9+ |
| UI | SwiftUI |
| Architecture | MVVM + Clean Architecture |
| BLE | CoreBluetooth |
| Health | HealthKit |
| Persistence | UserDefaults + FileManager + Keychain |
| Async | Swift Concurrency (async/await) |
| Testing | XCTest |
| Build | Xcode 15+ / XcodeGen |
| Min iOS | iOS 16.0 |
| Target iOS | iOS 17.0 |

**Minimum iOS Version Rationale (iOS 16.0):**
- Full Swift Concurrency support with actors
- Improved CoreBluetooth background execution
- Modern SwiftUI navigation APIs
- @Observable macro requires iOS 17 (use @ObservableObject as fallback)
- iPhone 13 (target device) supports iOS 16+

### 6.3 iOS Background Operation

| Mode | Capability | Notes |
|------|------------|-------|
| `bluetooth-central` | ✅ Required | CoreBluetooth continues in background |

**Info.plist Required Entries:**
```xml
<key>UIBackgroundModes</key>
<array>
    <string>bluetooth-central</string>
</array>

<key>NSBluetoothAlwaysUsageDescription</key>
<string>BridgeSync uses Bluetooth to communicate with your 
Galaxy Watch for health sync and notifications.</string>

<key>NSHealthShareUsageDescription</key>
<string>BridgeSync reads health data to display your activity.</string>

<key>NSHealthUpdateUsageDescription</key>
<string>BridgeSync writes health data received from your Galaxy Watch 
to Apple Health.</string>
```

**Feature Availability by App State:**

| Feature | Foreground | Background | Terminated |
|---------|------------|------------|------------|
| BLE Connection | ✅ | ✅ | ✅ (restoration) |
| Health Sync Receive | ✅ | ⚠️ Delayed | ❌ |
| HealthKit Write | ✅ | ⚠️ Limited | ❌ |
| Find Phone | ✅ | ❌ | ❌ |
| Diagnostics UI | ✅ | ❌ | ❌ |
| Notification Config | ✅ | ❌ | ❌ |

**ANCS/AMS (handled by watch, not iOS app):**
- Works regardless of iOS app state
- iOS exposes ANCS/AMS to bonded devices automatically
- iOS app only provides configuration UI

**CoreBluetooth State Restoration:**
```swift
// Required for background reconnection
let options: [String: Any] = [
    CBCentralManagerOptionRestoreIdentifierKey: "BridgeSyncCentral"
]
centralManager = CBCentralManager(delegate: self, queue: nil, options: options)

// Implement restoration delegate method
func centralManager(_ central: CBCentralManager, 
                    willRestoreState dict: [String : Any]) {
    if let peripherals = dict[CBCentralManagerRestoredStatePeripheralsKey] 
        as? [CBPeripheral] {
        // Reconnect to restored peripherals
    }
}
```

---

## 7. BUILD AND DEPLOYMENT

### 7.1 Watch Build

```bash
# Debug build
cd bridgesync-wearos
./gradlew :app:assembleDebug

# Install via ADB
adb install app/build/outputs/apk/debug/app-debug.apk

# Release build (requires signing config)
./gradlew :app:assembleRelease
```

### 7.2 iOS Build

```bash
# Generate Xcode project
cd BridgeSynciOS
brew install xcodegen  # if not installed
xcodegen generate

# Build and run
open BridgeSync.xcodeproj
# Select device and press Cmd+R
```

### 7.3 Testing Commands

**Watch:**
```bash
./gradlew :app:testDebugUnitTest
./gradlew :shared:test
```

**iOS:**
```bash
xcodebuild test \
  -project BridgeSync.xcodeproj \
  -scheme BridgeSync \
  -destination 'platform=iOS Simulator,name=iPhone 15 Pro' \
  CODE_SIGNING_ALLOWED=NO
```

---

## 8. FUTURE EXTENSIBILITY

### 8.1 Planned Extension Points

1. **Plugin architecture for health metrics** - Add new metrics without core changes
2. **Notification filter rules** - User-defined filtering by app, time, etc.
3. **Complication support** - Wear OS complications for quick glance
4. **Widget support** - iOS widgets for status
5. **Watch faces** - Custom watch faces (future)

### 8.2 Architecture Decisions Log

| Decision | Rationale | Alternatives Considered |
|----------|-----------|------------------------|
| Dual BLE role | Required for both ANCS and health sync | Single role (insufficient) |
| No backend | Privacy, simplicity, cost | Firebase, custom server |
| Clean Architecture | Testability, maintainability | Simpler layered |
| Compose/SwiftUI | Modern, declarative | XML layouts, UIKit |
| Protocol buffers: No | Overhead not worth it for small messages | Protobuf, FlatBuffers |

---

**END OF ARCHITECTURE DOCUMENT**
