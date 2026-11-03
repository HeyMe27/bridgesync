# BRIDGE SYNC - Notification Architecture

**Version:** 1.0.0  
**Date:** November 3, 2026  
**Status:** Technical Specification

---

## ⚠️ CRITICAL UNDERSTANDING

### What This Document Clarifies

**An ordinary iOS application CANNOT:**
- Read notifications from other apps
- Listen to all system notifications
- Forward arbitrary notifications to external devices
- Access private notification APIs

**However, iOS DOES provide:**
- Apple Notification Center Service (ANCS) - a BLE GATT service
- Automatically exposed to bonded Bluetooth accessories
- No iOS app involvement required for notification delivery

---

## 1. HOW NOTIFICATIONS ACTUALLY WORK

### 1.1 The Key Insight: Watch Reads Directly from iOS

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                      NOTIFICATION DELIVERY PATH                              │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│     iPhone (iOS)                                                            │
│     ┌─────────────────────────────────────────────────────────────────┐    │
│     │                                                                 │    │
│     │   ┌─────────┐     ┌──────────────────┐     ┌──────────────┐   │    │
│     │   │ App A   │────►│                  │     │              │   │    │
│     │   └─────────┘     │                  │     │    ANCS      │   │    │
│     │   ┌─────────┐     │  Notification    │────►│   Service    │   │    │
│     │   │ App B   │────►│  Center (iOS)    │     │  (BLE GATT)  │───┼────┼──►
│     │   └─────────┘     │                  │     │              │   │    │
│     │   ┌─────────┐     │                  │     │              │   │    │
│     │   │ App C   │────►│                  │     └──────────────┘   │    │
│     │   └─────────┘     └──────────────────┘                        │    │
│     │                                                                 │    │
│     │   ⚠️ BridgeSync iOS App is NOT in this path!                  │    │
│     │                                                                 │    │
│     └─────────────────────────────────────────────────────────────────┘    │
│                                                                             │
│     Galaxy Watch (Wear OS)                    BLE Connection                │
│     ┌─────────────────────────────────────┐        │                       │
│     │                                     │        │                       │
│     │   ┌───────────────────────────┐    │◄───────┘                       │
│     │   │  BridgeSync Watch App     │    │                                 │
│     │   │  (BLE Central)            │    │                                 │
│     │   │                           │    │                                 │
│     │   │  • Discovers ANCS service │    │                                 │
│     │   │  • Subscribes to chars    │    │                                 │
│     │   │  • Receives notifications │    │                                 │
│     │   │  • Displays on watch      │    │                                 │
│     │   └───────────────────────────┘    │                                 │
│     │                                     │                                 │
│     └─────────────────────────────────────┘                                 │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 1.2 What ANCS Is

**Apple Notification Center Service (ANCS)** is:
- A Bluetooth Low Energy GATT service
- Defined by Apple (not a third-party invention)
- Automatically exposed by iOS when a BLE device bonds with the iPhone
- The same mechanism used by all non-Apple smartwatches

**ANCS Service UUID:** `7905F431-B5CE-4E99-A40F-4B1E122D00D0`

**ANCS Characteristics:**

| Characteristic | UUID | Purpose |
|----------------|------|---------|
| Notification Source | `9FBF120D-6301-42D9-8C58-25E699A21DBD` | Notifies of new/modified/removed notifications |
| Control Point | `69D1D8F3-45E1-49A8-9821-9BBDFDAAD9D9` | Request attributes, perform actions |
| Data Source | `22EAC6E9-24D6-4BB5-BE44-B36ACE7C7BFB` | Returns requested notification data |

### 1.3 How the Watch Receives Notifications

1. **User pairs watch with iPhone via Bluetooth Settings**
2. **User accepts "Share Notifications" prompt on iPhone**
3. **iOS automatically exposes ANCS service to bonded device**
4. **Watch (as BLE Central) discovers ANCS service**
5. **Watch subscribes to Notification Source characteristic**
6. **iOS sends notification events to watch automatically**
7. **Watch requests details via Control Point → Data Source**
8. **Watch displays notification to user**

**The iOS BridgeSync app is NOT involved in steps 3-8.**

