import ActivityKit
import AppIntents
import WidgetKit
import SwiftUI

private struct ShortEntry: TimelineEntry { var date: Date = Date() }
private struct Provider: TimelineProvider {
    func placeholder(in context: Context) -> ShortEntry { ShortEntry() }
    func getSnapshot(in context: Context, completion: @escaping (ShortEntry) -> Void) { completion(ShortEntry()) }
    func getTimeline(in context: Context, completion: @escaping (Timeline<ShortEntry>) -> Void) {
        completion(Timeline(entries:[ShortEntry()],policy:.never))
    }
}
private struct ShortcutCard: View {
    @Environment(\.widgetFamily) var family
    var body: some View {
        Group {
            if family == .accessoryCircular {
                Image(systemName: "power.circle").font(.largeTitle)
            } else if family == .accessoryRectangular {
                Label("Open Puffco+",systemImage:"power")
            } else {
                VStack(alignment: .leading, spacing: 7) {
                    HStack { Image(systemName:"power.circle").font(.title); Spacer(); Text("Puffco+").bold() }
                    Spacer()
                    Text("Open Control").font(.headline)
                    if family == .systemMedium {
                        HStack {
                            ForEach(["Curves","Profiles","Analytics"],id:\.self) { name in
                                if let url=URL(string:"puffcoplus://"+name.lowercased()) {
                                    Link(name,destination:url).font(.caption).frame(maxWidth:.infinity).padding(7).background(.white.opacity(0.14),in:Capsule())
                                }
                            }
                        }
                    }
                }.foregroundStyle(.white)
            }
        }.containerBackground(Color(white:0.09),for:.widget)
         .widgetURL(URL(string:"puffcoplus://control"))
    }
}
private struct Shortcut: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind:"Puffco.Quick",provider:Provider()) { _ in ShortcutCard() }
            .configurationDisplayName("Puffco+")
            .description("Open Control or a saved view. No heat starts from a shortcut.")
            .supportedFamilies([.systemSmall,.systemMedium,.accessoryCircular,.accessoryRectangular])
    }
}
private struct SessionCard: Widget {
    func label(_ c: ActivityViewContext<SessionAttributes>) -> String {
        c.isStale ? "Open Control" : c.state.temperature + "   " + c.state.remaining
    }
    var body: some WidgetConfiguration {
        ActivityConfiguration(for:SessionAttributes.self) { c in
            HStack {
                VStack(alignment:.leading,spacing:5) {
                    Text(label(c)).font(.title3.bold()).monospacedDigit()
                    Text(c.isStale ? "Check your device" : c.attributes.device+" · "+c.state.battery).font(.subheadline)
                }
                Spacer()
                Button(intent:StopSession(token:c.attributes.token)) { Label("Stop",systemImage:"stop.fill") }.buttonStyle(.borderedProminent)
            }.padding().activityBackgroundTint(.black).foregroundStyle(.white).widgetURL(URL(string:"puffcoplus://control"))
        } dynamicIsland: { c in
            DynamicIsland {
                DynamicIslandExpandedRegion(.leading) { Text(c.isStale ? "Puffco+" : c.state.temperature).font(.headline) }
                DynamicIslandExpandedRegion(.trailing) { Text(c.isStale ? "Check device" : c.state.remaining).monospacedDigit() }
                DynamicIslandExpandedRegion(.bottom) {
                    HStack {
                        Text(c.attributes.device).lineLimit(1)
                        Spacer()
                        Button(intent: StopSession(token:c.attributes.token)) { Label("Stop", systemImage:"stop.fill") }
                    }
                }
            } compactLeading: { Image(systemName:"timer") }
              compactTrailing: { Text(c.isStale ? "—" : c.state.remaining).monospacedDigit() }
              minimal: { Image(systemName:"timer") }
              .widgetURL(URL(string:"puffcoplus://control"))
        }
    }
}
@available(iOS 18.0, *)
private struct ControlLauncher: ControlWidget {
    var body: some ControlWidgetConfiguration {
        StaticControlConfiguration(kind:"Puffco.Open") {
            ControlWidgetButton(action:ShowControl()) { Label("Puffco+",systemImage:"power.circle") }
        }.displayName("Puffco+").description("Open Control.")
    }
}
@main struct PuffcoWidgets: WidgetBundle {
    @WidgetBundleBuilder var body: some Widget {
        Shortcut()
        SessionCard()
        if #available(iOS 18.0, *) { ControlLauncher() }
    }
}
