// swift-tools-version: 5.9
import PackageDescription
let package = Package(name: "PuffcoCore", platforms: [.iOS(.v17), .macOS(.v13)],
    targets: [.target(name: "PuffcoCore", path: "Core"),
              .testTarget(name: "CoreTests", dependencies: ["PuffcoCore"], path: "Tests")])
