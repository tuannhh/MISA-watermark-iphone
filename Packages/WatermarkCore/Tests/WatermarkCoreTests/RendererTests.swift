import CoreGraphics
import Foundation
import ImageIO
import Testing
@testable import WatermarkCore

@Suite("Xuất ảnh end-to-end")
struct RendererTests {
    /// Watermark xanh dương đặc 2000×300 (tỉ lệ giống watermark thật).
    let blueBanner = WatermarkSpec(landscape: TestImages.solid(width: 2000, height: 300, red: 0, green: 0, blue: 1))

    @Test("Ảnh ngang: resize 1080, watermark phủ đáy, ảnh giữ màu phía trên")
    func landscapeExport() throws {
        let source = TestImages.jpegData(TestImages.solid(width: 4000, height: 3000, red: 1, green: 0, blue: 0))
        var options = ExportOptions.default
        options.targetWidth = 1080
        let out = TestImages.decode(try WatermarkRenderer.export(sourceData: source, watermark: blueBanner, options: options))

        #expect(out.width == 1080 && out.height == 810)
        // Băng watermark cao 1080 × 300/2000 = 162 px ở đáy.
        #expect(TestImages.isClose(TestImages.pixel(out, x: 5, y: 805), TestImages.blue))
        #expect(TestImages.isClose(TestImages.pixel(out, x: 1075, y: 650), TestImages.blue))
        #expect(TestImages.isClose(TestImages.pixel(out, x: 540, y: 640), TestImages.red))
        #expect(TestImages.isClose(TestImages.pixel(out, x: 540, y: 5), TestImages.red))
    }

    @Test("Ảnh chụp dọc (EXIF orientation 6) được xoay đúng trước khi gắn watermark")
    func exifRotation() throws {
        // Pixel lưu dạng ngang 4000×3000 nhưng orientation 6 → ảnh hiển thị dọc 3000×4000.
        let source = TestImages.jpegData(TestImages.solid(width: 4000, height: 3000, red: 1, green: 0, blue: 0), orientation: 6)
        var options = ExportOptions.default
        options.targetWidth = 1500
        let data = try WatermarkRenderer.export(sourceData: source, watermark: blueBanner, options: options)
        let out = TestImages.decode(data)
        let props = TestImages.properties(of: data)

        #expect(out.width == 1500 && out.height == 2000)
        #expect((props[kCGImagePropertyOrientation] as? Int ?? 1) == 1)
        // Băng cao 1500 × 0.15 = 225 px ở đáy ảnh dọc.
        #expect(TestImages.isClose(TestImages.pixel(out, x: 750, y: 1990), TestImages.blue))
        #expect(TestImages.isClose(TestImages.pixel(out, x: 750, y: 1760), TestImages.red))
    }

    @Test("Ghi DPI vào JPEG, giữ EXIF, xoá GPS + địa danh khi stripLocation")
    func metadataStripped() throws {
        let source = TestImages.jpegData(TestImages.solid(width: 800, height: 600, red: 1, green: 0, blue: 0), gps: true, iptcCity: "Hà Nội")
        var options = ExportOptions.default
        options.dpi = 300
        let props = TestImages.properties(of: try WatermarkRenderer.export(sourceData: source, watermark: blueBanner, options: options))

        #expect((props[kCGImagePropertyDPIWidth] as? NSNumber)?.intValue == 300)
        #expect((props[kCGImagePropertyDPIHeight] as? NSNumber)?.intValue == 300)
        #expect(props[kCGImagePropertyGPSDictionary] == nil)
        let exif = props[kCGImagePropertyExifDictionary] as? [CFString: Any]
        #expect(exif?[kCGImagePropertyExifLensModel] as? String == "Test Lens")
        #expect((exif?[kCGImagePropertyExifPixelXDimension] as? NSNumber)?.intValue == 800)
        let iptc = props[kCGImagePropertyIPTCDictionary] as? [CFString: Any]
        #expect(iptc?[kCGImagePropertyIPTCCity] == nil)
        #expect(iptc?[kCGImagePropertyIPTCHeadline] as? String == "Sự kiện")
    }

    @Test("Giữ GPS khi tắt stripLocation")
    func metadataKeepsGPS() throws {
        let source = TestImages.jpegData(TestImages.solid(width: 800, height: 600, red: 1, green: 0, blue: 0), gps: true)
        var options = ExportOptions.default
        options.stripLocation = false
        let props = TestImages.properties(of: try WatermarkRenderer.export(sourceData: source, watermark: blueBanner, options: options))
        #expect(props[kCGImagePropertyGPSDictionary] != nil)
    }

    @Test("Nhận ra ảnh do chính app xuất, cả JPEG lẫn HEIC", arguments: [OutputFormat.jpeg, .heic])
    func marksOwnOutput(format: OutputFormat) throws {
        let source = TestImages.jpegData(TestImages.solid(width: 800, height: 600, red: 1, green: 0, blue: 0))
        #expect(!WatermarkRenderer.isOwnOutput(source))
        var options = ExportOptions.default
        options.format = format
        #expect(WatermarkRenderer.isOwnOutput(try WatermarkRenderer.export(sourceData: source, watermark: blueBanner, options: options)))
    }

