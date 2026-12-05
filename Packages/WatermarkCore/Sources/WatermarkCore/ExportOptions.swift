import Foundation

/// Định dạng file ảnh khi xuất.
public enum OutputFormat: String, Codable, CaseIterable, Sendable {
    case jpeg
    case heic

    public var fileExtension: String { self == .jpeg ? "jpg" : "heic" }
    public var utTypeIdentifier: String { self == .jpeg ? "public.jpeg" : "public.heic" }
    public var label: String { self == .jpeg ? "JPEG" : "HEIC" }
}

/// Thiết lập khi xuất ảnh. Mọi giá trị đều được kẹp lại bằng `validated()` trước khi dùng,
/// không tin giá trị đọc từ bộ nhớ máy hay người dùng gõ vào.
public struct ExportOptions: Codable, Equatable, Sendable {
    /// Chiều ngang ảnh xuất (pixel). `nil` = giữ nguyên chiều ngang gốc.
    public var targetWidth: Int?
    /// Cho phép phóng to ảnh nhỏ hơn `targetWidth`. Mặc định tắt (phóng to làm ảnh mờ).
    public var allowUpscale: Bool
    /// DPI ghi vào thông tin file (chỉ là siêu dữ liệu dùng khi in, không đổi số pixel).
    public var dpi: Int
    public var format: OutputFormat
    /// Chất lượng nén 0.5…1.0. Mặc định 1.0 (100%, nét nhất).
    public var quality: Double
    /// Xoá toạ độ GPS và địa danh trong siêu dữ liệu ảnh.
    public var stripLocation: Bool

    public static let widthRange = 200...12_000
    public static let dpiRange = 72...1_200
    public static let qualityRange = 0.5...1.0

    public static let `default` = ExportOptions(
        targetWidth: nil, allowUpscale: false, dpi: 72, format: .jpeg, quality: 1.0, stripLocation: true
    )

    public init(targetWidth: Int?, allowUpscale: Bool, dpi: Int, format: OutputFormat, quality: Double, stripLocation: Bool) {
        self.targetWidth = targetWidth
        self.allowUpscale = allowUpscale
        self.dpi = dpi
        self.format = format
        self.quality = quality
        self.stripLocation = stripLocation
    }

    /// Bản đã kẹp mọi giá trị vào miền hợp lệ.
    public func validated() -> ExportOptions {
        var copy = self
        copy.targetWidth = targetWidth.map { Self.clamp($0, Self.widthRange) }
        copy.dpi = Self.clamp(dpi, Self.dpiRange)
        copy.quality = quality.isFinite ? min(Self.qualityRange.upperBound, max(Self.qualityRange.lowerBound, quality)) : 1.0
        return copy
    }

    private static func clamp(_ value: Int, _ range: ClosedRange<Int>) -> Int {
        min(range.upperBound, max(range.lowerBound, value))
    }
}
