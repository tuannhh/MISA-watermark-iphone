import SwiftUI

struct WatermarkLibraryView: View {
    @Environment(WatermarkLibrary.self) private var library
    @State private var showAdd = false
    @State private var errorMessage: String?
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    /// iPad, hoặc cỡ chữ trợ năng (thanh trên sẽ cắt cụt tiêu đề): đặt tiêu đề trong nội dung để chữ xuống dòng được.
    private var titleInContent: Bool { horizontalSizeClass == .regular || dynamicTypeSize.isAccessibilitySize }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    ForEach(library.templates) { template in
                        NavigationLink(value: template.id) {
                            TemplateRow(
                                template: template,
                                image: try? library.image(named: template.landscapeFile),
                                isSelected: template.id == library.selected?.id
                            )
                        }
                        .deleteDisabled(template.isBuiltIn)
                    }
                    .onDelete(perform: delete)
                } header: {
                    // iPad: thanh trên chỉ hiện logo, nên tiêu đề nằm trong nội dung.
                    if titleInContent {
                        Text("Mẫu watermark")
                            .font(.largeTitle.weight(.bold))
                            .foregroundStyle(Color(uiColor: .label))
                            .textCase(nil)
                            .padding(.bottom, 8)
                            .accessibilityAddTraits(.isHeader)
                    }
                } footer: {
                    Text("Mẫu đang dùng có dấu ✓. Vuốt sang trái để xoá mẫu bạn tự thêm. Ảnh watermark nên là PNG nền trong suốt.")
                }
                .glassRows()
            }
            .readableWidth()
            .ambientFormBackground()
            .navigationTitle("Mẫu watermark")
            .toolbarTitleDisplayMode(titleInContent ? .inline : .large)
            .navigationDestination(for: UUID.self) { id in
                WatermarkEditorView(templateID: id)
            }
            .toolbar {
                BrandLogoToolbar()
                ToolbarItem(placement: .primaryAction) {
                    Button { showAdd = true } label: { Label("Thêm mẫu", systemImage: "plus") }
                }
            }
            .sheet(isPresented: $showAdd) {
                AddWatermarkView()
            }
            .alert("Không thực hiện được", isPresented: Binding(get: { errorMessage != nil }, set: { if !$0 { errorMessage = nil } })) {
                Button("Đóng", role: .cancel) {}
            } message: {
                Text(errorMessage ?? "")
            }
        }
    }

    private func delete(at offsets: IndexSet) {
        let ids = offsets.map { library.templates[$0].id }
        for id in ids {
            do { try library.delete(id: id) } catch { errorMessage = error.localizedDescription }
        }
    }
}

private struct TemplateRow: View {
    let template: WatermarkTemplate
    let image: CGImage?
    let isSelected: Bool
    @ScaledMetric(relativeTo: .body) private var thumbWidth: CGFloat = 96

    var body: some View {
        HStack(spacing: 12) {
            WatermarkThumbnail(image: image)
                .frame(width: thumbWidth, height: thumbWidth / 3)
            VStack(alignment: .leading, spacing: 3) {
                Text(template.name)
                    .font(.body.weight(isSelected ? .semibold : .regular))
                    .lineLimit(2)
                HStack(spacing: 6) {
                    if template.isBuiltIn {
                        Text("Có sẵn")
                            .font(.caption2.weight(.medium))
                            .padding(.horizontal, 6).padding(.vertical, 2)
                            .background(Brand.accent.opacity(0.12), in: Capsule())
                            .foregroundStyle(Brand.accent)
                    }
                    Text(template.summary).font(.caption).foregroundStyle(.secondary).lineLimit(1)
                }
            }
            Spacer(minLength: 0)
            if isSelected {
                Image(systemName: "checkmark").foregroundStyle(Brand.accent).fontWeight(.semibold)
            }
        }
        .padding(.vertical, 4)
    }
}
