import CoreGraphics

/// Vị trí đặt watermark theo chiều dọc. Chiều ngang luôn phủ đủ bề ngang ảnh.
public enum WatermarkPosition: String, Codable, CaseIterable, Sendable {
    case bottom
    case top

    public var label: String { self == .bottom ? String(localized: "Dưới") : String(localized: "Trên") }
}

/// Bố cục watermark — phần lưu được (Codable) của một mẫu.
public struct WatermarkLayout: Codable, Equatable, Sendable {
    public var position: WatermarkPosition
    /// Độ đậm 0.1…1.
    public var opacity: Double
    /// Lề tính theo % chiều ngang ảnh, 0…10. Lề 0 = watermark phủ sát mép.
    public var marginPercent: Double

    public static let opacityRange = 0.1...1.0
    public static let marginRange = 0.0...10.0

    public init(position: WatermarkPosition = .bottom, opacity: Double = 1, marginPercent: Double = 0) {
        self.position = position
        self.opacity = opacity
        self.marginPercent = marginPercent
    }

    public var clampedOpacity: Double {
        opacity.isFinite ? min(Self.opacityRange.upperBound, max(Self.opacityRange.lowerBound, opacity)) : 1
    }

    public var clampedMarginPercent: Double {
        marginPercent.isFinite ? min(Self.marginRange.upperBound, max(Self.marginRange.lowerBound, marginPercent)) : 0
    }
}

/// Watermark đã giải mã, sẵn sàng để vẽ. `portrait` là bản riêng cho ảnh dọc (tuỳ chọn).
/// CGImage là bất biến nên an toàn khi chuyển giữa các luồng.
public struct WatermarkSpec: @unchecked Sendable {
    public let landscape: CGImage
    public let portrait: CGImage?
    public var layout: WatermarkLayout

    public init(landscape: CGImage, portrait: CGImage? = nil, layout: WatermarkLayout = WatermarkLayout()) {
        self.landscape = landscape
        self.portrait = portrait
        self.layout = layout
    }

    /// Ảnh dọc (cao > ngang) dùng bản dọc nếu có; còn lại dùng bản ngang.
    public func image(forCanvas size: PixelSize) -> CGImage {
        if size.height > size.width, let portrait { return portrait }
        return landscape
    }
}
