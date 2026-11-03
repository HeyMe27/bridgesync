# BRIDGE SYNC - Proof of Concept Test Plan

**Version:** 1.0.0  
**Date:** November 3, 2026  
**Status:** Draft - Awaiting Approval

---

## 1. OVERVIEW

This document defines the test plan for validating the BridgeSync proof of concept before committing to full implementation. The goal is to verify technical feasibility with minimal code investment.

### 1.1 Test Objectives

1. Confirm Galaxy Watch 4 can establish BLE bond with iPhone 13
2. Verify ANCS service discovery and notification subscription
3. Verify AMS service discovery and media control
4. Test custom GATT server on watch with iPhone as client
5. Validate Health Services API data access on watch
6. Validate HealthKit write permissions on iPhone
7. Measure BLE throughput and reliability
8. Identify showstopper issues early

### 1.2 Required Equipment

| Item | Specification | Required For |
|------|--------------|--------------|
| Samsung Galaxy Watch 4 Classic | Any size, Wear OS 4+ | All tests |
| iPhone 13 | iOS 16+ | All tests |
| Mac | Any with Xcode 15+ | iOS app development |
| Windows/Mac/Linux PC | With Android Studio | Watch app development |
| USB-C cable | For watch ADB | Watch app installation |

### 1.3 Prerequisites

- [ ] Galaxy Watch 4 reset to factory settings (clean slate)
- [ ] iPhone 13 with fresh user account (or test account)
- [ ] Developer mode enabled on Galaxy Watch
- [ ] ADB debugging enabled on Galaxy Watch
- [ ] Mac with Xcode 15+ installed
- [ ] Android Studio (latest) installed
- [ ] Apple Developer account (free is sufficient for POC)

---

## 2. TEST PHASES

### Phase 1: BLE Bonding Test
**Duration:** 1-2 hours  
**Goal:** Verify basic BLE connectivity and bonding

### Phase 2: ANCS/AMS Discovery Test
**Duration:** 2-4 hours  
**Goal:** Verify Apple services are discoverable after bonding

### Phase 3: Custom GATT Server Test
**Duration:** 2-4 hours  
**Goal:** Verify watch can expose custom services to iPhone

### Phase 4: Health Data Access Test
**Duration:** 2-4 hours  
**Goal:** Verify Health Services API works on Galaxy Watch 4

### Phase 5: HealthKit Write Test
**Duration:** 2-4 hours  
**Goal:** Verify HealthKit accepts data from our app

### Phase 6: End-to-End Integration Test
**Duration:** 4-8 hours  
**Goal:** Verify complete data flow works

---

## 3. DETAILED TEST CASES

### 3.1 Phase 1: BLE Bonding Test

#### Test 1.1: Watch Advertising
**Objective:** Verify watch can advertise as BLE peripheral

**Steps:**
1. Deploy minimal Wear OS app with BLE advertising
2. Start advertising with test service UUID
3. Use nRF Connect on another phone to verify advertisement visible

**Expected Result:**
- Advertisement packets visible
- Service UUID in advertisement data

**Pass Criteria:**
- [ ] Advertisement visible within 5 seconds
- [ ] Service UUID matches expected

---

#### Test 1.2: iPhone Connection to Watch
**Objective:** Verify iPhone can connect to advertising watch

**Steps:**
1. Watch advertising from Test 1.1
2. Use iOS app (or LightBlue) to scan for devices
3. Connect to watch
4. Observe connection established

**Expected Result:**
- Connection succeeds
- Watch receives connection callback

**Pass Criteria:**
- [ ] Connection established within 10 seconds
- [ ] Both devices report connected state

---

#### Test 1.3: Bonding/Pairing
**Objective:** Verify bonding works between devices

**Steps:**
1. Establish connection from Test 1.2
2. Watch requests bonding (or iPhone initiates)
3. Observe pairing prompt on both devices
4. Confirm pairing on both devices
5. Verify bond persists after disconnect/reconnect

**Expected Result:**
- Pairing prompt appears on both devices
- Bond is established
- Reconnection uses stored keys

