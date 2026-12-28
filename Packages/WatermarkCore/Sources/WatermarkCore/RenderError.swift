import Foundation

// Chữ trong lõi được tra ở bảng dịch của app (MISAWatermark/Resources/Localizable.xcstrings).
// Chạy bằng dòng lệnh hoặc kiểm thử thì không có bảng dịch nên hiện nguyên câu tiếng Việt.

public enum RenderError: Error, Equatable, LocalizedError {
    case unreadableImage
    /// Hệ thống không đưa được file gốc, thường vì ảnh chỉ nằm trên iCloud mà máy không có mạng.
    case sourceUnavailable
    case decodeFailed
    case contextFailed
    case encodeFailed
    case encoderUnavailable(String)
    case sourceTooLarge(megapixels: Int)
    case watermarkTooLarge(maxDimension: Int)

    public var errorDescription: String? {
        switch self {
        case .unreadableImage: return String(localized: "Không đọc được file ảnh (file hỏng hoặc không phải ảnh).")
        case .sourceUnavailable: return String(localized: "Không lấy được ảnh. Nếu ảnh nằm trên iCloud, hãy kết nối mạng rồi thử lại.")
        case .decodeFailed: return String(localized: "Không giải mã được ảnh.")
        case .contextFailed: return String(localized: "Không đủ bộ nhớ để xử lý ảnh này.")
        case .encodeFailed: return String(localized: "Không ghi được ảnh đầu ra.")
        case .encoderUnavailable(let format): return String(localized: "Máy không hỗ trợ xuất định dạng \(format).")
        case .sourceTooLarge(let mp): return String(localized: "Ảnh quá lớn (\(String(mp)) MP). Giới hạn \(String(WatermarkRenderer.maxSourceMegapixels)) MP.")
        case .watermarkTooLarge(let maxDimension): return String(localized: "Ảnh watermark quá lớn. Mỗi cạnh tối đa \(String(maxDimension)) px.")
        }
    }
}
