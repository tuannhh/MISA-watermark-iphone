import SwiftUI
import WatermarkCore

struct ExportSettingsView: View {
    @Environment(ExportSettingsStore.self) private var store

    private static let widthPresets = [1080, 1600, 2048, 3000, 4000]
    private static let dpiPresets = [72, 96, 150, 300]
    private static let original = 0
    private static let custom = -1

    @State private var widthChoice = 0
    @State private var customWidth = 2048
    @State private var dpiChoice = 72
    @State private var customDPI = 300
    @State private var loaded = false

    var body: some View {
        @Bindable var store = store
        Form {
            Section {
                Picker("Chiều ngang", selection: $widthChoice) {
                    Text("Giữ nguyên").tag(Self.original)
                    ForEach(Self.widthPresets, id: \.self) { Text(verbatim: "\($0) px").tag($0) }
                    Text("Tuỳ chỉnh").tag(Self.custom)
                }
                if widthChoice == Self.custom {
                    LabeledContent("Số pixel") {
                        TextField("px", value: $customWidth, format: .number.grouping(.never))
                            .multilineTextAlignment(.trailing)
                            .numberKeyboard()
                    }
                }
                if widthChoice != Self.original {
                    Toggle("Phóng to ảnh nhỏ hơn", isOn: $store.options.allowUpscale)
                }
            } header: {
                Text("Kích thước")
            } footer: {
                Text("Watermark luôn tự co giãn bằng đúng chiều ngang của ảnh xuất, chiều cao ảnh giữ nguyên tỉ lệ. Ảnh nhỏ hơn mức đã chọn sẽ giữ nguyên, trừ khi bật phóng to (phóng to làm ảnh kém nét). Cho phép \(ExportOptions.widthRange.lowerBound)–\(ExportOptions.widthRange.upperBound) px.")
            }
            .glassRows()

            Section {
                Picker("DPI", selection: $dpiChoice) {
                    ForEach(Self.dpiPresets, id: \.self) { Text(verbatim: "\($0)").tag($0) }
                    Text("Tuỳ chỉnh").tag(Self.custom)
                }
                if dpiChoice == Self.custom {
                    LabeledContent("Giá trị DPI") {
                        TextField("DPI", value: $customDPI, format: .number.grouping(.never))
                            .multilineTextAlignment(.trailing)
                            .numberKeyboard()
                    }
                }
            } header: {
                Text("Độ phân giải in (DPI)")
            } footer: {
                Text("DPI chỉ là thông tin ghi kèm file, dùng khi in ấn. Nó không làm ảnh nét hơn; độ nét do số pixel chiều ngang quyết định. Lưu ý: Zalo, Facebook thường xoá thông tin này khi gửi.")
            }
            .glassRows()

            Section("Định dạng") {
                Picker("Định dạng", selection: $store.options.format) {
                    ForEach(OutputFormat.allCases, id: \.self) { Text($0.label).tag($0) }
                }
                .pickerStyle(.segmented)
                VStack(alignment: .leading) {
                    Text(verbatim: "Chất lượng \(Int((store.options.quality * 100).rounded()))%")
                    Slider(value: $store.options.quality, in: 0.6...1, step: 0.05)
                }
            }
            .glassRows()

            Section {
                Toggle("Xoá vị trí GPS trong ảnh", isOn: $store.options.stripLocation)
                Toggle("Tự lưu vào app Ảnh", isOn: $store.saveToPhotos)
            } header: {
                Text("Khác")
            } footer: {
                Text("Ảnh đã xuất luôn có thể chia sẻ hoặc lưu vào app Tệp ở màn kết quả.")
            }
            .glassRows()
        }
        .ambientFormBackground()
        .navigationTitle("Thiết lập xuất")
        .inlineNavigationTitle()
        .onAppear(perform: loadChoices)
        .onChange(of: widthChoice) { applyWidth() }
        .onChange(of: customWidth) { applyWidth() }
        .onChange(of: dpiChoice) { applyDPI() }
        .onChange(of: customDPI) { applyDPI() }
        .onDisappear {
            // Kẹp giá trị tuỳ chỉnh ngoài miền khi rời màn.
            store.options = store.options.validated()
        }
    }

    private func loadChoices() {
        guard !loaded else { return }
        loaded = true
        let options = store.options
        if let width = options.targetWidth {
            if Self.widthPresets.contains(width) {
                widthChoice = width
            } else {
                widthChoice = Self.custom
                customWidth = width
            }
        } else {
            widthChoice = Self.original
        }
        if Self.dpiPresets.contains(options.dpi) {
            dpiChoice = options.dpi
        } else {
            dpiChoice = Self.custom
            customDPI = options.dpi
        }
    }

    private func applyWidth() {
        guard loaded else { return }
        switch widthChoice {
        case Self.original: store.options.targetWidth = nil
        case Self.custom: store.options.targetWidth = customWidth
        default: store.options.targetWidth = widthChoice
        }
    }

    private func applyDPI() {
        guard loaded else { return }
        store.options.dpi = dpiChoice == Self.custom ? customDPI : dpiChoice
    }
}
