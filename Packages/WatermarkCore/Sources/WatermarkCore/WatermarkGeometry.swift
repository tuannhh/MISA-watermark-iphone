import CoreGraphics

public struct PixelSize: Equatable, Sendable, CustomStringConvertible {
    public var width: Int
    public var height: Int

    public init(width: Int, height: Int) {
        self.width = width
        self.height = height
    }

    public var description: String { "\(width)×\(height)" }
}

/// Toán học thuần (không vẽ) — tách riêng để kiểm thử từng nhánh.
public enum WatermarkGeometry {
    /// Kích thước ảnh xuất: chiều ngang theo thiết lập, chiều cao giữ tỉ lệ gốc.
    /// `options` nên đã qua `validated()`.
    public static func outputSize(source: PixelSize, options: ExportOptions) -> PixelSize {
        let sourceWidth = max(1, source.width)
        let sourceHeight = max(1, source.height)
        var width = options.targetWidth ?? sourceWidth
        if !options.allowUpscale { width = min(width, sourceWidth) }
        width = max(1, width)
        let height = max(1, Int((Double(sourceHeight) * Double(width) / Double(sourceWidth)).rounded()))
        return PixelSize(width: width, height: height)
    }

    /// Khung vẽ watermark trên canvas (gốc toạ độ CoreGraphics: góc DƯỚI-trái).
    /// Watermark co giãn bằng chiều ngang canvas trừ 2 lề, giữ tỉ lệ. Nếu ảnh quá dẹt khiến
    /// watermark cao hơn ảnh thì thu nhỏ theo chiều cao và căn giữa ngang.
    public static func watermarkRect(canvas: PixelSize, watermark: PixelSize, layout: WatermarkLayout) -> CGRect {
        let canvasWidth = Double(max(1, canvas.width))
        let canvasHeight = Double(max(1, canvas.height))
        let ratio = Double(max(1, watermark.height)) / Double(max(1, watermark.width))
        let margin = canvasWidth * layout.clampedMarginPercent / 100

        var width = max(1, canvasWidth - 2 * margin)
        var height = width * ratio
        let maxHeight = max(1, canvasHeight - 2 * margin)
        if height > maxHeight {
            height = maxHeight
            width = height / ratio
        }
        let x = (canvasWidth - width) / 2
        let y = layout.position == .bottom ? margin : canvasHeight - margin - height
        return CGRect(x: x, y: y, width: width, height: height)
    }
}
