import SwiftUI
import WatermarkCore

struct ExportSettingsView: View {
    @Environment(ExportSettingsStore.self) private var store

    private static let widthPresets = [1080, 1600, 2048, 3000, 4000]
    private static let dpiPresets = [72, 96, 150, 300]
    private static let original = 0
    private static let custom = -1

    @State private var widthChoice = 0
    @State private var customWidth = "2048"
    @State private var dpiChoice = 72
    @State private var customDPI = "300"
    @State private var loaded = false
    @Environment(\.openURL) private var openURL
    private enum Field { case width, dpi }
    @FocusState private var field: Field?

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
                        TextField("px", text: $customWidth)
                            .multilineTextAlignment(.trailing)
                            .numberKeyboard()
                            .focused($field, equals: .width)
                    }
                    if valid(customWidth, in: ExportOptions.widthRange) == nil {
                        Text("Nhập số từ \(String(ExportOptions.widthRange.lowerBound)) đến \(String(ExportOptions.widthRange.upperBound)).")
                            .font(.footnote)
                            .foregroundStyle(.red)
                    }
                }
                if widthChoice != Self.original {
                    Toggle("Phóng to ảnh nhỏ hơn", isOn: $store.options.allowUpscale)
                }
            } header: {
                Text("Kích thước")
            } footer: {
                Text("Watermark luôn tự co giãn bằng đúng chiều ngang của ảnh xuất, chiều cao ảnh giữ nguyên tỉ lệ. Ảnh nhỏ hơn mức đã chọn sẽ giữ nguyên, trừ khi bật phóng to (phóng to làm ảnh kém nét). Cho phép \(String(ExportOptions.widthRange.lowerBound))–\(String(ExportOptions.widthRange.upperBound)) px.")
            }
            .glassRows()

            Section {
                Picker("DPI", selection: $dpiChoice) {
                    ForEach(Self.dpiPresets, id: \.self) { Text(verbatim: "\($0)").tag($0) }
                    Text("Tuỳ chỉnh").tag(Self.custom)
                }
                if dpiChoice == Self.custom {
                    LabeledContent("Giá trị DPI") {
                        TextField("DPI", text: $customDPI)
                            .multilineTextAlignment(.trailing)
                            .numberKeyboard()
                            .focused($field, equals: .dpi)
                    }
                    if valid(customDPI, in: ExportOptions.dpiRange) == nil {
                        Text("Nhập số từ \(String(ExportOptions.dpiRange.lowerBound)) đến \(String(ExportOptions.dpiRange.upperBound)).")
                            .font(.footnote)
                            .foregroundStyle(.red)
                    }
                }
            } header: {
                Text("Độ phân giải in (DPI)")
            } footer: {
                Text("DPI chỉ là thông tin ghi kèm file, dùng khi in ấn. Nó không làm ảnh nét hơn; độ nét do số pixel chiều ngang quyết định. Lưu ý: Zalo, Facebook thường xoá thông tin này khi gửi.")
            }
            .glassRows()

            Section {
                Picker("Định dạng", selection: $store.options.format) {
                    ForEach(OutputFormat.allCases, id: \.self) { Text($0.label).tag($0) }
                }
                .pickerStyle(.segmented)
                VStack(alignment: .leading) {
                    Text("Chất lượng \(Int((store.options.quality * 100).rounded()))%")
                    Slider(value: $store.options.quality, in: 0.6...1, step: 0.05)
                }
            } header: {
                Text("Định dạng")
            } footer: {
                Text("100% cho ảnh nét nhất nhưng file nặng. Muốn gửi nhanh qua mạng, chọn khoảng 90%.")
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

            Section {
                Button {
                    if let url = URL(string: UIApplication.openSettingsURLString) { openURL(url) }
                } label: {
                    LabeledContent("Ngôn ngữ") {
                        HStack(spacing: 6) {
                            Text("Tiếng Việt", comment: "Tên của chính ngôn ngữ đang hiển thị")
                            Image(systemName: "arrow.up.forward.app").foregroundStyle(Brand.accent).accessibilityHidden(true)
                        }
                    }
                }
                .foregroundStyle(.primary)
                .accessibilityHint("Mở Cài đặt")
            } footer: {
                Text("App dùng ngôn ngữ và cỡ chữ của máy. Muốn đổi riêng cho app, chạm để mở Cài đặt rồi chọn Ngôn ngữ. Nếu không thấy mục này, hãy thêm ngôn ngữ thứ hai trong Cài đặt chung của máy.")
            }
            .glassRows()
        }
        .ambientFormBackground()
        .navigationTitle("Thiết lập xuất")
        .inlineNavigationTitle()
        .toolbar {
            ToolbarItemGroup(placement: .keyboard) {
                Spacer()
                Button("Xong") { field = nil }
            }
        }
        .onAppear(perform: loadChoices)
        .onChange(of: widthChoice) { applyWidth() }
        .onChange(of: dpiChoice) { applyDPI() }
        // Chỉ ghi số khi gõ xong (rời ô hoặc rời màn), không ghi các số dở dang trong lúc gõ.
        .onChange(of: field) { commitNumbers() }
        .onDisappear {
            commitNumbers()
            store.options = store.options.validated()
        }
    }

    private func valid(_ text: String, in range: ClosedRange<Int>) -> Int? {
        Int(text).flatMap { range.contains($0) ? $0 : nil }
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
                customWidth = String(width)
            }
        } else {
            widthChoice = Self.original
        }
        if Self.dpiPresets.contains(options.dpi) {
            dpiChoice = options.dpi
        } else {
            dpiChoice = Self.custom
            customDPI = String(options.dpi)
        }
    }

    /// Số không hợp lệ thì trả ô về giá trị đang dùng.
    private func commitNumbers() {
        applyWidth()
        applyDPI()
        if field != .width, valid(customWidth, in: ExportOptions.widthRange) == nil {
            customWidth = String(store.options.targetWidth ?? 2048)
        }
        if field != .dpi, valid(customDPI, in: ExportOptions.dpiRange) == nil { customDPI = String(store.options.dpi) }
    }

    private func applyWidth() {
        guard loaded else { return }
        switch widthChoice {
        case Self.original: store.options.targetWidth = nil
        case Self.custom:
            if field != .width, let width = valid(customWidth, in: ExportOptions.widthRange) { store.options.targetWidth = width }
        default: store.options.targetWidth = widthChoice
        }
    }

    private func applyDPI() {
        guard loaded else { return }
        if dpiChoice != Self.custom {
            store.options.dpi = dpiChoice
        } else if field != .dpi, let dpi = valid(customDPI, in: ExportOptions.dpiRange) {
            store.options.dpi = dpi
        }
    }
}
