import SwiftUI

struct ExportProgressView: View {
    let exporter: BatchExporter
    @Environment(\.dismiss) private var dismiss
    @ScaledMetric(relativeTo: .largeTitle) private var ringSize: CGFloat = 150
    @ScaledMetric(relativeTo: .largeTitle) private var badgeSize: CGFloat = 92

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
                        Button("Dừng", role: .destructive) { exporter.cancel() }
                    } else {
                        Button("Đóng") { dismiss() }
                    }
                }
            }
        }
        .interactiveDismissDisabled(exporter.isRunning)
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

            Text("Giữ app mở cho tới khi xong. Ảnh được xử lý ngay trên máy, không cần mạng.")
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

                Text(verbatim: "Đã xuất \(exporter.outputURLs.count)/\(exporter.total) ảnh")
                    .font(.title2.weight(.bold))
                if exporter.phase == .cancelled {
                    Text("Bạn đã dừng giữa chừng.").foregroundStyle(.secondary)
                }
                if exporter.savedToPhotos > 0 {
                    Label("Đã lưu \(exporter.savedToPhotos) ảnh vào app Ảnh", systemImage: "photo.on.rectangle")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                if exporter.photoAccessDenied {
                    Text("Chưa được phép lưu vào app Ảnh. Vào Cài đặt › MISA Watermark › Ảnh để cấp quyền, hoặc dùng nút Chia sẻ bên dưới.")
                        .font(.footnote)
                        .foregroundStyle(.orange)
                        .multilineTextAlignment(.center)
                }
            }
            .padding(.vertical, 20)
            .frame(maxWidth: .infinity)
            .glassCard()
            .padding(.top, 12)

            if !exporter.outputURLs.isEmpty {
                ShareLink(items: exporter.outputURLs) {
                    Label("Chia sẻ / Lưu vào Tệp", systemImage: "square.and.arrow.up")
                }
                .buttonStyle(BrandButtonStyle())
            }

            if !exporter.failures.isEmpty {
                VStack(alignment: .leading, spacing: 8) {
                    Label("Có \(exporter.failures.count) lỗi", systemImage: "exclamationmark.triangle.fill")
                        .font(.headline)
                        .foregroundStyle(.orange)
                    ForEach(exporter.failures) { failure in
                        Text(verbatim: failure.index > 0 ? "Ảnh \(failure.index): \(failure.message)" : failure.message)
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                }
                .glassCard()
            }
        }
    }
}