---

## 2. WHAT THE iOS APP DOES FOR NOTIFICATIONS

### 2.1 What We DO Implement

| Feature | Implementation | Reason |
|---------|----------------|--------|
| **Notification filter UI** | SwiftUI settings screen | Let user choose which apps send to watch |
| **Filter sync to watch** | Custom BLE characteristic | Send filter list to watch |
| **Pairing instructions** | Onboarding UI | Explain the "Share Notifications" prompt |
| **Troubleshooting guide** | Settings UI | Help if ANCS isn't working |
| **Notification settings link** | Deep link to iOS Settings | User may need to re-enable notifications |

### 2.2 What We DO NOT Implement

| Anti-Pattern | Why Not |
|--------------|---------|
| ❌ Notification listener | iOS doesn't allow third-party apps to read other apps' notifications |
| ❌ Notification forwarder | Not possible - iOS handles this via ANCS |
| ❌ Custom notification protocol | ANCS is the correct and only supported mechanism |
| ❌ Private API usage | App Store rejection, unstable, unethical |
| ❌ Notification Extension | Only for modifying our own app's notifications |

---

## 3. NOTIFICATION FILTERING

### 3.1 How Filtering Works

Since the watch receives notifications directly from iOS via ANCS, filtering happens **on the watch side**:

```
┌──────────────────────────────────────────────────────────────────────────┐
│                       NOTIFICATION FILTERING                              │
├──────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│   iPhone iOS App                         Watch App                       │
│   ┌─────────────────────┐               ┌─────────────────────┐         │
│   │                     │               │                     │         │
│   │  Filter Settings UI │               │  ANCS Client        │         │
│   │  ┌───────────────┐  │    BLE        │  ┌───────────────┐  │         │
│   │  │ ☑ Messages    │  │───────────────►  │ Notification  │  │         │
│   │  │ ☑ WhatsApp    │  │  Send Filter  │  │ Filter List   │  │         │
│   │  │ ☐ Instagram   │  │     List      │  │               │  │         │
│   │  │ ☑ Mail        │  │               │  └───────┬───────┘  │         │
│   │  │ ☐ Twitter     │  │               │          │          │         │
│   │  └───────────────┘  │               │          ▼          │         │
│   │                     │               │  ┌───────────────┐  │         │
│   └─────────────────────┘               │  │ When ANCS     │  │         │
│                                         │  │ notification  │  │         │
│                                         │  │ arrives:      │  │         │
│                                         │  │               │  │         │
│                                         │  │ if app in     │  │         │
│                                         │  │ filter list:  │  │         │
│                                         │  │   show()      │  │         │
│                                         │  │ else:         │  │         │
│                                         │  │   ignore()    │  │         │
│                                         │  └───────────────┘  │         │
│                                         │                     │         │
│                                         └─────────────────────┘         │
│                                                                          │
└──────────────────────────────────────────────────────────────────────────┘
```

### 3.2 Filter Protocol

**Custom Characteristic for Filter Sync:**
```
Characteristic UUID: B5E30030-7F1A-4D9C-B8E2-3A6F8C124D70
Type: Write
```

**Filter Format:**
```json
{
  "version": 1,
  "mode": "allowlist",  // or "blocklist"
  "apps": [
    "com.apple.MobileSMS",
    "com.whatsapp",
    "com.apple.mobilemail"
  ]
}
```

### 3.3 Default App List

Watch should have a default allowlist for common apps:

| App | Bundle ID | Default |
|-----|-----------|---------|
| Messages | `com.apple.MobileSMS` | ✅ Enabled |
| Phone | `com.apple.mobilephone` | ✅ Enabled |
| FaceTime | `com.apple.facetime` | ✅ Enabled |
| Mail | `com.apple.mobilemail` | ✅ Enabled |
| WhatsApp | `com.whatsapp` | ✅ Enabled |
| Telegram | `ph.telegra.Telegraph` | ✅ Enabled |
| Messenger | `com.facebook.Messenger` | ✅ Enabled |
| Instagram | `com.burbn.instagram` | ☐ Disabled |
| Twitter/X | `com.atebits.Tweetie2` | ☐ Disabled |
| Calendar | `com.apple.mobilecal` | ✅ Enabled |

