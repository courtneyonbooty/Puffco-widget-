import Foundation

public enum PeakProEdition: String, CaseIterable, Codable {
    case neutral, onyx, white, plasma, glacier
    public var label: String { self == .neutral ? "Neutral Peak Pro" : rawValue.capitalized }
    public var file: String { self == .neutral ? "neutral.png" : "peak_pro_\(rawValue).png" }
    public var iconFile: String { "icon_\(rawValue).png" }
}

/// Supply an identifier from the current CBPeripheral, never the selected/saved device or its name.
public struct DeviceAppearanceIdentity: Equatable {
    public var connected: Bool
    public var peripheralIdentifier: UUID?
    public var modelCode: UInt32?
    public init(connected: Bool, peripheralIdentifier: UUID?, modelCode: UInt32?) {
        self.connected = connected; self.peripheralIdentifier = peripheralIdentifier; self.modelCode = modelCode
    }
    public var storageKey: String? {
        guard connected, let id = peripheralIdentifier else { return nil }
        return "device_appearance_ios_" + id.uuidString
    }
    public var detectedEdition: PeakProEdition { .neutral }
    public static func readModelCode(_ bytes: Data) -> UInt32? {
        guard bytes.count == 4 else { return nil }
        return bytes.enumerated().reduce(UInt32(0)) { $0 | (UInt32($1.element) << ($1.offset * 8)) }
    }
}

public enum DeviceAppearanceSelection {
    public static func resolve(_ identity: DeviceAppearanceIdentity, defaults: UserDefaults = .standard) -> PeakProEdition {
        guard let key = identity.storageKey else { return .neutral }
        // Shared catalog has no verified hardware-edition rules. mdcd is not a SKU.
        return defaults.string(forKey: key).flatMap(PeakProEdition.init(rawValue:)) ?? .neutral
    }
    @discardableResult public static func save(_ edition: PeakProEdition, for identity: DeviceAppearanceIdentity, defaults: UserDefaults = .standard) -> Bool {
        guard let key = identity.storageKey else { return false }; defaults.set(edition.rawValue, forKey: key); return true
    }
    public static func source(_ identity: DeviceAppearanceIdentity, defaults: UserDefaults = .standard) -> String {
        guard identity.connected else { return "Local preview · no device connected" }
        let edition = resolve(identity, defaults: defaults)
        return edition == .neutral ? "Edition not detected · neutral illustration" : "User-selected illustration · \(edition.label)"
    }
}

public struct DeviceArtCatalog {
    public let root: [String: Any]
    public init() throws {
        guard let url = Bundle.module.url(forResource: "catalog", withExtension: "json", subdirectory: "device-appearance"),
              let root = try JSONSerialization.jsonObject(with: Data(contentsOf: url)) as? [String: Any],
              root["schema"] as? Int == 1,
              let rules = root["hardwareEditionRules"] as? [Any], rules.isEmpty else { throw CatalogError.invalid }
        self.root = root
    }
    public enum CatalogError: Error { case invalid }
    public func resource(_ filename: String) -> URL? { Bundle.module.url(forResource: filename, withExtension: nil, subdirectory: "device-appearance") }
    public var previewDefault: PeakProEdition { (root["previewDefaultEdition"] as? String).flatMap(PeakProEdition.init(rawValue:)) ?? .onyx }
    public func path(_ name: String) -> String { (root["layers"] as? [String: Any])?[name] as? String ?? "" }
}

/// Keeps an explicitly labelled offline example, but never carries A's finish into B's connection.
public struct DevicePreviewAppearanceState {
    public private(set) var edition: PeakProEdition = .onyx
    public private(set) var currentIdentifier: UUID?
    public init() { edition = (try? DeviceArtCatalog().previewDefault) ?? .onyx }
    public mutating func update(_ identity: DeviceAppearanceIdentity, defaults: UserDefaults = .standard) {
        if identity.connected { if let key = identity.storageKey, defaults.string(forKey: key) != nil { edition = DeviceAppearanceSelection.resolve(identity, defaults: defaults) } else { edition = (try? DeviceArtCatalog().previewDefault) ?? .onyx }; currentIdentifier = identity.peripheralIdentifier }
        else { currentIdentifier = nil }
    }
    public mutating func selectLocal(_ edition: PeakProEdition, connected: Bool) { if !connected { self.edition = edition } }
}

