# 07 — Build, chạy và phát hành

## Yêu cầu

- Mac có **Xcode 27.2** (đã cài 2026-12-05). `xcode-select -p` trỏ tới `/Applications/Xcode.app/Contents/Developer`.
- iOS Simulator: iPhone 17 (iOS 27.2) hoặc dòng iPhone 16 (iOS 18.0); iPad Air 11-inch (M4) (iOS 27.2) để thử giao diện iPad.
- Chạy trên iPad thật: cắm cáp → chọn "Tin cậy" → chọn iPad ở thanh đích của Xcode → Run. Lần đầu phải bật Chế độ nhà phát triển (Cài đặt › Quyền riêng tư & Bảo mật). Xcode tự đăng ký thiết bị vào team MISA; Apple ID chỉ có quyền Developer có thể không đăng ký được, khi đó cần Admin của team.
- Deployment target **iOS 17.0**.
- Phân biệt hai con số:
  - **Xcode/SDK dùng để build** luôn là bản mới nhất trên máy (hiện Xcode 27.2, SDK iOS 27.2). Mốc `LastUpgradeCheck`/`LastSwiftUpdateCheck = 2720` trong project.
  - **iOS tối thiểu để cài app** (deployment target) cố ý giữ ở 17.0, để iPhone đời cũ chưa lên iOS mới vẫn dùng được. Chỉ nâng khi cần API mới, và phải hỏi chủ dự án trước.

## Lệnh thường dùng

```bash
# Kiểm thử lõi xử lý ảnh (macOS, không cần Simulator)
cd Packages/WatermarkCore && swift test

# Build app cho Simulator
xcodebuild -project MISAWatermark.xcodeproj -scheme MISAWatermark \
  -destination 'generic/platform=iOS Simulator' -derivedDataPath build/DerivedData build
# → build/DerivedData/Build/Products/Debug-iphonesimulator/MISAWatermark.app

# Thêm ảnh thử vào Simulator
xcrun simctl addmedia <UDID> anh1.jpg anh2.heic

# Dựng lại logo trong app + icon app (sáng/tối) từ logo MISA chính thức trong Tools/
swift Tools/make-brand-assets.swift
```

Thư mục `build/` đã được `.gitignore`.

## Cài thử lên iPad thật bằng tài khoản cá nhân (tạm thời)

Dùng khi chưa ký được bằng team MISA (xem mục "Vướng mắc ký app" bên dưới). Team và bundle ID truyền qua dòng lệnh, **không sửa project**, nên không ảnh hưởng git:

```bash
xcodebuild -project MISAWatermark.xcodeproj -scheme MISAWatermark -configuration Debug \
  -destination 'id=<UDID iPad>' -derivedDataPath build/DeviceData \
  -allowProvisioningUpdates -allowProvisioningDeviceRegistration \
  DEVELOPMENT_TEAM=<mã Personal Team> CODE_SIGN_STYLE=Automatic \
  PRODUCT_BUNDLE_IDENTIFIER=dev.personal.misawatermark.t<mã team viết thường> build
xcrun devicectl device install app --device <UDID iPad> build/DeviceData/Build/Products/Debug-iphoneos/MISAWatermark.app
xcrun devicectl device process launch --device <UDID iPad> <bundle ID ở trên>
```

- Lần đầu mở, iPad báo lỗi "profile has not been explicitly trusted". Trên iPad vào Cài đặt › Cài đặt chung › Quản lý VPN & Thiết bị, chọn chứng chỉ "Apple Development: …" rồi bấm Tin cậy.
- App ký bằng Personal Team **hết hạn sau 7 ngày**, khi đó phải cài lại. `xcrun devicectl list devices` dùng để xem UDID và trạng thái Chế độ nhà phát triển.

## Vướng mắc ký app bằng team MISA (2026-12-05)

- Tài khoản chủ dự án là thành viên team **MISA JSC** với vai trò **Developer**, nhưng chưa có quyền **Access to Certificates, Identifiers & Profiles** (Xcode › Settings › Apple Accounts hiện dấu ❌ ở dòng đó). Vì vậy ô Team trong Signing & Capabilities không hiện MISA JSC.
- Cách gỡ: Admin team vào App Store Connect › Users and Access, chọn tài khoản đó, tích quyền trên ở mục Developer Resources. Sau đó trong Xcode gỡ rồi thêm lại tài khoản, khởi động lại Xcode, chọn Team MISA JSC.
- iPad test của chủ dự án: iPad (10th generation), iPadOS 18.7.8.

## Cấu hình định danh

| Mục | Giá trị hiện tại | Ghi chú |
|---|---|---|
| Bundle ID | `vn.com.misa.watermark` | **Tạm đặt**, cần chủ dự án xác nhận theo quy ước của tài khoản MISA trước khi tạo App ID |
| Tên hiển thị | MISA Watermark | |
| Phiên bản | 1.0 (build 1) | |
| `DEVELOPMENT_TEAM` | để trống | Chọn Team MISA trong Xcode › Signing & Capabilities trước khi chạy trên máy thật hoặc archive |
| Quyền | `NSPhotoLibraryAddUsageDescription` | Chỉ quyền thêm ảnh |

## Phát hành (chưa thực hiện)

Bên dự án mobile sẽ kiểm tra và phát hành, danh sách việc ở `12-release-handover.md`.

Kế hoạch đã trao đổi với chủ dự án:

1. Đăng nhập tài khoản Apple Developer **tổ chức MISA** trong Xcode (Settings › Accounts).
2. Chọn Team và để Xcode tự tạo App ID và profile.
3. Product › Archive, rồi upload lên App Store Connect.
4. **TestFlight**:
   - Nhóm nội bộ (thành viên App Store Connect của MISA) không cần Apple duyệt.
   - Nhóm ngoài qua link công khai cần Beta App Review.
   - Mỗi build hết hạn sau **90 ngày**, phải upload build mới định kỳ.
5. Phương án lâu dài: App Store (công khai hoặc unlisted), hoặc Custom App qua Apple Business Manager.

Vì tài khoản là tổ chức MISA nên tên thương hiệu "MISA" trên App Store không bị vướng quy định về thương hiệu.
