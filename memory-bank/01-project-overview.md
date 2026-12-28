# 01 — Tổng quan dự án

## Bài toán

Đội PR của MISA phải chèn watermark (băng nhận diện chiến dịch) vào ảnh sự kiện trước khi phát hành. Cách cũ là đẩy lên Canva và làm từng tấm: khó dùng trên điện thoại, phải online, dễ lệch hoặc sót ảnh.

## Giải pháp

**MISA Watermark** là app native chạy **hoàn toàn offline**: lưu mẫu watermark trên máy, chọn tối đa 100 ảnh, watermark tự co giãn bằng đúng chiều ngang từng ảnh, tuỳ chọn resize và DPI, lưu vào thư viện hoặc chia sẻ.

## Hai bản, hai nhánh (chủ dự án chốt 2026-12-28)

| Nhánh | Bản | Công nghệ |
|---|---|---|
| `main` | iPhone, iPad | Swift, SwiftUI |
| `android` (nhánh này) | Điện thoại, máy tính bảng Android 10 trở lên | Kotlin, Jetpack Compose |

Hai nhánh không gộp vào nhau. Quy tắc nghiệp vụ phải giống nhau; khi đổi quy tắc ở một bản thì xem lại bản kia.

## Khác biệt có chủ đích so với bản iOS

- Chỉ xuất **JPEG** (lý do ở `09`, mục 1).
- GPS **luôn** bị xoá, không có công tắc (hộp chọn ảnh Android vốn đã che GPS).
- Ảnh lưu vào **album riêng** "MISA Watermark", không cần xin quyền.
- Xuất **chạy tiếp khi rời app** nhờ foreground service. iOS không cho phép việc này nên app iOS nhắc người dùng ở lại.

## Người dùng

Nhân viên PR/truyền thông MISA, đa số không có nền tảng kỹ thuật. Giao diện tiếng Việt và tiếng Anh.

## Môi trường

| Môi trường | Mô tả |
|---|---|
| Phát triển | Mac, Android SDK, máy ảo `misa_phone` (Android 14) |
| Thử nội bộ | Cài thẳng file APK (ký khoá debug) |
| Sản xuất | Dự kiến Google Play bằng tài khoản tổ chức MISA (chưa thực hiện) |
