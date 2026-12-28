import CoreGraphics
import PhotosUI
import SwiftUI
import UniformTypeIdentifiers
import WatermarkCore

/// Nền ô caro để nhìn rõ phần trong suốt của watermark.
struct CheckerboardView: View {
    var square: CGFloat = 8

    var body: some View {
        Canvas { context, size in
            let columns = Int(ceil(size.width / square))
            let rows = Int(ceil(size.height / square))
            for row in 0..<rows {
                for column in 0..<columns where (row + column).isMultiple(of: 2) {
                    let rect = CGRect(x: CGFloat(column) * square, y: CGFloat(row) * square, width: square, height: square)
                    context.fill(Path(rect), with: .color(.gray.opacity(0.18)))
                }
            }
        }
        .background(Color.white)
    }
}

/// Ảnh watermark nằm trên nền caro.
struct WatermarkThumbnail: View {
    let image: CGImage?

    var body: some View {
        ZStack {
            CheckerboardView(square: 6)
            if let image {
                Image(decorative: image, scale: 1).resizable().scaledToFit()
            } else {
                Image(systemName: "photo").foregroundStyle(.secondary)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 8, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 8, style: .continuous).stroke(.quaternary))
    }
}

/// Lưu ý khi ảnh watermark hẹp hơn ảnh 12 MP của iPhone (rộng khoảng 4000 px).
struct LowResolutionNote: View {
    static let sharpWidth = 4000
    let image: CGImage?

    var body: some View {
        if let image, image.width < Self.sharpWidth {
            Text("Ảnh này rộng \(String(image.width)) px. Trên ảnh xuất rộng hơn mức đó, watermark sẽ kém nét hơn ảnh.")
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }
}

/// Nút chọn ảnh watermark từ app Ảnh hoặc app Tệp. Trả về dữ liệu file gốc.
struct WatermarkImagePickerButton<Label: View>: View {
    let onPicked: (Data) -> Void
    let onError: (String) -> Void
    @ViewBuilder let label: () -> Label

    @State private var showPhotos = false
    @State private var showFiles = false
    @State private var photoItem: PhotosPickerItem?

    var body: some View {
        Menu {
            Button { showPhotos = true } label: { SwiftUI.Label("Chọn từ app Ảnh", systemImage: "photo.on.rectangle") }
            Button { showFiles = true } label: { SwiftUI.Label("Chọn từ app Tệp", systemImage: "folder") }
        } label: {
            label()
        }
        .photosPicker(isPresented: $showPhotos, selection: $photoItem, matching: .images, preferredItemEncoding: .current)
        .fileImporter(isPresented: $showFiles, allowedContentTypes: [.png, .image]) { result in
            switch result {
            case .success(let url):
                let scoped = url.startAccessingSecurityScopedResource()
                defer { if scoped { url.stopAccessingSecurityScopedResource() } }
                do { onPicked(try Data(contentsOf: url)) } catch { onError(String(localized: "Không đọc được file: \(error.localizedDescription)")) }
            case .failure(let error):
                onError(error.localizedDescription)
            }
        }
        .onChange(of: photoItem) {
            guard let item = photoItem else { return }
            photoItem = nil
            Task {
                do {
                    guard let data = try await item.loadTransferable(type: Data.self) else { throw RenderError.unreadableImage }
                    onPicked(data)
                } catch {
                    onError(error.localizedDescription)
                }
            }
        }
    }
}

/// Ảnh mẫu dựng sẵn (không cần ảnh thật) để xem trước bố cục watermark.
enum SampleImages {
    static let landscape = make(width: 1200, height: 800)
    static let portrait = make(width: 800, height: 1200)

    private static func make(width: Int, height: Int) -> CGImage? {
        guard let space = CGColorSpace(name: CGColorSpace.sRGB),
              let ctx = CGContext(data: nil, width: width, height: height, bitsPerComponent: 8, bytesPerRow: 0,
                                  space: space, bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)
        else { return nil }
        let colors = [CGColor(srgbRed: 0.55, green: 0.75, blue: 0.95, alpha: 1),
                      CGColor(srgbRed: 0.93, green: 0.95, blue: 0.97, alpha: 1)] as CFArray
        if let gradient = CGGradient(colorsSpace: space, colors: colors, locations: [0, 1]) {
            ctx.drawLinearGradient(gradient, start: CGPoint(x: 0, y: CGFloat(height)), end: .zero, options: [])
        }
        // Đồi xanh + mặt trời cho giống một tấm ảnh.
        ctx.setFillColor(CGColor(srgbRed: 0.42, green: 0.66, blue: 0.45, alpha: 1))
        ctx.fillEllipse(in: CGRect(x: -CGFloat(width) * 0.3, y: -CGFloat(height) * 0.35, width: CGFloat(width) * 1.1, height: CGFloat(height) * 0.75))
        ctx.setFillColor(CGColor(srgbRed: 0.33, green: 0.56, blue: 0.40, alpha: 1))
        ctx.fillEllipse(in: CGRect(x: CGFloat(width) * 0.35, y: -CGFloat(height) * 0.4, width: CGFloat(width), height: CGFloat(height) * 0.7))
        ctx.setFillColor(CGColor(srgbRed: 1, green: 0.85, blue: 0.4, alpha: 1))
        let sun = CGFloat(min(width, height)) * 0.16
        ctx.fillEllipse(in: CGRect(x: CGFloat(width) * 0.7, y: CGFloat(height) * 0.72, width: sun, height: sun))
        return ctx.makeImage()
    }

    static func composed(_ base: CGImage?, spec: WatermarkSpec?) -> CGImage? {
        guard let base else { return nil }
        return try? WatermarkRenderer.compose(base: base, canvas: PixelSize(width: base.width, height: base.height), watermark: spec)
    }
}
