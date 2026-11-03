# BRIDGE SYNC - Protocol Specification v1.0

**Version:** 1.0.0  
**Status:** Draft - Awaiting Approval  
**Date:** November 3, 2026

---

## 1. OVERVIEW

This document defines the communication protocol between:
- **BridgeSync Watch App** (Samsung Galaxy Watch 4 Classic, Wear OS)
- **BridgeSync iOS App** (iPhone 13, iOS)

The protocol operates over Bluetooth Low Energy (BLE) using two separate communication paths:

1. **Apple Services Path** (Watch as Central)
   - ANCS for notifications
   - AMS for media control
   - BAS for battery status

2. **Custom BridgeSync Path** (Watch as Peripheral/GATT Server)
   - Health data synchronization
   - Connection state management
   - Feature negotiation
   - Find device commands

---

## 2. UUID REGISTRY

### 2.1 Apple-Defined UUIDs (DO NOT MODIFY)

**Apple Notification Center Service (ANCS):**
```
Service:             7905F431-B5CE-4E99-A40F-4B1E122D00D0
Notification Source: 9FBF120D-6301-42D9-8C58-25E699A21DBD
Control Point:       69D1D8F3-45E1-49A8-9821-9BBDFDAAD9D9
Data Source:         22EAC6E9-24D6-4BB5-BE44-B36ACE7C7BFB
```

**Apple Media Service (AMS):**
```
Service:          89D3502B-0F36-433A-8EF4-C502AD55F8DC
Remote Command:   9B3C81D8-57B1-4A8A-B8DF-0E56F7CA51C2
Entity Update:    2F7CABCE-808D-411F-9A0C-BB92BA96C102
Entity Attribute: C6B2F38C-23AB-46D8-A6AB-A3A870BBD5D7
```

**Bluetooth Battery Service (BAS):**
```
Service:       0000180F-0000-1000-8000-00805F9B34FB
Battery Level: 00002A19-0000-1000-8000-00805F9B34FB
```

### 2.2 BridgeSync Custom UUIDs

**BridgeSync Service:**
```
Service:              B5E30001-7F1A-4D9C-B8E2-3A6F8C124D70

// Connection & Protocol
Protocol Version:     B5E30002-7F1A-4D9C-B8E2-3A6F8C124D70  [Read]
Connection State:     B5E30003-7F1A-4D9C-B8E2-3A6F8C124D70  [Read, Notify]
Supported Features:   B5E30004-7F1A-4D9C-B8E2-3A6F8C124D70  [Read]
Command:              B5E30005-7F1A-4D9C-B8E2-3A6F8C124D70  [Write]
Response:             B5E30006-7F1A-4D9C-B8E2-3A6F8C124D70  [Notify]

// Health Data
Health Snapshot:      B5E30010-7F1A-4D9C-B8E2-3A6F8C124D70  [Read, Notify]
Heart Rate Live:      B5E30011-7F1A-4D9C-B8E2-3A6F8C124D70  [Notify]
Sync Cursor:          B5E30012-7F1A-4D9C-B8E2-3A6F8C124D70  [Read, Write]

// Utility
Find Device:          B5E30020-7F1A-4D9C-B8E2-3A6F8C124D70  [Write, Notify]
```

### 2.3 Companion Service UUIDs (from WearBridge - MIT Licensed)

**Companion Service (for iOS app features):**
```
// Reference: k97/WearBridge (MIT License)
Service:              A0E3D5B1-4C6F-4E8A-9B2D-7F1E3A5C8D0B

// Characteristics
Quick Reply:          A0E3D5B3-4C6F-4E8A-9B2D-7F1E3A5C8D0B  [Write]
Call State:           A0E3D5B4-4C6F-4E8A-9B2D-7F1E3A5C8D0B  [Notify]
```

**NOTE:** These UUIDs are from k97/WearBridge and can be used for extended companion app features like call state synchronization.

### 2.4 Health Sync Service UUIDs (from galaxy-health-bridge - MIT Licensed)

**Alternative Health Sync Service:**
```
// Reference: piyush140104/galaxy-health-bridge (MIT License)
Service:              E2A00001-1234-5678-9ABC-DEF012345678

// Characteristics
Request:              E2A00002-1234-5678-9ABC-DEF012345678  [Write w/o Response]
Stream:               E2A00003-1234-5678-9ABC-DEF012345678  [Notify]
Status:               E2A00004-1234-5678-9ABC-DEF012345678  [Read, Notify]
```

**NOTE:** This is an alternative health sync protocol from galaxy-health-bridge. BridgeSync uses its own UUIDs (Section 2.2) but this format can be referenced.

