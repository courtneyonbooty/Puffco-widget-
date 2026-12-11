#if os(iOS) && canImport(SwiftUI)
import SwiftUI
import UIKit

public struct DevicePreviewTheme {
    public var background: Color, border: Color, text: Color, secondary: Color
    public init(background: Color, border: Color, text: Color, secondary: Color) { self.background = background; self.border = border; self.text = text; self.secondary = secondary }
}
private struct MaskPath: Shape {
    let source: String
    func path(in rect: CGRect) -> Path {
        let regex = try! NSRegularExpression(pattern: "[MLCZ]|-?[0-9]+(?:\\.[0-9]+)?")
        let range = NSRange(source.startIndex..., in: source)
        let tokens = regex.matches(in: source, range: range).compactMap { Range($0.range, in: source).map { String(source[$0]) } }
        var path = Path(); var i = 0
        while i < tokens.count {
            let op = tokens[i]; i += 1
            if op == "Z" { path.closeSubpath(); continue }
            let n = op == "C" ? 6 : 2; guard i+n <= tokens.count else { return Path() }
            let v = tokens[i..<(i+n)].compactMap(Double.init); i += n; guard v.count == n else { return Path() }
            func point(_ j: Int) -> CGPoint { CGPoint(x: CGFloat(v[j])/512*rect.width, y: CGFloat(v[j+1])/1024*rect.height) }
            if op == "M" { path.move(to: point(0)) } else if op == "L" { path.addLine(to: point(0)) } else if op == "C" { path.addCurve(to: point(4), control1: point(0), control2: point(2)) }
        }
        return path
    }
}
private struct InverseMask: Shape {
    let mask: MaskPath
    func path(in rect: CGRect) -> Path { var p = Path(rect); p.addPath(mask.path(in: rect)); return p }
}
private struct PreviewVisibility: PreferenceKey { static var defaultValue: CGRect = .zero; static func reduce(value: inout CGRect, nextValue: () -> CGRect) { value = nextValue() } }

/// Local rendering only. The host app keeps its Apply/readback action separate.
public struct DeviceLightingPreview: View {
    public var edition: PeakProEdition, mode: Int, colour: Int, brightness: Int, speed: Int, stealth: Bool, connected: Bool, theme: DevicePreviewTheme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var visible = true
    @State private var epoch = Date()
    private let catalog: DeviceArtCatalog?
    public init(edition: PeakProEdition, mode: Int, colour: Int, brightness: Int, speed: Int = 1, stealth: Bool, connected: Bool, theme: DevicePreviewTheme) {
        self.edition = edition; self.mode = mode; self.colour = colour; self.brightness = brightness; self.speed = speed; self.stealth = stealth; self.connected = connected; self.theme = theme; self.catalog = try? DeviceArtCatalog()
    }
    private func colour(_ rgb: Int, opacity: Double = 1) -> Color { Color(.sRGB, red: Double((rgb>>16)&255)/255, green: Double((rgb>>8)&255)/255, blue: Double(rgb&255)/255, opacity: opacity) }
    public var body: some View {
        VStack(spacing: 4) {
            TimelineView(.animation(minimumInterval: 1/30, paused: reduceMotion || stealth || mode == 1 || !visible || scenePhase != .active)) { time in
                GeometryReader { geometry in
                    if let catalog, let url = catalog.resource(edition.file), let uiImage = UIImage(contentsOfFile: url.path) {
                        let elapsed = reduceMotion ? Int64(1800) : Int64(max(0,time.date.timeIntervalSince(epoch))*1000)
                        let sample = DeviceLightTimeline.sample(mode: mode, base: colour, milliseconds: elapsed, speed: speed, brightness: brightness, stealth: stealth)
                        let basePalette = (0...32).map { DeviceLightTimeline.sample(mode: mode, base: colour, milliseconds: elapsed, position: Double($0)/32, speed: speed, brightness: brightness) }
                        let glass = MaskPath(source: catalog.path(edition == .glacier ? "sculptedGlass" : "standardGlass"))
                        let base = MaskPath(source: catalog.path("baseIllumination"))
                        let art = Image(uiImage: uiImage).resizable().renderingMode(.original).interpolation(.high)
                        ZStack {
                            art.mask(InverseMask(mask: glass).fill(style: FillStyle(eoFill: true)))
                            art.mask(glass)
                            if !stealth && brightness > 0 {
                                if sample != 0 {
                                    LinearGradient(stops: [.init(color: self.colour(sample,opacity: 0),location: 0.094), .init(color: self.colour(sample,opacity: 0.333),location: 0.337), .init(color: self.colour(sample,opacity: 0.65),location: 0.598)], startPoint: .top, endPoint: .bottom).mask(glass)
                                    art.opacity(0.62).mask(glass)
                                }
                                if basePalette.contains(where: { $0 != 0 }) { LinearGradient(colors: basePalette.map { self.colour($0,opacity: 0.8) },startPoint: UnitPoint(x: 103/512,y: 0),endPoint: UnitPoint(x: 425/512,y: 0)).mask(base) }
                            }
                        }.frame(width: min(geometry.size.width,geometry.size.height/2),height: min(geometry.size.height,geometry.size.width*2)).position(x: geometry.size.width/2,y: geometry.size.height/2)
                    } else { Text("Device illustration unavailable").foregroundStyle(theme.secondary) }
                }
            }.aspectRatio(0.6, contentMode: .fit)
            Text("\(edition.label) · local preview").foregroundStyle(theme.text).font(.footnote)
            Text(stealth ? "Stealth · emitted light off" : connected ? "Appearance illustration" : "No device connected").foregroundStyle(theme.secondary).font(.caption)
        }.padding(12).background(theme.background,in: RoundedRectangle(cornerRadius: 14)).overlay(RoundedRectangle(cornerRadius: 14).stroke(theme.border,lineWidth: 1))
        .background(GeometryReader { p in Color.clear.preference(key: PreviewVisibility.self,value: p.frame(in: .global)) })
        .onPreferenceChange(PreviewVisibility.self) { visible = $0.intersects(UIScreen.main.bounds) }
        .onDisappear { visible = false }.onAppear { visible = true }
        .onChange(of: mode) { _ in epoch = Date() }
        .accessibilityElement(children: .combine)
    }
}
#endif
