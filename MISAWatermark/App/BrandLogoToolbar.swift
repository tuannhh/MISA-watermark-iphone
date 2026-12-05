import SwiftUI

/// Logo MISA đầy đủ (có khẩu hiệu "Tin cậy – Tiện ích – Tận tình") ở giữa thanh điều hướng.
/// Trên iPhone logo nhỏ hơn, khẩu hiệu có thể khó đọc; chủ dự án đã chấp nhận (2026-12-06).
struct BrandLogoToolbar: ToolbarContent {
    var body: some ToolbarContent {
        if #available(iOS 26.0, *) {
            ToolbarItem(placement: .principal) { NavBarLogo() }
                .sharedBackgroundVisibility(.hidden)
        } else {
            ToolbarItem(placement: .principal) { NavBarLogo() }
        }
    }
}

private struct NavBarLogo: View {
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass

    var body: some View {
        Image("MISALogoFull")
            .resizable()
            .scaledToFit()
            .frame(height: horizontalSizeClass == .regular ? 40 : 32)
            .accessibilityLabel("MISA – Tin cậy, Tiện ích, Tận tình")
    }
}
