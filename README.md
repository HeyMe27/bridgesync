# BRIDGE SYNC

**iPhone ↔ Samsung Galaxy Watch 4 Classic Connectivity**

> A commercial-grade application that makes Samsung Galaxy Watch 4 Classic more useful when paired with an iPhone 13.

---

## Project Status

**Phase 1: Research Complete** ✅  
**Phase 2: Core Implementation** 🔄 In Progress

### Implementation Status

#### WearOS (Kotlin)
- ✅ Project structure and build configuration
- ✅ BLE Manager with scanning and connection
- ✅ ANCS Client (Apple Notification Center Service)
- ✅ AMS Client (Apple Media Service)
- ✅ ANCS Data Assembler for fragmented messages
- ✅ GATT Server for health data exposure
- ✅ Health Services Manager (Wear OS Health APIs)
- ✅ Foreground service for background operation
- ✅ UI: Home, Connection, Notifications, Media, Health, Settings screens
- ✅ ViewModels with Hilt DI
- ✅ Navigation system
- ✅ Watch face complications (Connection Status, Heart Rate, Steps)
- ✅ Custom BridgeSync Watch Face

#### iOS (Swift)
- ✅ Project structure (XcodeGen)
- ✅ Bluetooth Manager (CoreBluetooth)
- ✅ HealthKit Manager with write operations
- ✅ Connection state management
- ✅ UI: Home, Connection, Health Sync, Settings views
- ✅ BLE Constants and protocol definitions

---

## Documentation

| Document | Description |
|----------|-------------|
| [Phase 1 Research Report](docs/PHASE1_RESEARCH_REPORT.md) | Repository analysis, technical feasibility, and recommendations |
| [Architecture](docs/ARCHITECTURE.md) | System design, component diagrams, data flows |
| [Protocol Specification](docs/PROTOCOL_SPECIFICATION.md) | BLE communication protocol, message formats, UUIDs |
| [Feature Feasibility Matrix](docs/FEATURE_FEASIBILITY_MATRIX.md) | Feature-by-feature technical assessment |
| [Security and Privacy](docs/SECURITY_AND_PRIVACY.md) | Security architecture and privacy design |
| [POC Test Plan](docs/POC_TEST_PLAN.md) | Proof of concept validation tests |
| [Risks and Mitigations](docs/RISKS_AND_MITIGATIONS.md) | Risk assessment and contingency plans |

---

## Project Structure

```
bridge-sync/
├── docs/                           # Documentation
│   ├── PHASE1_RESEARCH_REPORT.md
│   ├── ARCHITECTURE.md
│   ├── PROTOCOL_SPECIFICATION.md
│   ├── FEATURE_FEASIBILITY_MATRIX.md
│   ├── SECURITY_AND_PRIVACY.md
│   ├── POC_TEST_PLAN.md
│   ├── RISKS_AND_MITIGATIONS.md
│   ├── WATCH_FACES_GUIDE.md
│   └── ui-mockups/                 # HTML UI mockups
│       ├── wearos-mockup.html
│       └── ios-mockup.html
│
├── bridgesync-wearos/              # Wear OS Application (Kotlin)
│   ├── app/
│   │   └── src/
│   │       ├── main/
│   │       │   ├── java/com/bridgesync/watch/
│   │       │   │   ├── presentation/   # UI (Compose)
│   │       │   │   ├── domain/         # Business logic
│   │       │   │   ├── data/           # Data layer
│   │       │   │   ├── service/        # Background services
│   │       │   │   ├── complication/   # Watch face complications
│   │       │   │   └── di/             # Dependency injection
│   │       │   └── res/
│   │       └── test/
│   └── shared/                     # Shared protocol code
│       └── protocol/
│
├── bridgesync-watchface/           # Custom BridgeSync Watch Face
│   └── watchface/
│       └── src/main/
│           ├── java/com/bridgesync/watchface/
│           └── res/
│
├── BridgeSynciOS/                  # iOS Application (Swift)
│   ├── BridgeSync/
│   │   ├── App/
│   │   ├── Presentation/           # UI (SwiftUI)
│   │   ├── Domain/                 # Business logic
│   │   ├── Data/                   # Data layer
│   │   ├── Resources/
│   │   └── Supporting/
│   ├── BridgeSyncTests/
│   └── BridgeSyncUITests/
│
└── README.md
```

