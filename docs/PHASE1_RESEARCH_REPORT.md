# BRIDGE SYNC - Phase 1: Research Report

**Project:** iPhone ↔ Samsung Galaxy Watch 4 Classic Connectivity Application  
**Date:** November 3, 2026  
**Status:** Research Complete - Awaiting Architecture Approval

---

## 1. REPOSITORY ANALYSIS

### 1.1 Repositories Successfully Accessed

#### A. piyush140104/galaxy-health-bridge ✅ (FOUND - One of the originally specified repos)

| Attribute | Value |
|-----------|-------|
| **License** | MIT |
| **Languages** | Kotlin (Wear OS), Swift (iOS) |
| **Architecture** | BLE GATT Server on Watch → CoreBluetooth Client on iPhone |
| **Features Implemented** | Steps, Active Calories, Distance, Heart Rate (live), Floors Climbed |
| **Planned Features** | Sleep stages, SpO2, Workouts |
| **Build Status** | Documented with Gradle (watch) and XcodeGen (iOS) |
| **Physical Device Testing** | Yes - Verified on iPhone 14 + Galaxy Watch 4 |
| **Backend Required** | No - Direct BLE, no cloud |
| **Commercial Reuse** | ✅ Permitted under MIT License |

**Key Strengths:**
- Exactly targets Galaxy Watch 4 + iPhone combination
- Uses Wear OS Health Services API correctly
- Clean architecture with documented protocol
- MIT license allows commercial use
- Has working unit tests for BLE protocol parser

**Limitations:**
- iOS app requires reinstallation every 7 days (free Apple Developer account)
- No notification support (health-only focus)
- Requires app to be open on iPhone for sync
- No background sync yet

**Reusable Components:**
- BLE GATT service architecture
- Health data serialization format
- HealthKit integration patterns
- Wear OS Health Services integration

---

#### B. neeldedkawala/SyncWear ✅

| Attribute | Value |
|-----------|-------|
| **License** | Not specified in README (requires verification) |
| **Languages** | Kotlin (Wear OS), Java |
| **Architecture** | BLE ANCS + HFP + Local HTTP Server |
| **Features Implemented** | Notifications, Calls, Image Transfer, Contact Sync |
| **Build Status** | Published on Google Play Store |
| **Physical Device Testing** | Yes - 50+ users |
| **Backend Required** | Local HTTP server (runs on phone) |
| **Commercial Reuse** | ⚠️ Unknown - No license file visible |

**Key Strengths:**
- Uses official Apple ANCS for notifications (correct approach)
- HFP for call handling
- Active development and real user base
- Play Store published

**Limitations:**
- No visible open-source license
- Requires local HTTP server (unusual architecture)
- iOS source not visible
- Cannot reuse code without license clarification

---

#### C. Franco7Scala/iOS-Wear-Connect (GuiyeC fork) ✅

| Attribute | Value |
|-----------|-------|
| **License** | Not explicitly stated (check repo) |
| **Languages** | Java (Android Wear) |
| **Architecture** | BLE ANCS + AMS + Battery Service |
| **Features Implemented** | Notifications, Music Control, Battery, Call Control |
| **Build Status** | Published on Play Store, APKs available |
| **Physical Device Testing** | Yes - Multiple devices tested (12hr tests) |
| **Backend Required** | No |
| **Commercial Reuse** | ⚠️ Requires license verification |

**Key Strengths:**
- Mature implementation of ANCS and AMS
- Well-documented device compatibility matrix
- Uses LightBlue/BLE Utility on iOS (no iOS app needed)
- Reconnection handling implemented
- Do Not Disturb mode support

**Limitations:**
- Requires third-party iOS app (LightBlue) for peripheral mode
- Older codebase (Java, not Kotlin)
- Moto 360 compatibility issues noted
- No native iOS companion app

**Critical Insight:** This project works by having the iOS device run a BLE peripheral via a third-party utility (LightBlue). The watch acts as the BLE central and connects to discover ANCS/AMS services that iOS exposes automatically when a BLE bond is established.

---

