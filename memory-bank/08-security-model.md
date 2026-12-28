# 08 — Quyền riêng tư & an toàn

App không có máy chủ, không đăng nhập, không phân quyền vai trò. Các quyết định an toàn bên dưới đều là thiết kế có chủ đích.

## Không truy cập mạng

- Không có mã gọi mạng và không có thư viện bên thứ ba.
- **Ngoại lệ do hệ điều hành:** nếu ảnh gốc chỉ nằm trên iCloud (bật "Tối ưu dung lượng iPhone"), hộp chọn ảnh của iOS sẽ tự tải bản gốc về. Khi không có mạng, ảnh đó báo lỗi "Không đọc được". Xem `09-technical-traps.md`.

## Quyền ảnh tối thiểu

- Chọn ảnh qua `PhotosPicker`, nên **không xin quyền đọc** thư viện. App chỉ nhận được những ảnh người dùng tự chọn.
- Lưu ảnh dùng quyền **add-only** (`PHPhotoLibrary.requestAuthorization(for: .addOnly)`). Hệ quả có chủ đích: app **không tạo được album riêng**, vì tạo album cần quyền đọc/ghi. Ảnh được lưu vào mục Gần đây.
- Nếu người dùng từ chối quyền, app hỏi trước khi xuất: mở Cài đặt, hoặc vẫn xuất để chia sẻ. Ảnh chưa lưu luôn được báo rõ ở màn kết quả.

## Dữ liệu vị trí

- Mặc định **xoá GPS** và các trường địa danh IPTC khỏi ảnh xuất. Ảnh PR phát hành ra ngoài không nên lộ toạ độ nơi chụp.
- Người dùng có thể tắt tuỳ chọn này trong Thiết lập xuất.

## Đầu vào không tin cậy

- Ảnh gốc và ảnh watermark đều có thể là file hỏng hoặc độc hại:
  - Mọi đường đọc đều qua `WatermarkRenderer.makeSource` / `orientedSize`, kiểm tra kiểu file, kiểm tra kích thước > 0 và giới hạn **200 MP** để chống hết bộ nhớ.
  - Watermark giới hạn mỗi cạnh tối đa 10000 px.
  - Watermark được giải mã rồi **ghi lại thành PNG mới**, không giữ nguyên file gốc.
- Tên file trong `templates.json` được kiểm tra bằng `storedURL`: chỉ cho chữ, số, `-` và `.`, chặn `..` và `/`, để chống path traversal nếu JSON bị sửa.
- Mọi giá trị thiết lập đọc từ UserDefaults hoặc người dùng nhập đều qua `validated()` / `clamped*`, bao gồm cả `NaN`.
