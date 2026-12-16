import Foundation
import CoreLocation
import MapKit
import os.log

/// Navigation step for turn-by-turn directions
struct NavigationStep: Identifiable {
    let id = UUID()
    let direction: BleConstants.NavDirection
    let distanceMeters: Int
    let instruction: String
    let streetName: String?
    
    init(from mkStep: MKRoute.Step) {
        self.distanceMeters = Int(mkStep.distance)
        self.instruction = mkStep.instructions
        self.streetName = nil // MKRoute.Step doesn't provide street name separately
        
        // Parse direction from instructions
        let lowerInstructions = mkStep.instructions.lowercased()
        if lowerInstructions.contains("turn left") {
            self.direction = .left
        } else if lowerInstructions.contains("turn right") {
            self.direction = .right
        } else if lowerInstructions.contains("slight left") {
            self.direction = .slightLeft
        } else if lowerInstructions.contains("slight right") {
            self.direction = .slightRight
        } else if lowerInstructions.contains("sharp left") {
            self.direction = .sharpLeft
        } else if lowerInstructions.contains("sharp right") {
            self.direction = .sharpRight
        } else if lowerInstructions.contains("u-turn") {
            if lowerInstructions.contains("left") {
                self.direction = .uTurnLeft
            } else {
                self.direction = .uTurnRight
            }
        } else if lowerInstructions.contains("roundabout") || lowerInstructions.contains("rotary") {
            self.direction = .roundabout
        } else if lowerInstructions.contains("arrive") || lowerInstructions.contains("destination") {
            self.direction = .arrive
        } else {
            self.direction = .straight
        }
    }
    
    init(direction: BleConstants.NavDirection, distanceMeters: Int, instruction: String, streetName: String? = nil) {
        self.direction = direction
        self.distanceMeters = distanceMeters
        self.instruction = instruction
        self.streetName = streetName
    }
}

/// Navigation session state
struct NavigationSession {
    let sessionId: UInt32
    var steps: [NavigationStep]
    var currentStepIndex: Int
    var totalDistanceMeters: Int
    var remainingDistanceMeters: Int
    var remainingTimeSeconds: Int
    var isPaused: Bool
    var startLocation: CLLocationCoordinate2D?
    var destinationLocation: CLLocationCoordinate2D?
    var route: MKRoute?
    
    var currentStep: NavigationStep? {
        guard currentStepIndex < steps.count else { return nil }
        return steps[currentStepIndex]
    }
    
    var progressPercent: Int {
        guard totalDistanceMeters > 0 else { return 0 }
        let traveled = totalDistanceMeters - remainingDistanceMeters
        return min(100, max(0, (traveled * 100) / totalDistanceMeters))
    }
}

/// Manages turn-by-turn navigation for BridgeMaps
@MainActor
class NavigationManager: NSObject, ObservableObject {
    
    // MARK: - Constants
    
    private enum Constants {
        static let updateIntervalSeconds: TimeInterval = 3.0
        static let arrivalThresholdMeters: Int = 20
        static let stepAdvanceThresholdMeters: Double = 30.0
        static let averageSpeedKmh: Double = 40.0
        static let searchRadiusMeters: Double = 50000.0
        static let maxStepsToSend: Int = 20
        static let maxStreetNameLength: Int = 30
    }
    
    // MARK: - Published State
    
    @Published private(set) var currentSession: NavigationSession?
    @Published private(set) var isNavigating: Bool = false
    @Published private(set) var currentLocation: CLLocation?
    @Published private(set) var searchResults: [MKMapItem] = []
    @Published private(set) var errorMessage: String?
    
    // MARK: - Private Properties
    
    private let logger = Logger(subsystem: "com.bridgesync.ios", category: "Navigation")
    private let locationManager = CLLocationManager()
    private var nextSessionId: UInt32 = 1
    private var updateTimer: Timer?
    
    // MARK: - Callbacks
    
