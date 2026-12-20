import ActivityKit
import AppIntents
import Foundation

struct SessionAttributes: ActivityAttributes {
    struct ContentState: Codable, Hashable {
        var temperature: String
        var remaining: String
        var battery: String
    }
    var token: String
    var device: String
}
extension Notification.Name {
    static let control = Notification.Name("PuffcoPlus.Control")
    static let endCycle = Notification.Name("PuffcoPlus.Stop")
}
struct ShowControl: AppIntent {
    static var title: LocalizedStringResource = "Open Puffco+"
    static var openAppWhenRun: Bool = true
    @MainActor func perform() async throws -> some IntentResult {
        NotificationCenter.default.post(name: .control, object: nil)
        return .result()
    }
}
struct StopSession: LiveActivityIntent {
    static var title: LocalizedStringResource = "Stop session"
    static var openAppWhenRun: Bool = true
    static var authenticationPolicy: IntentAuthenticationPolicy = .requiresAuthentication
    @Parameter(title: "Session") var token: String
    init() {}
    init(token: String) { self.token = token }
    @MainActor func perform() async throws -> some IntentResult {
        NotificationCenter.default.post(name: .endCycle, object: token)
        return .result()
    }
}
