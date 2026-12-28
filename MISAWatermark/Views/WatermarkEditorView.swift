import SwiftUI
import WatermarkCore

/// Sửa 1 mẫu: tên, ảnh, bản cho ảnh dọc, vị trí, độ đậm, lề — có xem trước trực tiếp.
struct WatermarkEditorView: View {
    let templateID: UUID

    @Environment(WatermarkLibrary.self) private var library
    @Environment(\.dismiss) private var dismiss
    @State private var draft: WatermarkTemplate?
    @State private var errorMessage: String?
    @State private var confirmDelete = false
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass

    var body: some View {
        Group {
            if let draft {
                form(for: draft)
            } else {
                ContentUnavailableView("Không tìm thấy mẫu", systemImage: "questionmark.square.dashed")
            }
        }
        .navigationTitle(draft?.name ?? String(localized: "Mẫu watermark"))
        .inlineNavigationTitle()
        .onAppear { draft = library.template(id: templateID) }
        .alert("Không thực hiện được", isPresented: Binding(get: { errorMessage != nil }, set: { if !$0 { errorMessage = nil } })) {
            Button("Đóng", role: .cancel) {}
        } message: {
            Text(errorMessage ?? "")
        }
    }

    private func binding(_ template: WatermarkTemplate) -> Binding<WatermarkTemplate> {
        Binding(get: { draft ?? template }, set: { draft = $0 })
    }

    @ViewBuilder
    private func form(for template: WatermarkTemplate) -> some View {
        let draftBinding = binding(template)
        let spec = currentSpec(template)
        Form {
            Section {
                if library.selected?.id == template.id {
                    Label("Đang dùng mẫu này", systemImage: "checkmark.circle.fill").foregroundStyle(Brand.green)
                } else {
                    Button { library.selectedID = template.id } label: {
                        Label("Dùng mẫu này", systemImage: "checkmark.circle")
                    }
                }
            }
            .glassRows()

            Section("Xem trước") {
                HStack(alignment: .bottom, spacing: 12) {
                    previewImage(SampleImages.composed(SampleImages.landscape, spec: spec))
                        .frame(maxWidth: .infinity)
                    previewImage(SampleImages.composed(SampleImages.portrait, spec: spec))
                        .frame(width: horizontalSizeClass == .regular ? 160 : 90)
                }
                .frame(maxWidth: horizontalSizeClass == .regular ? 640 : .infinity)
                .padding(.vertical, 4)
            }
            .glassRows()

            Section("Tên mẫu") {
                TextField("Tên mẫu", text: draftBinding.name)
                    .onSubmit(save)
            }
            .glassRows()

            Section {
                WatermarkThumbnail(image: try? library.image(named: template.landscapeFile))
                    .frame(height: 56)
                    .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 8, trailing: 16))
                LowResolutionNote(image: try? library.image(named: template.landscapeFile))
                if !template.isBuiltIn {
                    WatermarkImagePickerButton(onPicked: { data in
                        perform { try library.replaceLandscape(of: template.id, with: data) }
                    }, onError: { errorMessage = $0 }) {
                        Label("Thay ảnh watermark", systemImage: "arrow.triangle.2.circlepath")
                    }
                }
            } header: {
                Text("Ảnh watermark chính")
            }
            .glassRows()

            Section {
                if let portraitFile = template.portraitFile {
                    WatermarkThumbnail(image: try? library.image(named: portraitFile))
                        .frame(height: 56)
                        .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 8, trailing: 16))
                    WatermarkImagePickerButton(onPicked: { data in
                        perform { try library.setPortrait(of: template.id, data: data) }
                    }, onError: { errorMessage = $0 }) {
                        Label("Thay bản ảnh dọc", systemImage: "arrow.triangle.2.circlepath")
                    }
                    Button(role: .destructive) {
                        perform { try library.setPortrait(of: template.id, data: nil) }
                    } label: {
                        Label("Bỏ bản ảnh dọc", systemImage: "trash")
                    }
                } else {
                    WatermarkImagePickerButton(onPicked: { data in
                        perform { try library.setPortrait(of: template.id, data: data) }
                    }, onError: { errorMessage = $0 }) {
                        Label("Thêm bản cho ảnh dọc", systemImage: "plus")
                    }
                }
            } header: {
                Text("Bản cho ảnh dọc (tuỳ chọn)")
            } footer: {
                Text("Trên ảnh dọc, cùng một watermark phủ ngang sẽ trông nhỏ hơn. Thêm bản thiết kế riêng cho ảnh dọc để app tự chọn theo hướng ảnh.")
            }
            .glassRows()

            Section {
                Picker("Vị trí", selection: draftBinding.layout.position) {
                    ForEach(WatermarkPosition.allCases, id: \.self) { Text($0.label).tag($0) }
                }
                .pickerStyle(.segmented)
                VStack(alignment: .leading) {
                    Text("Độ đậm \(Int((draftBinding.wrappedValue.layout.clampedOpacity * 100).rounded()))%")
                    Slider(value: draftBinding.layout.opacity, in: WatermarkLayout.opacityRange, step: 0.05)
                }
                VStack(alignment: .leading) {
                    Text("Lề \(Int(draftBinding.wrappedValue.layout.clampedMarginPercent.rounded()))% chiều ngang")
                    Slider(value: draftBinding.layout.marginPercent, in: WatermarkLayout.marginRange, step: 1)
                }
            } header: {
                Text("Bố cục")
            } footer: {
                Text("Lề 0% = watermark phủ sát mép ảnh (khuyến nghị với băng watermark).")
            }
            .glassRows()

            if !template.isBuiltIn {
                Section {
                    Button("Xoá mẫu này", role: .destructive) { confirmDelete = true }
                }
                .glassRows()
            }
        }
        .ambientFormBackground()
        .onChange(of: draft?.layout) { save() }
        .onDisappear(perform: save)
        .confirmationDialog("Xoá mẫu \"\(template.name)\"?", isPresented: $confirmDelete, titleVisibility: .visible) {
            Button("Xoá mẫu", role: .destructive) {
                perform { try library.delete(id: template.id) }
                dismiss()
            }
        } message: {
            Text("Ảnh watermark của mẫu này sẽ bị xoá khỏi app. Không hoàn tác được.")
        }
    }

    private func currentSpec(_ template: WatermarkTemplate) -> WatermarkSpec? {
        guard var spec = try? library.spec(for: template) else { return nil }
        if let draft { spec.layout = draft.layout }
        return spec
    }

    private func previewImage(_ image: CGImage?) -> some View {
        Group {
            if let image {
                Image(decorative: image, scale: 1).resizable().scaledToFit()
            } else {
                Color.gray.opacity(0.2).aspectRatio(1.5, contentMode: .fit)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 8, style: .continuous))
    }

    /// Lưu tên + bố cục. Tên rỗng thì giữ tên cũ.
    private func save() {
        guard var draft, let stored = library.template(id: templateID) else { return }
        if draft.name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty { draft.name = stored.name }
        guard draft.name != stored.name || draft.layout != stored.layout else { return }
        perform { try library.update(draft) }
    }

    /// Chạy thao tác lên kho rồi nạp lại bản nháp (giữ tên/bố cục đang sửa).
    private func perform(_ action: () throws -> Void) {
        do {
            try action()
            if let fresh = library.template(id: templateID) {
                var merged = fresh
                if let draft {
                    merged.name = draft.name
                    merged.layout = draft.layout
                }
                draft = merged
            }
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
