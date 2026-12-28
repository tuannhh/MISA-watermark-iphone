# 03 — Dữ liệu lưu trên máy

App **không có cơ sở dữ liệu và không có máy chủ**. Toàn bộ dữ liệu nằm trong sandbox của app trên iPhone và mất khi người dùng xoá app.

## 1. Kho mẫu watermark — `Application Support/Watermarks/`

| File | Nội dung |
|---|---|
| `templates.json` | Mảng `WatermarkTemplate` (JSON, ghi nguyên tử `.atomic`) |
| `<UUID>.png` | Ảnh watermark người dùng thêm, **đã chuẩn hoá về PNG** (giữ nền trong suốt, đã xoay đúng chiều) |
| `templates.corrupt-<epoch>.json` | Chỉ xuất hiện khi `templates.json` hỏng: file cũ được đổi tên để còn khôi phục bằng tay, app tạo lại danh sách |

`WatermarkTemplate` (`MISAWatermark/Models/WatermarkTemplate.swift`):

| Trường | Kiểu | Ý nghĩa |
|---|---|---|
| `id` | UUID | Khoá |
| `name` | String | Tên hiển thị, đã trim, tối đa 60 ký tự, không rỗng |
| `landscapeFile` | String | Tên file PNG trong thư mục kho, hoặc `bundle:misa-agentic-ai.png` cho mẫu có sẵn |
| `portraitFile` | String? | Bản watermark riêng cho ảnh dọc (tuỳ chọn) |
| `layout` | WatermarkLayout | `position` (bottom/top), `opacity` (0.1–1), `marginPercent` (0–10) |
| `isBuiltIn` | Bool | Mẫu có sẵn: không xoá được, không thay ảnh chính được; sửa được tên/bố cục/bản dọc |
| `createdAt` | Date | Thời điểm tạo |

Mẫu có sẵn có `id` cố định `6C1B7E2A-0000-4000-8000-00000000A001`. Nếu JSON thiếu mẫu này, app tự chèn lại ở đầu danh sách.

## 2. UserDefaults

| Khoá | Kiểu | Ý nghĩa |
|---|---|---|
| `watermark.selectedID` | String (UUID) | Mẫu đang dùng |
| `export.options` | Data (JSON `ExportOptions`) | Thiết lập xuất. Luôn `validated()` khi đọc |
| `export.saveToPhotos` | Bool | Tự lưu vào app Ảnh (mặc định `true`) |

## 3. File tạm — `tmp/Exports/`

Ảnh vừa xuất, tên dạng `MISA_WM_<yyyyMMdd_HHmmss>_<NNN>.jpg|heic`. Thư mục này **bị xoá và tạo lại ở đầu mỗi lần xuất**. Nó chỉ phục vụ nút Chia sẻ / Lưu vào Tệp và nút "Lưu vào app Ảnh" (lưu lại ảnh chưa lưu được). Khi đóng màn kết quả, thư mục bị xoá nếu mọi ảnh đã lưu và chưa chia sẻ; nếu đã chia sẻ thì giữ lại (AirDrop có thể còn đọc) và dọn ở lần xuất hoặc lần mở app sau.

## Lịch sử thay đổi lược đồ

- 2026-12-05: phiên bản đầu (v1). Chưa có migration vì chưa có dữ liệu cũ. Nếu sau này đổi cấu trúc `WatermarkTemplate`, thêm trường mới dạng optional hoặc có giá trị mặc định để JSON cũ vẫn decode được, và ghi lại tại đây.
