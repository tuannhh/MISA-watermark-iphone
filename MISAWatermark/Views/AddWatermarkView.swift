import SwiftUI
import WatermarkCore

struct AddWatermarkView: View {
    @Environment(WatermarkLibrary.self) private var library
    @Environment(\.dismiss) private var dismiss

    @State private var name = ""
    @State private var landscapeData: Data?
    @State private var landscapeImage: CGImage?
    @State private var portraitData: Data?
    @State private var portraitImage: CGImage?
    @State private var layout = WatermarkLayout()
    @State private var errorMessage: String?

    private var canSave: Bool {
        !name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && landscapeData != nil
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Tên mẫu") {
                    TextField("Ví dụ: Hội nghị khách hàng 2027", text: $name)
                }
                .glassRows()

                Section {
                    if let landscapeImage {
                        WatermarkThumbnail(image: landscapeImage).frame(height: 56)
                        LowResolutionNote(image: landscapeImage)
                    }
                    WatermarkImagePickerButton(onPicked: { data in
                        if let image = validate(data) {
                            landscapeData = data
                            landscapeImage = image
                        }
                    }, onError: { errorMessage = $0 }) {
                        Label(landscapeImage == nil ? "Chọn ảnh watermark" : "Chọn ảnh khác", systemImage: "photo.badge.plus")
                    }
                } header: {
                    Text("Ảnh watermark (bắt buộc)")
                } footer: {
                    Text("Nên dùng PNG nền trong suốt, thiết kế dạng băng ngang, rộng từ 4000 px (ví dụ 4000×600 px).")
                }
                .glassRows()

                Section {
                    if let portraitImage {
                        WatermarkThumbnail(image: portraitImage).frame(height: 56)
                        Button("Bỏ bản ảnh dọc", role: .destructive) {
                            portraitData = nil
                            self.portraitImage = nil
                        }
                    }
                    WatermarkImagePickerButton(onPicked: { data in
                        if let image = validate(data) {
                            portraitData = data
                            portraitImage = image
                        }
                    }, onError: { errorMessage = $0 }) {
                        Label(portraitImage == nil ? "Thêm bản cho ảnh dọc" : "Chọn ảnh khác", systemImage: "plus")
                    }
                } header: {
                    Text("Bản cho ảnh dọc (tuỳ chọn)")
                }
                .glassRows()

                if landscapeImage != nil {
                    Section("Xem trước") {
                        let spec = landscapeImage.map { WatermarkSpec(landscape: $0, portrait: portraitImage, layout: layout) }
                        HStack(alignment: .bottom, spacing: 12) {
                            if let image = SampleImages.composed(SampleImages.landscape, spec: spec) {
                                Image(decorative: image, scale: 1).resizable().scaledToFit()
                                    .clipShape(RoundedRectangle(cornerRadius: 8))
                            }
                            if let image = SampleImages.composed(SampleImages.portrait, spec: spec) {
                                Image(decorative: image, scale: 1).resizable().scaledToFit()
                                    .frame(width: 90)
                                    .clipShape(RoundedRectangle(cornerRadius: 8))
                            }
                        }
                    }
                    .glassRows()
                }

                Section("Bố cục") {
                    Picker("Vị trí", selection: $layout.position) {
                        ForEach(WatermarkPosition.allCases, id: \.self) { Text($0.label).tag($0) }
                    }
                    .pickerStyle(.segmented)
                    VStack(alignment: .leading) {
                        Text("Độ đậm \(Int((layout.clampedOpacity * 100).rounded()))%")
                        Slider(value: $layout.opacity, in: WatermarkLayout.opacityRange, step: 0.05)
                    }
                }
                .glassRows()
            }
            .ambientFormBackground()
            .navigationTitle("Thêm mẫu watermark")
            .inlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Huỷ") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Lưu", action: save).disabled(!canSave)
                }
            }
            .alert("Không thực hiện được", isPresented: Binding(get: { errorMessage != nil }, set: { if !$0 { errorMessage = nil } })) {
                Button("Đóng", role: .cancel) {}
            } message: {
                Text(errorMessage ?? "")
            }
        }
    }

    private func validate(_ data: Data) -> CGImage? {
        do {
            return try WatermarkImageLoader.load(data: data)
        } catch {
            errorMessage = error.localizedDescription
            return nil
        }
    }

    private func save() {
        guard let landscapeData else { return }
        do {
            try library.addTemplate(name: name, landscapeData: landscapeData, portraitData: portraitData, layout: layout)
            dismiss()
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