/// Pure port of the Android effect timelines; no CoreBluetooth dependency or commands.
public enum DeviceLightTimeline {
    private static func mix(_ a: Int, _ b: Int, _ f: Double) -> Int {
        let fraction = min(1.0, max(0.0, f))
        var rgb = 0
        for shift in [16, 8, 0] {
            let first = Double((a >> shift) & 255)
            let last = Double((b >> shift) & 255)
            let channel = (first * (1 - fraction) + last * fraction).rounded()
            rgb |= Int(channel) << shift
        }
        return rgb
    }
    private static func hue(_ value: Double) -> Int {
        let h = (value.truncatingRemainder(dividingBy: 1) + 1).truncatingRemainder(dividingBy: 1) * 6
        let region = Int(h), f = h - Double(region), a = Int((255 * (1-f)).rounded()), b = Int((255*f).rounded())
        switch region { case 0: return 0xff0000 | b << 8; case 1: return a << 16 | 0xff00; case 2: return 0xff00 | b; case 3: return a << 8 | 0xff; case 4: return b << 16 | 0xff; default: return 0xff0000 | a }
    }
    public static func sample(mode: Int, base: Int, milliseconds: Int64, audio: Double = 0, position: Double = 0.25, speed: Int = 1, brightness: Int = 128, stealth: Bool = false) -> Int {
        if stealth { return 0 }
        let raw = max(0, milliseconds); var t = Double(raw) / 1000; var rgb = base & 0xffffff, intensity = 1.0
        if mode == 7 { let phase = position - Double(raw)/5200; intensity = 0.08 + 0.92 * pow((1 + cos(phase * 2 * .pi))/2, 3) }
        else if mode == 5 { intensity = 0.55 + 0.45 * (sin(Double(raw) * .pi / 2600) + 1)/2 }
        else if mode == 101 || (200...211).contains(mode) {
            let steps = (raw / 250) * 250; t = Double(Int64(Double(steps) * [0.6,1,1.5][min(2,max(0,speed))])) / 1000
            let wave = (sin(t * .pi/3) + 1)/2
            switch mode {
            case 101: intensity = 0.74 + 0.16*sin(t*3.1) + 0.08*sin(t*7.7+0.4)
            case 200:
                let p = t.truncatingRemainder(dividingBy: 6)
                if p < 0.6 { rgb = 0xdfefff; intensity = 1 } else if p >= 1.2 && p < 1.8 { rgb = 0xc9e9ff; intensity = 0.8 } else { rgb = 0x284782; intensity = 0.16 }
            case 201: rgb = hue(t/12); intensity = 0.85
            case 202: rgb = mix(0x42e8ad,mix(0x48bfff,0xa252ff,(sin(t/4)+1)/2),wave); intensity = 0.55+0.35*wave
            case 203: rgb = mix(0xff39d6,0x398bff,(sin(t/2)+1)/2); intensity = 0.2+0.75*pow((sin(t * .pi)+1)/2,2)
            case 204: rgb = mix(0x1458dc,0x58f7d1,(sin(t/6)+1)/2); intensity = 0.4+0.5*(sin(t/3)+1)/2
            case 205: rgb = mix(0xff3c10,0xffb347,(sin(t*2.3)+1)/2); intensity = 0.6+0.22*sin(t*3.1)+0.1*sin(t*7.7)
            case 206: rgb = mix(0xff721c,0xab3bff,(sin(t/4.5)+1)/2); intensity = 0.8
            case 207:
                let p = t.truncatingRemainder(dividingBy: 4); rgb = mix(0xed244e,0xffa0ad,p < 0.6 ? 0.35 : 0); intensity = p < 0.6 ? 1 : p >= 1.2 && p < 1.8 ? 0.8 : 0.18
            case 208:
                let k = Int64(t/1.2), hash = (k &* 1103515245 &+ 12345) & 0x7fffffff; rgb = hue(Double(hash % 360)/360); intensity = 0.65+0.25*wave
            case 209: rgb = mix(0xff53cb,0x39e4ff,(sin(t * .pi/2)+1)/2); intensity = 0.8
            case 210: rgb = mix(0x3b35a5,0x8d7fff,(sin(t/8)+1)/2); intensity = 0.35+0.3*wave
            default:
                let level = audio.isFinite ? min(1,max(0,audio)) : 0; rgb = hue(t/18+level*0.22); intensity = 0.1+0.9*level
            }
        }
        let scale = min(1,max(0,intensity)) * Double(min(255,max(0,brightness))) / 255
        return [16,8,0].reduce(0) { $0 | (Int((Double((rgb >> $1) & 255) * scale).rounded()) << $1) }
    }
}
