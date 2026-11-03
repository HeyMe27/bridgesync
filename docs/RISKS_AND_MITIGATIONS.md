# BRIDGE SYNC - Risks and Mitigations

**Version:** 1.0.0  
**Date:** November 3, 2026  
**Status:** Draft - Awaiting Approval

---

## Risk Assessment Matrix

| Severity | Likelihood | Risk Level |
|----------|------------|------------|
| High | High | 🔴 Critical |
| High | Medium | 🟠 High |
| High | Low | 🟡 Medium |
| Medium | High | 🟠 High |
| Medium | Medium | 🟡 Medium |
| Medium | Low | 🟢 Low |
| Low | High | 🟡 Medium |
| Low | Medium | 🟢 Low |
| Low | Low | 🟢 Low |

---

## 1. TECHNICAL RISKS

### Risk T1: iOS BLE Bonding Fails with Galaxy Watch 4
**Level:** 🔴 Critical

**Description:** The BLE bonding process between iOS and Wear OS devices may have incompatibilities that prevent establishing a secure connection needed for ANCS/AMS access.

**Impact:** Project cannot proceed without bonding. No notifications, no media control.

**Likelihood:** Medium - Existing apps (SyncWear, iOS-Wear-Connect) have proven this works, but specific device combinations may have issues.

**Mitigation:**
1. Early POC testing (Phase 1) to validate before full development
2. Study existing working implementations
3. Have fallback bonding strategies (different initiation patterns)
4. If critical failure, pivot to BLE Utility-based approach as intermediate step

**Contingency:** If bonding fundamentally doesn't work on GW4, consider:
- Different watch models (Pixel Watch, other Wear OS)
- Intermediate Android phone as bridge (not preferred)

---

### Risk T2: ANCS Service Not Available After Bonding
**Level:** 🟠 High

**Description:** iOS may not expose the ANCS service even after bonding is complete, or may not prompt user for notification sharing permission.

**Impact:** No notification feature without ANCS.

**Likelihood:** Low-Medium - Apple documentation confirms ANCS exists, but behavior can vary.

**Mitigation:**
1. Implement proper service discovery with retries
2. Handle Service Changed characteristic to detect ANCS appearing/disappearing
3. Provide clear user instructions for granting notification access
4. Test on multiple iOS versions

**Contingency:** If ANCS doesn't work:
- Focus on health sync as primary feature
- Notifications become "not available" feature

---

### Risk T3: AMS Track Metadata Bug
**Level:** 🟡 Medium

**Description:** iOS has a known bug where it doesn't resend track title/artist when the watch reconnects to an already-playing song.

**Impact:** Degraded media control UX - "Unknown Track" displayed.

**Likelihood:** High - Well-documented issue.

**Mitigation:**
1. Implement workaround: cycle Entity Update subscription to force refresh
2. Detect "playing" state with no metadata and trigger refresh
3. Consider periodic refresh polling

**Contingency:** Document limitation if workaround is unreliable.

---

### Risk T4: Health Services API Limitations on Galaxy Watch 4
**Level:** 🟡 Medium

**Description:** Wear OS Health Services API may not expose all Samsung Health data types, or may have access restrictions.

**Impact:** Reduced health feature set.

**Likelihood:** Medium - API is documented but real-world access varies.

**Mitigation:**
1. POC testing to validate available data types early
2. Apply for Samsung Health Sensor SDK access (for SpO2, etc.)
3. Design feature set around confirmed capabilities
4. Don't promise features before validation

**Contingency:** Ship with validated features only; add others in updates.

---

### Risk T5: iOS Background BLE Limitations
**Level:** 🟠 High

**Description:** iOS may terminate or suspend the app, breaking health sync when not in foreground.

**Impact:** Unreliable health sync; poor user experience.

**Likelihood:** High - iOS is aggressive about background termination.

**Mitigation:**
1. Use CoreBluetooth state restoration properly
2. Design for sync-on-foreground as primary mode
3. Educate users about limitation
4. Implement background refresh when possible
5. Use persistent local notification as keep-alive hint

**Contingency:** Document that health sync requires app to be occasionally foregrounded.

---

### Risk T6: iOS 7-Day Provisioning Expiry
**Level:** 🟠 High

**Description:** Apps signed with free Apple Developer account expire after 7 days, requiring reinstallation.

**Impact:** Very poor UX for users who don't pay $99/year.

**Likelihood:** Certain for free accounts.

**Mitigation:**
1. Document this limitation clearly before install
2. Recommend AltStore for automatic re-signing
3. Price app affordably to encourage paid developer program
4. Provide very clear reinstall instructions

**Contingency:** This is a platform limitation; cannot be avoided without $99/year program.

---

### Risk T7: Apple App Store Rejection
**Level:** 🟠 High

**Description:** Apple may reject the iOS app for various reasons: unused background modes, HealthKit misuse, Bluetooth requirement, or policy violations.

**Impact:** Cannot distribute via App Store; limited to TestFlight or sideloading.

**Likelihood:** Medium - Many BLE health apps exist, but Apple is unpredictable.

**Mitigation:**
1. Follow App Store guidelines precisely
2. Use CoreBluetooth legitimately (not just to stay alive)
3. HealthKit usage must be genuine and disclosed
4. Include thorough app review notes
5. Prepare for appeal if rejected

**Contingency:** Distribute via TestFlight (still requires paid account) or sideloading instructions.

---

### Risk T8: Google Play Rejection for Wear OS
**Level:** 🟡 Medium

**Description:** Google may reject the Wear OS app for policy violations or quality issues.

**Impact:** Cannot distribute via Play Store.

**Likelihood:** Low - Wear OS policies are less restrictive than Apple's.

