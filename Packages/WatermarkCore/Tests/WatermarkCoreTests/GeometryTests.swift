import CoreGraphics
import Testing
@testable import WatermarkCore

@Suite("Tính kích thước & vị trí")
struct GeometryTests {
    let source = PixelSize(width: 4000, height: 3000)

    @Test("Giữ nguyên chiều ngang khi không đặt targetWidth")
    func keepsOriginal() {
        #expect(WatermarkGeometry.outputSize(source: source, options: .default) == PixelSize(width: 4000, height: 3000))
    }

    @Test("Thu nhỏ theo chiều ngang, giữ tỉ lệ")
    func downscale() {
        var o = ExportOptions.default
        o.targetWidth = 2048
        #expect(WatermarkGeometry.outputSize(source: source, options: o) == PixelSize(width: 2048, height: 1536))
    }

    @Test("Không phóng to ảnh nhỏ khi tắt allowUpscale")
    func noUpscale() {
        var o = ExportOptions.default
        o.targetWidth = 6000
        #expect(WatermarkGeometry.outputSize(source: source, options: o) == source)
    }

    @Test("Phóng to khi bật allowUpscale")
    func upscale() {
        var o = ExportOptions.default
        o.targetWidth = 6000
        o.allowUpscale = true
        #expect(WatermarkGeometry.outputSize(source: source, options: o) == PixelSize(width: 6000, height: 4500))
    }

    @Test("validated() kẹp giá trị ngoài miền")
    func clamps() {
        let o = ExportOptions(targetWidth: 10, allowUpscale: false, dpi: 5000, format: .jpeg, quality: 3, stripLocation: true).validated()
        #expect(o.targetWidth == 200)
        #expect(o.dpi == 1200)
        #expect(o.quality == 1)
        let nan = ExportOptions(targetWidth: nil, allowUpscale: false, dpi: 1, format: .heic, quality: .nan, stripLocation: false).validated()
        #expect(nan.quality == 0.9)
        #expect(nan.dpi == 72)
    }

    @Test("Watermark phủ đủ chiều ngang, nằm sát đáy")
    func fullWidthBottom() {
        let rect = WatermarkGeometry.watermarkRect(canvas: PixelSize(width: 1080, height: 1440),
                                                   watermark: PixelSize(width: 2000, height: 300), layout: WatermarkLayout())
        #expect(rect == CGRect(x: 0, y: 0, width: 1080, height: 162))
    }

    @Test("Đặt ở trên")
    func top() {
        let layout = WatermarkLayout(position: .top)
        let rect = WatermarkGeometry.watermarkRect(canvas: PixelSize(width: 2000, height: 1000),
                                                   watermark: PixelSize(width: 2000, height: 300), layout: layout)
        #expect(rect == CGRect(x: 0, y: 700, width: 2000, height: 300))
    }

    @Test("Lề 5% ở cả hai bên và mép")
    func margin() {
        let layout = WatermarkLayout(marginPercent: 5)
        let rect = WatermarkGeometry.watermarkRect(canvas: PixelSize(width: 2000, height: 1500),
                                                   watermark: PixelSize(width: 2000, height: 300), layout: layout)
        #expect(rect.minX == 100)
        #expect(rect.minY == 100)
        #expect(rect.width == 1800)
        #expect(abs(rect.height - 270) < 0.001)
    }

    @Test("Ảnh quá dẹt: watermark co theo chiều cao và căn giữa")
    func panorama() {
        let rect = WatermarkGeometry.watermarkRect(canvas: PixelSize(width: 1000, height: 100),
                                                   watermark: PixelSize(width: 2000, height: 300), layout: WatermarkLayout())
        #expect(rect.height == 100)
        #expect(abs(rect.width - 666.666) < 0.01)
        #expect(abs(rect.midX - 500) < 0.001)
    }

    @Test("Chọn bản dọc cho ảnh dọc, bản ngang cho ảnh ngang/vuông")
    func portraitVariant() {
        let land = TestImages.solid(width: 20, height: 3, red: 1, green: 0, blue: 0)
        let port = TestImages.solid(width: 10, height: 3, red: 0, green: 1, blue: 0)
        let spec = WatermarkSpec(landscape: land, portrait: port)
        #expect(spec.image(forCanvas: PixelSize(width: 100, height: 200)) === port)
        #expect(spec.image(forCanvas: PixelSize(width: 200, height: 100)) === land)
        #expect(spec.image(forCanvas: PixelSize(width: 100, height: 100)) === land)
        #expect(WatermarkSpec(landscape: land).image(forCanvas: PixelSize(width: 100, height: 200)) === land)
    }
}
