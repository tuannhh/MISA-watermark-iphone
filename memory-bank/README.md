# 🧠 Memory Bank — MISA Watermark (Android)

Thư mục này chứa **toàn bộ tri thức về dự án**, chia thành các tệp chuyên đề. Mục tiêu: bất kỳ ai (người hay AI) đọc hết thư mục này đều hiểu tường tận dự án và làm tiếp được mà không phải hỏi lại.

Khung tổ chức theo quy chuẩn `misa-backend-standard` (mục 20 — Memory-Bank Mandate). Dự án này là app Android chạy offline (bản iOS ở nhánh `main`), **không có máy chủ, không có cơ sở dữ liệu, không có API mạng**. Các tệp 03/04 vẫn giữ để ghi rõ điều đó và mô tả nơi lưu dữ liệu cục bộ cùng giao diện giữa các module.

## Cách sử dụng

- **Trước khi code bất kỳ thay đổi nào:** đọc `11-coding-rules.md` trước. Đây là nguyên tắc bắt buộc.
- **Lần đầu tiếp cận dự án:** đọc theo thứ tự từ `01` đến `12`.
- **Tra cứu nhanh:** mở thẳng tệp của chủ đề cần tìm.
- **Sau khi thay đổi code hoặc kiến trúc:** cập nhật tệp tương ứng và thêm một mục vào `10-development-history.md`.

## Danh sách tệp

| Tệp | Chủ đề | Khi nào đọc |
|---|---|---|
| [01-project-overview.md](01-project-overview.md) | Bài toán, người dùng, phạm vi, môi trường | Luôn đọc đầu tiên |
| [02-technology-stack.md](02-technology-stack.md) | Công nghệ, kiến trúc, cấu trúc thư mục | Hiểu kiến trúc kỹ thuật |
| [03-database-schema.md](03-database-schema.md) | Dữ liệu lưu trên máy (JSON, SharedPreferences, file) | Sửa cách lưu mẫu/thiết lập |
| [04-api-reference.md](04-api-reference.md) | Giao diện của `:core` và các lớp của app | Gọi/sửa lõi xử lý ảnh |
| [05-business-logic.md](05-business-logic.md) | Quy tắc fit watermark, resize, DPI, xuất hàng loạt | Hiểu logic quan trọng nhất |
| [06-frontend-architecture.md](06-frontend-architecture.md) | Màn hình Compose, cỡ chữ, đa ngôn ngữ | Sửa giao diện |
| [07-deployment-infrastructure.md](07-deployment-infrastructure.md) | Cài công cụ, build, APK, Google Play | Build và phát hành |
| [08-security-model.md](08-security-model.md) | Quyền riêng tư, quyền Ảnh, dữ liệu vị trí | Đảm bảo an toàn |
| [09-technical-traps.md](09-technical-traps.md) | Bẫy kỹ thuật đã biết | Tránh lặp lại sai lầm |
| [10-development-history.md](10-development-history.md) | Lịch sử phát triển và quyết định | Hiểu bối cảnh |
| [11-coding-rules.md](11-coding-rules.md) | Quy tắc riêng khi code dự án này | **Trước khi code** |
| [12-release-handover.md](12-release-handover.md) | Bàn giao cho bên mobile kiểm tra và phát hành | Trước khi phát hành |

## Ghi chú

- Viết bằng tiếng Việt, giữ nhất quán.
- Mọi nội dung dựa trên mã nguồn thật hoặc yêu cầu trực tiếp của chủ dự án, không suy đoán.