**Pass Criteria:**
- [ ] Pairing completes within 30 seconds
- [ ] Bond persists after disconnect
- [ ] Reconnection succeeds without re-pairing

---

### 3.2 Phase 2: ANCS/AMS Discovery Test

#### Test 2.1: ANCS Service Discovery
**Objective:** Verify ANCS service is available after bonding

**Steps:**
1. Establish bonded connection
2. Watch performs GATT service discovery
3. Look for ANCS service UUID: `7905F431-B5CE-4E99-A40F-4B1E122D00D0`
4. Enumerate characteristics

**Expected Result:**
- ANCS service found
- All three characteristics present

**Pass Criteria:**
- [ ] ANCS service discovered
- [ ] Notification Source characteristic found
- [ ] Control Point characteristic found
- [ ] Data Source characteristic found

---

#### Test 2.2: ANCS Notification Subscription
**Objective:** Verify can subscribe to notifications

**Steps:**
1. From Test 2.1, have ANCS service discovered
2. Subscribe to Notification Source characteristic (enable notifications)
3. Send test notification on iPhone (e.g., text yourself)
4. Observe notification event on watch

**Expected Result:**
- Subscription succeeds
- Notification event received with UID and category

**Pass Criteria:**
- [ ] Subscription accepted by iPhone
- [ ] Notification event received within 2 seconds of iPhone notification
- [ ] Event contains valid UID

---

#### Test 2.3: ANCS Notification Attributes
**Objective:** Verify can retrieve notification details

**Steps:**
1. Receive notification event from Test 2.2
2. Subscribe to Data Source characteristic
3. Write Get Notification Attributes command to Control Point
4. Read response from Data Source

**Expected Result:**
- Attributes returned (title, message, app ID)

**Pass Criteria:**
- [ ] Title matches iPhone notification
- [ ] Message body matches
- [ ] App identifier correct

---

#### Test 2.4: AMS Service Discovery
**Objective:** Verify AMS service is available

**Steps:**
1. With bonded connection
2. Look for AMS service UUID: `89D3502B-0F36-433A-8EF4-C502AD55F8DC`
3. Enumerate characteristics

**Expected Result:**
- AMS service found
- All characteristics present

**Pass Criteria:**
- [ ] AMS service discovered
- [ ] Remote Command characteristic found
- [ ] Entity Update characteristic found
- [ ] Entity Attribute characteristic found

---

#### Test 2.5: AMS Media State
**Objective:** Verify can receive media state updates

**Steps:**
1. Subscribe to Entity Update characteristic
2. Play music on iPhone
3. Observe track info on watch

**Expected Result:**
- Track title, artist, album received
- Playback state received

**Pass Criteria:**
- [ ] Track info received within 2 seconds of playback start
- [ ] Pause state reflected when paused

---

#### Test 2.6: AMS Remote Commands
**Objective:** Verify can control media playback

**Steps:**
1. Music playing on iPhone
2. Send Pause command via Remote Command characteristic
3. Verify music pauses
4. Send Play command
5. Verify music resumes

**Expected Result:**
- Commands execute on iPhone

**Pass Criteria:**
- [ ] Pause command stops playback
- [ ] Play command resumes playback
- [ ] Response time < 500ms

---

### 3.3 Phase 3: Custom GATT Server Test

#### Test 3.1: GATT Server Setup
**Objective:** Verify watch can run GATT server

**Steps:**
1. Create GATT server on watch with BridgeSync service UUID
2. Add Protocol Version characteristic
3. Start advertising
4. Connect from iPhone

**Expected Result:**
- Server starts successfully
- iPhone can discover custom service

**Pass Criteria:**
- [ ] GATT server starts without error
- [ ] Custom service UUID visible to iPhone

---

#### Test 3.2: Characteristic Read
**Objective:** Verify iPhone can read watch characteristics

**Steps:**
1. GATT server running with Protocol Version characteristic
2. iPhone connects and discovers services
3. iPhone reads Protocol Version

**Expected Result:**
- Read succeeds
- Correct value returned

**Pass Criteria:**
- [ ] Read completes
- [ ] Value matches expected (0x01 0x00 0x00)

---

