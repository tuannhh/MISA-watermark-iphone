# 12 — Bàn giao cho bên mobile kiểm tra và phát hành (iPhone/iPad)

Từ 2026-12-28, chủ dự án đã nhờ được bên dự án mobile kiểm tra và phát hành app. Tệp này gom những gì bên đó cần. Bản Android có tệp cùng tên ở nhánh `android`.

## Nhận gì

| Mục | Ở đâu |
|---|---|
| Mã nguồn | Repo riêng tư `tuannhh/MISA-watermark-iphone`, nhánh `main` |
| Cách build | `07-deployment-infrastructure.md` |
| Quyền và dữ liệu | `08-security-model.md` |

Chưa có bộ cài iOS: file `.ipa` phải được ký bằng team MISA, dự án chưa có quyền chứng chỉ (xem `07`). Phiên bản 1.0 (build 1), iOS/iPadOS 17 trở lên.

## Phải làm trước khi phát hành

1. **Ký app bằng team MISA JSC.** `DEVELOPMENT_TEAM` đang để trống.
2. **Chốt bundle ID.** `vn.com.misa.watermark` chỉ là tạm đặt.
3. **Thêm `PrivacyInfo.xcprivacy`** (chưa có trong project). App dùng hai nhóm API mà Apple bắt khai lý do: `UserDefaults` (`ExportSettingsStore`, `WatermarkLibrary`) và dung lượng trống (`BatchExporter`). Thiếu tệp này App Store Connect có thể từ chối bản tải lên.
4. Khai báo trên App Store Connect: app không thu thập dữ liệu; không dùng mã hoá riêng (`ITSAppUsesNonExemptEncryption` chưa đặt nên sẽ bị hỏi ở mỗi bản build).
5. Tăng `CURRENT_PROJECT_VERSION` ở mỗi lần tải lên.

## Đã kiểm

- 22 kiểm thử lõi xử lý ảnh đạt; chạy trên Simulator iPhone 16 Pro (iOS 18.0).
- 3 vòng audit, không còn mục phải sửa trước khi commit (`10-development-history.md` §8).
- Bản 2026-12-06 đã chạy trên iPad thật (gen 10, iPadOS 18.7.8). **Bản hiện tại chưa chạy trên máy thật.**

## Chưa kiểm, nhờ bên mobile thử trên máy thật

- [ ] iPad: bảng chia sẻ bung ra từ nút, bố cục ngang/dọc.
- [ ] iOS/iPadOS 26 trở lên: hiệu ứng kính (`glassEffect`, `safeAreaBar`) chạy nhánh mã riêng.
- [ ] iPhone chụp ảnh 48 MP, xuất loạt nhiều ảnh nguyên cỡ.
- [ ] Khoá màn hình hoặc rời app giữa lúc xuất (iOS cần app mở khi xuất).
- [ ] Ảnh nằm trên iCloud khi mất mạng.
- [ ] Hết dung lượng giữa chừng.
- [ ] Hộp xin quyền thêm ảnh lần đầu, và khi người dùng từ chối.
- [ ] VoiceOver.
- [ ] Chia sẻ qua Zalo, Facebook.

## Còn chờ chủ dự án

- File watermark rộng từ 4096 px (tốt nhất 8192 px) hoặc file vector, thay `MISAWatermark/Resources/misa-agentic-ai.png`. File hiện tại rộng 2000 px nên chữ mềm trên ảnh lớn.
