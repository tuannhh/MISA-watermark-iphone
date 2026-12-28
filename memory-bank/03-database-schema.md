# 03 — Dữ liệu lưu trên máy

App **không có cơ sở dữ liệu và không có máy chủ**. Dữ liệu nằm trong vùng riêng của app và mất khi gỡ app. Ảnh đã lưu vào thư viện thì còn.

| Nơi lưu | Nội dung |
|---|---|
| `files/watermarks/templates.json` | Danh sách mẫu (ghi nguyên tử bằng `AtomicFile`). Hỏng thì đổi tên `templates.corrupt-<thời điểm>.json` rồi tạo lại |
| `files/watermarks/<uuid>.png` | Ảnh watermark đã giải mã và ghi lại thành PNG |
| SharedPreferences `library` | `selectedId`: mẫu đang dùng |
| SharedPreferences `export` | Thiết lập xuất, luôn qua `validated()` |
| SharedPreferences `export-journal` | `total/completed/saved` của loạt đang xuất. Xoá khi xong. Còn lại lúc mở app nghĩa là loạt trước bị ngắt, app sẽ báo |
| `cache/exports/` | Ảnh vừa xuất nhưng chưa lưu. Lưu xong ảnh nào xoá bản tạm ảnh đó |
| Thư viện ảnh, `Pictures/MISA Watermark` | Ảnh đã xuất, tên `MISA_WM_<yyyyMMdd_HHmmss>_<NNN>.jpg` |

`WatermarkTemplate`: `id`, `name` (đã cắt khoảng trắng, tối đa 60 ký tự), `landscapeFile` (`asset:misa-agentic-ai.png` với mẫu có sẵn), `portraitFile?`, `layout` (vị trí, độ đậm, lề), `isBuiltIn`. Mẫu có sẵn có id cố định `6c1b7e2a-0000-4000-8000-00000000a001`, thiếu thì tự chèn lại.

Thêm trường mới phải có giá trị mặc định để JSON cũ vẫn đọc được.
