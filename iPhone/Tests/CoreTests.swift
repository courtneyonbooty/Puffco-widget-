import XCTest
@testable import PuffcoCore

final class CoreTests:XCTestCase {
    func testBoundary()throws{
        func packet(_ path:String,_ v:[Int])->[Int]{[1,0,17,0,0,0]+Array(path.utf8).map(Int.init)+[0]+v}
        let start=packet("/p/app/mc",[7]),end=packet("/p/app/mc",[8])
        XCTAssertNoThrow(try Wire.checked(start,foreground:true))
        XCTAssertNoThrow(try Wire.checked(end,foreground:false))
        XCTAssertThrowsError(try Wire.checked(start,foreground:false))
        for b in [[],[1,0],[1,0,16,1,0,1,0,2],[0,0,0],packet("/p/app/mc",[1]),packet("/p/app/hcs",[4]),packet("/u/app/hc/0/name",[0]),packet("/other",[7]),packet("/p/app/thc/temp",[0,0,128,127])] {
            XCTAssertThrowsError(try Wire.checked(b,foreground:true))
        }
    }
    func testChambers()throws{
        var book=DeviceBook()
        book.chambers[0].every=1
        let id=book.selected.id
        var r=Run(name:"Test",chamber:id)
        book.confirm(&r,at:8);book.confirm(&r,at:9)
        XCTAssertEqual(book.selected.used,1)
        book.chambers.append(Chamber(name:"Spare"));book.fit(book.chambers[1].id)
        XCTAssertFalse(book.selected.due)
        book.fit(id);XCTAssertTrue(book.selected.due)
        book.chambers[0].markClean()
        XCTAssertFalse(book.selected.due);XCTAssertEqual(book.selected.lifetime,1)
        try book.validate()
    }
    func testBounds()throws{
        for var curve in Curve.presets{
            try curve.validate();XCTAssertEqual(curve.at(0),curve.first)
            curve.points[1].time=0;XCTAssertThrowsError(try curve.validate())
        }
        var r=Reading(phase:5,slot:1,seen:Date())
        XCTAssertNoThrow(try r.allowStart(1,due:false))
        XCTAssertThrowsError(try r.allowStart(1,due:true))
        r.seen = Date.distantPast;XCTAssertThrowsError(try r.allowStart(1,due:false))
        XCTAssertThrowsError(try Boost(heat:18,time:0,target:230,total:90,elapsed:5))
        XCTAssertThrowsError(try Boost(heat:0,time:0,target:307,total:90,elapsed:5))
    }
    func testReplay() {
        var r=Run(name:"Test",chamber:UUID())
        r.append(Sample(time:0,actual:37));r.append(Sample(time:12,actual:221))
        XCTAssertNil(r.nearest(5));XCTAssertEqual(r.nearest(12)?.actual,221)
    }
}
