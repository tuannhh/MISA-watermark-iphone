import CoreGraphics
import Foundation
import Observation
import PhotosUI
import SwiftUI
import WatermarkCore

/// Danh sách ảnh đang chọn + ảnh xem trước (đã gắn watermark) cho lưới.
/// Ảnh gốc chỉ được đọc khi cần, không giữ cả loạt ảnh full trong bộ nhớ.
@MainActor
@Observable
final class PhotoSession {
    static let maxPhotos = 100
    static let thumbnailWidth = 360

    var items: [PhotosPickerItem] = []
    private(set) var previews: [String: CGImage] = [:]
    private(set) var failedKeys: Set<String> = []

    @ObservationIgnored private var bases: [String: CGImage] = [:]
    @ObservationIgnored private var refreshTask: Task<Void, Never>?

    nonisolated static func key(for item: PhotosPickerItem) -> String {
        item.itemIdentifier ?? String(item.hashValue)
    }

    func remove(_ item: PhotosPickerItem) {
        items.removeAll { $0 == item }
    }

    func removeAll() {
        items = []
    }

    /// Dựng lại ảnh xem trước cho toàn bộ danh sách với watermark hiện tại.
    func refresh(spec: WatermarkSpec?) {
        refreshTask?.cancel()
        let current = items
        let keys = Set(current.map(Self.key))
        bases = bases.filter { keys.contains($0.key) }
        previews = previews.filter { keys.contains($0.key) }
        failedKeys = failedKeys.intersection(keys)

        refreshTask = Task { [weak self] in
            for item in current {
                guard !Task.isCancelled, let self else { return }
                await self.updatePreview(for: item, spec: spec)
            }
        }
    }

    private func updatePreview(for item: PhotosPickerItem, spec: WatermarkSpec?) async {
        let key = Self.key(for: item)
        do {
            let base: CGImage
            if let cached = bases[key] {
                base = cached
            } else {
                guard let data = try await item.loadTransferable(type: Data.self) else { throw RenderError.unreadableImage }
                let width = Self.thumbnailWidth
                base = try await Task.detached(priority: .userInitiated) {
                    try WatermarkRenderer.decodeThumbnail(sourceData: data, maxWidth: width)
                }.value
                bases[key] = base
            }
            guard !Task.isCancelled else { return }
            let composed = try await Task.detached(priority: .userInitiated) {
                try WatermarkRenderer.compose(base: base, canvas: PixelSize(width: base.width, height: base.height), watermark: spec)
            }.value
            guard !Task.isCancelled else { return }
            previews[key] = composed
            failedKeys.remove(key)
        } catch {
            if !Task.isCancelled { failedKeys.insert(key) }
        }
    }
}