#### Test 3.3: Characteristic Notify
**Objective:** Verify watch can push data to iPhone

**Steps:**
1. GATT server with Health Snapshot characteristic
2. iPhone subscribes to notifications
3. Watch updates characteristic value and notifies
4. iPhone receives notification

**Expected Result:**
- Notification received by iPhone

**Pass Criteria:**
- [ ] iPhone receives notification callback
- [ ] Data matches what watch sent

---

#### Test 3.4: Characteristic Write
**Objective:** Verify iPhone can write to watch

**Steps:**
1. GATT server with Command characteristic (writable)
2. iPhone writes PING command
3. Watch receives write callback
4. Watch sends response via Response characteristic

**Expected Result:**
- Write succeeds
- Response received

**Pass Criteria:**
- [ ] Watch receives write callback
- [ ] Command data intact
- [ ] Response notification received by iPhone

---

### 3.4 Phase 4: Health Data Access Test

#### Test 4.1: Health Services Availability
**Objective:** Verify Health Services API available on Galaxy Watch 4

**Steps:**
1. Check Health Services client availability
2. Query supported data types

**Expected Result:**
- API available
- Expected data types supported

**Pass Criteria:**
- [ ] HealthServicesClient.isAvailable() returns true
- [ ] Steps, Heart Rate, Calories supported

---

#### Test 4.2: Passive Data Collection
**Objective:** Verify can read current health data

**Steps:**
1. Request body sensors permission
2. Get PassiveMonitoringClient
3. Register for daily goals/data
4. Read current step count

**Expected Result:**
- Permission granted
- Step count accessible

**Pass Criteria:**
- [ ] Permission granted by user
- [ ] Non-zero step count returned
- [ ] Data matches Samsung Health app

---

#### Test 4.3: Live Heart Rate
**Objective:** Verify can stream heart rate

**Steps:**
1. Get MeasureClient
2. Check heart rate capability
3. Register heart rate callback
4. Wear watch and observe readings

**Expected Result:**
- Heart rate samples received

**Pass Criteria:**
- [ ] Heart rate capability available
- [ ] Samples received at expected rate (~1/second)
- [ ] Values reasonable (40-200 bpm)

---

### 3.5 Phase 5: HealthKit Write Test

#### Test 5.1: HealthKit Authorization
**Objective:** Verify can get HealthKit write permissions

**Steps:**
1. Create iOS app with HealthKit capability
2. Request authorization for step count, heart rate, etc.
3. Observe permission prompt
4. Grant permissions

**Expected Result:**
- Permission prompt appears
- Permissions granted

**Pass Criteria:**
- [ ] Authorization request succeeds
- [ ] User can grant write access
- [ ] Authorization status reflects granted

---

#### Test 5.2: Write Step Count
**Objective:** Verify can write steps to HealthKit

**Steps:**
1. With authorization granted
2. Create step count sample (e.g., 1000 steps)
3. Save to HealthKit
4. Verify in Apple Health app

**Expected Result:**
- Write succeeds
- Data visible in Health app

**Pass Criteria:**
- [ ] Save completes without error
- [ ] Data appears in Health app with our app's source

---

#### Test 5.3: Write Heart Rate
**Objective:** Verify can write heart rate samples

**Steps:**
1. Create heart rate sample (e.g., 72 bpm)
2. Save to HealthKit
3. Verify in Apple Health app

**Expected Result:**
- Write succeeds
- Sample visible

**Pass Criteria:**
- [ ] Save completes
- [ ] Sample appears with correct timestamp and value

---

### 3.6 Phase 6: End-to-End Integration Test

#### Test 6.1: Health Data Round Trip
**Objective:** Full flow from watch sensor to HealthKit

**Steps:**
1. Watch collects step count via Health Services
2. Watch exposes data via GATT server
3. iPhone reads via CoreBluetooth
4. iPhone writes to HealthKit
5. Verify in Apple Health app

**Expected Result:**
- Data flows through entire pipeline

**Pass Criteria:**
- [ ] Steps from watch appear in Health app
- [ ] Value matches (within tolerance)
- [ ] Latency < 30 seconds

---

#### Test 6.2: Notification Round Trip
**Objective:** Full flow from iPhone notification to watch display

