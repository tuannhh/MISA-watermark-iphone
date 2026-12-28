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
    /// Ảnh do chính app xuất ra trước đó: chèn thêm sẽ thành hai watermark.
    private(set) var markedKeys: Set<String> = []

    @ObservationIgnored private var bases: [String: CGImage] = [:]
    @ObservationIgnored private var refreshTask: Task<Void, Never>?

    nonisolated static func key(for item: PhotosPickerItem) -> String {
        item.itemIdentifier ?? String(item.hashValue)
    }

    func remove(_ item: PhotosPickerItem) {
        items.removeAll { $0 == item }
    }

    /// Chỉ giữ lại các ảnh này (dùng để xuất lại những ảnh bị lỗi).
    func keepOnly(_ kept: [PhotosPickerItem]) {
        items.removeAll { !kept.contains($0) }
    }

    var markedItems: [PhotosPickerItem] { items.filter { markedKeys.contains(Self.key(for: $0)) } }

    func removeMarked() {
        let marked = markedItems
        items.removeAll { marked.contains($0) }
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
        markedKeys = markedKeys.intersection(keys)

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
                let data = try await item.loadImageData()
                let width = Self.thumbnailWidth
                let isMarked: Bool
                (base, isMarked) = try await Task.detached(priority: .userInitiated) {
                    (try WatermarkRenderer.decodeThumbnail(sourceData: data, maxWidth: width), WatermarkRenderer.isOwnOutput(data))
                }.value
                bases[key] = base
                if isMarked { markedKeys.insert(key) }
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
