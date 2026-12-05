// Dựng logo trong app + icon app từ logo MISA gốc.
// Chạy từ thư mục gốc repo:
//   swift Tools/make-brand-assets.swift
// Đầu vào: logo MISA chính thức, PNG trong suốt:
//   Tools/misa-logo-source.png       bản nền sáng (dùng cho mọi nền màu nhẹ)
//   Tools/misa-logo-source-dark.png  bản nền tối (chỉ dùng ở chế độ tối)
// Đầu ra:
//   MISAWatermark/Assets.xcassets/MISALogo.imageset/{misa-logo-light,misa-logo-dark}.png
//   MISAWatermark/Assets.xcassets/AppIcon.appiconset/{AppIcon,AppIcon-dark}.png
import CoreGraphics
import Foundation
import ImageIO

let assets = "MISAWatermark/Assets.xcassets"
let sRGB = CGColorSpace(name: CGColorSpace.sRGB)!

func color(_ hex: UInt32, _ a: CGFloat = 1) -> CGColor {
    CGColor(srgbRed: CGFloat((hex >> 16) & 0xFF) / 255, green: CGFloat((hex >> 8) & 0xFF) / 255,
            blue: CGFloat(hex & 0xFF) / 255, alpha: a)
}

func load(_ path: String) -> CGImage {
    let source = CGImageSourceCreateWithURL(URL(fileURLWithPath: path) as CFURL, nil)!
    return CGImageSourceCreateImageAtIndex(source, 0, nil)!
}

func write(_ image: CGImage, _ path: String) {
    let dest = CGImageDestinationCreateWithURL(URL(fileURLWithPath: path) as CFURL, "public.png" as CFString, 1, nil)!
    CGImageDestinationAddImage(dest, image, nil)
    precondition(CGImageDestinationFinalize(dest))
    print("Đã ghi \(path) (\(image.width)×\(image.height))")
}

