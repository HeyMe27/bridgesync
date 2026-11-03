# BRIDGE SYNC - Feature Feasibility Matrix

**Version:** 1.0.0  
**Date:** November 3, 2026  
**Status:** Draft - Awaiting Approval

---

## Feature Classification Legend

| Symbol | Classification | Description |
|--------|---------------|-------------|
| ✅ | **Implementable** | Can be built with public APIs, straightforward |
| ⚠️ | **Limited** | Partially possible with constraints or caveats |
| 🧪 | **Experimental** | Requires technical experiment to validate |
| ❌ | **Not Feasible** | Cannot be done with available APIs/distribution |

---

## Core Features

### Connection & Pairing

| Feature | Classification | Mechanism | Notes |
|---------|---------------|-----------|-------|
| BLE Discovery | ✅ | Android BLE Scan + iOS CoreBluetooth | Standard BLE operations |
| BLE Pairing | ✅ | OS-level Bluetooth pairing | User confirms on both devices |
| BLE Bonding | ✅ | OS-managed key storage | Enables automatic reconnection |
| Auto-Reconnect | ✅ | CoreBluetooth restoration + Android foreground service | Works reliably |
| Connection Status Display | ✅ | BLE connection callbacks | Real-time status |

### Notifications (via ANCS)

| Feature | Classification | Mechanism | Notes |
|---------|---------------|-----------|-------|
| Receive Notifications | ✅ | ANCS Notification Source | Standard ANCS |
| Notification Title | ✅ | ANCS Data Source | Request attribute |
| Notification Body | ✅ | ANCS Data Source | Request attribute |
| Notification App Icon | ⚠️ | ANCS App Identifier | Must bundle icons manually |
| Dismiss Notification | ✅ | ANCS Negative Action | Removes from iPhone |
| Notification Actions | ⚠️ | ANCS Positive Action | Limited to app-defined actions |
| Quick Reply (Text Input) | ❌ | None | ANCS doesn't support text input |
| Notification Filtering | ✅ | App-side filter | Filter by app bundle ID |
| Do Not Disturb Sync | ✅ | ANCS flags | iOS DND state available |
| Call Notification | ✅ | ANCS Category | Phone calls have distinct category |
| SMS/iMessage Preview | ✅ | ANCS | Content in notification body |
| Email Preview | ✅ | ANCS | Content in notification body |

### Media Control (via AMS)

| Feature | Classification | Mechanism | Notes |
|---------|---------------|-----------|-------|
| Now Playing: Track Title | ✅ | AMS Entity Update | Standard AMS |
| Now Playing: Artist | ✅ | AMS Entity Update | Standard AMS |
| Now Playing: Album | ✅ | AMS Entity Update | Standard AMS |
| Now Playing: Duration | ✅ | AMS Entity Update | Track length |
| Play/Pause | ✅ | AMS Remote Command | Works reliably |
| Next Track | ✅ | AMS Remote Command | Works reliably |
| Previous Track | ✅ | AMS Remote Command | Works reliably |
| Volume Up/Down | ⚠️ | AMS Remote Command | iOS may ignore in some contexts |
| Album Art | ❌ | None | AMS doesn't provide artwork |
| Playback Position | ✅ | AMS Entity Update | Current position |
| Shuffle/Repeat Toggle | ✅ | AMS Remote Command | If supported by app |
| Queue/Playlist View | ❌ | None | Not exposed by AMS |
| App Selection | ❌ | None | Cannot switch media apps |

### Health Data Sync

| Feature | Classification | Mechanism | Notes |
|---------|---------------|-----------|-------|
| Steps | ✅ | Health Services → BLE → HealthKit | Daily totals |
| Heart Rate (Live) | ✅ | MeasureClient → BLE → HealthKit | ~1 sample/second |
| Heart Rate (Historical) | ✅ | PassiveMonitoringClient → HealthKit | Periodic samples |
| Active Calories | ✅ | Health Services → HealthKit | Daily total |
| Distance | ✅ | Health Services → HealthKit | Daily total |
| Floors Climbed | ✅ | Health Services → HealthKit | Daily total |
| SpO2 (Blood Oxygen) | ⚠️ | Samsung Health Sensor SDK | Requires SDK access approval |
| Sleep Stages | ⚠️ | Health Services SleepStageRecord | Limited API, experimental |
| ECG | ❌ | Samsung Health Monitor only | Restricted API |
| Blood Pressure | ❌ | Samsung Health Monitor only | Restricted API |
| Body Composition | ⚠️ | Samsung Health Sensor SDK | BIA sensor, SDK required |
| Stress Level | ⚠️ | Samsung Health Sensor SDK | Proprietary algorithm |
| Workout Tracking | 🧪 | ExerciseClient | Needs architecture for active workouts |
| Workout Auto-Detect | ⚠️ | Health Services | Limited activity types |

### Phone Battery

| Feature | Classification | Mechanism | Notes |
|---------|---------------|-----------|-------|
| Battery Level (%) | ✅ | Bluetooth Battery Service | Standard BLE profile |
| Charging Status | ⚠️ | Custom characteristic | Not in standard BAS |
| Low Battery Alert | ✅ | Watch-side threshold | Alert when <20% |

