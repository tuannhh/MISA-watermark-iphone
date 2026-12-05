import PhotosUI
import SwiftUI
import WatermarkCore

/// Xem lớn 1 ảnh đúng như khi xuất (cùng hàm ghép watermark).
struct PhotoPreviewView: View {
    let item: PhotosPickerItem
    let spec: WatermarkSpec?
    let options: ExportOptions

    @State private var image: CGImage?
    @State private var exportSize: PixelSize?
    @State private var errorMessage: String?

    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()
            if let image {
                Image(decorative: image, scale: 1)
                    .resizable()
                    .scaledToFit()
            } else if let errorMessage {
                Label(errorMessage, systemImage: "exclamationmark.triangle.fill")
                    .foregroundStyle(.white)
                    .padding()
            } else {
                ProgressView().tint(.white)
            }
        }
        .navigationTitle("Xem trước")
        .inlineNavigationTitle()
        .safeAreaInset(edge: .bottom) {
            if let exportSize {
                infoCapsule(Text(verbatim: "Ảnh xuất: \(exportSize.width) × \(exportSize.height) px · \(options.validated().dpi) DPI"))
                    .padding(.bottom, 10)
            }
        }
        .task { await load() }
    }

    /// Dòng thông tin kích thước nổi trên ảnh, nền kính.
    @ViewBuilder
    private func infoCapsule(_ text: Text) -> some View {
        let label = text
            .font(.footnote.weight(.medium))
            .foregroundStyle(.white)
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
        if #available(iOS 26.0, *) {
            label.glassEffect(.regular.tint(.black.opacity(0.2)), in: Capsule())
        } else {
            label.background(.ultraThinMaterial, in: Capsule()).environment(\.colorScheme, .dark)
        }
    }

    private func load() async {
        do {
            guard let data = try await item.loadTransferable(type: Data.self) else { throw RenderError.unreadableImage }
            let spec = spec
            let options = options
            let result = try await Task.detached(priority: .userInitiated) {
                try WatermarkRenderer.renderPreview(sourceData: data, watermark: spec, options: options, maxDisplayWidth: 1600)
            }.value
            image = result.image
            exportSize = result.exportSize
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
