import CoreGraphics
import Foundation
import ImageIO

/// Bộ xử lý ảnh. Mọi đường đi (xem trước + xuất thật) đều vẽ watermark qua `compose`
/// để kết quả xem trước luôn khớp ảnh xuất.
public enum WatermarkRenderer {
    /// Ảnh gốc lớn hơn ngưỡng này bị từ chối để không làm app hết bộ nhớ.
    public static let maxSourceMegapixels = 200

    public struct Preview: @unchecked Sendable {
        public let image: CGImage
        public let exportSize: PixelSize
        /// Watermark bị phóng to bao nhiêu lần khi xuất; trên 1 là kém nét hơn bản gốc.
        public let watermarkScale: Double
    }

    // MARK: - Đọc ảnh

    public static func makeSource(_ data: Data) throws -> CGImageSource {
        let options = [kCGImageSourceShouldCache: false] as CFDictionary
        guard !data.isEmpty,
              let source = CGImageSourceCreateWithData(data as CFData, options),
              CGImageSourceGetType(source) != nil,
              CGImageSourceGetCount(source) > 0
        else { throw RenderError.unreadableImage }
        return source
    }

    /// Kích thước ảnh SAU KHI xoay theo EXIF orientation.
    public static func orientedSize(of source: CGImageSource) throws -> PixelSize {
        guard let props = CGImageSourceCopyPropertiesAtIndex(source, 0, nil) as? [CFString: Any],
              let width = (props[kCGImagePropertyPixelWidth] as? NSNumber)?.intValue,
              let height = (props[kCGImagePropertyPixelHeight] as? NSNumber)?.intValue,
              width > 0, height > 0
        else { throw RenderError.unreadableImage }

        let megapixels = (Double(width) * Double(height) / 1_000_000).rounded(.up)
        if megapixels > Double(maxSourceMegapixels) {
            throw RenderError.sourceTooLarge(megapixels: Int(megapixels))
        }
        let orientation = (props[kCGImagePropertyOrientation] as? NSNumber)?.intValue ?? 1
        let swapsAxes = (5...8).contains(orientation)
        return swapsAxes ? PixelSize(width: height, height: width) : PixelSize(width: width, height: height)
    }