### Find Device

| Feature | Classification | Mechanism | Notes |
|---------|---------------|-----------|-------|
| Find Watch (Vibrate) | ✅ | Custom BLE command | Watch vibrates |
| Find Watch (Sound) | ✅ | Custom BLE command | Watch plays tone |
| Find Phone (Sound) | ✅ | Custom BLE command → iOS notification | App triggers sound |
| Find Phone (Flashlight) | ❌ | None | No iOS API for flashlight control |
| Location Sharing | ❌ | Privacy concerns | Not implementing |

### Contacts

| Feature | Classification | Mechanism | Notes |
|---------|---------------|-----------|-------|
| Contact Sync | 🧪 | Custom protocol | Large data transfer challenge |
| Contact Photos | 🧪 | Custom protocol | Bandwidth/storage issues |
| Caller ID Display | ⚠️ | ANCS + local contact DB | Requires contact sync first |
| Quick Dial | ❌ | None | Cannot initiate calls |

### Camera Remote

| Feature | Classification | Mechanism | Notes |
|---------|---------------|-----------|-------|
| Remote Shutter | ⚠️ | iOS app captures on BLE command | Requires iOS app in foreground |
| Live Preview | ❌ | None | Bandwidth too high for BLE |
| Timer Mode | ⚠️ | Watch countdown → command | Possible if shutter works |
| Video Record Toggle | ⚠️ | iOS app toggles on command | Same as shutter |

### Advanced Features

| Feature | Classification | Mechanism | Notes |
|---------|---------------|-----------|-------|
| Complication Support | ✅ | Wear OS Complications API | Connection status, steps, etc. |
| Watch Face Data | ⚠️ | Complication data providers | Limited data types |
| iOS Widget | ✅ | WidgetKit | Connection status, last sync |
| Siri Shortcuts | 🧪 | App Intents | "Find my watch" etc. |
| Internet Sharing | 🧪 | Custom HTTP proxy over BLE | Very complex, experimental |
| Time Sync | ❌ | Requires root on watch | Not pursuing |
| Firmware Update Proxy | ❌ | Security concerns | Out of scope |

---

## Implementation Priority

### Phase 1: MVP (Proof of Concept)
| Feature | Priority | Effort |
|---------|----------|--------|
| BLE Discovery & Pairing | Critical | Medium |
| Connection Status | Critical | Low |
| Auto-Reconnect | Critical | Medium |
| Basic Health Sync (Steps, HR, Calories) | High | High |

### Phase 2: Notifications
| Feature | Priority | Effort |
|---------|----------|--------|
| ANCS Notification Receive | High | High |
| Notification Display | High | Medium |
| Notification Dismiss | Medium | Low |
| Notification Filtering | Medium | Medium |

### Phase 3: Media
| Feature | Priority | Effort |
|---------|----------|--------|
| Now Playing Display | Medium | Medium |
| Play/Pause/Skip | Medium | Low |
| Volume Control | Low | Low |

### Phase 4: Polish
| Feature | Priority | Effort |
|---------|----------|--------|
| Find Device | Medium | Low |
| Phone Battery Display | Low | Low |
| iOS Widget | Low | Medium |
| Complication Support | Low | Medium |

### Deferred / Future
| Feature | Reason |
|---------|--------|
| Contact Sync | Complex, low priority |
| Camera Remote | Requires foreground iOS app |
| Internet Sharing | Experimental, complex |
| Sleep Tracking | API limitations |
| SpO2 | Requires Samsung SDK access |

---

## Technical Constraints Summary

### iOS Constraints
1. **Background execution limited** - App may be suspended; CoreBluetooth continues but custom protocol delayed
2. **No programmatic call actions** - Cannot answer/reject calls programmatically
3. **No SMS reply** - Cannot send SMS/iMessage from third-party app
4. **HealthKit writes require foreground** - App must be active for reliable writes
5. **7-day certificate expiry** - Free developer accounts require weekly reinstall

### Wear OS Constraints
1. **Battery optimization** - Doze mode may delay BLE operations
2. **Foreground service required** - For reliable always-on operation
3. **Samsung SDK access** - Some sensors require approval
4. **Health Services API gaps** - Not all Samsung Health features exposed

### BLE Constraints
1. **MTU limits** - Large data requires fragmentation
2. **Bandwidth** - ~1-2 KB/s practical throughput
3. **Range** - ~10m typical for reliable connection
4. **Single connection** - iPhone can bond with one watch instance

---

## Risk Assessment by Feature

| Feature | Risk Level | Risk Description |
|---------|------------|------------------|
| BLE Pairing | Medium | iOS quirks, user confusion |
| ANCS | Medium | Service availability varies |
| AMS | Medium | Metadata refresh bugs |
| Health Sync | Low | Well-documented APIs |
| Find Device | Low | Simple implementation |
| Contact Sync | High | Data volume, sync conflicts |
| Camera Remote | High | Background limitations |

---

**END OF FEATURE FEASIBILITY MATRIX**
