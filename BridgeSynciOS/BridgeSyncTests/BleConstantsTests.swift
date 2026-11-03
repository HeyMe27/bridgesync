import XCTest
@testable import BridgeSync

/// Tests for BLE Constants
final class BleConstantsTests: XCTestCase {
    
    func testBridgeSyncServiceUUID() {
        // Verify the service UUID is correct
        let expectedUUID = "B5E30001-7F1A-4D9C-B8E2-3A6F8C124D70"
        XCTAssertEqual(BleConstants.bridgeSyncServiceUUID.uuidString, expectedUUID)
    }
    
    func testProtocolVersionCharacteristicUUID() {
        let expectedUUID = "B5E30002-7F1A-4D9C-B8E2-3A6F8C124D70"
        XCTAssertEqual(BleConstants.protocolVersionUUID.uuidString, expectedUUID)
    }
    
    func testHealthSnapshotCharacteristicUUID() {
        let expectedUUID = "B5E30010-7F1A-4D9C-B8E2-3A6F8C124D70"
        XCTAssertEqual(BleConstants.healthSnapshotUUID.uuidString, expectedUUID)
    }
    
    func testProtocolVersion() {
        XCTAssertEqual(BleConstants.protocolVersionMajor, 1)
        XCTAssertEqual(BleConstants.protocolVersionMinor, 0)
        XCTAssertEqual(BleConstants.protocolVersionPatch, 0)
    }
    
    func testCommandIDs() {
        XCTAssertEqual(BleConstants.CommandID.ping.rawValue, 0x01)
        XCTAssertEqual(BleConstants.CommandID.requestHealthSnapshot.rawValue, 0x02)
        XCTAssertEqual(BleConstants.CommandID.findWatch.rawValue, 0x05)
    }
    
    func testStatusCodes() {
        XCTAssertEqual(BleConstants.StatusCode.success.rawValue, 0x00)
        XCTAssertEqual(BleConstants.StatusCode.error.rawValue, 0xFF)
    }
}
