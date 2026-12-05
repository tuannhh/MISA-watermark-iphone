import Foundation

public enum RenderError: Error, Equatable, LocalizedError {
    case unreadableImage
    case decodeFailed
    case contextFailed
    case encodeFailed
    case encoderUnavailable(String)
    case sourceTooLarge(megapixels: Int)
    case watermarkTooLarge(maxDimension: Int)

    public var errorDescription: String? {
        switch self {
        case .unreadableImage: return "Không đọc được file ảnh (file hỏng hoặc không phải ảnh)."
        case .decodeFailed: return "Không giải mã được ảnh."
        case .contextFailed: return "Không đủ bộ nhớ để xử lý ảnh này."
        case .encodeFailed: return "Không ghi được ảnh đầu ra."
        case .encoderUnavailable(let format): return "Máy không hỗ trợ xuất định dạng \(format)."
        case .sourceTooLarge(let mp): return "Ảnh quá lớn (\(mp) MP). Giới hạn \(WatermarkRenderer.maxSourceMegapixels) MP."
        case .watermarkTooLarge(let maxDimension): return "Ảnh watermark quá lớn. Mỗi cạnh tối đa \(maxDimension) px."
        }
    }
}
