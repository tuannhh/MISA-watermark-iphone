import Foundation
import Observation
import WatermarkCore

/// Thiết lập xuất ảnh, nhớ giữa các lần mở app.
@MainActor
@Observable
final class ExportSettingsStore {
    private static let optionsKey = "export.options"
    private static let saveToPhotosKey = "export.saveToPhotos"
    /// Đánh dấu đã nâng chất lượng xuất của bản cài cũ (mặc định cũ 90%) lên 100%, chỉ làm một lần.
    private static let quality100Key = "export.migratedQuality100"

    var options: ExportOptions {
        didSet {
            if let data = try? JSONEncoder().encode(options) { defaults.set(data, forKey: Self.optionsKey) }
        }
    }

    /// Tự lưu ảnh xuất vào app Ảnh.
    var saveToPhotos: Bool {
        didSet { defaults.set(saveToPhotos, forKey: Self.saveToPhotosKey) }
    }

    @ObservationIgnored private let defaults: UserDefaults

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
        if let data = defaults.data(forKey: Self.optionsKey),
           let saved = try? JSONDecoder().decode(ExportOptions.self, from: data) {
            var migrated = saved.validated()
            if !defaults.bool(forKey: Self.quality100Key) {
                migrated.quality = 1.0
                // didSet không chạy trong init, nên tự ghi lại.
                if let data = try? JSONEncoder().encode(migrated) { defaults.set(data, forKey: Self.optionsKey) }
            }
            options = migrated
        } else {
            options = .default
        }
        defaults.set(true, forKey: Self.quality100Key)
        saveToPhotos = defaults.object(forKey: Self.saveToPhotosKey) as? Bool ?? true
    }

    var summary: String {
        let o = options.validated()
        let width = o.targetWidth.map { String(localized: "Ngang \(String($0)) px") } ?? String(localized: "Giữ nguyên kích thước")
        return "\(width) · \(o.dpi) DPI · \(o.format.label) \(Int((o.quality * 100).rounded()))%"
    }
}
