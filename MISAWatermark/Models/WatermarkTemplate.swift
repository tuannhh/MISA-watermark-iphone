import Foundation
import WatermarkCore

/// Một mẫu watermark lưu trên máy.
/// `landscapeFile`/`portraitFile` là TÊN file trong thư mục Watermarks của app
/// (hoặc `bundle:<tên>` cho mẫu có sẵn đóng gói trong app).
struct WatermarkTemplate: Identifiable, Codable, Equatable, Hashable {
    var id: UUID
    var name: String
    var landscapeFile: String
    var portraitFile: String?
    var layout: WatermarkLayout
    var isBuiltIn: Bool
    var createdAt: Date

    static func == (lhs: WatermarkTemplate, rhs: WatermarkTemplate) -> Bool {
        lhs.id == rhs.id && lhs.name == rhs.name && lhs.landscapeFile == rhs.landscapeFile
            && lhs.portraitFile == rhs.portraitFile && lhs.layout == rhs.layout
            && lhs.isBuiltIn == rhs.isBuiltIn && lhs.createdAt == rhs.createdAt
    }

    func hash(into hasher: inout Hasher) { hasher.combine(id) }

    var summary: String {
        var parts = [layout.position == .bottom ? String(localized: "Đặt ở dưới") : String(localized: "Đặt ở trên")]
        if layout.clampedOpacity < 1 { parts.append(String(localized: "đậm \(Int((layout.clampedOpacity * 100).rounded()))%")) }
        if layout.clampedMarginPercent > 0 { parts.append(String(localized: "lề \(Int(layout.clampedMarginPercent.rounded()))%")) }
        if portraitFile != nil { parts.append(String(localized: "có bản ảnh dọc")) }
        return parts.joined(separator: " · ")
    }
}
