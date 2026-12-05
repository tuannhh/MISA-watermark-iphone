import PhotosUI
import SwiftUI
import WatermarkCore

/// Màn chính: chọn mẫu → chọn ảnh → xem trước → xuất.
struct ComposeView: View {
    @Environment(WatermarkLibrary.self) private var library
    @Environment(ExportSettingsStore.self) private var settings

    @State private var session = PhotoSession()
    @State private var exporter = BatchExporter()
    @State private var showExport = false
    @State private var showAddTemplate = false
    @State private var previewItem: PhotosPickerItem?
    @State private var alertMessage: String?
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass

    /// Kích thước co giãn theo cỡ chữ của máy.
    @ScaledMetric(relativeTo: .footnote) private var chipWidth: CGFloat = 176
    @ScaledMetric(relativeTo: .body) private var iconSize: CGFloat = 40

    /// Ô ảnh to hơn trên iPad (size class regular) để xem trước rõ watermark.
    private var columns: [GridItem] {
        let minimum: CGFloat = horizontalSizeClass == .regular ? 170 : 96
        return [GridItem(.adaptive(minimum: minimum), spacing: 10)]
    }

    private var currentSpec: WatermarkSpec? {
        guard let template = library.selected else { return nil }
        return try? library.spec(for: template)
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    intro
                    watermarkSection
                    photosSection
                    settingsSection
                }
                .padding(.horizontal, 16)
                .padding(.top, 4)
                .padding(.bottom, 24)
                .readableWidth()
            }
            .background(AmbientBackground())
            .navigationTitle("Chèn watermark")
            .navigationBarTitleDisplayMode(horizontalSizeClass == .regular ? .inline : .large)
            .toolbar {
                BrandLogoToolbar()
                if !session.items.isEmpty {
                    ToolbarItem(placement: .primaryAction) {
                        photoPicker { Label("Thêm ảnh", systemImage: "plus") }
                    }
                }
            }
            .bottomBar { exportBar }
            .navigationDestination(item: $previewItem) { item in
                PhotoPreviewView(item: item, spec: currentSpec, options: settings.options)
            }
            .sheet(isPresented: $showExport) {
                ExportProgressView(exporter: exporter)
            }
            .sheet(isPresented: $showAddTemplate) {
                AddWatermarkView()
            }
            .onChange(of: session.items) { session.refresh(spec: currentSpec) }
            .onChange(of: library.selected) { session.refresh(spec: currentSpec) }
            .alert("Thông báo", isPresented: Binding(get: { alertMessage != nil }, set: { if !$0 { alertMessage = nil } })) {
                Button("Đóng", role: .cancel) {}
            } message: {
                Text(alertMessage ?? "")
            }
            .onAppear {
                if let warning = library.loadWarning {
                    alertMessage = warning
                    library.loadWarning = nil
                }
            }
        }
    }

    private var intro: some View {
        VStack(alignment: .leading, spacing: 6) {
            // iPad: thanh trên chỉ hiện logo, nên tiêu đề nằm trong nội dung, thẳng hàng với các thẻ.
            if horizontalSizeClass == .regular {
                Text("Chèn watermark")
                    .font(.largeTitle.weight(.bold))
                    .accessibilityAddTraits(.isHeader)
            }
            Label("Ảnh được xử lý ngay trên máy, không cần mạng.", systemImage: "lock.shield")
                .font(.subheadline)
                .foregroundStyle(.secondary)
        }
    }

    // MARK: - Bước 1: mẫu watermark

    private var watermarkSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            StepHeader(number: 1, title: "Chọn watermark", subtitle: library.selected?.name)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 12) {
                    ForEach(library.templates) { template in
                        templateChip(template)
                    }
                    addTemplateChip
                }
                .padding(.vertical, 2)
            }
            .scrollClipDisabled()
        }
        .glassCard()
    }

    private func templateChip(_ template: WatermarkTemplate) -> some View {
        let isSelected = template.id == library.selected?.id
        let shape = RoundedRectangle(cornerRadius: 18, style: .continuous)
        return Button {
            withAnimation(.snappy) { library.selectedID = template.id }
        } label: {
            VStack(alignment: .leading, spacing: 8) {
                WatermarkThumbnail(image: try? library.image(named: template.landscapeFile))
                    .aspectRatio(176 / 44, contentMode: .fit)
                HStack(alignment: .firstTextBaseline, spacing: 6) {
                    Text(template.name)
                        .font(.footnote.weight(isSelected ? .semibold : .medium))
                        .lineLimit(2)
                        .multilineTextAlignment(.leading)
                        .foregroundStyle(.primary)
                    Spacer(minLength: 0)
                    if isSelected {
                        Image(systemName: "checkmark.circle.fill")
                            .font(.footnote)
                            .foregroundStyle(.white, Brand.accent)
                    }
                }
            }
            .padding(10)
            .frame(width: chipWidth + 20, alignment: .topLeading)
            .background(isSelected ? Brand.accent.opacity(0.10) : Brand.tileFill, in: shape)
            .overlay(
                shape.strokeBorder(isSelected ? AnyShapeStyle(Brand.gradient) : AnyShapeStyle(Brand.hairline),
                                   lineWidth: isSelected ? 2 : 1)
            )
            .contentShape(shape)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(template.name)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    private var addTemplateChip: some View {
        Button { showAddTemplate = true } label: {
            VStack(spacing: 6) {
                Image(systemName: "plus")
                    .font(.title3.weight(.semibold))
                    .foregroundStyle(Brand.accent)
                Text("Thêm mẫu")
                    .font(.footnote.weight(.medium))
                    .foregroundStyle(.secondary)
            }
            .padding(10)
            .frame(minWidth: 96, maxHeight: .infinity)
            .overlay(
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .strokeBorder(Brand.accent.opacity(0.35), style: StrokeStyle(lineWidth: 1.5, dash: [5, 4]))
            )
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    // MARK: - Bước 2: ảnh

    private var photosSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            StepHeader(number: 2,
                       title: "Chọn ảnh",
                       subtitle: session.items.isEmpty ? "Tối đa \(PhotoSession.maxPhotos) ảnh mỗi lần" : "Đã chọn \(session.items.count) ảnh") {
                if !session.items.isEmpty {
                    Button("Bỏ hết", role: .destructive) {
                        withAnimation(.snappy) { session.removeAll() }
                    }
                    .font(.subheadline.weight(.medium))
                }
            }
            if session.items.isEmpty {
                photoPicker { emptyPhotos }
                    .buttonStyle(.plain)
            } else {
                LazyVGrid(columns: columns, spacing: 10) {
                    ForEach(session.items, id: \.self) { item in
                        PhotoCell(
                            preview: session.previews[PhotoSession.key(for: item)],
                            failed: session.failedKeys.contains(PhotoSession.key(for: item))
                        )
                        .onTapGesture { previewItem = item }
                        .contextMenu {
                            Button(role: .destructive) { session.remove(item) } label: {
                                Label("Bỏ ảnh này", systemImage: "trash")
                            }
                        }
                    }
                }
                Text("Chạm vào ảnh để xem lớn. Nhấn giữ để bỏ ảnh.")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
        }
        .glassCard()
    }

    private var emptyPhotos: some View {
        VStack(spacing: 12) {
            Image(systemName: "photo.badge.plus")
                .font(.title2.weight(.semibold))
                .foregroundStyle(.white)
                .frame(width: iconSize * 1.6, height: iconSize * 1.6)
                .background(Brand.diagonalGradient, in: Circle())
                .overlay(Circle().strokeBorder(.white.opacity(0.5), lineWidth: 1))
                .shadow(color: Brand.accent.opacity(0.35), radius: 12, y: 6)
            Text("Chạm để chọn ảnh")
                .font(.headline)
                .foregroundStyle(.primary)
            Text("Chọn được nhiều ảnh cùng lúc từ app Ảnh")
                .font(.footnote)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 28)
        .padding(.horizontal, 12)
        .background(Brand.tileFill, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .strokeBorder(Brand.accent.opacity(0.35), style: StrokeStyle(lineWidth: 1.5, dash: [6, 5]))
        )
        .contentShape(Rectangle())
    }

    private func photoPicker<L: View>(@ViewBuilder label: () -> L) -> some View {
        PhotosPicker(
            selection: $session.items,
            maxSelectionCount: PhotoSession.maxPhotos,
            selectionBehavior: .ordered,
            matching: .images,
            preferredItemEncoding: .current,
            photoLibrary: .shared(),
            label: label
        )
    }

    // MARK: - Bước 3: thiết lập xuất

    private var settingsSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            StepHeader(number: 3, title: "Thiết lập xuất")
            NavigationLink {
                ExportSettingsView()
            } label: {
                HStack(spacing: 12) {
                    Image(systemName: "slider.horizontal.3")
                        .font(.body.weight(.semibold))
                        .foregroundStyle(Brand.accent)
                        .frame(width: iconSize, height: iconSize)
                        .background(Brand.accent.opacity(0.12), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Kích thước, DPI, định dạng")
                            .font(.body.weight(.medium))
                            .foregroundStyle(.primary)
                        Text(settings.summary)
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                            .multilineTextAlignment(.leading)
                    }
                    Spacer(minLength: 4)
                    Image(systemName: "chevron.right")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.tertiary)
                }
                .padding(12)
                .frame(maxWidth: .infinity, alignment: .leading)
                .tile()
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        }
        .glassCard()
    }

    // MARK: - Nút xuất

    private var exportBar: some View {
        Button {
            startExport()
        } label: {
            Label(session.items.isEmpty ? "Xuất ảnh" : "Xuất \(session.items.count) ảnh",
                  systemImage: "square.and.arrow.down.on.square")
        }
        .buttonStyle(BrandButtonStyle())
        .disabled(session.items.isEmpty || library.selected == nil)
        .readableWidth(Layout.actionWidth)
        .padding(.horizontal, 20)
        .padding(.top, 8)
        .padding(.bottom, 10)
    }

    private func startExport() {
        guard let template = library.selected else { return }
        do {
            let spec = try library.spec(for: template)
            exporter.start(items: session.items, spec: spec, options: settings.options, saveToPhotos: settings.saveToPhotos)
            showExport = true
        } catch {
            alertMessage = error.localizedDescription
        }
    }
}

private struct PhotoCell: View {
    let preview: CGImage?
    let failed: Bool

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 16, style: .continuous)
        Brand.tileFill
            .aspectRatio(1, contentMode: .fit)
            .overlay {
                if let preview {
                    Image(decorative: preview, scale: 1).resizable().scaledToFit()
                } else if failed {
                    VStack(spacing: 4) {
                        Image(systemName: "exclamationmark.triangle.fill").foregroundStyle(.orange)
                        Text("Không đọc được").font(.caption2).foregroundStyle(.secondary)
                    }
                } else {
                    ProgressView()
                }
            }
            .clipShape(shape)
            .overlay(shape.strokeBorder(Brand.hairline, lineWidth: 1))
            .shadow(color: Brand.shadow, radius: 6, y: 3)
            .contentShape(shape)
    }
}
