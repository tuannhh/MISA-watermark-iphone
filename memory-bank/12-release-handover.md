# 12 — Bàn giao cho bên mobile kiểm tra và phát hành (Android)

Từ 2026-12-28, chủ dự án đã nhờ được bên dự án mobile kiểm tra và phát hành app. Tệp này gom những gì bên đó cần. Bản iPhone/iPad có tệp cùng tên ở nhánh `main`.

## Nhận gì

| Mục | Ở đâu |
|---|---|
| Mã nguồn | Repo công khai `tuannhh/MISA-watermark-iphone`, nhánh `android` |
| Bộ cài thử | [GitHub Releases, `android-v1.0-ban-thu`](https://github.com/tuannhh/MISA-watermark-iphone/releases/tag/android-v1.0-ban-thu): `MISA-Watermark-1.0-ban-thu.apk` |
| Cách build | `07-deployment-infrastructure.md` |
| Quyền và dữ liệu | `08-security-model.md` |

Bộ cài thử: phiên bản 1.0 (`versionCode` 1), Android 10 trở lên, 3,3 MB, **ký khoá debug**.
SHA-256: `7364f23a08f07b415c701e1ef0de2062cf120b8c23ca2385878b2945074879de`

## Phải làm trước khi phát hành

1. **Khoá ký chính thức.** `app/build.gradle.kts` đang gán `signingConfig` của bản release bằng khoá debug. Thay bằng khoá của MISA, không đưa khoá hay mật khẩu vào git.
2. **Chốt `applicationId`.** `vn.com.misa.watermark` chỉ là tạm đặt; lên Google Play rồi không đổi được.
3. Build gói cho Google Play bằng `./gradlew :app:bundleRelease` (đã chạy thử, ra `app/build/outputs/bundle/release/app-release.aab`).
4. Khai báo trên Play Console: lý do dùng foreground service `dataSync` (xuất ảnh tiếp khi người dùng rời app). Về dữ liệu: app không có quyền INTERNET, không thu thập hay gửi gì.
5. Tăng `versionCode` ở mỗi lần phát hành.

Người đã cài bản thử phải gỡ rồi cài bản chính thức, các mẫu watermark tự thêm sẽ mất.

## Đã kiểm

- 10 kiểm thử JVM và 18 kiểm thử xử lý ảnh trên máy ảo Android 14 đạt; lint không có lỗi.
- 3 vòng audit, không còn mục Nặng hay Vừa (`10-development-history.md` §4).
- Chủ dự án đã nhận bộ cài để thử trên điện thoại của mình và phản hồi tốt. Chưa có thông tin đời máy, phiên bản Android và các ca đã thử.

## Chưa kiểm, nhờ bên mobile thử trên máy thật

- [ ] Android 10–12: hộp chọn ảnh, phím Quay lại ở màn chính không làm mất ảnh đang chọn, hàng Ngôn ngữ.
- [ ] Android 15–16.
- [ ] Máy 4–6 GB RAM, đang mở app khác, xuất ảnh 48–108 MP nguyên cỡ.
- [ ] Tắt màn hình, khoá máy, vuốt app khỏi Đa nhiệm giữa lúc xuất loạt dài (mới thử trên máy ảo). Ưu tiên máy có chế độ tiết kiệm pin mạnh như Xiaomi, Oppo, Samsung.
- [ ] Hết dung lượng giữa chừng.
- [ ] Ảnh HEIC và Ultra HDR chụp từ chính máy đó.
- [ ] TalkBack.
- [ ] Chia sẻ qua Zalo, Facebook.

## Còn chờ chủ dự án

- File watermark rộng từ 4096 px (tốt nhất 8192 px) hoặc file vector, thay `app/src/main/assets/misa-agentic-ai.png`. File hiện tại rộng 2000 px nên chữ mềm trên ảnh lớn.
