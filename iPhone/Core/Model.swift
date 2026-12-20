import Foundation

struct Issue: LocalizedError {
    let errorDescription: String?
    init(_ message: String) { self.errorDescription = message }
}
func require(_ condition: Bool, _ message: String = "Unsupported or incomplete device reading.") throws {
    if !condition { throw Issue(message) }
}
func clock(_ value: Double) -> String {
    let s = Int(max(0, min(86400, value.isFinite ? value.rounded() : 0)))
    return String(format: "%d:%02d", s/60, s%60)
}
struct Profile: Codable, Hashable, Identifiable {
    var id: Int
    var name: String
    var target: Double
    var seconds: Int
    var colour: Int?
    func validate(write: Bool = false) throws {
        try require((0...3).contains(id) && !name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && name.utf8.count <= (write ? 31 : 64) && name.rangeOfCharacter(from: .controlCharacters) == nil, "Use a profile name of up to 31 bytes.")
        try require((write ? 204.5...310.0 : 100...350).contains(target) && (write ? 15...120 : 1...3600).contains(seconds), "Check profile temperature and duration.")
    }
}
struct Curve: Codable, Identifiable, Equatable {
    struct Point: Codable, Equatable {
        var time: Double
        var temp: Double
    }
    var id = UUID().uuidString
    var name: String
    var hold = false
    var points: [Point]
    var duration: Double { points.last?.time ?? 0 }
    var first: Double { points.first?.temp ?? 0 }
    func validate() throws {
        try require(!name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && name.count <= 40 && !id.isEmpty && id.count <= 80, "Name this curve.")
        try require((2...10).contains(points.count) && points[0].time == 0 && (15...120).contains(duration), "Use 2–10 points over 15–120 seconds.")
        var previous = -1.0
        for p in points {
            try require(p.time.isFinite && p.time >= previous + 0.0009999 && (204.5...310).contains(p.temp), "Check point order and temperature.")
            previous = p.time
        }
    }
    func at(_ t: Double) -> Double {
        guard var prior = points.first else { return .nan }
        for next in points.dropFirst() {
            if t < next.time { return hold ? prior.temp : prior.temp + (next.temp-prior.temp)*max(0,t-prior.time)/(next.time-prior.time) }
            prior = next
        }
        return prior.temp
    }
    func prepared(_ p: Profile) -> Bool {
        abs(first-p.target) <= 0.2 && Double(p.seconds) >= duration && p.seconds <= 120
    }
    static let presets: [Curve] = {
        let names = ["Step Down","Decay","Linear","Dwell","Temp Burst"]
        let times = [[0,15,18,35,45,60],[0,12,30,55],[0,60],[0,20,25,60],[0,38,42,55]]
        let temps = [[535,535,485,485,430,430],[535,525,475,436],[535,420],[490,490,460,460],[480,480,535,535]]
        return names.indices.map { i in
            Curve(id: "builtin-" + names[i].lowercased().replacingOccurrences(of: " ",with: "-"), name:names[i], points:zip(times[i],temps[i]).map { Point(time:Double($0.0),temp:((Double($0.1)-32)*50/9).rounded()/10) })
        }
    }()
}
struct Sample: Codable, Equatable {
    var time: Double
    var actual: Double
    var target: Double?
}
struct Run: Codable, Identifiable {
    var id = UUID()
    var name: String
    var chamber: UUID
    var started = Date()
    var ready: Double?
    var end: Date?
    var outcome = "In progress"
    var peak: Double = 0
    var points = [Sample]()
    var boosts = [Double]()
    var batteryIn: Int?
    var batteryOut: Int?
    var duration: Double { points.last?.time ?? 0 }
    var counted: Bool { ready != nil }
    mutating func append(_ point: Sample) {
        peak = max(peak, point.actual)
        guard points.count < 1200, points.isEmpty || point.time >= duration + 0.45 else { return }
        points.append(point)
    }
    func nearest(_ time: Double) -> Sample? {
        guard time >= 0, time <= duration, let i = points.firstIndex(where: { $0.time >= time }) else { return nil }
        let next = points[i]
        if next.time == time { return next }
        guard i > 0, next.time - points[i-1].time <= 3 else { return nil }
        return next.time - time <= time - points[i-1].time ? next : points[i-1]
    }
}
struct Chamber: Identifiable, Codable {
    var id = UUID()
    var name = "3DXL"
    var finish = "onyx"
    var every = 40
    var lifetime = 0
    var used = 0
    var cleaned = [Date]()
    var fitted = [Date]()
    var due: Bool { every > 0 && used >= every }
    mutating func markClean() { cleaned.append(Date()); used = 0 }
}
struct Charge: Codable, Identifiable {
    var id = UUID()
    var date = Date()
    var level: Int
    var charging: Bool?
}
struct DeviceBook: Codable {
    var finish = "onyx"
    var chambers = [Chamber(fitted: [Date()])]
    var runs = [Run]()
    var charges = [Charge]()
    var profiles = [Profile]()
    var originals = [Profile]()
    var selected: Chamber { chambers[0] }
    mutating func fit(_ id: UUID) {
        guard let i = chambers.firstIndex(where: { $0.id == id }), i != 0 else { return }
        var c = chambers.remove(at:i)
        c.fitted.append(Date())
        chambers.insert(c,at:0)
    }
    mutating func confirm(_ run: inout Run, at second: Double) {
        guard run.ready == nil, run.chamber == chambers.first?.id else { return }
        run.ready = second
        chambers[0].used += 1
        chambers[0].lifetime += 1
    }
    mutating func finishRun(_ run: Run) {
        runs.removeAll { $0.id == run.id }
        runs.insert(run,at:0)
        if runs.count > 200 { runs[200].points = [] }
        if runs.count > 2000 { runs.removeLast() }
    }
    func validate() throws {
        try require((1...1000).contains(chambers.count) && Set(chambers.map(\.id)).count == chambers.count && runs.count <= 2000 && charges.count <= 26000, "Invalid device history.")
        for c in chambers {
            try require(!c.name.isEmpty && c.name.count <= 32 && ["onyx","plasma","glacier"].contains(c.finish) && (0...999).contains(c.every) && (0...1000000000).contains(c.lifetime) && (0...c.lifetime).contains(c.used))
        }
        for items in [profiles,originals] {
            try require(items.isEmpty || items.map(\.id) == [0,1,2,3])
            for p in items { try p.validate() }
        }
        try require(Set(runs.map(\.id)).count == runs.count && Set(charges.map(\.id)).count == charges.count)
        for r in runs {
            try require(r.points.count <= 1200 && r.name.count <= 80 && (0...450).contains(r.peak) && r.boosts.count <= 120 && r.boosts.allSatisfy { (0...3600).contains($0) })
            var prior = -1.0
            for p in r.points {
                try require(p.time > prior && (0...3600).contains(p.time) && (0...450).contains(p.actual) && (0...450).contains(p.target ?? 0))
                prior = p.time
            }
        }
        for reading in charges { try require((0...100).contains(reading.level)) }
    }
}
struct Settings: Codable {
    var theme = "Dark"
    var fahrenheit = false
    var reduced = false
    var smoke = true
    var details = false
    var lock = false
    var holdStart = false
    var reconnect = true
    var haptics = true
    var favourites = ["0","1","2"]
    func degrees(_ c: Double?) -> String {
        guard let c, c.isFinite else { return "—" }
        return String(format:"%.1f°%@", fahrenheit ? c * 1.8 + 32 : c, fahrenheit ? "F":"C")
    }
}
struct Archive: Codable {
    var format = "PuffcoPlus.iPhone.1"
    var settings = Settings()
    var curves = Curve.presets
    var devices = [String:DeviceBook]()
    var pending: Run?
    var pendingPeer: String?
    func validate() throws {
        try require(format == "PuffcoPlus.iPhone.1", "Choose a Puffco+ iPhone backup.")
        try require(!curves.isEmpty && curves.count <= 250 && Set(curves.map(\.id)).count == curves.count && devices.count <= 100 && settings.favourites.count <= 3 && Set(settings.favourites).count == settings.favourites.count)
        for c in curves { try c.validate() }
        for (key,book) in devices { try require(UUID(uuidString:key) != nil); try book.validate() }
    }
}
struct Reading {
    var phase = -1
    var slot = -1
    var temp: Double?
    var battery: Int?
    var charging: Bool?
    var elapsed: Double?
    var total: Double?
    var target: Double?
    var seen = Date.distantPast
    var hot: Bool { (7...9).contains(phase) }
    var idle: Bool { phase == 5 || phase == 6 }
    var fresh: Bool { (0..<8).contains(Date().timeIntervalSince(seen)) }
    var remaining: Double? {
        guard phase == 8, let elapsed, let total, total > 0, elapsed <= total+10 else { return nil }
        return max(0,total-elapsed)
    }
    func allowStart(_ slot: Int, due: Bool) throws {
        try require(!due, "Clean the fitted chamber before starting.")
        try require(fresh && idle && self.slot == slot && (0...3).contains(slot), "Check the selected profile and device state.")
    }
}
struct Boost {
    let heat: Double
    let time: Double
    init(heat: Double, time: Double, target: Double, total: Double, elapsed: Double) throws {
        self.heat = heat + 10*5/9.0
        self.time = time + 15
        try require(heat >= 0 && time >= 0 && self.heat <= 20 && self.time <= 60 && target >= 204.5 && target+10*5/9.0 <= 310 && total > elapsed && elapsed >= 0, "Boost limit reached or session ended.")
    }
}
