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
        var parts = ["Đặt ở \(layout.position.label.lowercased())"]
        if layout.clampedOpacity < 1 { parts.append("đậm \(Int((layout.clampedOpacity * 100).rounded()))%") }
        if layout.clampedMarginPercent > 0 { parts.append("lề \(Int(layout.clampedMarginPercent.rounded()))%") }
        if portraitFile != nil { parts.append("có bản ảnh dọc") }
        return parts.joined(separator: " · ")
    }
}
