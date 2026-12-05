import CoreGraphics
import Foundation
import ImageIO
@testable import WatermarkCore

/// Ảnh dựng sẵn trong bộ nhớ cho kiểm thử (không phụ thuộc file ngoài).
enum TestImages {
    static let srgb = CGColorSpace(name: CGColorSpace.sRGB)!

    /// Ảnh một màu đặc.
    static func solid(width: Int, height: Int, red: CGFloat, green: CGFloat, blue: CGFloat, alpha: CGFloat = 1) -> CGImage {
        let ctx = CGContext(data: nil, width: width, height: height, bitsPerComponent: 8, bytesPerRow: 0,
                            space: srgb, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
        ctx.setFillColor(CGColor(srgbRed: red, green: green, blue: blue, alpha: alpha))
        ctx.fill(CGRect(x: 0, y: 0, width: width, height: height))
        return ctx.makeImage()!
    }

    /// Mã hoá ảnh thành JPEG kèm siêu dữ liệu tuỳ chọn (orientation, GPS, IPTC).
    static func jpegData(_ image: CGImage, orientation: Int = 1, gps: Bool = false, iptcCity: String? = nil) -> Data {
        var props: [CFString: Any] = [
            kCGImagePropertyOrientation: orientation,
            kCGImagePropertyExifDictionary: [kCGImagePropertyExifLensModel: "Test Lens"] as [CFString: Any],
            kCGImagePropertyTIFFDictionary: [kCGImagePropertyTIFFModel: "Test Camera"] as [CFString: Any],
        ]
        if gps {
            props[kCGImagePropertyGPSDictionary] = [
                kCGImagePropertyGPSLatitude: 21.03, kCGImagePropertyGPSLatitudeRef: "N",
                kCGImagePropertyGPSLongitude: 105.78, kCGImagePropertyGPSLongitudeRef: "E",
            ] as [CFString: Any]
        }
        if let iptcCity {
            props[kCGImagePropertyIPTCDictionary] = [kCGImagePropertyIPTCCity: iptcCity,
                                                     kCGImagePropertyIPTCHeadline: "Sự kiện"] as [CFString: Any]
        }
        return try! WatermarkRenderer.encode(image, properties: props, typeIdentifier: "public.jpeg")
    }

    static func properties(of data: Data) -> [CFString: Any] {
        let source = CGImageSourceCreateWithData(data as CFData, nil)!
        return CGImageSourceCopyPropertiesAtIndex(source, 0, nil) as! [CFString: Any]
    }

    static func decode(_ data: Data) -> CGImage {
        let source = CGImageSourceCreateWithData(data as CFData, nil)!
        return CGImageSourceCreateImageAtIndex(source, 0, nil)!
    }

    /// Đọc màu 1 pixel (toạ độ ảnh: gốc trên-trái) dưới dạng RGB 0…255 trong sRGB.
    static func pixel(_ image: CGImage, x: Int, y: Int) -> (r: Int, g: Int, b: Int) {
        var buffer = [UInt8](repeating: 0, count: 4)
        let ctx = CGContext(data: &buffer, width: 1, height: 1, bitsPerComponent: 8, bytesPerRow: 4,
                            space: srgb, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
        // Dịch để pixel (x, y) rơi vào ô 1×1 của context.
        ctx.draw(image, in: CGRect(x: -x, y: -(image.height - 1 - y), width: image.width, height: image.height))
        return (Int(buffer[0]), Int(buffer[1]), Int(buffer[2]))
    }

    static func isClose(_ a: (r: Int, g: Int, b: Int), _ b: (r: Int, g: Int, b: Int), tolerance: Int = 24) -> Bool {
        abs(a.r - b.r) <= tolerance && abs(a.g - b.g) <= tolerance && abs(a.b - b.b) <= tolerance
    }

    static let red = (r: 255, g: 0, b: 0)
    static let blue = (r: 0, g: 0, b: 255)
    static let green = (r: 0, g: 255, b: 0)
}
