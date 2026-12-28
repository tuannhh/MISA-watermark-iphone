import PhotosUI
import SwiftUI

struct ExportProgressView: View {
    let exporter: BatchExporter
    let session: PhotoSession
    @Environment(\.dismiss) private var dismiss
    @State private var confirmLeave = false
    @State private var saveDenied = false
    @State private var showShare = false
    @State private var afterLeaving = AfterLeaving.keepAll
    @ScaledMetric(relativeTo: .largeTitle) private var ringSize: CGFloat = 150
    @ScaledMetric(relativeTo: .largeTitle) private var badgeSize: CGFloat = 92

    /// Danh sách ảnh ở màn chính sau khi đóng màn kết quả.
    private enum AfterLeaving { case keepAll, clear, keepUnfinished }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 20) {
                    if exporter.isRunning {
                        running
                    } else {
                        result
                    }
                }
                .padding(20)
                .readableWidth(Layout.actionWidth)
            }
            .background(AmbientBackground())
            .navigationTitle(exporter.isRunning ? "Đang xuất ảnh" : "Kết quả")
            .inlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    if exporter.isRunning {
                        Button(exporter.phase == .stopping ? "Đang dừng…" : "Dừng", role: .destructive) { exporter.cancel() }
                            .disabled(exporter.phase == .stopping)
                    } else {
                        Button("Đóng") { leave(.keepAll) }
                    }
                }
            }
        }
        .interactiveDismissDisabled(exporter.isRunning || atRisk)
        .alert("Có \(exporter.unsavedCount) ảnh chưa được lưu", isPresented: $confirmLeave) {
            Button("Ở lại", role: .cancel) {}
            Button("Vẫn đóng", role: .destructive, action: finish)
        } message: {
            Text("Nếu đóng bây giờ, các ảnh này sẽ mất và phải xuất lại.")
        }
        .alert("Chưa được phép lưu vào app Ảnh", isPresented: $saveDenied) {
            Button("Đóng", role: .cancel) {}
        } message: {
            Text("Hãy bấm Chia sẻ / Lưu vào Tệp để giữ các ảnh này trước. Đổi quyền trong Cài đặt sẽ làm app khởi động lại và mất ảnh vừa xuất.")
        }
        .onDisappear { exporter.cleanUpIfSafe() }
    }

    /// Còn ảnh chưa lưu ở đâu cả và cũng chưa chia sẻ.
    private var atRisk: Bool { exporter.unsavedCount > 0 && !exporter.shared }

    private func leave(_ action: AfterLeaving) {
        afterLeaving = action
        if atRisk { confirmLeave = true } else { finish() }
    }

    private func finish() {
        switch afterLeaving {
        case .keepAll: break
        case .clear: session.removeAll()
        case .keepUnfinished: session.keepOnly(exporter.unfinishedItems)
        }
        dismiss()
    }

    private var progress: Double {
        Double(exporter.completed) / Double(max(1, exporter.total))
    }

    private var running: some View {
        VStack(spacing: 22) {
            ZStack {
                Circle()
                    .stroke(Brand.hairline, lineWidth: 12)
                Circle()
                    .trim(from: 0, to: progress)
                    .stroke(AngularGradient(colors: [Brand.green, Brand.teal, Brand.accent, Brand.green], center: .center),
                            style: StrokeStyle(lineWidth: 12, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                    .animation(.easeInOut(duration: 0.35), value: progress)
                VStack(spacing: 2) {
                    Text(verbatim: "\(exporter.completed)/\(exporter.total)")
                        .font(.title.weight(.bold))
                        .monospacedDigit()
                    Text("ảnh").font(.subheadline).foregroundStyle(.secondary)
                }
            }
            .frame(width: ringSize, height: ringSize)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("Đã xử lý \(exporter.completed) trên \(exporter.total) ảnh")

            Text(exporter.phase == .stopping ? "Đang hoàn tất ảnh hiện tại rồi dừng." : "Màn hình sẽ không tự tắt trong lúc xuất. Đừng chuyển sang app khác cho tới khi xong.")
                .font(.footnote)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
        }
        .padding(.vertical, 28)
        .frame(maxWidth: .infinity)
        .glassCard()
        .padding(.top, 24)
    }

    private var succeeded: Bool {
        exporter.failures.isEmpty && exporter.phase == .finished
    }

    private var result: some View {
        VStack(spacing: 18) {
            VStack(spacing: 14) {
                Image(systemName: succeeded ? "checkmark" : "exclamationmark")
                    .font(.largeTitle.weight(.bold))
                    .foregroundStyle(.white)
                    .frame(width: badgeSize, height: badgeSize)
                    .background {
                        if succeeded {
                            Circle().fill(LinearGradient(colors: [Brand.green, Brand.teal], startPoint: .topLeading, endPoint: .bottomTrailing))
                        } else {
                            Circle().fill(Color.orange.gradient)
                        }
                    }
                    .overlay(Circle().strokeBorder(.white.opacity(0.55), lineWidth: 1.5))
                    .shadow(color: (succeeded ? Brand.green : .orange).opacity(0.4), radius: 18, y: 8)
                    .accessibilityHidden(true)

                Text("Đã xuất \(exporter.outputs.count)/\(exporter.total) ảnh")
                    .font(.title2.weight(.bold))
                if !exporter.outputs.isEmpty {
                    Text("Tổng dung lượng \(exporter.totalBytes.formatted(.byteCount(style: .file)))")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                if exporter.phase == .cancelled {
                    Text("Bạn đã dừng giữa chừng.").foregroundStyle(.secondary)
                }
                if exporter.savedCount > 0 {
                    Label("Đã lưu \(exporter.savedCount) ảnh vào cuối app Ảnh", systemImage: "photo.on.rectangle")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                if exporter.unsavedCount > 0 { unsaved }
            }
            .multilineTextAlignment(.center)
            .padding(.vertical, 20)
            .frame(maxWidth: .infinity)
            .glassCard()
            .padding(.top, 12)

            if !exporter.outputs.isEmpty {
                Button { showShare = true } label: {
                    Label("Chia sẻ / Lưu vào Tệp", systemImage: "square.and.arrow.up")
                }
                .buttonStyle(BrandButtonStyle())
                .background(ShareSheet(isPresented: $showShare, urls: exporter.outputs.map(\.url), alreadyInPhotos: exporter.unsavedCount == 0) { exporter.markShared() })
            }
            if !exporter.unfinishedItems.isEmpty {
                Button { leave(.keepUnfinished) } label: {
                    Label("Giữ lại \(exporter.unfinishedItems.count) ảnh chưa xuất để làm tiếp", systemImage: "arrow.clockwise").frame(minHeight: 44)
                }
                .font(.body.weight(.medium))
            }
            Button { leave(.clear) } label: {
                Label("Xong, chọn loạt ảnh mới", systemImage: "photo.badge.plus").frame(minHeight: 44)
            }
            .font(.body.weight(.medium))

            if !exporter.failures.isEmpty {
                VStack(alignment: .leading, spacing: 8) {
                    Label("Có \(exporter.failures.count) lỗi", systemImage: "exclamationmark.triangle.fill")
                        .font(.headline)
                        .foregroundStyle(.orange)
                    ForEach(exporter.failures) { failure in
                        HStack(spacing: 10) {
                            if let item = failure.item, let preview = session.previews[PhotoSession.key(for: item)] {
                                Image(decorative: preview, scale: 1).resizable().scaledToFill()
                                    .frame(width: 44, height: 44)
                                    .clipShape(RoundedRectangle(cornerRadius: 8, style: .continuous))
                            }
                            (failure.index > 0 ? Text("Ảnh \(failure.index): \(failure.message)") : Text(verbatim: failure.message))
                                .font(.footnote)
                                .foregroundStyle(.secondary)
                        }
                    }
                }
                .glassCard()
            }
        }
    }

    /// Ảnh đã xuất nhưng chưa nằm trong app Ảnh: nói rõ và cho lưu lại ngay, không phải xuất lại.
    private var unsaved: some View {
        VStack(spacing: 8) {
            Text("Có \(exporter.unsavedCount) ảnh CHƯA nằm trong app Ảnh.")
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(.orange)
            if exporter.isSaving {
                ProgressView()
            } else {
                Button { Task { saveDenied = !(await exporter.saveRemaining()) } } label: {
                    Label("Lưu vào app Ảnh", systemImage: "square.and.arrow.down").frame(minHeight: 44)
                }
            }
        }
    }
}
