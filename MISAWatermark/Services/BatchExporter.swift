import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit
import WatermarkCore

/// Xuất hàng loạt: xử lý TUẦN TỰ từng ảnh (giới hạn bộ nhớ), ghi file tạm,
/// tuỳ chọn lưu vào app Ảnh. Một ảnh lỗi không làm dừng cả loạt.
@MainActor
@Observable
final class BatchExporter {
    enum Phase: Equatable {
        case idle, running, stopping, finished, cancelled
    }

    struct Output: Identifiable {
        let url: URL
        let bytes: Int
        var saved = false
        var id: URL { url }
    }

    struct Failure: Identifiable {
        let id = UUID()
        let index: Int
        /// Ảnh gốc bị lỗi; `nil` nếu ảnh đã xuất được hoặc lỗi chung cho cả loạt.
        let item: PhotosPickerItem?
        let message: String
    }

    private static let notSaved = String(localized: "Đã xuất nhưng chưa lưu được vào app Ảnh.")
    private static let minimumFreeBytes: Int64 = 300 * 1024 * 1024

    private(set) var phase: Phase = .idle
    private(set) var total = 0
    private(set) var completed = 0
    private(set) var outputs: [Output] = []
    private(set) var failures: [Failure] = []
    private(set) var isSaving = false
    /// Ảnh lỗi và ảnh chưa làm tới (bấm Dừng, hết dung lượng), theo thứ tự đã chọn.
    private(set) var unfinishedItems: [PhotosPickerItem] = []
    /// Người dùng đã chia sẻ loạt này (không tính khi mở bảng chia sẻ rồi huỷ).
    private(set) var shared = false

    @ObservationIgnored private var task: Task<Void, Never>?

    var isRunning: Bool { phase == .running || phase == .stopping }
    var savedCount: Int { outputs.count(where: \.saved) }
    var unsavedCount: Int { outputs.count - savedCount }
    var totalBytes: Int { outputs.reduce(0) { $0 + $1.bytes } }

    func start(items: [PhotosPickerItem], spec: WatermarkSpec, options: ExportOptions, saveToPhotos: Bool) {
        guard !isRunning, !isSaving, !items.isEmpty else { return }
        phase = .running
        total = items.count
        completed = 0
        outputs = []
        failures = []
        unfinishedItems = []
        shared = false
        task = Task { [weak self] in
            await self?.run(items: items, spec: spec, options: options.validated(), saveToPhotos: saveToPhotos)
        }
    }

    /// Dừng sau khi xong ảnh đang làm dở.
    func cancel() {
        guard phase == .running else { return }
        phase = .stopping
        task?.cancel()
    }

    func markShared() { shared = true }

    /// Dọn file tạm khi đóng màn kết quả. Giữ lại nếu còn ảnh chưa lưu, hoặc vừa chia sẻ
    /// (AirDrop có thể vẫn đang đọc file); khi đó file được dọn ở lần xuất hoặc lần mở app sau.
    func cleanUpIfSafe() {
        if !isRunning, !isSaving, unsavedCount == 0, !shared { ExportFolder.remove() }
    }

    /// Lưu vào app Ảnh các ảnh đã xuất nhưng chưa lưu được, không phải xuất lại.
    /// - Returns: `false` nếu người dùng chưa cho phép thêm ảnh.
    func saveRemaining() async -> Bool {
        guard !isRunning, !isSaving else { return true }
        isSaving = true
        defer { isSaving = false }
        guard await PhotoSaver.requestAddAccess() else { return false }
        failures.removeAll { $0.message == Self.notSaved }
        for index in outputs.indices where !outputs[index].saved {
            do {
                try await PhotoSaver.save(fileURL: outputs[index].url)
                outputs[index].saved = true
            } catch {
                failures.append(Failure(index: 0, item: nil, message: Self.notSaved))
                break
            }
        }
        return true
    }

