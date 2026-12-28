# 02 — Công nghệ & kiến trúc

| Thành phần | Lựa chọn | Lý do |
|---|---|---|
| Ngôn ngữ | Kotlin 2.5, JVM 17 | Native Android |
| Giao diện | Jetpack Compose + Material 3, Navigation Compose | Cách làm chuẩn hiện nay |
| Xử lý ảnh | `ImageDecoder`, `Canvas`, `Bitmap.compress` của Android + `androidx.exifinterface` | Có sẵn, giữ không gian màu |
| Đa ngôn ngữ | String resources của Android (`values`, `values-en`), `generateLocaleConfig` | Chuẩn của hệ điều hành |
| Build | Gradle 9.9, AGP 9.5, compileSdk 37.1, targetSdk 36, **minSdk 29** | Từ Android 10 lưu ảnh không cần xin quyền |
| Kiểm thử | JUnit (toán học), instrumented test (xử lý ảnh thật trên máy) | Bitmap chỉ có trên máy Android |

Không có thư viện bên thứ ba ngoài AndroidX và Kotlin.

## Kiến trúc

```
:app   ui/ (Compose) ──► AppViewModel ──► data/  WatermarkLibrary (mẫu + PNG)
                                                 ExportSettingsStore (SharedPreferences)
                                                 PhotoSession (ảnh chọn + xem trước)
       WatermarkApp giữ BatchExporter ◄── ExportService (giữ app sống, thông báo tiến độ)
          │
:core  WatermarkRenderer  giải mã + xoay EXIF → resize → compose → JPEG
       WatermarkGeometry  toán học thuần
       ImageMetadata      EXIF cho file xuất, dấu nhận ra ảnh của app
       JpegSegments       DPI (JFIF), IPTC, ghi file theo luồng
```

- Mọi logic xử lý ảnh nằm trong `:core`.
- `BatchExporter` sống theo **tiến trình** (`WatermarkApp`), không theo màn hình, để việc xuất không phụ thuộc ViewModel.

## Cấu trúc thư mục

```
core/src/main/kotlin/…/core/     lõi xử lý ảnh
core/src/test, src/androidTest   kiểm thử
app/src/main/kotlin/…/watermark/ app: ViewModel, service, data/, ui/
app/src/main/assets/             misa-agentic-ai.png (watermark mặc định)
app/src/main/res/                icon Tabler (nét 1.5), logo sáng/tối, bảng dịch
Tools/make-launcher-icon.swift   dựng icon app từ logo MISA (chạy trên macOS)
```
