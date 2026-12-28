# MISA Watermark

App iPhone/iPad chèn watermark hàng loạt cho ảnh sự kiện, chạy **hoàn toàn offline**.

- Thiết lập và chọn mẫu watermark lưu sẵn trên máy (PNG nền trong suốt, có bản riêng cho ảnh dọc).
- Chọn 1 hoặc nhiều ảnh (tối đa 100 ảnh mỗi lượt).
- Watermark **tự co giãn bằng đúng chiều ngang** của từng ảnh.
- Tuỳ chọn resize theo chiều ngang, ghi DPI, chọn JPEG/HEIC, xoá GPS.
- Giao diện tiếng Việt và tiếng Anh, cỡ chữ theo máy.
- Lưu vào app Ảnh (giữ DPI/EXIF) hoặc chia sẻ / lưu vào app Tệp.

Bản Android nằm ở nhánh `android`. Việc kiểm tra và phát hành: [`memory-bank/12-release-handover.md`](memory-bank/12-release-handover.md).

## Bắt đầu

Đọc [`memory-bank/`](memory-bank/README.md) trước, đặc biệt `11-coding-rules.md`.

```bash
cd Packages/WatermarkCore && swift test          # kiểm thử lõi xử lý ảnh
open MISAWatermark.xcodeproj                      # mở trong Xcode, chọn Team MISA rồi Run
```