    /// Callback to send navigation update to watch
    var onNavigationUpdate: ((Data) -> Void)?
    
    // MARK: - Initialization
    
    override init() {
        super.init()
        locationManager.delegate = self
        locationManager.desiredAccuracy = kCLLocationAccuracyBestForNavigation
    }
    
    // MARK: - Public API
    
    /// Request location authorization
    func requestLocationAuthorization() {
        locationManager.requestWhenInUseAuthorization()
    }
    
    /// Search for a destination
    func searchDestination(query: String) async {
        guard !query.isEmpty else {
            searchResults = []
            return
        }
        
        logger.info("Searching for: \(query)")
        
        let request = MKLocalSearch.Request()
        request.naturalLanguageQuery = query
        
        if let location = currentLocation {
            request.region = MKCoordinateRegion(
                center: location.coordinate,
                latitudinalMeters: 50000,
                longitudinalMeters: 50000
            )
        }
        
        let search = MKLocalSearch(request: request)
        
        do {
            let response = try await search.start()
            searchResults = response.mapItems
            logger.info("Found \(self.searchResults.count) results")
        } catch {
            logger.error("Search failed: \(error.localizedDescription)")
            errorMessage = "Search failed"
            searchResults = []
        }
    }
    
    /// Clear search results
    func clearSearchResults() {
        searchResults = []
    }
    
    /// Start navigation to a destination
    func startNavigation(to destination: MKMapItem) async {
        guard let userLocation = currentLocation else {
            errorMessage = "Current location not available"
            return
        }
        
        logger.info("Starting navigation to \(destination.name ?? "destination")")
        
        // Get directions
        let request = MKDirections.Request()
        request.source = MKMapItem.forCurrentLocation()
        request.destination = destination
        request.transportType = .automobile
        request.requestsAlternateRoutes = false
        
        let directions = MKDirections(request: request)
        
        do {
            let response = try await directions.calculate()
            
            guard let route = response.routes.first else {
                errorMessage = "No route found"
                return
            }
            
            // Create navigation session
            let steps = route.steps.filter { !$0.instructions.isEmpty }.map { NavigationStep(from: $0) }
            
            let session = NavigationSession(
                sessionId: nextSessionId,
                steps: steps,
                currentStepIndex: 0,
                totalDistanceMeters: Int(route.distance),
                remainingDistanceMeters: Int(route.distance),
                remainingTimeSeconds: Int(route.expectedTravelTime),
                isPaused: false,
                startLocation: userLocation.coordinate,
                destinationLocation: destination.placemark.coordinate,
                route: route
            )
            
            nextSessionId += 1
            currentSession = session
            isNavigating = true
            errorMessage = nil
            
            // Start location updates
            locationManager.startUpdatingLocation()
            
            // Send start to watch
            sendNavigationStart(session)
            
            // Start update timer
            startUpdateTimer()
            
            logger.info("Navigation started: \(steps.count) steps, \(route.distance)m")
            
        } catch {
            logger.error("Directions failed: \(error.localizedDescription)")
            errorMessage = "Could not get directions"
        }
    }
    
    /// Pause navigation
    func pauseNavigation() {
        guard var session = currentSession, !session.isPaused else { return }
        
        logger.info("Pausing navigation")
        session.isPaused = true
        currentSession = session
        
        locationManager.stopUpdatingLocation()
        stopUpdateTimer()
    }
    
    /// Resume navigation
    func resumeNavigation() {
        guard var session = currentSession, session.isPaused else { return }
        
        logger.info("Resuming navigation")
        session.isPaused = false
        currentSession = session
        
        locationManager.startUpdatingLocation()
        startUpdateTimer()
    }
    
    /// Stop navigation
    func stopNavigation() {
        logger.info("Stopping navigation")
        
        // Send stop to watch
        sendNavigationStop()
        
        currentSession = nil
        isNavigating = false
        
        locationManager.stopUpdatingLocation()
        stopUpdateTimer()
    }
    
