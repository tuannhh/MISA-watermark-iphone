// swift-tools-version:5.10
// Lõi xử lý ảnh của MISA Watermark — chỉ dùng CoreGraphics + ImageIO nên chạy được
// cả trên iOS (app) lẫn macOS (kiểm thử tự động + công cụ dòng lệnh wmcli).
import PackageDescription

let package = Package(
    name: "WatermarkCore",
    platforms: [.iOS(.v17), .macOS(.v14)],
    products: [
        .library(name: "WatermarkCore", targets: ["WatermarkCore"]),
        .executable(name: "wmcli", targets: ["wmcli"]),
    ],
    targets: [
        .target(name: "WatermarkCore"),
        .executableTarget(name: "wmcli", dependencies: ["WatermarkCore"]),
        .testTarget(name: "WatermarkCoreTests", dependencies: ["WatermarkCore"]),
    ]
)
