# BRIDGE SYNC - Security and Privacy Design

**Version:** 1.0.0  
**Date:** November 3, 2026  
**Status:** Draft - Awaiting Approval

---

## 1. SECURITY PRINCIPLES

### 1.1 Core Principles

1. **Defense in Depth** - Multiple layers of security, not relying on any single control
2. **Least Privilege** - Request only permissions that are absolutely necessary
3. **Privacy by Design** - Collect minimal data, process locally, never transmit unnecessarily
4. **Fail Secure** - When errors occur, default to more secure state
5. **Transparency** - Clear communication with users about data handling

### 1.2 Threat Model

| Threat | Likelihood | Impact | Mitigation |
|--------|------------|--------|------------|
| BLE eavesdropping | Medium | High | BLE encryption required |
| Malicious app impersonation | Low | High | Bonding required |
| Local data theft (rooted/jailbroken) | Low | Medium | OS-level encryption |
| Man-in-the-middle | Low | High | BLE bonding, encryption |
| Denial of service | Medium | Low | Connection timeouts |
| Notification content exposure | Medium | High | Never log content |
| Health data exposure | Medium | High | Encrypted transport, no cloud |

---

## 2. BLUETOOTH SECURITY

### 2.1 Pairing and Bonding

**Required Security Level:** Mode 1, Level 2 (Encrypted link, Unauthenticated)

**Pairing Process:**
1. Watch advertises as connectable
2. iPhone initiates connection
3. Pairing request triggered by first encrypted characteristic access
4. Just Works pairing (with optional numeric comparison for MITM protection)
5. Bonding stores Long Term Key (LTK) for future connections

**Why Not Level 3 (Authenticated)?**
- Requires MITM-protected pairing (Passkey entry or Numeric Comparison)
- Wear OS + iOS combination has compatibility issues with Passkey
- Level 2 provides encryption; MITM protection is optional user choice

### 2.2 Connection Security

```
┌─────────────────────────────────────────────────────────────┐
│                   BLE CONNECTION SECURITY                   │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │                CHARACTERISTIC ACCESS                 │   │
│  ├─────────────────────────────────────────────────────┤   │
│  │                                                      │   │
│  │  Unencrypted Characteristics: NONE                   │   │
│  │                                                      │   │
│  │  All BridgeSync characteristics require bonding      │   │
│  │  and encrypted link before access is permitted       │   │
│  │                                                      │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  Encryption: AES-CCM (128-bit, BLE standard)               │
│  Key Exchange: ECDH (Elliptic Curve Diffie-Hellman)        │
│  Key Size: 256-bit (BLE 4.2+)                              │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

### 2.3 Reconnection Security

- Bonding keys stored securely (Android Keystore / iOS Keychain)
- Reconnection uses stored LTK - no re-pairing needed
- If bonding is lost, full pairing process restarts
- Never accept connections from unbonded devices to protected characteristics

---

## 3. DATA PROTECTION

### 3.1 Data Classification

| Data Type | Sensitivity | Storage Location | Protection |
|-----------|-------------|------------------|------------|
| Bonding keys | Critical | System keystore | Hardware-backed |
| Health metrics | Sensitive | Watch DB, HealthKit | App encryption |
| Notification content | Sensitive | Memory only | Never persisted |
| Sync cursor | Low | Preferences | App sandbox |
| User preferences | Low | Preferences | App sandbox |
| Connection state | Low | Memory | N/A |

### 3.2 Watch (Wear OS) Data Protection

**Storage Security:**
```kotlin
// Health data stored in encrypted Room database
@Database(entities = [HealthRecord::class], version = 1)
abstract class HealthDatabase : RoomDatabase() {
    companion object {
        fun create(context: Context): HealthDatabase {
            // Use SQLCipher or EncryptedSharedPreferences
            return Room.databaseBuilder(
                context,
                HealthDatabase::class.java,
                "health_db"
            ).build()
        }
    }
}
```

**Key Storage:**
- Bluetooth bonding keys: Managed by Android Bluetooth stack
- Application keys: Android Keystore (hardware-backed when available)
- Preferences: EncryptedSharedPreferences

### 3.3 iPhone (iOS) Data Protection

**Storage Security:**
```swift
// Health data flows directly to HealthKit
// No intermediate storage of health values