    // MARK: - Location Updates
    
    private func processLocationUpdate(_ location: CLLocation) {
        guard var session = currentSession, !session.isPaused else { return }
        
        // Update remaining distance and time (simplified calculation)
        if let destination = session.destinationLocation {
            let destLocation = CLLocation(latitude: destination.latitude, longitude: destination.longitude)
            session.remainingDistanceMeters = Int(location.distance(from: destLocation))
            
            // Rough time estimate at 40 km/h average
            let avgSpeedMps = 40.0 * 1000.0 / 3600.0
            session.remainingTimeSeconds = Int(Double(session.remainingDistanceMeters) / avgSpeedMps)
        }
        
        // Check if approaching next step
        updateCurrentStep(&session, location: location)
        
        // Check if arrived
        if session.remainingDistanceMeters < Constants.arrivalThresholdMeters {
            logger.info("Arrived at destination")
            stopNavigation()
            return
        }
        
        currentSession = session
    }
    
    private func updateCurrentStep(_ session: inout NavigationSession, location: CLLocation) {
        guard let route = session.route else { return }
        
        // Find the closest step based on route polyline
        // This is a simplified approach - real navigation would use more sophisticated matching
        
        let steps = route.steps
        var currentIndex = session.currentStepIndex
        
        // Check if we've passed the current step
        if currentIndex < steps.count - 1 && currentIndex < session.steps.count - 1 {
            // Calculate distance from current location to the step's end point
            // Note: MKRoute.Step.polyline can give us the end coordinate
            let currentMKStep = steps[currentIndex]
            if let stepPolyline = currentMKStep.polyline as? MKPolyline {
                let pointCount = stepPolyline.pointCount
                if pointCount > 0 {
                    let endPoint = stepPolyline.points()[pointCount - 1]
                    let endCoord = endPoint.coordinate
                    let endLocation = CLLocation(latitude: endCoord.latitude, longitude: endCoord.longitude)
                    let distanceToStepEnd = location.distance(from: endLocation)
                    
                    // If within threshold of step end, advance to next step
                    if distanceToStepEnd < Constants.stepAdvanceThresholdMeters {
                        currentIndex += 1
                        session.currentStepIndex = currentIndex
                        logger.info("Advanced to step \(currentIndex), distance to step end was \(distanceToStepEnd)m")
                    }
                }
            }
        }
    }
    
    // MARK: - Timer
    
    private func startUpdateTimer() {
        stopUpdateTimer()
        
        // Send updates at configured interval
        updateTimer = Timer.scheduledTimer(withTimeInterval: Constants.updateIntervalSeconds, repeats: true) { [weak self] _ in
            Task { @MainActor [weak self] in
                self?.sendPeriodicUpdate()
            }
        }
    }
    
    private func stopUpdateTimer() {
        updateTimer?.invalidate()
        updateTimer = nil
    }
    
    private func sendPeriodicUpdate() {
        guard let session = currentSession, !session.isPaused else { return }
        sendNavigationUpdate(session)
    }
    
    // MARK: - BLE Data Encoding
    
    private func sendNavigationStart(_ session: NavigationSession) {
        var data = Data()
        
        // Command ID
        data.append(BleConstants.CommandID.navStart.rawValue)
        
        // Session ID (4 bytes)
        data.append(contentsOf: withUnsafeBytes(of: session.sessionId.littleEndian) { Array($0) })
        
        // Total distance (4 bytes)
        let totalDist = UInt32(session.totalDistanceMeters)
        data.append(contentsOf: withUnsafeBytes(of: totalDist.littleEndian) { Array($0) })
        
        // Total time (4 bytes)
        let totalTime = UInt32(session.remainingTimeSeconds)
        data.append(contentsOf: withUnsafeBytes(of: totalTime.littleEndian) { Array($0) })
        
        // Step count (1 byte)
        data.append(UInt8(min(session.steps.count, Constants.maxStepsToSend)))
        
        // Encode first few steps (up to max)
        for step in session.steps.prefix(Constants.maxStepsToSend) {
            // Direction (1 byte)
            data.append(step.direction.rawValue)
            
            // Distance (2 bytes)
            let dist = UInt16(min(step.distanceMeters, 65535))
            data.append(contentsOf: withUnsafeBytes(of: dist.littleEndian) { Array($0) })
            
            // Street name length + name
            let streetData = (step.streetName ?? step.instruction).prefix(Constants.maxStreetNameLength).data(using: .utf8) ?? Data()
            data.append(UInt8(streetData.count))
            data.append(streetData)
        }
        
        onNavigationUpdate?(data)
        logger.debug("Sent nav start: \(data.count) bytes")
    }
    
