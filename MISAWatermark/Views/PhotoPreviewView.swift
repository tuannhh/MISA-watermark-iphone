import PhotosUI
import SwiftUI
import WatermarkCore

/// Xem lớn đúng như khi xuất (cùng hàm ghép watermark). Vuốt ngang sang ảnh khác, chụm hoặc chạm đúp để phóng.
struct PhotoPreviewView: View {
    let session: PhotoSession
    let spec: WatermarkSpec?
    let options: ExportOptions

    @State var current: PhotosPickerItem
    @Environment(\.dismiss) private var dismiss

    private var index: Int { session.items.firstIndex(of: current) ?? 0 }

    var body: some View {
        TabView(selection: $current) {
            ForEach(session.items, id: \.self) { item in
                PreviewPage(session: session, item: item, spec: spec, options: options).tag(item)
            }
        }
        .tabViewStyle(.page(indexDisplayMode: .never))
        .background(Color.black.ignoresSafeArea())
        .navigationTitle(Text(verbatim: "\(index + 1)/\(session.items.count)"))
        .inlineNavigationTitle()
        .toolbar(.hidden, for: .tabBar)
        .toolbar {
            // Nền luôn đen nên phải tự đặt chữ trắng: `toolbarColorScheme` không có tác dụng khi thanh trên trong suốt.
            ToolbarItem(placement: .principal) {
                Text(verbatim: "\(index + 1)/\(session.items.count)").font(.headline).foregroundStyle(.white)
            }
            ToolbarItem(placement: .primaryAction) {
                Button(role: .destructive, action: removeCurrent) { Label("Bỏ ảnh này", systemImage: "trash") }
            }
        }
    }

    private func removeCurrent() {
        let removed = current
        let position = index
        let rest = session.items.filter { $0 != removed }
        if rest.isEmpty { dismiss() } else { current = rest[min(position, rest.count - 1)] }
        session.remove(removed)
    }
}

private struct PreviewPage: View {
    let session: PhotoSession
    let item: PhotosPickerItem
    let spec: WatermarkSpec?
    let options: ExportOptions

    @State private var preview: WatermarkRenderer.Preview?
    @State private var errorMessage: String?
    @State private var attempt = 0

    var body: some View {
        ZStack {
            Color.black
            if let preview {
                ZoomableImage(image: preview.image, label: String(localized: "Ảnh đã chèn watermark"))
            } else if let errorMessage {
                VStack(spacing: 16) {
                    Label(errorMessage, systemImage: "exclamationmark.triangle.fill")
                    Button("Thử lại") {
                        self.errorMessage = nil
                        attempt += 1
                    }
                    .buttonStyle(.bordered)
                }
                .foregroundStyle(.white)
                .padding(32)
            } else {
                ProgressView().tint(.white)
            }
        }
        .safeAreaInset(edge: .bottom) {
            if let preview { info(preview).padding(.bottom, 10) }
        }
        .task(id: attempt) { await load() }
        // Trả bộ nhớ của ảnh lớn khi vuốt sang ảnh khác.
        .onDisappear { preview = nil }
    }

    /// Kích thước xuất, kèm lưu ý khi watermark bị phóng to quá cỡ gốc. Nền kính nổi trên ảnh.
    @ViewBuilder
    private func info(_ preview: WatermarkRenderer.Preview) -> some View {
        let label = VStack(spacing: 2) {
            Text("Ảnh xuất: \(String(preview.exportSize.width)) × \(String(preview.exportSize.height)) px · \(String(options.validated().dpi)) DPI")
                .font(.footnote.weight(.medium))
            if preview.watermarkScale > 1.5 {
                Text("Watermark bị phóng to \(preview.watermarkScale.formatted(.number.precision(.fractionLength(1)))) lần nên kém nét hơn ảnh")
                    .font(.caption)
                    .foregroundStyle(Color(red: 1, green: 0.82, blue: 0.54))
            }
        }
        .multilineTextAlignment(.center)
        .foregroundStyle(.white)
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        let shape = RoundedRectangle(cornerRadius: 20, style: .continuous)
        if #available(iOS 26.0, *) {
            label.glassEffect(.regular.tint(.black.opacity(0.2)), in: shape)
        } else {
            label.background(.ultraThinMaterial, in: shape).environment(\.colorScheme, .dark)
        }
    }

    private func load() async {
        do {
            let data = try await item.loadImageData()
            let spec = spec
            let options = options
            let result = try await Task.detached(priority: .userInitiated) {
                try WatermarkRenderer.renderPreview(sourceData: data, watermark: spec, options: options, maxDisplayWidth: 2048)
            }.value
            guard !Task.isCancelled else { return }
            preview = result
            // Ảnh trong lưới từng báo lỗi (ví dụ lúc mất mạng) thì dựng lại.
            if session.failedKeys.contains(PhotoSession.key(for: item)) { session.refresh(spec: spec) }
        } catch {
            if !Task.isCancelled { errorMessage = error.localizedDescription }
        }
    }
}
