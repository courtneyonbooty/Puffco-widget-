// swift-tools-version: 5.9
import PackageDescription
let package = Package(
    name: "DeviceAppearanceKit",
    platforms: [.iOS(.v16), .macOS(.v13)],
    products: [.library(name: "DeviceAppearanceKit", targets: ["DeviceAppearanceKit"])],
    targets: [
        .target(name: "DeviceAppearanceKit", resources: [.copy("Resources/device-appearance")]),
        .testTarget(name: "DeviceAppearanceKitTests", dependencies: ["DeviceAppearanceKit"])
    ]
)