---

## 4. ANCS IMPLEMENTATION DETAILS

### 4.1 Notification Source Event Format (8 bytes)

```
Byte 0:    EventID (0=Added, 1=Modified, 2=Removed)
Byte 1:    EventFlags (bitmask)
Byte 2:    CategoryID (see below)
Byte 3:    CategoryCount (number of active notifications in category)
Bytes 4-7: NotificationUID (uint32, little-endian)
```

**Event Flags:**
```
Bit 0: Silent
Bit 1: Important
Bit 2: Pre-existing (sent on connection)
Bit 3: Positive Action available
Bit 4: Negative Action available
```

**Category IDs:**
```
0  = Other
1  = Incoming Call
2  = Missed Call
3  = Voicemail
4  = Social
5  = Schedule
6  = Email
7  = News
8  = Health and Fitness
9  = Business and Finance
10 = Location
11 = Entertainment
```

### 4.2 Requesting Notification Attributes

To get full notification content, write to Control Point:

```
Byte 0:    CommandID = 0 (Get Notification Attributes)
Bytes 1-4: NotificationUID
Bytes 5+:  List of AttributeID + optional MaxLength pairs
```

**Attribute IDs:**
```
0 = App Identifier (bundle ID)
1 = Title
2 = Subtitle
3 = Message
4 = Message Size
5 = Date
6 = Positive Action Label
7 = Negative Action Label
```

### 4.3 Performing Actions

To dismiss or action a notification:

```
Byte 0:    CommandID = 2 (Perform Notification Action)
Bytes 1-4: NotificationUID
Byte 5:    ActionID (0=Positive, 1=Negative)
```

**Effect:**
- Positive: Triggers the app's default action (e.g., answer call)
- Negative: Dismisses the notification (removes from iPhone)

---

## 5. iOS APP USER INTERFACE FOR NOTIFICATIONS

### 5.1 Onboarding - Notification Setup

```
┌─────────────────────────────────────────────────────┐
│              Notification Setup                      │
├─────────────────────────────────────────────────────┤
│                                                     │
│  📱 → ⌚                                            │
│                                                     │
│  Your iPhone can share notifications with your      │
│  Galaxy Watch automatically.                        │
│                                                     │
│  When you pair your watch, iOS will ask if you      │
│  want to share notifications. Tap "Allow" to        │
│  receive texts, calls, and alerts on your watch.    │
│                                                     │
│  ┌───────────────────────────────────────────────┐  │
│  │  ℹ️  BridgeSync doesn't read your             │  │
│  │      notifications. iOS shares them           │  │
│  │      directly with your watch.                │  │
│  └───────────────────────────────────────────────┘  │
│                                                     │
│           [ Continue to Pairing ]                   │
│                                                     │
└─────────────────────────────────────────────────────┘
```

### 5.2 Settings - Notification Filter

```
┌─────────────────────────────────────────────────────┐
│              Notification Filter                     │
├─────────────────────────────────────────────────────┤
│                                                     │
│  Choose which apps can send notifications           │
│  to your watch.                                     │
│                                                     │
│  ┌───────────────────────────────────────────────┐  │
│  │  🔔 Messages                           [✓]   │  │
│  │  📞 Phone                              [✓]   │  │
│  │  📹 FaceTime                           [✓]   │  │
│  │  ✉️  Mail                              [✓]   │  │
│  │  💬 WhatsApp                           [✓]   │  │
│  │  📷 Instagram                          [ ]   │  │
│  │  🐦 X (Twitter)                        [ ]   │  │
│  │  📅 Calendar                           [✓]   │  │
│  └───────────────────────────────────────────────┘  │
│                                                     │
│  Changes sync automatically when connected.         │
│                                                     │
│           [ Sync Now ]                              │
│                                                     │
└─────────────────────────────────────────────────────┘
```

### 5.3 Troubleshooting - Notifications Not Working