---

## Planned Features

### Core (MVP)
- [x] Architecture designed
- [x] BLE connection and pairing
- [x] Connection status display
- [x] Auto-reconnection

### Health Sync
- [x] Steps
- [x] Heart rate (live)
- [x] Active calories
- [x] Distance
- [x] Floors climbed

### Notifications (via ANCS)
- [x] Receive iPhone notifications
- [x] Display notification content
- [x] Dismiss notifications
- [ ] Notification filtering (UI pending)

### Media Control (via AMS)
- [x] Now Playing display
- [x] Play/Pause/Skip controls

### Utilities
- [x] Find Watch
- [ ] Find Phone (backend ready)
- [ ] Phone battery display

---

## Technology Stack

### Watch (Wear OS)
- Kotlin 1.9+
- Jetpack Compose for Wear OS
- Wear OS Health Services
- Android Bluetooth APIs
- Hilt (DI)
- Room (Database)

### iPhone (iOS)
- Swift 5.9+
- SwiftUI
- CoreBluetooth
- HealthKit
- Observation framework

---

## Requirements

### Development
- Mac with Xcode 15+ (for iOS)
- Android Studio (latest) (for Wear OS)
- Samsung Galaxy Watch 4 or newer
- iPhone 13 or newer (iOS 16+)
- Apple Developer account (free for testing, $99/year for distribution)

### Runtime
- Galaxy Watch 4 Classic (Wear OS 4+)
- iPhone 13 (iOS 16+)
- Bluetooth enabled on both devices

---

## Getting Started

### Prerequisites

1. Review all documentation in the `docs/` folder
2. Approve the architecture before proceeding
3. Set up development environment:
   - Install Android Studio
   - Install Xcode (macOS)
   - Enable Developer Mode on Galaxy Watch
   - Connect watch via ADB

### Build Instructions

*Implementation not yet started. Build instructions will be added after Phase 3.*

---

## Architecture Decision

The recommended approach is a **hybrid BLE architecture**:

1. **Watch as BLE Central** - Connects to iPhone's ANCS/AMS services for notifications and media
2. **Watch as GATT Server** - Exposes custom service for health data; iPhone connects as central
3. **Native iOS companion app** - Handles HealthKit integration and user settings

This approach:
- Uses Apple's official ANCS/AMS protocols
- Avoids third-party iOS app dependencies
- Keeps all data local (no cloud backend)
- Has been validated by similar open-source projects

---

## Key Risks

| Risk | Level | Mitigation |
|------|-------|------------|
| BLE bonding issues | Critical | POC validation first |
| iOS background limitations | High | Design for foreground-first |
| 7-day provisioning expiry | High | Document clearly, recommend AltStore |
| App Store rejection | Medium | Follow guidelines strictly |

See [Risks and Mitigations](docs/RISKS_AND_MITIGATIONS.md) for full analysis.

---

## Next Steps

1. **Review Phase 1 deliverables** - All documents in `docs/`
2. **Approve architecture** - Confirm approach before implementation
3. **Begin Phase 2** - Protocol implementation and POC development
4. **Execute POC tests** - Validate technical feasibility
5. **Phase 3+** - Full implementation based on POC results

---

## License

*License to be determined*

---

## Acknowledgments

Research informed by:
- [galaxy-health-bridge](https://github.com/piyush140104/galaxy-health-bridge) (MIT License)
- [GooglePixelWatch-for-iPhone](https://github.com/toastmod/GooglePixelWatch-for-iPhone)
- [iOS-Wear-Connect](https://github.com/Franco7Scala/iOS-Wear-Connect)
- Apple ANCS/AMS specifications
- Android/Wear OS documentation
