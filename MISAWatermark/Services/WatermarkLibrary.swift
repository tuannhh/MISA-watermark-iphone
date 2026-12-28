import CoreGraphics
import Foundation
import Observation
import WatermarkCore

enum LibraryError: LocalizedError {
    case emptyName
    case builtInLocked
    case notFound
    case missingFile(String)
    case unsafeFileName

    var errorDescription: String? {
        switch self {
        case .emptyName: return String(localized: "Vui lòng nhập tên mẫu.")
        case .builtInLocked: return String(localized: "Không thể xoá hoặc thay ảnh của mẫu có sẵn.")
        case .notFound: return String(localized: "Không tìm thấy mẫu watermark.")
        case .missingFile(let name): return String(localized: "Thiếu file ảnh watermark (\(name)).")
        case .unsafeFileName: return String(localized: "Tên file watermark không hợp lệ.")
        }
    }
}

/// Kho mẫu watermark lưu offline trong Application Support/Watermarks:
/// - `templates.json`: danh sách mẫu (ghi nguyên tử).
/// - `<uuid>.png`: ảnh watermark đã chuẩn hoá PNG.
@MainActor
@Observable
final class WatermarkLibrary {
    static let builtInID = UUID(uuidString: "6C1B7E2A-0000-4000-8000-00000000A001")!
    static let builtInFile = "bundle:misa-agentic-ai.png"
    private static let selectedKey = "watermark.selectedID"

    private(set) var templates: [WatermarkTemplate] = []
    var selectedID: UUID? {
        didSet { defaults.set(selectedID?.uuidString, forKey: Self.selectedKey) }
    }
    /// Lỗi khi đọc kho lúc khởi động (hiển thị 1 lần cho người dùng).
    var loadWarning: String?

    @ObservationIgnored private var imageCache: [String: CGImage] = [:]
    @ObservationIgnored private let directory: URL
    @ObservationIgnored private let defaults: UserDefaults
    @ObservationIgnored private let bundle: Bundle

    init(directory: URL? = nil, defaults: UserDefaults = .standard, bundle: Bundle = .main) {
        let fm = FileManager.default
        let support = (try? fm.url(for: .applicationSupportDirectory, in: .userDomainMask, appropriateFor: nil, create: true))
            ?? fm.temporaryDirectory
        self.directory = directory ?? support.appendingPathComponent("Watermarks", isDirectory: true)
        self.defaults = defaults
        self.bundle = bundle
        load()
    }

    var selected: WatermarkTemplate? {
        templates.first { $0.id == selectedID } ?? templates.first
    }

    func template(id: UUID) -> WatermarkTemplate? {
        templates.first { $0.id == id }
    }

    // MARK: - Đọc / ghi kho

    private var indexURL: URL { directory.appendingPathComponent("templates.json") }

    private func load() {
        let fm = FileManager.default
        try? fm.createDirectory(at: directory, withIntermediateDirectories: true)

        var loaded: [WatermarkTemplate] = []
        if fm.fileExists(atPath: indexURL.path) {
            do {
                loaded = try JSONDecoder().decode([WatermarkTemplate].self, from: Data(contentsOf: indexURL))
            } catch {
                // Không ghi đè file hỏng: đổi tên để còn khôi phục bằng tay.
                let backup = directory.appendingPathComponent("templates.corrupt-\(Int(Date().timeIntervalSince1970)).json")
                try? fm.moveItem(at: indexURL, to: backup)
                loadWarning = String(localized: "Danh sách mẫu watermark bị lỗi nên đã được đặt lại. File cũ được giữ lại để khôi phục.")
            }
        }
        if !loaded.contains(where: { $0.id == Self.builtInID }) {
            loaded.insert(Self.makeBuiltIn(), at: 0)
        }
        templates = loaded

        if let raw = defaults.string(forKey: Self.selectedKey), let id = UUID(uuidString: raw),
           loaded.contains(where: { $0.id == id }) {
            selectedID = id
        } else {
            selectedID = loaded.first?.id
        }
    }

    private static func makeBuiltIn() -> WatermarkTemplate {
        WatermarkTemplate(
            id: builtInID, name: "MISA – Agentic AI", landscapeFile: builtInFile, portraitFile: nil,
            layout: WatermarkLayout(), isBuiltIn: true, createdAt: Date(timeIntervalSince1970: 0)
        )
    }

    private func persist(_ newTemplates: [WatermarkTemplate]) throws {
        let data = try JSONEncoder().encode(newTemplates)
        try data.write(to: indexURL, options: .atomic)
        templates = newTemplates
    }

    // MARK: - Thao tác mẫu