```
┌─────────────────────────────────────────────────────┐
│         Notifications Not Working?                   │
├─────────────────────────────────────────────────────┤
│                                                     │
│  If your watch isn't receiving notifications:       │
│                                                     │
│  1. Check Bluetooth is connected                    │
│     Status: ✅ Connected                            │
│                                                     │
│  2. Verify notification sharing is enabled          │
│     [ Open Bluetooth Settings ]                     │
│     → Find "Galaxy Watch" → Tap ℹ️                 │
│     → Enable "Share System Notifications"           │
│                                                     │
│  3. Try re-pairing the watch                       │
│     [ Forget Device & Re-pair ]                    │
│                                                     │
│  4. Check Do Not Disturb is off                    │
│     Status: 🔔 Notifications On                    │
│                                                     │
│  ┌───────────────────────────────────────────────┐  │
│  │  ℹ️  iOS controls which notifications are     │  │
│  │      shared. BridgeSync cannot override       │  │
│  │      your iOS notification settings.          │  │
│  └───────────────────────────────────────────────┘  │
│                                                     │
└─────────────────────────────────────────────────────┘
```

---

## 6. EDGE CASES AND LIMITATIONS

### 6.1 Known Limitations

| Limitation | Reason | User Impact |
|------------|--------|-------------|
| No text reply | ANCS doesn't support text input | User must reply on phone |
| No rich media | ANCS sends text only | No images in notifications |
| No app icons | ANCS provides bundle ID only | Watch must bundle icons |
| Slight delay | BLE latency | 1-3 second delay typical |
| Pre-existing notifications | Sent on first connect | May see old notifications |

### 6.2 App-Specific Behavior

| App | Behavior | Notes |
|-----|----------|-------|
| Messages | Full preview | Includes sender and message |
| WhatsApp | Full preview | Sender and message |
| Instagram | Limited | May only show "New notification" |
| Banking apps | Hidden | Often suppress content for security |
| Sensitive apps | Varies | Some hide notification content |

### 6.3 iOS Settings That Affect ANCS

| Setting | Effect |
|---------|--------|
| Do Not Disturb | Notifications may be silenced |
| Focus modes | May filter which apps notify |
| Per-app notification settings | If disabled, won't reach watch |
| Lock screen settings | May affect notification content |
| "Share Notifications" (Bluetooth) | Must be enabled for ANCS |

---

## 7. SECURITY CONSIDERATIONS

### 7.1 Privacy

- ANCS notifications are end-to-end encrypted via BLE bonding
- Notification content is NOT logged by BridgeSync
- Filter settings are stored locally only
- No cloud sync of notification data

### 7.2 What BridgeSync Can See

The watch app can see:
- App bundle ID (e.g., `com.whatsapp`)
- Notification title
- Notification subtitle
- Notification message body
- Notification date
- Available actions

### 7.3 What BridgeSync Cannot See

- Notification images/attachments
- Rich notification content
- Notifications from apps user has disabled
- Notifications when phone is in DND (varies)

---

## 8. COMPARISON TO OTHER SOLUTIONS

### 8.1 How Apple Watch Works

Apple Watch uses a proprietary protocol that goes beyond ANCS:
- Rich notifications with images
- Interactive notifications
- Reply with voice/scribble
- Handoff to phone

**We cannot replicate Apple Watch notification features.**

### 8.2 How Other Third-Party Watches Work

All non-Apple smartwatches (Garmin, Fitbit, Samsung with Android) use ANCS when paired with iPhone:
- Same limitations as BridgeSync
- Same notification content
- Same "Share Notifications" requirement

**BridgeSync provides the same notification experience as other third-party watches.**

---

## 9. SUMMARY

### What Developers Need to Know

1. **iOS App does NOT forward notifications** - iOS does this automatically via ANCS
2. **Watch connects directly to ANCS** - The watch is a BLE Central
3. **iOS App provides configuration UI** - Filter settings, troubleshooting
4. **No private APIs** - We use the documented ANCS protocol
5. **Same as industry standard** - All non-Apple watches work this way

### What Users Need to Know

1. **Accept "Share Notifications" when pairing** - Required for notifications
2. **Use filter settings** - Choose which apps send to watch
3. **No text reply** - Must reply on phone
4. **Works automatically** - No need to keep app open

---

**END OF NOTIFICATION ARCHITECTURE**