/// Đọc ảnh ra bộ đệm RGBA (premultiplied), hàng 0 là mép trên.
func pixels(of image: CGImage) -> (buffer: [UInt8], width: Int, height: Int) {
    let w = image.width, h = image.height
    var buffer = [UInt8](repeating: 0, count: w * h * 4)
    let ctx = CGContext(data: &buffer, width: w, height: h, bitsPerComponent: 8, bytesPerRow: w * 4, space: sRGB,
                        bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
    ctx.draw(image, in: CGRect(x: 0, y: 0, width: w, height: h))
    return (buffer, w, h)
}

func image(from buffer: [UInt8], width: Int, height: Int) -> CGImage {
    var copy = buffer
    let ctx = CGContext(data: &copy, width: width, height: height, bitsPerComponent: 8, bytesPerRow: width * 4,
                        space: sRGB, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
    return ctx.makeImage()!
}

// MARK: - Logo chữ MISA (bỏ dòng khẩu hiệu nhỏ phía dưới vì không đọc được ở cỡ nhỏ)

/// Cắt phần chữ MISA ở trên cùng: từ mép trên tới hàng trống đầu tiên sau khối chữ.
func wordmark(_ path: String) -> CGImage {
    let (buffer, w, h) = pixels(of: load(path))
    var bottom = h
    var seenInk = false
    for y in 0..<h {
        var ink = false
        for x in stride(from: 0, to: w, by: 2) where buffer[(y * w + x) * 4 + 3] > 40 { ink = true; break }
        if ink { seenInk = true } else if seenInk { bottom = y; break }
    }
    let pad = 8
    let outW = w + pad * 2, outH = bottom + pad * 2
    var out = [UInt8](repeating: 0, count: outW * outH * 4)
    for y in 0..<bottom {
        let from = y * w * 4
        let to = ((y + pad) * outW + pad) * 4
        out.replaceSubrange(to..<(to + w * 4), with: buffer[from..<(from + w * 4)])
    }
    return image(from: out, width: outW, height: outH)
}

// Logo chính thức của MISA: bản nền sáng (chữ đen, S đỏ) và bản nền tối (toàn bộ chữ trắng).
let logoLight = wordmark("Tools/misa-logo-source.png")
let logoDark = wordmark("Tools/misa-logo-source-dark.png")

/// Thu nhỏ logo cho app (đủ nét ở @3x, file nhẹ).
func resized(_ image: CGImage, width: Int) -> CGImage {
    let height = Int((CGFloat(width) * CGFloat(image.height) / CGFloat(image.width)).rounded())
    let ctx = CGContext(data: nil, width: width, height: height, bitsPerComponent: 8, bytesPerRow: 0, space: sRGB,
                        bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
    ctx.interpolationQuality = .high
    ctx.draw(image, in: CGRect(x: 0, y: 0, width: width, height: height))
    return ctx.makeImage()!
}
write(resized(logoLight, width: 900), "\(assets)/MISALogo.imageset/misa-logo-light.png")
write(resized(logoDark, width: 900), "\(assets)/MISALogo.imageset/misa-logo-dark.png")

// MARK: - Icon app 1024×1024 (không alpha, theo yêu cầu App Store)

func makeIcon(logo: CGImage, darkMode: Bool) -> CGImage {
    let size = 1024
    let s = CGFloat(size)
    let ctx = CGContext(data: nil, width: size, height: size, bitsPerComponent: 8, bytesPerRow: 0, space: sRGB,
                        bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)!
    ctx.interpolationQuality = .high

    // Nền: trắng ngà → xanh rất nhạt (bản tối: xanh đêm).
    let bgColors = darkMode ? [color(0x18233F), color(0x0B1222)] : [color(0xFFFFFF), color(0xE6EEFF)]
    let bg = CGGradient(colorsSpace: sRGB, colors: bgColors as CFArray, locations: [0, 1])!
    ctx.drawLinearGradient(bg, start: CGPoint(x: 0, y: s), end: CGPoint(x: 0, y: 0), options: [])

    // Quầng sáng mờ góc trên trái cho cảm giác kính.
    let glow = CGGradient(colorsSpace: sRGB,
                          colors: [color(darkMode ? 0x3B6EF5 : 0xFFFFFF, darkMode ? 0.35 : 0.9), color(0xFFFFFF, 0)] as CFArray,
                          locations: [0, 1])!
    ctx.drawRadialGradient(glow, startCenter: CGPoint(x: s * 0.22, y: s * 0.86), startRadius: 0,
                           endCenter: CGPoint(x: s * 0.22, y: s * 0.86), endRadius: s * 0.62, options: [])

    // Băng watermark ở đáy: xanh lá → xanh dương, giống băng watermark MISA.
    let bandHeight = s * 0.20
    let band = CGGradient(colorsSpace: sRGB, colors: [color(0x0B9F6E), color(0x1E7FD6), color(0x245FDF)] as CFArray,
                          locations: [0, 0.55, 1])!
    ctx.saveGState()
    ctx.clip(to: CGRect(x: 0, y: 0, width: s, height: bandHeight))
    ctx.drawLinearGradient(band, start: .zero, end: CGPoint(x: s, y: 0), options: [])
    // Vệt sáng mảnh ở mép trên băng.
    ctx.setFillColor(color(0xFFFFFF, 0.35))
    ctx.fill(CGRect(x: 0, y: bandHeight - s * 0.008, width: s, height: s * 0.008))
    ctx.restoreGState()

    // Logo MISA ở giữa phần còn lại.
    let logoWidth = s * 0.74
    let logoHeight = logoWidth * CGFloat(logo.height) / CGFloat(logo.width)
    let centerY = bandHeight + (s - bandHeight) / 2 - s * 0.01
    let rect = CGRect(x: (s - logoWidth) / 2, y: centerY - logoHeight / 2, width: logoWidth, height: logoHeight)
    ctx.saveGState()
    ctx.setShadow(offset: CGSize(width: 0, height: -s * 0.006), blur: s * 0.02,
                  color: color(darkMode ? 0x000000 : 0x1B3FA8, darkMode ? 0.5 : 0.12))
    ctx.draw(logo, in: rect)
    ctx.restoreGState()
    return ctx.makeImage()!
}

write(makeIcon(logo: logoLight, darkMode: false), "\(assets)/AppIcon.appiconset/AppIcon.png")
write(makeIcon(logo: logoDark, darkMode: true), "\(assets)/AppIcon.appiconset/AppIcon-dark.png")