#### D. shiitakeo/android_wear_for_ios ✅

| Attribute | Value |
|-----------|-------|
| **License** | Not specified |
| **Languages** | Java (Android Wear) |
| **Architecture** | BLE ANCS + AMS |
| **Features Implemented** | Notifications, Music Control, Call Control, Time Sync |
| **Build Status** | Play Store versions available (free + donation) |
| **Physical Device Testing** | Yes - Extensive compatibility matrix |
| **Commercial Reuse** | ⚠️ Unknown license |

**Key Strengths:**
- Original inspiration for multiple forks
- Time sync feature (requires root)
- Proven approach using ANCS/AMS

**Limitations:**
- Requires BLE Utility on iPhone
- Older codebase
- Root required for some features

---

#### E. toastmod/GooglePixelWatch-for-iPhone ✅

| Attribute | Value |
|-----------|-------|
| **License** | Not specified |
| **Languages** | Kotlin (Wear OS), Jetpack Compose |
| **Architecture** | BLE ANCS + AMS |
| **Features Implemented** | Notifications, Now Playing/Media Controls |
| **Build Status** | Working on Pixel Watch 2 |
| **Physical Device Testing** | Yes - Real Pixel Watch 2 + iPhone |
| **Commercial Reuse** | ⚠️ Unknown license |

**Key Strengths:**
- Modern Kotlin + Compose codebase
- Handles AMS quirks (self-healing track metadata)
- Marquee text implementation
- Verified working on Pixel Watch 2

**Limitations:**
- Pixel Watch specific
- No license file
- Requires prior Android pairing for initial setup

---

#### F. orienlabs/bridge_app ✅

| Attribute | Value |
|-----------|-------|
| **License** | Not specified in README |
| **Languages** | Not visible (closed source?) |
| **Architecture** | BLE-based, iOS 15+ required |
| **Features Implemented** | Notifications, Health Sync, Media Controls, Contacts, Camera Remote, Find Device |
| **Build Status** | TestFlight/Production |
| **Physical Device Testing** | Yes |
| **Commercial Reuse** | ❌ Appears to be commercial product |

**Key Strengths:**
- Full feature set
- Background service mode
- End-to-end encryption claimed
- Internet sharing feature

**Limitations:**
- Closed source commercial product
- Cannot reuse code
- Serves as competitive analysis only

---

### 1.2 Repositories Successfully Located After URL Correction

| Repository | Status |
|------------|--------|
| `k97/WearBridge` | ✅ **FOUND** - MIT Licensed (see Section 7 for details) |
| `CeuTryharder/GalaxyBridge` | ✅ **FOUND** - Apache-2.0 Licensed (see Section 7 for details) |
| `hnkabraham/wear-ios-bridge` | ❌ Does not exist or is private |
| `XmenS/galaxy-watch-iphone-bridge` | ❌ Does not exist or is private |

**Note:** The user provided correct URLs for WearBridge and GalaxyBridge, which were successfully accessed. See Section 7 for the critical findings from these repositories.

---

## 2. TECHNICAL FEASIBILITY ANALYSIS

### 2.1 Communication Mechanisms Evaluated

#### Mechanism A: Custom BLE Protocol (Watch App ↔ iPhone App)

| Aspect | Assessment |
|--------|------------|
| **Feasibility** | ✅ Fully Implementable |
| **iOS Support** | CoreBluetooth as Central or Peripheral |
| **Watch Support** | Android BluetoothGattServer/BluetoothGatt |
| **Limitations** | MTU negotiation required, iOS background limitations |
| **Use Case** | Health data sync, custom application messages |

**How it works:**
- Watch runs a BLE GATT Server exposing custom services/characteristics
- iPhone runs as BLE Central, connects and reads/subscribes
- Bidirectional communication via characteristic writes and notifications

---

#### Mechanism B: Apple ANCS (Watch as BLE Central)

| Aspect | Assessment |
|--------|------------|
| **Feasibility** | ✅ Implementable with Known Limitations |
| **iOS Support** | Automatic - iOS exposes ANCS when bonded |
| **Watch Support** | BLE Central discovers and subscribes to ANCS |
| **Limitations** | Requires iOS Bluetooth pairing/bonding |
| **Use Case** | iPhone notification delivery to watch |

