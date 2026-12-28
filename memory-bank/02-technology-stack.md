# 02 — Công nghệ & kiến trúc

## Công nghệ

| Thành phần | Lựa chọn | Lý do |
|---|---|---|
| Ngôn ngữ | Swift (chế độ ngôn ngữ Swift 5) | Native iOS. Chưa bật Swift 6 strict concurrency để giảm rủi ro khi viết lần đầu |
| Giao diện | SwiftUI, iOS 17+ (`@Observable`, `NavigationStack`, `PhotosPicker`) | Native, ít code. iOS 17 phủ gần hết iPhone đang dùng |
| Xử lý ảnh | CoreGraphics + ImageIO (không dùng thư viện ngoài) | Có sẵn, nhanh, giữ được EXIF/DPI/không gian màu. Chạy được cả trên macOS để kiểm thử |
| Lưu ảnh | Photos framework, quyền **add-only** | Không cần quyền đọc thư viện |
| Chọn ảnh | `PhotosPicker` (PHPicker), `preferredItemEncoding: .current` | Không cần xin quyền. Nhận file gốc (HEIC/JPEG) kèm siêu dữ liệu |
| Đa ngôn ngữ | String Catalog của Apple (`Resources/*.xcstrings`), không dùng thư viện ngoài | Chuẩn của hệ điều hành, đổi ngôn ngữ riêng cho app được trong Cài đặt |
| Kiểm thử | Swift Testing (`swift test`) trên macOS | Lõi không phụ thuộc UIKit |
| Project | `.xcodeproj` dạng thư mục đồng bộ (objectVersion 77) + Swift package cục bộ | Thêm file Swift vào thư mục là tự vào target, không cần sửa project |

## Kiến trúc

```
┌──────────────────── App iOS (MISAWatermark/) ─────────────────────┐
│ Views (SwiftUI) ──► Services (@Observable, @MainActor)             │
│   ComposeView          WatermarkLibrary   (mẫu + file PNG)         │
│   ExportSettingsView   ExportSettingsStore (UserDefaults)          │
│   WatermarkLibraryView PhotoSession       (ảnh chọn + xem trước)   │
│   WatermarkEditorView  BatchExporter      (xuất tuần tự)           │
│   AddWatermarkView     PhotoSaver         (Photos add-only)        │
└──────────────┬────────────────────────────────────────────────────┘
               │ import WatermarkCore
┌──────────────▼──── Packages/WatermarkCore (Swift package) ────────┐
│ WatermarkRenderer  giải mã/xoay EXIF → resize → compose → encode    │
│ WatermarkGeometry  toán học thuần: kích thước xuất, khung watermark │
│ ImageMetadata      EXIF/TIFF/IPTC/GPS/DPI cho file xuất            │
│ WatermarkImageLoader  kiểm tra + chuẩn hoá ảnh watermark → PNG      │
│ ExportOptions / WatermarkLayout / WatermarkSpec / RenderError       │
│ wmcli (executable, chỉ dùng trên macOS để thử bằng ảnh thật)        │
└────────────────────────────────────────────────────────────────────┘
```

Nguyên tắc: **mọi logic xử lý ảnh nằm trong WatermarkCore**. Tầng App chỉ điều phối và hiển thị. Nhờ vậy logic quan trọng nhất được kiểm thử tự động trên Mac mà không cần iPhone.

## Cấu trúc thư mục

```
misa-watermark/
├── MISAWatermark.xcodeproj/        project (đồng bộ thư mục MISAWatermark/)
├── MISAWatermark/                  mã app iOS
│   ├── App/                        điểm vào, RootView, Brand (màu + modifier dùng chung)
│   ├── Models/                     WatermarkTemplate
│   ├── Services/                   kho mẫu, thiết lập, phiên ảnh, xuất hàng loạt, lưu Ảnh
│   ├── Views/                      các màn SwiftUI + Components dùng chung
│   ├── Resources/                  misa-agentic-ai.png (watermark mặc định), Localizable.xcstrings + InfoPlist.xcstrings (bảng dịch)
│   └── Assets.xcassets/            AppIcon (sáng + tối), MISALogoFull (logo có khẩu hiệu, sáng + tối), AccentColor
├── Packages/WatermarkCore/         lõi xử lý ảnh + test + wmcli
├── Tools/make-brand-assets.swift   dựng logo MISA trong app + icon app 1024×1024
├── Tools/misa-logo-source*.png     logo MISA chính thức (bản nền sáng, bản nền tối)
└── memory-bank/                    tài liệu tri thức (thư mục này)
```