    private func sendNavigationUpdate(_ session: NavigationSession) {
        var data = Data()
        
        // Command ID
        data.append(BleConstants.CommandID.navUpdate.rawValue)
        
        // Session ID (4 bytes)
        data.append(contentsOf: withUnsafeBytes(of: session.sessionId.littleEndian) { Array($0) })
        
        // Current step index (1 byte)
        data.append(UInt8(session.currentStepIndex))
        
        // Distance to next turn (4 bytes)
        let distToTurn = UInt32(session.currentStep?.distanceMeters ?? 0)
        data.append(contentsOf: withUnsafeBytes(of: distToTurn.littleEndian) { Array($0) })
        
        // Remaining distance (4 bytes)
        let remainDist = UInt32(session.remainingDistanceMeters)
        data.append(contentsOf: withUnsafeBytes(of: remainDist.littleEndian) { Array($0) })
        
        // Remaining time (4 bytes)
        let remainTime = UInt32(session.remainingTimeSeconds)
        data.append(contentsOf: withUnsafeBytes(of: remainTime.littleEndian) { Array($0) })
        
        // Progress percent (1 byte)
        data.append(UInt8(session.progressPercent))
        
        // Current direction (1 byte)
        data.append(session.currentStep?.direction.rawValue ?? BleConstants.NavDirection.straight.rawValue)
        
        // Street name
        let streetData = (session.currentStep?.instruction ?? "").prefix(Constants.maxStreetNameLength).data(using: .utf8) ?? Data()
        data.append(UInt8(streetData.count))
        data.append(streetData)
        
        onNavigationUpdate?(data)
    }
    
    private func sendNavigationStop() {
        var data = Data()
        data.append(BleConstants.CommandID.navStop.rawValue)
        onNavigationUpdate?(data)
    }
    
    // MARK: - Command Handling
    
    /// Handle incoming command from watch
    func handleCommand(_ data: Data) {
        guard !data.isEmpty else { return }
        
        let commandId = data[0]
        
        switch commandId {
        case BleConstants.CommandID.navPause.rawValue:
            pauseNavigation()
            
        case BleConstants.CommandID.navResume.rawValue:
            resumeNavigation()
            
        case BleConstants.CommandID.navStop.rawValue:
            stopNavigation()
            
        default:
            logger.warning("Unknown navigation command: \(commandId)")
        }
    }
}

// MARK: - CLLocationManagerDelegate

extension NavigationManager: CLLocationManagerDelegate {
    
    nonisolated func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let location = locations.last else { return }
        
        Task { @MainActor in
            currentLocation = location
            processLocationUpdate(location)
        }
    }
    
    nonisolated func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        Task { @MainActor in
            switch manager.authorizationStatus {
            case .authorizedWhenInUse, .authorizedAlways:
                manager.startUpdatingLocation()
                logger.info("Location authorized")
            case .denied, .restricted:
                errorMessage = "Location access denied"
                logger.warning("Location access denied")
            default:
                break
            }
        }
    }
    
    nonisolated func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        Task { @MainActor in
            logger.error("Location error: \(error.localizedDescription)")
        }
    }
}