// Preferences protected by iOS Data Protection
let defaults = UserDefaults.standard
// iOS automatically encrypts when device locked (NSFileProtectionComplete)

// Sensitive items in Keychain
let query: [String: Any] = [
    kSecClass as String: kSecClassGenericPassword,
    kSecAttrAccessible as String: kSecAttrAccessibleWhenUnlockedThisDeviceOnly,
    kSecAttrAccount as String: "bridgesync.syncCursor",
    kSecValueData as String: data
]
```

**HealthKit Protection:**
- HealthKit data protected by iOS (Class C protection by default)
- Requires explicit user authorization per data type
- Data remains on device unless user explicitly exports

---

## 4. PRIVACY DESIGN

### 4.1 Data Minimization

**What We Collect:**
| Data | Purpose | Retention |
|------|---------|-----------|
| Steps count | Sync to HealthKit | Until synced |
| Heart rate | Sync to HealthKit | Until synced |
| Calories | Sync to HealthKit | Until synced |
| Distance | Sync to HealthKit | Until synced |
| Floors | Sync to HealthKit | Until synced |
| Notification title/body | Display on watch | Memory only |
| Media track info | Display on watch | Memory only |
| Sync timestamp | Prevent duplicates | Persisted |

**What We DO NOT Collect:**
- User identity or accounts
- Location data
- Notification content for logging
- Analytics or telemetry
- Device identifiers beyond BLE MAC
- Any data uploaded to servers

### 4.2 No-Log Policy

```kotlin
// NEVER DO THIS:
Log.d(TAG, "Notification content: $notificationBody")  // ❌

// Instead:
Log.d(TAG, "Notification received from: ${app.packageName}")  // ✅
Log.d(TAG, "Health snapshot synced, steps: [REDACTED]")  // ✅
```

**Logging Rules:**
1. Never log notification content (title, body, sender)
2. Never log health metric values
3. Log only structural information (event types, counts, errors)
4. Strip PII from error messages before logging
5. Disable verbose logging in release builds

### 4.3 User Consent and Control

**Permission Requests:**

*Watch (Wear OS):*
```xml
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />
<uses-permission android:name="android.permission.BLUETOOTH_ADVERTISE" />
<uses-permission android:name="android.permission.BODY_SENSORS" />
<uses-permission android:name="android.permission.ACTIVITY_RECOGNITION" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
```

*iPhone (iOS):*
```xml
<key>NSBluetoothAlwaysUsageDescription</key>
<string>BridgeSync needs Bluetooth to communicate with your Galaxy Watch</string>

<key>NSHealthShareUsageDescription</key>
<string>BridgeSync reads health data from your watch and saves it to Apple Health</string>

<key>NSHealthUpdateUsageDescription</key>
<string>BridgeSync writes health data received from your Galaxy Watch</string>
```

**User Controls:**
1. **Disconnect** - Immediately terminates BLE connection
2. **Forget Device** - Removes bonding, requires re-pairing
3. **Disable Features** - Toggle individual features off
4. **Revoke Health Access** - Standard iOS Health settings

### 4.4 Data Deletion

**On App Uninstall:**
- Watch: All local data deleted (Android standard)
- iPhone: App data deleted; HealthKit data remains (user's data)

**On "Forget Device":**
- Bonding keys removed
- Sync cursor reset
- Preferences cleared
- Health data already synced to HealthKit is not deleted (belongs to user)

---

## 5. SECURE CODING PRACTICES

### 5.1 Input Validation

```kotlin
// Always validate BLE characteristic data before processing
fun parseHealthSnapshot(data: ByteArray): HealthSnapshot? {
    // Validate minimum length
    if (data.size < HEALTH_SNAPSHOT_SIZE) {
        Log.w(TAG, "Invalid health snapshot: too short")
        return null
    }
    
    // Validate timestamp is reasonable
    val timestamp = data.getUInt32LE(0)
    if (timestamp < MIN_VALID_TIMESTAMP || timestamp > currentTime + MAX_FUTURE_OFFSET) {
        Log.w(TAG, "Invalid health snapshot: timestamp out of range")
        return null
    }
    
    // Validate values are in reasonable ranges
    val steps = data.getUInt32LE(4)
    if (steps > MAX_REASONABLE_STEPS) {
        Log.w(TAG, "Invalid health snapshot: steps out of range")
        return null
    }
    
    // ... continue validation
    return HealthSnapshot(timestamp, steps, /* ... */)
}
```

### 5.2 Error Handling

```swift
// Never expose internal errors to external interfaces
func handleCommand(_ command: Command) throws -> Response {
    do {
        let result = try processCommand(command)
        return Response(status: .success, data: result)
    } catch let error as BridgeSyncError {
        // Log full error internally
        Logger.error("Command failed: \(error)")
        // Return generic error externally
        return Response(status: .error, errorCode: error.publicCode)
    } catch {
        Logger.error("Unexpected error: \(error)")
        return Response(status: .error, errorCode: .genericError)
    }
}
```

### 5.3 Memory Safety

```kotlin
// Clear sensitive data from memory when done
class NotificationContent {
    private var title: CharArray? = null
    private var body: CharArray? = null
    