    /// Giải mã ảnh đã xoay đúng chiều, cạnh dài ≤ `maxPixelSize` (không phóng to).
    public static func decodeOriented(_ source: CGImageSource, maxPixelSize: Int) throws -> CGImage {
        let options: [CFString: Any] = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: max(1, maxPixelSize),
            kCGImageSourceShouldCacheImmediately: true,
        ]
        guard let image = CGImageSourceCreateThumbnailAtIndex(source, 0, options as CFDictionary) else {
            throw RenderError.decodeFailed
        }
        return image
    }

    /// Ảnh thu nhỏ (đã xoay đúng chiều) có chiều ngang ≤ `maxWidth` — dùng cho lưới xem trước.
    public static func decodeThumbnail(sourceData: Data, maxWidth: Int) throws -> CGImage {
        let source = try makeSource(sourceData)
        let size = try orientedSize(of: source)
        let scale = min(1, Double(max(1, maxWidth)) / Double(size.width))
        let longSide = Int((Double(max(size.width, size.height)) * scale).rounded(.up))
        return try decodeOriented(source, maxPixelSize: longSide)
    }

    // MARK: - Ghép watermark (hàm vẽ DUY NHẤT)

    public static func compose(base: CGImage, canvas: PixelSize, watermark: WatermarkSpec?) throws -> CGImage {
        guard canvas.width > 0, canvas.height > 0 else { throw RenderError.contextFailed }
        let context = try makeContext(size: canvas, preferredSpace: base.colorSpace)
        let fullRect = CGRect(x: 0, y: 0, width: canvas.width, height: canvas.height)

        context.interpolationQuality = .high
        // Nền trắng: ảnh gốc PNG trong suốt sẽ không bị nền đen khi xuất JPEG.
        context.setFillColor(CGColor(srgbRed: 1, green: 1, blue: 1, alpha: 1))
        context.fill(fullRect)
        context.draw(base, in: fullRect)

        if let watermark {
            let image = watermark.image(forCanvas: canvas)
            let rect = WatermarkGeometry.watermarkRect(
                canvas: canvas,
                watermark: PixelSize(width: image.width, height: image.height),
                layout: watermark.layout
            )
            context.saveGState()
            context.setAlpha(CGFloat(watermark.layout.clampedOpacity))
            context.draw(image, in: rect)
            context.restoreGState()
        }

        guard let output = context.makeImage() else { throw RenderError.contextFailed }
        return output
    }

    /// Canvas 8-bit RGB không alpha. Giữ không gian màu của ảnh gốc (vd. Display P3 của iPhone)
    /// nếu là RGB; ảnh xám/CMYK hoặc không gian màu không dựng được canvas → sRGB.
    static func makeContext(size: PixelSize, preferredSpace: CGColorSpace?) throws -> CGContext {
        let bitmapInfo = CGImageAlphaInfo.noneSkipLast.rawValue
        var candidates: [CGColorSpace] = []
        if let preferredSpace, preferredSpace.model == .rgb { candidates.append(preferredSpace) }
        if let srgb = CGColorSpace(name: CGColorSpace.sRGB) { candidates.append(srgb) }
        for space in candidates {
            if let context = CGContext(
                data: nil, width: size.width, height: size.height,
                bitsPerComponent: 8, bytesPerRow: 0, space: space, bitmapInfo: bitmapInfo
            ) { return context }
        }
        throw RenderError.contextFailed
    }

    // MARK: - Xuất

    /// Ảnh kết quả ở kích thước xuất thật (không mã hoá) — dùng cho màn xem trước lớn.
    /// `maxDisplayWidth` giới hạn kích thước vẽ để đỡ tốn bộ nhớ; trả kèm kích thước xuất thật.
    public static func renderPreview(
        sourceData: Data, watermark: WatermarkSpec?, options: ExportOptions, maxDisplayWidth: Int
    ) throws -> Preview {
        let options = options.validated()
        let source = try makeSource(sourceData)
        let exportSize = WatermarkGeometry.outputSize(source: try orientedSize(of: source), options: options)
        let displayWidth = min(exportSize.width, max(1, maxDisplayWidth))
        let displaySize = PixelSize(
            width: displayWidth,
            height: max(1, Int((Double(exportSize.height) * Double(displayWidth) / Double(exportSize.width)).rounded()))
        )
        let base = try decodeOriented(source, maxPixelSize: max(displaySize.width, displaySize.height))
        let scale = watermark.map { watermark in
            let image = watermark.image(forCanvas: exportSize)
            let rect = WatermarkGeometry.watermarkRect(
                canvas: exportSize, watermark: PixelSize(width: image.width, height: image.height), layout: watermark.layout
            )
            return Double(rect.width) / Double(image.width)
        }
        return Preview(
            image: try compose(base: base, canvas: displaySize, watermark: watermark),
            exportSize: exportSize, watermarkScale: scale ?? 0
        )
    }

    /// Xử lý trọn 1 ảnh: giải mã → resize → ghép watermark → mã hoá kèm siêu dữ liệu.
    public static func export(sourceData: Data, watermark: WatermarkSpec?, options: ExportOptions) throws -> Data {
        let options = options.validated()
        let source = try makeSource(sourceData)
        let size = WatermarkGeometry.outputSize(source: try orientedSize(of: source), options: options)
        // Khối riêng để trả bộ nhớ ảnh gốc đã giải mã trước khi mã hoá.
        let composed = try autoreleasepool {
            try compose(base: decodeOriented(source, maxPixelSize: max(size.width, size.height)), canvas: size, watermark: watermark)
        }
        let sourceProps = (CGImageSourceCopyPropertiesAtIndex(source, 0, nil) as? [CFString: Any]) ?? [:]
        let props = ImageMetadata.outputProperties(from: sourceProps, size: size, options: options)
        return try encode(composed, properties: props, typeIdentifier: options.format.utTypeIdentifier)
    }

    static func encode(_ image: CGImage, properties: [CFString: Any], typeIdentifier: String) throws -> Data {
        let data = NSMutableData()
        guard let destination = CGImageDestinationCreateWithData(
            data as CFMutableData, typeIdentifier as CFString, 1, nil
        ) else { throw RenderError.encoderUnavailable(typeIdentifier) }
        CGImageDestinationAddImage(destination, image, properties as CFDictionary)
        guard CGImageDestinationFinalize(destination) else { throw RenderError.encodeFailed }
        return data as Data
    }
}

extension WatermarkRenderer {
    /// Ảnh này do chính app xuất ra (đã có watermark).
    public static func isOwnOutput(_ data: Data) -> Bool {
        guard let source = CGImageSourceCreateWithData(data as CFData, nil),
              let properties = CGImageSourceCopyPropertiesAtIndex(source, 0, nil) as? [CFString: Any],
              let tiff = properties[kCGImagePropertyTIFFDictionary] as? [CFString: Any] else { return false }
        return tiff[kCGImagePropertyTIFFSoftware] as? String == ImageMetadata.marker
    }
}