**Mitigation:**
1. Follow Wear OS app quality guidelines
2. Target correct API levels
3. Declare health permissions properly in Play Console
4. Test on multiple device configurations

**Contingency:** Distribute APK directly (less user-friendly).

---

### Risk T9: Samsung Health Sensor SDK Access Denied
**Level:** 🟡 Medium

**Description:** Samsung may deny access to their Health Sensor SDK, preventing SpO2 and advanced sensor access.

**Impact:** No SpO2, limited advanced health features.

**Likelihood:** Medium - SDK access requires application and approval.

**Mitigation:**
1. Apply early in development process
2. Have fallback feature set using standard Health Services API
3. Don't market SpO2 until access confirmed

**Contingency:** Ship without SpO2; add in future update if approved.

---

### Risk T10: Dual BLE Role Instability
**Level:** 🟡 Medium

**Description:** Running the watch as both BLE Central (for ANCS/AMS) and Peripheral (GATT server for health) simultaneously may cause instability.

**Impact:** Intermittent connection failures.

**Likelihood:** Low - Bluetooth 5.0 supports this, but implementation bugs possible.

**Mitigation:**
1. POC testing of dual-role operation
2. Careful state management
3. Graceful fallback if one role fails

**Contingency:** Prioritize one role; use polling instead of push for lower-priority features.

---

## 2. BUSINESS RISKS

### Risk B1: Competitive Products Improve
**Level:** 🟡 Medium

**Description:** Existing products (SyncWear, orienlabs Bridge) may improve and capture market.

**Impact:** Reduced market opportunity.

**Mitigation:**
1. Focus on reliability and UX over feature count
2. Open-source strategy for community trust
3. Differentiate on privacy (no cloud, no accounts)

---

### Risk B2: Apple/Samsung Change APIs
**Level:** 🟡 Medium

**Description:** Future OS updates may break ANCS, AMS, or Health Services APIs.

**Impact:** App stops working after OS update.

**Mitigation:**
1. Stay current with Apple/Google developer communications
2. Test betas before public release
3. Maintain update capability post-launch

---

### Risk B3: User Support Burden
**Level:** 🟡 Medium

**Description:** BLE pairing and iOS limitations lead to high support volume.

**Impact:** Time/cost for support.

**Mitigation:**
1. Excellent in-app troubleshooting guides
2. Clear FAQs and documentation
3. Community forum for peer support
4. Video tutorials for setup

---

## 3. SCHEDULE RISKS

### Risk S1: POC Uncovers Blocking Issues
**Level:** 🟠 High

**Description:** Proof of concept testing reveals fundamental issues not anticipated.

**Impact:** Schedule delay or project cancellation.

**Mitigation:**
1. Do POC first before committing to full build
2. Have decision criteria for go/no-go
3. Be willing to pivot or cancel early

---

### Risk S2: Underestimated BLE Complexity
**Level:** 🟡 Medium

**Description:** BLE edge cases, reconnection handling, and state management take longer than expected.

**Impact:** Schedule delay.

**Mitigation:**
1. Budget extra time for BLE layer
2. Use well-tested BLE libraries where possible
3. Incremental testing, not big-bang integration

---

## 4. RISK SUMMARY TABLE

| ID | Risk | Level | Probability | Impact | Mitigation Status |
|----|------|-------|-------------|--------|-------------------|
| T1 | iOS BLE Bonding Fails | 🔴 | Medium | Critical | POC will validate |
| T2 | ANCS Not Available | 🟠 | Low-Med | High | Known workarounds exist |
| T3 | AMS Metadata Bug | 🟡 | High | Medium | Workaround documented |
| T4 | Health Services Limits | 🟡 | Medium | Medium | POC will validate |
| T5 | iOS Background Limits | 🟠 | High | Medium | Design around it |
| T6 | 7-Day Provisioning | 🟠 | Certain | High | Document, recommend AltStore |
| T7 | App Store Rejection | 🟠 | Medium | High | Follow guidelines carefully |
| T8 | Play Store Rejection | 🟡 | Low | Medium | Follow guidelines |
| T9 | Samsung SDK Access | 🟡 | Medium | Medium | Apply early, have fallback |
| T10 | Dual BLE Role Issues | 🟡 | Low | Medium | POC will validate |
| B1 | Competition | 🟡 | Medium | Medium | Differentiate on UX/privacy |
| B2 | API Changes | 🟡 | Medium | Medium | Stay current, test betas |
| B3 | Support Burden | 🟡 | Medium | Medium | Excellent documentation |
| S1 | POC Blockers | 🟠 | Medium | High | POC first |
| S2 | BLE Complexity | 🟡 | Medium | Medium | Extra schedule buffer |

---

## 5. CRITICAL PATH RISKS

These risks, if realized, would prevent the product from working at all:

1. **T1: BLE Bonding** - Without bonding, nothing works
2. **T2: ANCS Not Available** - No notifications (but health could still work)
3. **T4: Health Services** - No health features if API unavailable

**Recommendation:** Execute POC testing for these three risks before committing to full implementation.

---

## 6. DECISION POINTS

### After POC Phase 1 (Bonding)
- **Go:** Bonding works reliably on test devices
- **No-Go:** Bonding fails consistently despite troubleshooting

### After POC Phase 2 (ANCS/AMS)
- **Go:** ANCS notifications work, AMS shows media state
- **Partial Go:** One of ANCS/AMS works; proceed with reduced scope
- **No-Go:** Neither works; consider pivot or cancel

### After POC Complete
- **Go:** All major features validated
- **Conditional Go:** Some features limited; proceed with clear scope
- **No-Go:** Critical features don't work

---

**END OF RISKS AND MITIGATIONS DOCUMENT**