**ANCS UUIDs (Apple-defined, must not be changed):**
```
Service UUID: 7905F431-B5CE-4E99-A40F-4B1E122D00D0
Notification Source: 9FBF120D-6301-42D9-8C58-25E699A21DBD
Control Point: 69D1D8F3-45E1-49A8-9821-9BBDFDAAD9D9
Data Source: 22EAC6E9-24D6-4BB5-BE44-B36ACE7C7BFB
```

**Critical Requirements:**
1. Watch must initiate BLE bonding with iPhone
2. User must accept "Share Notifications" prompt on iPhone
3. Watch subscribes to Notification Source characteristic
4. Watch can request notification details via Control Point → Data Source

---

#### Mechanism C: Apple AMS (Media Control)

| Aspect | Assessment |
|--------|------------|
| **Feasibility** | ✅ Implementable |
| **iOS Support** | Automatic - iOS exposes AMS when bonded |
| **Watch Support** | BLE Central subscribes to AMS characteristics |
| **Limitations** | Known quirks with track metadata on reconnect |
| **Use Case** | Media playback control, Now Playing info |

**AMS UUIDs (Apple-defined):**
```
Service UUID: 89D3502B-0F36-433A-8EF4-C502AD55F8DC
Remote Command: 9B3C81D8-57B1-4A8A-B8DF-0E56F7CA51C2
Entity Update: 2F7CABCE-808D-411F-9A0C-BB92BA96C102
Entity Attribute: C6B2F38C-23AB-46D8-A6AB-A3A870BBD5D7
```

---

#### Mechanism D: Health Data Synchronization

| Aspect | Assessment |
|--------|------------|
| **Feasibility** | ✅ Implementable |
| **Watch Side** | Wear OS Health Services API |
| **iPhone Side** | HealthKit |
| **Transport** | Custom BLE GATT (not ANCS/AMS) |
| **Limitations** | HealthKit requires iOS app to be active |

**Wear OS Health Services Capabilities (Galaxy Watch 4+):**
- Steps, Distance, Calories, Floors
- Heart Rate (live streaming via MeasureClient)
- SpO2 (requires Samsung Health Sensor SDK)
- Sleep (limited API access)

**HealthKit Write Requirements:**
- App must request write permission per data type
- User must grant permission in Health app
- Data appears with app's source identifier

---

#### Mechanism E: Battery Service (BAS)

| Aspect | Assessment |
|--------|------------|
| **Feasibility** | ✅ Implementable |
| **Standard** | Bluetooth SIG Battery Service |
| **Use Case** | Show iPhone battery on watch |

---

### 2.2 Feature Feasibility Matrix

| Feature | Classification | Notes |
|---------|---------------|-------|
| **BLE Connection** | ✅ Public APIs | CoreBluetooth + Android BLE |
| **Notification Delivery** | ✅ Public APIs | Via ANCS, requires bonding |
| **Notification Actions** | ⚠️ Limited | ANCS positive/negative actions only |
| **Rich Notification Reply** | ❌ Not Feasible | No keyboard input via ANCS |
| **Media Now Playing** | ✅ Public APIs | Via AMS |
| **Media Play/Pause/Skip** | ✅ Public APIs | AMS Remote Command |
| **Media Volume Control** | ⚠️ Limited | AMS supports, but iOS behavior varies |
| **Phone Battery Display** | ✅ Public APIs | Bluetooth Battery Service |
| **Health: Steps** | ✅ Public APIs | Health Services → HealthKit |
| **Health: Heart Rate** | ✅ Public APIs | MeasureClient → HealthKit |
| **Health: Calories** | ✅ Public APIs | Health Services → HealthKit |
| **Health: Distance** | ✅ Public APIs | Health Services → HealthKit |
| **Health: Floors** | ✅ Public APIs | Health Services → HealthKit |
| **Health: SpO2** | ⚠️ Samsung SDK | Requires Samsung Health Sensor SDK |
| **Health: ECG** | ❌ Not Feasible | Samsung Health Monitor only |
| **Health: Blood Pressure** | ❌ Not Feasible | Samsung Health Monitor only |
| **Health: Sleep** | ⚠️ Limited | Basic stages via Health Services |
| **Call Notification** | ✅ Public APIs | Via ANCS category |
| **Call Accept/Reject** | ⚠️ Limited | HFP profile, complex |
| **Call Audio on Watch** | ❌ Not Feasible | Requires HFP audio routing |
| **Contact Sync** | ⚠️ Experimental | Local HTTP server approach |
| **Find My Phone** | ✅ Implementable | Custom BLE message → iOS notification |
| **Find My Watch** | ✅ Implementable | iOS command → Watch vibration |
| **Camera Remote** | ⚠️ iOS App Required | Needs custom iOS camera capture |
| **SMS/iMessage Read** | ✅ Via ANCS | Content in notification |
| **SMS/iMessage Reply** | ❌ Not Feasible | No API access |
| **Background Sync (iOS)** | ⚠️ Limited | CoreBluetooth background mode |

