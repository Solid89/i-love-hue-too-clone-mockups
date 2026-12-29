// swift-tools-version:5.9
import PackageDescription

// MadderCore holds every rule of the game, with no screens. It builds and tests on Linux and on a Mac.
let package = Package(
    name: "MadderCore",
    platforms: [.iOS(.v16), .macOS(.v13)],
    products: [.library(name: "MadderCore", targets: ["MadderCore"])],
    targets: [
        .target(name: "MadderCore"),
        .testTarget(name: "MadderCoreTests", dependencies: ["MadderCore"], resources: [.copy("golden.json")]),
    ]
)
