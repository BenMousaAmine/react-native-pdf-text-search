// swift-tools-version:5.9
import PackageDescription

let package = Package(
    name: "RectMathLib",
    platforms: [.macOS(.v12)],
    targets: [
        .target(name: "RectMathLib", path: "ios", sources: ["RectMath.swift"]),
        .testTarget(name: "RectMathLibTests", dependencies: ["RectMathLib"], path: "ios/Tests"),
    ]
)