---

## 3. PROTOCOL VERSION NEGOTIATION

### 3.1 Version Format

Protocol version is encoded as 3 bytes: `[MAJOR].[MINOR].[PATCH]`

```
Version 1.0.0 = 0x01 0x00 0x00
```

### 3.2 Compatibility Rules

| Watch Version | iPhone Version | Behavior |
|---------------|----------------|----------|
| 1.x.x | 1.x.x | Compatible |
| 2.x.x | 1.x.x | Watch downgrades to v1 features |
| 1.x.x | 2.x.x | iPhone uses v1 features only |
| Different major | Different major | Graceful feature degradation |

### 3.3 Negotiation Sequence

```
1. iPhone connects to Watch GATT Server
2. iPhone reads Protocol Version characteristic
3. iPhone determines compatible feature set
4. iPhone reads Supported Features characteristic
5. Connection proceeds with agreed features
```

---

## 4. FEATURE FLAGS

### 4.1 Supported Features Bitmask

The `Supported Features` characteristic returns a 4-byte bitmask:

```
Bit 0:  Health Sync - Steps
Bit 1:  Health Sync - Heart Rate
Bit 2:  Health Sync - Calories
Bit 3:  Health Sync - Distance
Bit 4:  Health Sync - Floors
Bit 5:  Health Sync - SpO2
Bit 6:  Health Sync - Sleep
Bit 7:  Live Heart Rate Streaming
Bit 8:  Find Watch
Bit 9:  Find Phone
Bit 10: ANCS Enabled
Bit 11: AMS Enabled
Bit 12-31: Reserved (must be 0)
```

### 4.2 Example

Watch supporting steps, heart rate, calories, distance, live HR, and find features:
```
Features = 0x000003AF
Binary:    0000 0000 0000 0000 0000 0011 1010 1111
```

---

## 5. CONNECTION STATE MACHINE

### 5.1 States