    @discardableResult
    func addTemplate(name: String, landscapeData: Data, portraitData: Data?, layout: WatermarkLayout) throws -> WatermarkTemplate {
        let cleanName = try Self.cleanName(name)
        let landscapeFile = try storeImage(landscapeData)
        var portraitFile: String?
        do {
            portraitFile = try portraitData.map { try storeImage($0) }
            let template = WatermarkTemplate(
                id: UUID(), name: cleanName, landscapeFile: landscapeFile, portraitFile: portraitFile,
                layout: layout, isBuiltIn: false, createdAt: Date()
            )
            try persist(templates + [template])
            selectedID = template.id
            return template
        } catch {
            removeStoredFile(landscapeFile)
            if let portraitFile { removeStoredFile(portraitFile) }
            throw error
        }
    }

    /// Cập nhật tên + bố cục (không đổi file ảnh).
    func update(_ template: WatermarkTemplate) throws {
        guard let index = templates.firstIndex(where: { $0.id == template.id }) else { throw LibraryError.notFound }
        var next = templates
        var updated = next[index]
        updated.name = try Self.cleanName(template.name)
        updated.layout = template.layout
        next[index] = updated
        try persist(next)
    }

    func replaceLandscape(of id: UUID, with data: Data) throws {
        guard let index = templates.firstIndex(where: { $0.id == id }) else { throw LibraryError.notFound }
        guard !templates[index].isBuiltIn else { throw LibraryError.builtInLocked }
        let newFile = try storeImage(data)
        let oldFile = templates[index].landscapeFile
        var next = templates
        next[index].landscapeFile = newFile
        do { try persist(next) } catch { removeStoredFile(newFile); throw error }
        removeStoredFile(oldFile)
    }

    /// Đặt (data != nil) hoặc xoá (data == nil) bản watermark cho ảnh dọc.
    func setPortrait(of id: UUID, data: Data?) throws {
        guard let index = templates.firstIndex(where: { $0.id == id }) else { throw LibraryError.notFound }
        let newFile = try data.map { try storeImage($0) }
        let oldFile = templates[index].portraitFile
        var next = templates
        next[index].portraitFile = newFile
        do { try persist(next) } catch { if let newFile { removeStoredFile(newFile) }; throw error }
        if let oldFile { removeStoredFile(oldFile) }
    }

    func delete(id: UUID) throws {
        guard let template = template(id: id) else { throw LibraryError.notFound }
        guard !template.isBuiltIn else { throw LibraryError.builtInLocked }
        try persist(templates.filter { $0.id != id })
        removeStoredFile(template.landscapeFile)
        if let portrait = template.portraitFile { removeStoredFile(portrait) }
        if selectedID == id { selectedID = templates.first?.id }
    }

    // MARK: - Ảnh

    func spec(for template: WatermarkTemplate) throws -> WatermarkSpec {
        WatermarkSpec(
            landscape: try image(named: template.landscapeFile),
            portrait: try template.portraitFile.map { try image(named: $0) },
            layout: template.layout
        )
    }

    func image(named file: String) throws -> CGImage {
        if let cached = imageCache[file] { return cached }
        let data: Data
        if file.hasPrefix("bundle:") {
            let resource = String(file.dropFirst("bundle:".count))
            let name = (resource as NSString).deletingPathExtension
            let ext = (resource as NSString).pathExtension
            guard let url = bundle.url(forResource: name, withExtension: ext) else { throw LibraryError.missingFile(resource) }
            data = try Data(contentsOf: url)
        } else {
            data = try Data(contentsOf: try storedURL(file))
        }
        let image = try WatermarkImageLoader.load(data: data)
        imageCache[file] = image
        return image
    }

    /// Kiểm tra + chuẩn hoá ảnh người dùng chọn về PNG rồi lưu với tên UUID.
    private func storeImage(_ data: Data) throws -> String {
        let image = try WatermarkImageLoader.load(data: data)
        let png = try WatermarkImageLoader.pngData(image)
        let file = UUID().uuidString + ".png"
        try png.write(to: try storedURL(file), options: .atomic)
        imageCache[file] = image
        return file
    }

    private func removeStoredFile(_ file: String) {
        imageCache[file] = nil
        guard !file.hasPrefix("bundle:"), let url = try? storedURL(file) else { return }
        try? FileManager.default.removeItem(at: url)
    }

    /// Chỉ chấp nhận tên file phẳng do app tự đặt — chặn đường dẫn kiểu "../".
    private func storedURL(_ file: String) throws -> URL {
        let allowed = CharacterSet.alphanumerics.union(CharacterSet(charactersIn: "-."))
        guard !file.isEmpty, !file.hasPrefix("."), !file.contains(".."),
              file.unicodeScalars.allSatisfy({ allowed.contains($0) })
        else { throw LibraryError.unsafeFileName }
        return directory.appendingPathComponent(file, isDirectory: false)
    }

    private static func cleanName(_ name: String) throws -> String {
        let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { throw LibraryError.emptyName }
        return String(trimmed.prefix(60))
    }
}
