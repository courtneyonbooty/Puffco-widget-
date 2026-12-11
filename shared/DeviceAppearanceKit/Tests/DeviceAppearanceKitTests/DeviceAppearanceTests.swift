import XCTest
@testable import DeviceAppearanceKit

final class DeviceAppearanceTests: XCTestCase {
    func testSharedCatalogAndImages() throws {
        let catalog = try DeviceArtCatalog()
        XCTAssertEqual(catalog.root["canvas"] as? [Int], [512,1024])
        XCTAssertEqual((catalog.root["editions"] as? [[String:Any]])?.compactMap { $0["id"] as? String }, ["onyx","white","plasma","glacier"])
        for edition in PeakProEdition.allCases { XCTAssertNotNil(catalog.resource(edition.file)); XCTAssertNotNil(catalog.resource(edition.iconFile)) }
        XCTAssertNotEqual(catalog.path("sculptedGlass"),catalog.path("standardGlass"))
    }
    func testIdentityIsolationAndNoEditionGuess() throws {
        let suite = "DeviceArtTests-" + UUID().uuidString; let defaults = try XCTUnwrap(UserDefaults(suiteName: suite)); defer { defaults.removePersistentDomain(forName: suite) }
        let a = DeviceAppearanceIdentity(connected: true, peripheralIdentifier: UUID(), modelCode: 13)
        let b = DeviceAppearanceIdentity(connected: true, peripheralIdentifier: UUID(), modelCode: 13)
        XCTAssertEqual(a.detectedEdition,.neutral)
        XCTAssertTrue(DeviceAppearanceSelection.save(.onyx,for: a,defaults: defaults))
        XCTAssertEqual(DeviceAppearanceSelection.resolve(a,defaults: defaults),.onyx)
        XCTAssertEqual(DeviceAppearanceSelection.resolve(b,defaults: defaults),.neutral)
        let offline = DeviceAppearanceIdentity(connected: false,peripheralIdentifier: a.peripheralIdentifier,modelCode: 13)
        XCTAssertEqual(DeviceAppearanceSelection.resolve(offline,defaults: defaults),.neutral)
        XCTAssertFalse(DeviceAppearanceSelection.save(.plasma,for: offline,defaults: defaults))
        var preview = DevicePreviewAppearanceState();preview.update(a,defaults: defaults);preview.update(offline,defaults: defaults);XCTAssertEqual(preview.edition,.onyx);preview.update(b,defaults: defaults);XCTAssertEqual(preview.edition,.neutral)
        XCTAssertEqual(DeviceAppearanceIdentity.readModelCode(Data([13,0,0,0])),13)
        XCTAssertNil(DeviceAppearanceIdentity.readModelCode(Data([13])))
    }
    func testSolidAndStealth() {
        for mode in [1,5,7,101,200,201,202,203,204,205,206,207,208,209,210,211] {
            XCTAssertEqual(DeviceLightTimeline.sample(mode: mode,base: 0x69abdc,milliseconds: 2000,stealth: true),0)
            XCTAssertEqual(DeviceLightTimeline.sample(mode: mode,base: 0x69abdc,milliseconds: 2000,brightness: 0),0)
        }
        XCTAssertEqual(DeviceLightTimeline.sample(mode: 1,base: 0x69abdc,milliseconds: 0),DeviceLightTimeline.sample(mode: 1,base: 0x69abdc,milliseconds: 999999))
    }
    func testAndroidTimelineFixtures() throws {
        let catalog = try DeviceArtCatalog(); let url = try XCTUnwrap(catalog.resource("effect-fixtures.json"))
        let rows = try XCTUnwrap(JSONSerialization.jsonObject(with: Data(contentsOf: url)) as? [[String: Any]])
        for row in rows {
            let actual = DeviceLightTimeline.sample(mode: row["mode"] as! Int,base: row["base"] as! Int,milliseconds: Int64(row["ms"] as! Int),audio: row["audio"] as! Double,position: row["position"] as! Double,speed: row["speed"] as! Int,brightness: row["cap"] as! Int)
            XCTAssertEqual(actual,row["rgb"] as! Int,"Android/iOS timeline parity \(row)")
        }
    }
}
