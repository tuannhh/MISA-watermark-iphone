// Dựng icon app Android (adaptive icon) từ logo MISA chính thức. Chạy trên macOS, từ thư mục gốc repo:
//   swift Tools/make-launcher-icon.swift
// Khung 108×108 dp ở xxxhdpi = 432 px. Launcher chỉ hiện vùng giữa 72 dp và có thể cắt tròn,
// nên logo phải nằm trọn trong hình tròn đường kính 66 dp.
import CoreGraphics
import Foundation
import ImageIO

let out = "app/src/main/res/mipmap-xxxhdpi"
let sRGB = CGColorSpace(name: CGColorSpace.sRGB)!
let px = 432, dp = CGFloat(4)

func color(_ hex: UInt32) -> CGColor {
    CGColor(srgbRed: CGFloat((hex >> 16) & 0xFF) / 255, green: CGFloat((hex >> 8) & 0xFF) / 255, blue: CGFloat(hex & 0xFF) / 255, alpha: 1)
}
func load(_ path: String) -> CGImage {
    CGImageSourceCreateImageAtIndex(CGImageSourceCreateWithURL(URL(fileURLWithPath: path) as CFURL, nil)!, 0, nil)!
}
func render(_ name: String, _ draw: (CGContext) -> Void) {
    let ctx = CGContext(data: nil, width: px, height: px, bitsPerComponent: 8, bytesPerRow: 0, space: sRGB,
                        bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
    ctx.interpolationQuality = .high
    draw(ctx)
    let dest = CGImageDestinationCreateWithURL(URL(fileURLWithPath: "\(out)/\(name).png") as CFURL, "public.png" as CFString, 1, nil)!
    CGImageDestinationAddImage(dest, ctx.makeImage()!, nil)
    precondition(CGImageDestinationFinalize(dest))
}
func drawLogo(_ ctx: CGContext, _ logo: CGImage) {
    let w = 56 * dp, h = w * CGFloat(logo.height) / CGFloat(logo.width)
    ctx.draw(logo, in: CGRect(x: (CGFloat(px) - w) / 2, y: (54 + 5) * dp - h / 2, width: w, height: h))
}

let s = CGFloat(px)
render("ic_launcher_background") { ctx in
    let bg = CGGradient(colorsSpace: sRGB, colors: [color(0xFFFFFF), color(0xE6EEFF)] as CFArray, locations: [0, 1])!
    ctx.drawLinearGradient(bg, start: CGPoint(x: 0, y: s), end: .zero, options: [])
    // Băng watermark: 20% chiều cao vùng nhìn thấy (72 dp), cộng 18 dp phần bị cắt ở đáy.
    let band = CGGradient(colorsSpace: sRGB, colors: [color(0x0B9F6E), color(0x1E7FD6), color(0x245FDF)] as CFArray, locations: [0, 0.55, 1])!
    ctx.clip(to: CGRect(x: 0, y: 0, width: s, height: (18 + 14.4) * dp))
    ctx.drawLinearGradient(band, start: CGPoint(x: 18 * dp, y: 0), end: CGPoint(x: s - 18 * dp, y: 0),
                           options: [.drawsBeforeStartLocation, .drawsAfterEndLocation])
}
render("ic_launcher_foreground") { drawLogo($0, load("Tools/misa-logo-source.png")) }
// Android 13+ "biểu tượng theo chủ đề": chỉ dùng độ trong suốt, hệ thống tự tô màu.
render("ic_launcher_monochrome") { drawLogo($0, load("Tools/misa-logo-source-dark.png")) }