---

### 2.3 iOS Background Execution Constraints

**CoreBluetooth Background Modes:**
```xml
<key>UIBackgroundModes</key>
<array>
    <string>bluetooth-central</string>
    <string>bluetooth-peripheral</string>
</array>
```

**Behavior:**
- iOS will wake app when BLE events occur (connection, characteristic update)
- Scanning in background is deprioritized
- App must handle state restoration
- Cannot advertise custom services in background (system throttles)

**Practical Impact:**
- Health sync works best when app is foregrounded
- ANCS/AMS continues working (watch is central, iPhone is automatic)
- Custom protocol messages may be delayed in background

---

### 2.4 App Store / Play Store Requirements

**Google Play (Wear OS):**
- Target API 34+ (Android 14) as of August 2025
- Must declare `android.hardware.type.watch` feature
- Standalone apps must function without phone dependency
- Health permissions require runtime requests + Play Console declaration

**Apple App Store:**
- Must use CoreBluetooth correctly (not fake BLE usage)
- HealthKit requires entitlement and privacy descriptions
- Bluetooth usage description required
- Apps rejected if background modes unused or misused

---

## 3. ARCHITECTURE RECOMMENDATION

### 3.1 Selected Approach

Based on the research, I recommend a **hybrid architecture** that combines:

1. **Watch as BLE Central** for ANCS/AMS (notifications + media)
2. **Watch as GATT Server** for health data (iPhone connects to pull)
3. **Native iOS companion app** for HealthKit integration

This approach is validated by:
- `galaxy-health-bridge` (health sync pattern)
- `GooglePixelWatch-for-iPhone` (ANCS/AMS pattern)
- `iOS-Wear-Connect` (overall ANCS architecture)

### 3.2 Why Not Other Approaches

| Alternative | Reason Rejected |
|-------------|-----------------|
| BLE Utility dependency | Poor UX, requires third-party app |
| Cloud backend | Privacy concerns, unnecessary complexity |
| Local HTTP server | Unusual, unreliable, battery drain |
| Watch as peripheral only | Cannot initiate ANCS subscription |

### 3.3 Dual-Role BLE Architecture

The Galaxy Watch 4 must operate as **both**:

**BLE Central Role:**
- Scans for and bonds with iPhone
- Discovers ANCS service → Subscribes for notifications
- Discovers AMS service → Subscribes for media state
- Discovers BAS service → Reads iPhone battery

**BLE Peripheral Role (GATT Server):**
- Advertises custom health sync service
- Exposes characteristics for health data
- iPhone's CoreBluetooth connects as central
- iPhone reads/subscribes to health metrics

This dual-role operation is supported on Galaxy Watch 4 (Bluetooth 5.0).

---

## 4. RISKS AND BLOCKERS

### 4.1 High-Risk Items

