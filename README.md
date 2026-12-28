# MISA Watermark (Android)

App Android chèn watermark hàng loạt cho ảnh sự kiện, chạy **hoàn toàn offline**. Bản iPhone/iPad nằm ở nhánh `main`.

- Lưu sẵn nhiều mẫu watermark trên máy (PNG nền trong suốt, có bản riêng cho ảnh dọc).
- Chọn 1 hoặc nhiều ảnh (tối đa 100 ảnh mỗi lượt), watermark **tự co giãn bằng đúng chiều ngang** từng ảnh.
- Tuỳ chọn resize theo chiều ngang, ghi DPI, chất lượng JPEG. GPS luôn được xoá.
- Xuất tiếp tục chạy khi chuyển sang app khác, có tiến độ trên thanh thông báo.
- Lưu vào album "MISA Watermark" hoặc chia sẻ.
- Giao diện tiếng Việt và tiếng Anh, cỡ chữ theo máy.

## Bộ cài thử

Tải APK ở [GitHub Releases](https://github.com/tuannhh/MISA-watermark-iphone/releases/tag/android-v1.0-ban-thu). Bản này ký khoá debug, chỉ để thử. Việc kiểm tra và phát hành chính thức: [`memory-bank/12-release-handover.md`](memory-bank/12-release-handover.md).

## Bắt đầu

Đọc [`memory-bank/`](memory-bank/README.md) trước, đặc biệt `11-coding-rules.md`. Cách cài công cụ, build và chạy thử ở `memory-bank/07-deployment-infrastructure.md`.

```bash
./gradlew :core:testDebugUnitTest :app:lintDebug   # kiểm thử toán học + kiểm tra mã
./gradlew :core:connectedDebugAndroidTest          # kiểm thử xử lý ảnh, cần máy Android hoặc máy ảo
./gradlew :app:assembleRelease                     # tạo APK cài thử
```