    private func run(items: [PhotosPickerItem], spec: WatermarkSpec, options: ExportOptions, saveToPhotos: Bool) async {
        // Không để máy tự khoá giữa chừng; nếu người dùng lỡ rời app thì xin thêm ít thời gian chạy nền.
        let app = UIApplication.shared
        app.isIdleTimerDisabled = true
        var background = UIBackgroundTaskIdentifier.invalid
        let endBackground: @MainActor @Sendable () -> Void = {
            if background != .invalid { app.endBackgroundTask(background) }
            background = .invalid
        }
        background = app.beginBackgroundTask(withName: "Xuất ảnh", expirationHandler: endBackground)
        defer {
            app.isIdleTimerDisabled = false
            endBackground()
        }

        let folder: URL
        do {
            folder = try ExportFolder.makeFresh()
        } catch {
            unfinishedItems = items
            failures.append(Failure(index: 0, item: nil, message: String(localized: "Không tạo được thư mục tạm. Hãy kiểm tra dung lượng trống của máy.")))
            phase = .finished
            return
        }

        let stamp = ExportFolder.timestamp()
        for (offset, item) in items.enumerated() {
            if Task.isCancelled { break }
            let index = offset + 1
            if ExportFolder.freeBytes() < Self.minimumFreeBytes {
                failures.append(Failure(index: 0, item: nil, message: String(localized: "Máy sắp hết dung lượng trống nên đã dừng ở ảnh \(index). Hãy giải phóng bộ nhớ rồi xuất lại.")))
                break
            }
            do {
                let data = try await item.loadImageData()
                let output = try await Task.detached(priority: .userInitiated) {
                    try autoreleasepool {
                        try WatermarkRenderer.export(sourceData: data, watermark: spec, options: options)
                    }
                }.value
                let name = "MISA_WM_\(stamp)_\(String(format: "%03d", index)).\(options.format.fileExtension)"
                let url = folder.appendingPathComponent(name)
                try output.write(to: url, options: .atomic)
                var saved = false
                if saveToPhotos {
                    do {
                        try await PhotoSaver.save(fileURL: url)
                        saved = true
                    } catch {
                        failures.append(Failure(index: index, item: nil, message: Self.notSaved))
                    }
                }
                outputs.append(Output(url: url, bytes: output.count, saved: saved))
            } catch {
                // Người dùng chủ động dừng trong lúc đang đọc ảnh: không phải lỗi.
                if Task.isCancelled { break }
                let message = error is RenderError ? error.localizedDescription : String(localized: "Không ghi được ảnh đầu ra.")
                failures.append(Failure(index: index, item: item, message: message))
            }
            completed = index
        }
        let failed = failures.compactMap(\.item)
        unfinishedItems = items.enumerated().filter { $0.offset >= completed || failed.contains($0.element) }.map(\.element)
        phase = Task.isCancelled && completed < total ? .cancelled : .finished
    }
}

extension PhotosPickerItem {
    /// Đọc file gốc. Lỗi hệ thống (thường là ảnh trên iCloud khi không có mạng) được đổi thành câu dễ hiểu.
    func loadImageData() async throws -> Data {
        do {
            if let data = try await loadTransferable(type: Data.self) { return data }
        } catch {
            throw RenderError.sourceUnavailable
        }
        throw RenderError.sourceUnavailable
    }
}

/// Thư mục tạm chứa ảnh vừa xuất (để chia sẻ / lưu vào Tệp). Làm mới mỗi lần xuất.
enum ExportFolder {
    static var root: URL {
        FileManager.default.temporaryDirectory.appendingPathComponent("Exports", isDirectory: true)
    }

    static func remove() {
        try? FileManager.default.removeItem(at: root)
    }

    static func makeFresh() throws -> URL {
        let fm = FileManager.default
        if fm.fileExists(atPath: root.path) { try fm.removeItem(at: root) }
        try fm.createDirectory(at: root, withIntermediateDirectories: true)
        return root
    }

    static func freeBytes() -> Int64 {
        let values = try? root.resourceValues(forKeys: [.volumeAvailableCapacityForImportantUsageKey])
        return values?.volumeAvailableCapacityForImportantUsage ?? .max
    }

    static func timestamp() -> String {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "yyyyMMdd_HHmmss"
        return formatter.string(from: Date())
    }
}