| Risk | Impact | Mitigation |
|------|--------|------------|
| iOS BLE bonding failures | Cannot use ANCS/AMS | Implement robust pairing UX, retry logic |
| iOS background termination | Sync stops unexpectedly | Use state restoration, educate users |
| Apple App Store rejection | Cannot distribute iOS app | Follow guidelines strictly, no fake features |
| Samsung Health Sensor SDK access | Cannot read SpO2/advanced metrics | Apply for SDK access, fallback to basic metrics |
| iOS 7-day provisioning | Free developer certificate expires | Document, recommend $99/year program |

### 4.2 Technical Unknowns Requiring Experimentation

1. **ANCS bonding flow on Galaxy Watch 4** - Need to verify exact pairing sequence
2. **AMS metadata refresh bug** - Confirm workaround works on GW4
3. **Dual BLE role stability** - Test central + peripheral simultaneously
4. **Health Services battery impact** - Measure real-world drain
5. **iOS background health sync reliability** - Long-duration testing needed

---

## 5. LICENSE ASSESSMENT SUMMARY (UPDATED)

| Repository | License | Commercial Use | Priority |
|------------|---------|----------------|----------|
| **k97/WearBridge** | MIT | ✅ Yes | ⭐ HIGHEST |
| **CeuTryharder/GalaxyBridge** | Apache-2.0 | ✅ Yes | HIGH |
| **piyush140104/galaxy-health-bridge** | MIT | ✅ Yes | HIGH |
| SyncWear | Unknown | ⚠️ Contact author | Low |
| iOS-Wear-Connect | Unknown | ⚠️ Contact author | Low |
| android_wear_for_ios | Unknown | ⚠️ Contact author | Low |
| GooglePixelWatch-for-iPhone | Unknown | ⚠️ Contact author | Medium (study) |
| bridge_app | Commercial | ❌ No | Reference only |

**Updated Recommendation:** 

The discovery of k97/WearBridge (MIT licensed) is a **game-changer**. We can now:

1. **Directly reuse** the complete ANCS implementation from WearBridge
2. **Directly reuse** the iOS companion app architecture from WearBridge
3. **Directly reuse** the health sync implementation from galaxy-health-bridge
4. **Reference** GalaxyBridge for CoreBluetooth patterns

This significantly reduces development time and risk compared to writing clean-room implementations.

---

## 6. RECOMMENDED IMPLEMENTATION ORDER

1. **Wear OS app first** - Establish BLE infrastructure
2. **iOS app second** - Connect to working watch implementation
3. **Health sync third** - After connection proven
4. **ANCS notifications fourth** - After bonding works
5. **AMS media fifth** - After ANCS stable

This order allows validation at each step with physical devices.

---

---

## 7. UPDATED REPOSITORY FINDINGS

### ⭐ MAJOR UPDATE: User-Provided Repositories Successfully Analyzed

After user correction with exact URLs, the following critical repositories were found and analyzed:

### Repository Mapping (CORRECTED)

| Originally Specified | Actual Repository Found | Status |
|---------------------|------------------------|--------|
| WearBridge | **k97/WearBridge** ✅ | FOUND - MIT Licensed |
| GalaxyBridge | **CeuTryharder/GalaxyBridge** ✅ | FOUND - Apache-2.0 |
| Galaxy Health Bridge | **piyush140104/galaxy-health-bridge** ✅ | FOUND - MIT Licensed |

---

### ⭐⭐⭐ GAME CHANGER: k97/WearBridge (MIT Licensed)

This repository is **significantly more valuable** than initially expected. It provides:

| Feature | Status | Notes |
|---------|--------|-------|
| **Complete ANCS Implementation** | ✅ Working | Full protocol in AncsService.kt (37KB) |
| **75+ App Icon Mappings** | ✅ Complete | Popular iOS apps mapped |
| **Incoming Call Overlay** | ✅ Working | Android Telecom framework |
| **WhatsApp/FaceTime Detection** | ✅ Working | VoIP call handling |
| **Auto-Reconnection** | ✅ Working | Exponential backoff |
| **iOS Companion App** | ✅ Complete | Swift + CoreBluetooth |
| **Boot Persistence** | ✅ Working | Survives device restart |
| **Physical Device Testing** | ✅ Verified | Pixel Watch 2 + Samsung Galaxy Watch |

