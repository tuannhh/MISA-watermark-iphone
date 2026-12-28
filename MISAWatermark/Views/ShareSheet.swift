import SwiftUI
import UIKit

/// Bảng chia sẻ của hệ thống. Dùng thay `ShareLink` vì cần biết người dùng có thật sự chia sẻ hay đã huỷ.
/// Đặt làm nền của nút bấm: trên iPad bảng chia sẻ bung ra từ đúng nút đó.
struct ShareSheet: UIViewRepresentable {
    @Binding var isPresented: Bool
    let urls: [URL]
    /// Ảnh đã nằm trong app Ảnh: ẩn mục "Lưu hình ảnh" để không tạo bản trùng.
    var alreadyInPhotos = false
    let onShared: () -> Void

    func makeUIView(context: Context) -> UIView {
        let view = UIView()
        view.isUserInteractionEnabled = false
        return view
    }

    func updateUIView(_ view: UIView, context: Context) {
        guard isPresented else { return }
        // Đợi SwiftUI cập nhật xong rồi mới mở.
        DispatchQueue.main.async {
            guard isPresented else { return }
            isPresented = false
            guard var presenter = view.window?.rootViewController else { return }
            while let next = presenter.presentedViewController { presenter = next }
            guard !(presenter is UIActivityViewController) else { return }
            let sheet = UIActivityViewController(activityItems: urls, applicationActivities: nil)
            if alreadyInPhotos { sheet.excludedActivityTypes = [.saveToCameraRoll] }
            sheet.popoverPresentationController?.sourceView = view
            sheet.popoverPresentationController?.sourceRect = view.bounds
            sheet.completionWithItemsHandler = { _, completed, _, _ in
                if completed { onShared() }
            }
            presenter.present(sheet, animated: true)
        }
    }
}
