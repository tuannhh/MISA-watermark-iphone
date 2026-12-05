import Foundation
import Observation
import PhotosUI
import SwiftUI
import WatermarkCore

/// Xuất hàng loạt: xử lý TUẦN TỰ từng ảnh (giới hạn bộ nhớ), ghi file tạm,
/// tuỳ chọn lưu vào app Ảnh. Một ảnh lỗi không làm dừng cả loạt.
@MainActor
@Observable
final class BatchExporter {
    enum Phase: Equatable {
        case idle, running, finished, cancelled
    }

    struct Failure: Identifiable {
        let id = UUID()
        let index: Int
        let message: String
    }

    private(set) var phase: Phase = .idle
    private(set) var total = 0
    private(set) var completed = 0
    private(set) var outputURLs: [URL] = []
    private(set) var failures: [Failure] = []
    private(set) var savedToPhotos = 0
    private(set) var photoAccessDenied = false

    @ObservationIgnored private var task: Task<Void, Never>?

    var isRunning: Bool { phase == .running }

    func start(items: [PhotosPickerItem], spec: WatermarkSpec, options: ExportOptions, saveToPhotos: Bool) {
        guard phase != .running, !items.isEmpty else { return }
        phase = .running
        total = items.count
        completed = 0
        outputURLs = []
        failures = []
        savedToPhotos = 0
        photoAccessDenied = false
        task = Task { [weak self] in
            await self?.run(items: items, spec: spec, options: options.validated(), saveToPhotos: saveToPhotos)
        }
    }

    func cancel() {
        task?.cancel()
    }

    private func run(items: [PhotosPickerItem], spec: WatermarkSpec, options: ExportOptions, saveToPhotos: Bool) async {
        let folder: URL
        do {
            folder = try ExportFolder.makeFresh()
        } catch {
            failures.append(Failure(index: 0, message: "Không tạo được thư mục tạm: \(error.localizedDescription)"))
            phase = .finished
            return
        }

        var canSave = false
        if saveToPhotos {
            canSave = await PhotoSaver.requestAddAccess()
            photoAccessDenied = !canSave
        }

        let stamp = ExportFolder.timestamp()
        for (offset, item) in items.enumerated() {
            if Task.isCancelled { phase = .cancelled; return }
            let index = offset + 1
            do {
                guard let data = try await item.loadTransferable(type: Data.self) else { throw RenderError.unreadableImage }
                let output = try await Task.detached(priority: .userInitiated) {
                    try autoreleasepool {
                        try WatermarkRenderer.export(sourceData: data, watermark: spec, options: options)
                    }
                }.value
                let name = "MISA_WM_\(stamp)_\(String(format: "%03d", index)).\(options.format.fileExtension)"
                let url = folder.appendingPathComponent(name)
                try output.write(to: url, options: .atomic)
                outputURLs.append(url)

                if canSave {
                    do {
                        try await PhotoSaver.save(fileURL: url)
                        savedToPhotos += 1
                    } catch {
                        failures.append(Failure(index: index, message: "Đã xuất nhưng không lưu được vào Ảnh: \(error.localizedDescription)"))
                    }
                }
            } catch {
                failures.append(Failure(index: index, message: error.localizedDescription))
            }
            completed = index
        }
        phase = Task.isCancelled ? .cancelled : .finished
    }
}

/// Thư mục tạm chứa ảnh vừa xuất (để chia sẻ / lưu vào Tệp). Làm mới mỗi lần xuất.
enum ExportFolder {
    static var root: URL {
        FileManager.default.temporaryDirectory.appendingPathComponent("Exports", isDirectory: true)
    }

    static func makeFresh() throws -> URL {
        let fm = FileManager.default
        if fm.fileExists(atPath: root.path) { try fm.removeItem(at: root) }
        try fm.createDirectory(at: root, withIntermediateDirectories: true)
        return root
    }

    static func timestamp() -> String {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "yyyyMMdd_HHmmss"
        return formatter.string(from: Date())
    }
}
