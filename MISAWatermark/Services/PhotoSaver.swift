import Foundation
import Photos

/// Lưu ảnh vào app Ảnh. Chỉ xin quyền "thêm ảnh" (add-only), không đọc thư viện.
enum PhotoSaver {
    static func requestAddAccess() async -> Bool {
        let status = await PHPhotoLibrary.requestAuthorization(for: .addOnly)
        return status == .authorized || status == .limited
    }

    /// Lưu nguyên file (giữ siêu dữ liệu DPI/EXIF) thay vì lưu UIImage.
    static func save(fileURL: URL) async throws {
        try await PHPhotoLibrary.shared().performChanges {
            let request = PHAssetCreationRequest.forAsset()
            // Xếp theo lúc xuất để ảnh nằm cuối thư viện, dễ tìm. Ngày chụp gốc vẫn còn trong EXIF của file.
            request.creationDate = Date()
            let options = PHAssetResourceCreationOptions()
            options.originalFilename = fileURL.lastPathComponent
            request.addResource(with: .photo, fileURL: fileURL, options: options)
        }
    }
}