```
┌─────────────────────────────────────────────────────────────────┐
│                                                                 │
│    ┌──────────┐         ┌───────────┐        ┌──────────┐      │
│    │ADVERTISING├────────►│ CONNECTING├────────►│ BONDING  │      │
│    └──────────┘         └───────────┘        └────┬─────┘      │
│         ▲                                         │             │
│         │                                         ▼             │
│    ┌────┴─────┐         ┌───────────┐        ┌──────────┐      │
│    │DISCONNECTED◄────────┤ CONNECTED ◄────────┤ BONDED   │      │
│    └──────────┘         └───────────┘        └──────────┘      │
│                              │                                  │
│                              ▼                                  │
│                         ┌───────────┐                          │
│                         │   READY   │                          │
│                         └───────────┘                          │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

### 5.2 State Encoding

| State | Value | Description |
|-------|-------|-------------|
| ADVERTISING | 0x01 | Watch advertising, waiting for connection |
| CONNECTING | 0x02 | BLE connection in progress |
| BONDING | 0x03 | Pairing/bonding in progress |
| BONDED | 0x04 | Bonding complete, services not discovered |
| CONNECTED | 0x05 | Services discovered, ready for data |
| READY | 0x06 | All initialization complete |
| DISCONNECTED | 0x00 | No connection |

### 5.3 Connection State Characteristic

Format: `[State:1][Timestamp:4][Error:1]`

- State: Current state code
- Timestamp: Unix timestamp (seconds, little-endian)
- Error: Last error code (0x00 = no error)

---

## 6. HEALTH DATA PROTOCOL

### 6.1 Health Snapshot Format

The `Health Snapshot` characteristic contains aggregated daily totals:

```
Offset  Size  Field               Type
------  ----  ------------------  -----------
0       4     Timestamp           uint32 (Unix seconds, LE)
4       4     Steps               uint32 (LE)
8       4     Distance            uint32 (meters, LE)
12      4     Calories            uint32 (kcal, LE)
16      2     Floors              uint16 (LE)
18      1     Last Heart Rate     uint8 (bpm, 0 if unavailable)
19      1     SpO2                uint8 (%, 0 if unavailable)
20      1     Flags               uint8 (validity flags)
------  ----
Total: 21 bytes
```

**Flags Byte:**
```
Bit 0: Steps valid
Bit 1: Distance valid
Bit 2: Calories valid
Bit 3: Floors valid
Bit 4: Heart Rate valid
Bit 5: SpO2 valid
Bit 6-7: Reserved
```

### 6.2 Live Heart Rate Format

The `Heart Rate Live` characteristic (notify only):

```
Offset  Size  Field               Type
------  ----  ------------------  -----------
0       4     Timestamp           uint32 (Unix seconds, LE)
4       1     Heart Rate          uint8 (bpm)
5       1     Confidence          uint8 (0-100%)
------  ----
Total: 6 bytes
```

### 6.3 Sync Cursor

The `Sync Cursor` characteristic tracks the last synced timestamp:

```
Offset  Size  Field               Type
------  ----  ------------------  -----------
0       4     Last Sync Timestamp uint32 (Unix seconds, LE)
------  ----
Total: 4 bytes
```

iPhone writes cursor after successful HealthKit write. Watch uses cursor to determine which data to send.

---

## 7. COMMAND PROTOCOL

### 7.1 Command Characteristic Format

Commands are written to the `Command` characteristic:

```
Offset  Size  Field               Type
------  ----  ------------------  -----------
0       1     Command ID          uint8
1       2     Sequence Number     uint16 (LE)
3       1     Payload Length      uint8 (0-244)
4       N     Payload             bytes
------  ----
Max: 248 bytes (BLE MTU dependent)
```

### 7.2 Response Characteristic Format

Responses arrive via notify on `Response` characteristic:

```
Offset  Size  Field               Type
------  ----  ------------------  -----------
0       1     Command ID          uint8 (echo)
1       2     Sequence Number     uint16 (LE, echo)
3       1     Status              uint8
4       1     Payload Length      uint8
5       N     Payload             bytes
------  ----
```

### 7.3 Command IDs

| ID | Name | Direction | Description |
|----|------|-----------|-------------|
| 0x01 | PING | iPhone→Watch | Connectivity test |
| 0x02 | REQUEST_HEALTH_SNAPSHOT | iPhone→Watch | Request current health data |
| 0x03 | START_HR_STREAMING | iPhone→Watch | Begin live heart rate |
| 0x04 | STOP_HR_STREAMING | iPhone→Watch | End live heart rate |
| 0x05 | FIND_WATCH | iPhone→Watch | Trigger watch vibration |
| 0x06 | FIND_PHONE | Watch→iPhone | Trigger phone sound/notification |
| 0x10 | SET_NOTIFICATION_FILTER | iPhone→Watch | Configure which apps notify |
| 0x11 | GET_NOTIFICATION_FILTER | iPhone→Watch | Read notification filter |

### 7.4 Status Codes

| Code | Name | Description |
|------|------|-------------|
| 0x00 | SUCCESS | Command completed |
| 0x01 | UNKNOWN_COMMAND | Command ID not recognized |
| 0x02 | INVALID_PARAMS | Payload invalid |
| 0x03 | NOT_READY | Service not initialized |
| 0x04 | TIMEOUT | Operation timed out |
| 0x05 | BUSY | Another operation in progress |
| 0x06 | NOT_SUPPORTED | Feature not available |
| 0xFF | ERROR | Generic error |

---

## 8. FIND DEVICE PROTOCOL

### 8.1 Find Watch

iPhone writes to Command characteristic:
```
Command ID: 0x05
Payload: [Duration:1] (seconds, 1-30)
```

Watch responds with SUCCESS and vibrates for specified duration.

### 8.2 Find Phone

Watch writes to Command characteristic (or uses dedicated Find Device characteristic):
```
Command ID: 0x06
Payload: [Duration:1] (seconds, 1-30)
```

iPhone app plays alert sound and shows notification.

---

## 9. MESSAGE FRAMING FOR LARGE DATA

When data exceeds MTU, use fragmentation:

### 9.1 Fragment Header

```
Offset  Size  Field               Type
------  ----  ------------------  -----------
0       1     Fragment Flags      uint8
1       2     Total Length        uint16 (LE)
3       2     Fragment Offset     uint16 (LE)
5       N     Fragment Data       bytes
------  ----
```

**Fragment Flags:**
```
Bit 0: First fragment
Bit 1: Last fragment
Bit 2-7: Reserved
```

### 9.2 Reassembly Rules

1. Receiver allocates buffer on first fragment (flags & 0x01)
2. Copy fragment data at specified offset
3. Complete when last fragment received (flags & 0x02)
4. Timeout after 10 seconds of incomplete message
5. Discard on checksum failure or timeout

---

## 10. TIMEOUT AND RECONNECTION

### 10.1 Timeout Values

| Operation | Timeout | Action |
|-----------|---------|--------|
| Command response | 5 seconds | Retry once, then fail |
| Health snapshot request | 10 seconds | Retry once |
| BLE connection | 30 seconds | Cancel and retry |
| Bonding | 60 seconds | Cancel and show error |
| Fragment reassembly | 10 seconds | Discard partial |

### 10.2 Reconnection Behavior

**Watch Behavior (based on WearBridge patterns):**
1. On disconnect, immediately return to ADVERTISING state
2. Implement exponential backoff for reconnection attempts:
   ```kotlin
   // Reconnection delay algorithm (from WearBridge)
   delay = min(1000ms * (2^attempt), 60000ms)
   // Attempt 0: 1 second
   // Attempt 1: 2 seconds
   // Attempt 2: 4 seconds
   // Attempt 3: 8 seconds
   // ... capped at 60 seconds
   ```
3. Reset attempt counter on successful connection
4. Continue advertising until reconnected or user stops
5. Preserve bonding information
6. Resume ANCS/AMS subscriptions on reconnect

**iPhone Behavior:**
1. On disconnect, attempt reconnection for 2 minutes
2. Use CoreBluetooth state restoration
3. Show "Reconnecting..." status to user
4. After 2 minutes, show "Disconnected" and require manual reconnect

### 10.3 Notification Deduplication (from WearBridge)

To prevent duplicate notifications within a short time window:

```kotlin
// Deduplication algorithm
val DEDUPE_WINDOW_MS = 60_000L  // 60 seconds grace period