    @Test("Xuất HEIC có DPI")
    func heic() throws {
        let source = TestImages.jpegData(TestImages.solid(width: 1200, height: 900, red: 1, green: 0, blue: 0))
        var options = ExportOptions.default
        options.format = .heic
        options.dpi = 150
        let data = try WatermarkRenderer.export(sourceData: source, watermark: blueBanner, options: options)
        let source2 = CGImageSourceCreateWithData(data as CFData, nil)!
        #expect(CGImageSourceGetType(source2) as String? == "public.heic")
        #expect((TestImages.properties(of: data)[kCGImagePropertyDPIWidth] as? NSNumber)?.intValue == 150)
    }

    @Test("Độ đậm 50% trộn màu watermark với ảnh")
    func opacity() throws {
        let source = TestImages.jpegData(TestImages.solid(width: 1000, height: 1000, red: 1, green: 0, blue: 0))
        var spec = blueBanner
        spec.layout.opacity = 0.5
        let out = TestImages.decode(try WatermarkRenderer.export(sourceData: source, watermark: spec, options: .default))
        let p = TestImages.pixel(out, x: 500, y: 990)
        #expect(p.r > 90 && p.r < 170 && p.b > 90 && p.b < 170)
    }

    @Test("Ảnh dọc dùng bản watermark dọc")
    func portraitVariantUsed() throws {
        let spec = WatermarkSpec(landscape: TestImages.solid(width: 2000, height: 300, red: 0, green: 0, blue: 1),
                                 portrait: TestImages.solid(width: 1000, height: 300, red: 0, green: 1, blue: 0))
        let portrait = TestImages.jpegData(TestImages.solid(width: 1000, height: 1500, red: 1, green: 0, blue: 0))
        let landscape = TestImages.jpegData(TestImages.solid(width: 1500, height: 1000, red: 1, green: 0, blue: 0))
        let outP = TestImages.decode(try WatermarkRenderer.export(sourceData: portrait, watermark: spec, options: .default))
        let outL = TestImages.decode(try WatermarkRenderer.export(sourceData: landscape, watermark: spec, options: .default))
        #expect(TestImages.isClose(TestImages.pixel(outP, x: 500, y: 1495), TestImages.green))
        #expect(TestImages.isClose(TestImages.pixel(outL, x: 750, y: 995), TestImages.blue))
    }

    @Test("Watermark PNG trong suốt chỉ phủ phần có màu")
    func transparentWatermark() throws {
        // Watermark 2000×300: nửa dưới xanh đặc, nửa trên trong suốt.
        let ctx = CGContext(data: nil, width: 2000, height: 300, bitsPerComponent: 8, bytesPerRow: 0, space: TestImages.srgb,
                            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
        ctx.setFillColor(CGColor(srgbRed: 0, green: 0, blue: 1, alpha: 1))
        ctx.fill(CGRect(x: 0, y: 0, width: 2000, height: 150))
        let png = try WatermarkImageLoader.pngData(ctx.makeImage()!)
        let spec = WatermarkSpec(landscape: try WatermarkImageLoader.load(data: png))
        let source = TestImages.jpegData(TestImages.solid(width: 2000, height: 1000, red: 1, green: 0, blue: 0))
        let out = TestImages.decode(try WatermarkRenderer.export(sourceData: source, watermark: spec, options: .default))
        #expect(TestImages.isClose(TestImages.pixel(out, x: 1000, y: 990), TestImages.blue))
        #expect(TestImages.isClose(TestImages.pixel(out, x: 1000, y: 760), TestImages.red))
    }

    @Test("Từ chối dữ liệu không phải ảnh")
    func garbage() {
        #expect(throws: RenderError.unreadableImage) {
            try WatermarkRenderer.export(sourceData: Data("không phải ảnh".utf8), watermark: blueBanner, options: .default)
        }
        #expect(throws: RenderError.unreadableImage) {
            try WatermarkRenderer.export(sourceData: Data(), watermark: blueBanner, options: .default)
        }
    }

    @Test("Xem trước khớp kích thước xuất thật")
    func previewMatchesExport() throws {
        let source = TestImages.jpegData(TestImages.solid(width: 4000, height: 3000, red: 1, green: 0, blue: 0))
        var options = ExportOptions.default
        options.targetWidth = 3000
        let preview = try WatermarkRenderer.renderPreview(sourceData: source, watermark: blueBanner, options: options, maxDisplayWidth: 1200)
        #expect(preview.exportSize == PixelSize(width: 3000, height: 2250))
        #expect(preview.image.width == 1200 && preview.image.height == 900)
        #expect(abs(preview.watermarkScale - 3000 / Double(blueBanner.landscape.width)) < 0.001)
        let thumb = try WatermarkRenderer.decodeThumbnail(sourceData: source, maxWidth: 360)
        #expect(thumb.width == 360 && thumb.height == 270)
    }

    @Test("Watermark thật của MISA nạp được và giữ nền trong suốt")
    func realMisaWatermark() throws {
        let url = URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent().deletingLastPathComponent().deletingLastPathComponent()
            .deletingLastPathComponent().deletingLastPathComponent()
            .appendingPathComponent("MISAWatermark/Resources/misa-agentic-ai.png")
        let image = try WatermarkImageLoader.load(data: Data(contentsOf: url))
        #expect(image.width == 2000 && image.height == 300)
        #expect(image.alphaInfo != .none && image.alphaInfo != .noneSkipLast && image.alphaInfo != .noneSkipFirst)
    }
}
