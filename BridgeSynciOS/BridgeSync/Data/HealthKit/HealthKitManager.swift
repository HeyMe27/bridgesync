import HealthKit
import os.log

/// HealthKit Manager for BridgeSync iOS
/// 
/// Handles writing health data received from Galaxy Watch to Apple Health.
@MainActor
class HealthKitManager: ObservableObject {
    
    // MARK: - Published State
    
    @Published private(set) var isAuthorized = false
    @Published private(set) var authorizationStatus: HKAuthorizationStatus = .notDetermined
    @Published private(set) var lastSyncDate: Date?
    @Published private(set) var syncError: String?
    
    // MARK: - Private Properties
    
    private let healthStore = HKHealthStore()
    private let logger = Logger(subsystem: "com.bridgesync.ios", category: "HealthKit")
    
    // Data types we write to HealthKit
    private let writeTypes: Set<HKSampleType> = [
        HKQuantityType(.stepCount),
        HKQuantityType(.activeEnergyBurned),
        HKQuantityType(.distanceWalkingRunning),
        HKQuantityType(.flightsClimbed),
        HKQuantityType(.heartRate)
    ]
    
    // MARK: - Initialization
    
    init() {
        checkAuthorizationStatus()
    }
    
    // MARK: - Public API
    
    /// Check if HealthKit is available on this device
    var isHealthKitAvailable: Bool {
        HKHealthStore.isHealthDataAvailable()
    }
    
    /// Request HealthKit authorization
    func requestAuthorization() async {
        guard isHealthKitAvailable else {
            logger.error("HealthKit not available on this device")
            syncError = "HealthKit not available"
            return
        }
        
        do {
            try await healthStore.requestAuthorization(toShare: writeTypes, read: [])
            checkAuthorizationStatus()
            logger.info("HealthKit authorization requested")
        } catch {
            logger.error("HealthKit authorization failed: \(error.localizedDescription)")
            syncError = error.localizedDescription
        }
    }
    
    /// Write health snapshot to HealthKit
    func writeHealthSnapshot(_ snapshot: HealthSnapshot) async {
        guard isAuthorized else {
            logger.warning("Not authorized to write to HealthKit")
            return
        }
        
        let bundleIdentifier = Bundle.main.bundleIdentifier ?? "com.bridgesync.ios"
        
        do {
            // Write steps
            try await writeQuantity(
                value: Double(snapshot.steps),
                unit: .count(),
                type: .stepCount,
                date: snapshot.timestamp,
                bundleId: bundleIdentifier
            )
            
            // Write calories
            try await writeQuantity(
                value: Double(snapshot.calories),
                unit: .kilocalorie(),
                type: .activeEnergyBurned,
                date: snapshot.timestamp,
                bundleId: bundleIdentifier
            )
            
            // Write distance
            try await writeQuantity(
                value: Double(snapshot.distance),
                unit: .meter(),
                type: .distanceWalkingRunning,
                date: snapshot.timestamp,
                bundleId: bundleIdentifier
            )
            
            // Write floors
            try await writeQuantity(
                value: Double(snapshot.floors),
                unit: .count(),
                type: .flightsClimbed,
                date: snapshot.timestamp,
                bundleId: bundleIdentifier
            )
            
            // Write heart rate if available
            if let heartRate = snapshot.heartRate {
                try await writeQuantity(
                    value: Double(heartRate),
                    unit: HKUnit.count().unitDivided(by: .minute()),
                    type: .heartRate,
                    date: snapshot.timestamp,
                    bundleId: bundleIdentifier
                )
            }
            
            lastSyncDate = Date()
            syncError = nil
            logger.info("Health snapshot written to HealthKit")
            
        } catch {
            logger.error("Failed to write health data: \(error.localizedDescription)")
            syncError = error.localizedDescription
        }
    }
    
    // MARK: - Private Helpers
    
    private func checkAuthorizationStatus() {
        guard isHealthKitAvailable else {
            isAuthorized = false
            return
        }
        
        // Check authorization for step count as representative
        let stepType = HKQuantityType(.stepCount)
        authorizationStatus = healthStore.authorizationStatus(for: stepType)
        isAuthorized = authorizationStatus == .sharingAuthorized
    }
    
    private func writeQuantity(
        value: Double,
        unit: HKUnit,
        type: HKQuantityTypeIdentifier,
        date: Date,
        bundleId: String
    ) async throws {
        // Skip zero values to avoid cluttering HealthKit
        guard value > 0 else { return }
        
        let quantityType = HKQuantityType(type)
        let quantity = HKQuantity(unit: unit, doubleValue: value)
        
        // Create deterministic ID based on data content to prevent duplicates
        // Same data will always generate the same sync identifier
        let syncId = "\(bundleId).\(type.rawValue).\(Int(date.timeIntervalSince1970)).\(Int(value))"
        
        let metadata: [String: Any] = [
            HKMetadataKeyExternalUUID: syncId,
            HKMetadataKeySyncIdentifier: syncId,
            HKMetadataKeySyncVersion: 1,
            "BridgeSyncSource": "GalaxyWatch"
        ]
        
        let sample = HKQuantitySample(
            type: quantityType,
            quantity: quantity,
            start: date,
            end: date,
            metadata: metadata
        )
        
        try await healthStore.save(sample)
    }
}