fun shouldShowNotification(appId: String, title: String): Boolean {
    val key = "$appId:$title"
    val lastTime = recentNotifications[key] ?: 0L
    val now = System.currentTimeMillis()
    if (now - lastTime < DEDUPE_WINDOW_MS) return false
    recentNotifications[key] = now
    return true
}
```

This prevents the same notification from showing multiple times if iOS sends duplicates.

---

## 11. SECURITY

### 11.1 BLE Security Level

- Require bonding for all custom characteristics
- Use BLE Security Mode 1, Level 2 (Unauthenticated pairing with encryption)
- MITM protection: Optional (user can verify if concerned)

### 11.2 Data Protection

| Data Type | Protection |
|-----------|------------|
| Health data | BLE encryption only (no additional layer) |
| Notification content | Via ANCS (Apple encrypted) |
| Media info | Via AMS (Apple encrypted) |
| Commands | BLE encryption |

### 11.3 Privacy Considerations

- No personally identifiable information in characteristics
- Health data contains only metrics, not identity
- Timestamps use relative values where possible
- No logging of notification content

---

## 12. TEST VECTORS

### 12.1 Health Snapshot Example

Input data:
```
Timestamp: 1730620800 (Nov 3, 2026 08:00:00 UTC)
Steps: 5432
Distance: 4123 meters
Calories: 287 kcal
Floors: 12
Heart Rate: 72 bpm
SpO2: 0 (not measured)
Flags: 0x1F (all except SpO2 valid)
```

Expected bytes (little-endian):
```
00 4E 23 67   // Timestamp
38 15 00 00   // Steps (5432)
1B 10 00 00   // Distance (4123)
1F 01 00 00   // Calories (287)
0C 00         // Floors (12)
48            // HR (72)
00            // SpO2
1F            // Flags

Complete: 00 4E 23 67 38 15 00 00 1B 10 00 00 1F 01 00 00 0C 00 48 00 1F
```

### 12.2 Command Example (PING)

Request:
```
Command: 0x01
Sequence: 0x0001
Payload Length: 0
```

Bytes: `01 01 00 00`

Response (SUCCESS):
```
Command: 0x01
Sequence: 0x0001
Status: 0x00
Payload Length: 0
```

Bytes: `01 01 00 00 00`

---

## 13. COMPATIBILITY NOTES

### 13.1 MTU Handling

- Default BLE MTU: 23 bytes (20 usable after ATT header)
- Negotiate larger MTU on connect (request 512)
- Galaxy Watch 4 typically achieves 247-517 bytes
- iOS typically allows 185+ bytes
- All message formats designed to fit in 247 bytes without fragmentation

### 13.2 iOS Quirks

1. **ANCS not immediately available** - May take 1-2 seconds after bonding
2. **AMS track metadata bug** - Workaround: cycle Entity Update subscription
3. **Background advertising throttled** - Use foreground when possible for health sync
4. **CoreBluetooth state restoration** - Must save/restore identifiers

### 13.3 Wear OS Quirks

1. **Doze mode** - Use foreground service for continuous operation
2. **BLE scanning limits** - Avoid excessive scanning
3. **Battery optimization** - Request exemption from battery optimization

---

**END OF PROTOCOL SPECIFICATION**

This specification should be implemented identically in both applications. Any deviation must be documented and agreed upon by both implementations.