    fun clear() {
        title?.fill('\u0000')
        body?.fill('\u0000')
        title = null
        body = null
    }
}

// Use in try-finally or use() block
notification.use { content ->
    displayNotification(content)
}  // automatically clears on scope exit
```

---

## 6. SECURITY TESTING

### 6.1 Test Cases

| Test | Description | Expected Result |
|------|-------------|-----------------|
| Unbonded access | Try to read characteristics without bonding | Access denied |
| Invalid message | Send malformed protocol messages | Graceful rejection |
| Overflow attempt | Send oversized payload | Rejected, no crash |
| Rapid reconnect | Connect/disconnect rapidly | Stable behavior |
| Stale data | Send old timestamps | Ignored or handled |
| MITM simulation | Intercept BLE traffic | Encrypted, unreadable |

### 6.2 Security Review Checklist

- [ ] All characteristics require encryption
- [ ] No secrets in logs
- [ ] No hardcoded credentials
- [ ] Input validation on all external data
- [ ] Error messages don't leak internals
- [ ] Permissions are minimal and explained
- [ ] Bonding keys in secure storage
- [ ] Release builds have logging disabled

---

## 7. COMPLIANCE CONSIDERATIONS

### 7.1 GDPR (if applicable to EU users)

- **Lawful basis:** User consent (explicit opt-in)
- **Data minimization:** Only collect necessary data
- **Purpose limitation:** Health sync only
- **Storage limitation:** Minimal retention
- **Data subject rights:** Delete via app uninstall

### 7.2 HIPAA (if applicable to US health data)

**Note:** BridgeSync is a consumer app, not a covered entity. However, we follow HIPAA-inspired practices:
- Encryption in transit (BLE encryption)
- Access controls (bonding required)
- Audit controls (minimal logging)
- No PHI transmitted to third parties

### 7.3 Apple App Store / Google Play

**App Store Guidelines:**
- HealthKit usage must be genuine and disclosed
- Background Bluetooth must be justified
- Privacy policy required

**Play Store Guidelines:**
- Health permissions require declaration in Play Console
- Foreground service must show persistent notification
- User consent for sensitive permissions

---

## 8. INCIDENT RESPONSE

### 8.1 If Security Vulnerability Discovered

1. **Assess severity** - Determine impact and exploitability
2. **Develop fix** - Create patch without disclosing details
3. **Test fix** - Verify it resolves issue without regression
4. **Deploy update** - Push to stores with non-specific changelog
5. **Disclose** - After fix is widely deployed, publish advisory
6. **Learn** - Update practices to prevent similar issues

### 8.2 If User Reports Data Concern

1. **Acknowledge** - Respond promptly
2. **Investigate** - Review what data was accessed
3. **Remediate** - Provide steps (e.g., "Forget Device")
4. **Improve** - Update app if needed

---

**END OF SECURITY AND PRIVACY DOCUMENT**