**Steps:**
1. Bonded connection established
2. ANCS subscribed
3. Send test notification on iPhone
4. Verify notification appears on watch
5. Dismiss on watch
6. Verify dismissed on iPhone

**Expected Result:**
- Complete notification flow works

**Pass Criteria:**
- [ ] Notification appears on watch < 3 seconds
- [ ] Content (title, body) correct
- [ ] Dismiss syncs to iPhone

---

#### Test 6.3: Media Control Round Trip
**Objective:** Full media control flow

**Steps:**
1. AMS subscribed
2. Play music on iPhone
3. Verify Now Playing on watch
4. Pause from watch
5. Verify paused on iPhone
6. Resume from watch

**Expected Result:**
- Bidirectional media control works

**Pass Criteria:**
- [ ] Now Playing info accurate
- [ ] Play/pause commands work
- [ ] Response time < 1 second

---

## 4. TEST RESULTS TEMPLATE

### Test Execution Log

| Test ID | Date | Tester | Result | Notes |
|---------|------|--------|--------|-------|
| 1.1 | | | ⬜ Pass / ⬜ Fail | |
| 1.2 | | | ⬜ Pass / ⬜ Fail | |
| 1.3 | | | ⬜ Pass / ⬜ Fail | |
| 2.1 | | | ⬜ Pass / ⬜ Fail | |
| 2.2 | | | ⬜ Pass / ⬜ Fail | |
| 2.3 | | | ⬜ Pass / ⬜ Fail | |
| 2.4 | | | ⬜ Pass / ⬜ Fail | |
| 2.5 | | | ⬜ Pass / ⬜ Fail | |
| 2.6 | | | ⬜ Pass / ⬜ Fail | |
| 3.1 | | | ⬜ Pass / ⬜ Fail | |
| 3.2 | | | ⬜ Pass / ⬜ Fail | |
| 3.3 | | | ⬜ Pass / ⬜ Fail | |
| 3.4 | | | ⬜ Pass / ⬜ Fail | |
| 4.1 | | | ⬜ Pass / ⬜ Fail | |
| 4.2 | | | ⬜ Pass / ⬜ Fail | |
| 4.3 | | | ⬜ Pass / ⬜ Fail | |
| 5.1 | | | ⬜ Pass / ⬜ Fail | |
| 5.2 | | | ⬜ Pass / ⬜ Fail | |
| 5.3 | | | ⬜ Pass / ⬜ Fail | |
| 6.1 | | | ⬜ Pass / ⬜ Fail | |
| 6.2 | | | ⬜ Pass / ⬜ Fail | |
| 6.3 | | | ⬜ Pass / ⬜ Fail | |

### Issue Log

| Issue # | Test ID | Description | Severity | Status |
|---------|---------|-------------|----------|--------|
| | | | | |

---

## 5. GO/NO-GO CRITERIA

### Must Pass (Blockers)
- [ ] Test 1.3: Bonding works
- [ ] Test 2.2: ANCS notifications received
- [ ] Test 3.3: Custom GATT notify works
- [ ] Test 4.2: Health data accessible on watch
- [ ] Test 5.2: HealthKit writes work

### Should Pass (Important)
- [ ] Test 2.6: AMS commands work
- [ ] Test 6.1: End-to-end health sync
- [ ] Test 6.2: End-to-end notifications

### Nice to Have
- [ ] All tests pass with < 3 minor issues

---

## 6. RISK MITIGATION

### If Bonding Fails
1. Try different pairing initiation (watch vs iPhone starts)
2. Clear all Bluetooth pairings and retry
3. Check iOS version compatibility
4. Consult existing working implementations

### If ANCS Not Found
1. Verify bonding is complete (not just connected)
2. Wait longer after bonding (service may not be immediate)
3. Check if iPhone prompts for notification sharing
4. Try with LightBlue app to rule out our code

### If Health Services Unavailable
1. Verify watch model and Wear OS version
2. Check Samsung Health app is installed and updated
3. Verify body sensors permission granted
4. Try official Samsung Health Services sample app

---

**END OF POC TEST PLAN**
