import CoreGraphics
import Foundation
import ImageIO

/// Nạp ảnh watermark do người dùng chọn: kiểm tra hợp lệ, xoay đúng chiều,
/// chuẩn hoá về PNG (giữ nền trong suốt) trước khi lưu vào bộ nhớ app.
public enum WatermarkImageLoader {
    public static let maxDimension = 10_000

    public static func load(data: Data) throws -> CGImage {
        let source = try WatermarkRenderer.makeSource(data)
        let size = try WatermarkRenderer.orientedSize(of: source)
        guard size.width <= maxDimension, size.height <= maxDimension else {
            throw RenderError.watermarkTooLarge(maxDimension: maxDimension)
        }
        return try WatermarkRenderer.decodeOriented(source, maxPixelSize: max(size.width, size.height))
    }

    public static func pngData(_ image: CGImage) throws -> Data {
        try WatermarkRenderer.encode(image, properties: [:], typeIdentifier: "public.png")
    }
}