**Key Code Patterns Extracted:**

1. **ANCS UUIDs (Apple-defined)**
```kotlin
ANCS_SERVICE_UUID:       7905F431-B5CE-4E99-A40F-4B1E122D00D0
NOTIFICATION_SOURCE:     9FBF120D-6301-42D9-8C58-25E699A21DBD
CONTROL_POINT:           69D1D8F3-45E1-49A8-9821-9BBDFDAAD9D9
DATA_SOURCE:             22EAC6E9-24D6-4BB5-BE44-B36ACE7C7BFB
```

2. **Custom Companion UUIDs**
```kotlin
COMPANION_SERVICE_UUID:  A0E3D5B1-4C6F-4E8A-9B2D-7F1E3A5C8D0B
QUICK_REPLY_CHAR:        A0E3D5B3-4C6F-4E8A-9B2D-7F1E3A5C8D0B
CALL_STATE_CHAR:         A0E3D5B4-4C6F-4E8A-9B2D-7F1E3A5C8D0B
```

3. **Notification Deduplication Pattern (60-sec grace period)**
4. **Data Source Fragment Assembler (for ANCS attribute fetching)**
5. **Exponential Backoff Reconnection**

---

### CeuTryharder/GalaxyBridge (Apache-2.0 Licensed)

**Purpose:** iOS-side BLE research and diagnostic tooling

| Feature | Status |
|---------|--------|
| Swift package structure | ✅ Complete |
| Core Bluetooth scanning | ✅ Complete |
| Connection lifecycle | ✅ Complete |
| GATT discovery | ✅ Complete |
| SwiftUI diagnostics | ✅ Complete |
| Physical iPhone testing | ❌ NOT YET |
| Watch pairing | ❌ NOT YET |
| Notification sync | ❌ NOT YET |
| Health sync | ❌ NOT YET |

**⚠️ CRITICAL LIMITATION:**
> "GalaxyBridge does not yet pair or synchronize a Galaxy Watch Ultra."

**Use for:** CoreBluetooth patterns, diagnostic UI, GATT discovery approach

---

### piyush140104/galaxy-health-bridge (MIT Licensed)

**Status:** Previously analyzed, still valid. Best for health sync.

**BLE Protocol:**
```
Service: E2A00001-1234-5678-9ABC-DEF012345678
  REQUEST: E2A00002-... (write cursor)
  STREAM:  E2A00003-... (notify data)
  STATUS:  E2A00004-... (read status)
```

**Wire Format:**
```json
{"uid":"...", "t":"hr|steps|cal|dist", "v":72.0, "u":"bpm", "s":1730620800000, "e":1730620801000}
```

---

### Updated Recommendation

| Component | Source Repository | License | Approach |
|-----------|-------------------|---------|----------|
| ANCS Notifications | k97/WearBridge | MIT | ✅ Direct code reuse |
| iOS Companion App | k97/WearBridge | MIT | ✅ Direct code reuse |
| Health Sync | galaxy-health-bridge | MIT | ✅ Direct code reuse |
| CoreBluetooth Patterns | GalaxyBridge | Apache-2.0 | ✅ Pattern reference |
| AMS Media Control | (None with license) | - | 📝 Clean-room implementation |

### Implementation Confidence

With WearBridge discovered, implementation confidence has **significantly increased**:

| Feature | Before | After | Reason |
|---------|--------|-------|--------|
| ANCS Notifications | 60% | **95%** | Production-tested code available |
| iOS Companion | 50% | **85%** | Working Swift implementation |
| Auto-Reconnect | 40% | **95%** | Proven exponential backoff |
| Call Handling | 30% | **70%** | WearBridge has working overlay |
| Health Sync | 85% | 90% | Already had galaxy-health-bridge |

---

**END OF PHASE 1 RESEARCH REPORT**

**Next Step:** Review and approve this research before proceeding to Phase 2 (Architecture and Protocol Specification).
