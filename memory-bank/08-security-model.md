# 08 — Quyền riêng tư & an toàn

- **Không có quyền INTERNET.** App không thể gửi dữ liệu ra ngoài, không có thư viện theo dõi.
- **Không có quyền đọc thư viện ảnh.** Ảnh vào app qua hộp chọn ảnh của hệ thống. Ảnh trên đám mây do hộp chọn của hệ thống tự tải.
- Các quyền có khai báo: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` (xuất tiếp khi rời app, không hỏi người dùng), `WAKE_LOCK` (không ngủ giữa chừng khi tắt màn hình), `POST_NOTIFICATIONS` (hiện tiến độ, từ chối được).
- Quyền đọc ảnh nguồn chỉ được giữ trong lúc xuất, trả lại ngay khi loạt xong.
- **GPS luôn bị xoá** khỏi ảnh xuất, cùng địa danh IPTC.
- Ảnh đầu vào không tin cậy: giới hạn 200 MP, watermark tối đa 10000 px mỗi cạnh, watermark luôn được giải mã rồi ghi lại thành PNG mới. Ảnh vượt bộ nhớ trống bị từ chối trước khi giải mã.
- Tên file trong `templates.json` chỉ nhận chữ, số, `-`, `.`; chặn `..`.
- `ExportService` và `ShareReceiver` không mở cho app khác (`exported=false`). Chia sẻ dùng `content://` kèm quyền đọc tạm thời.
- Không đưa khoá ký, APK, `local.properties` vào git (`.gitignore`).
