# 11 — Quy tắc riêng khi code dự án này

Áp dụng **cùng với** 6 nguyên tắc nền tảng của `misa-backend-standard`: Bảo mật > Chịu lỗi > Hiệu năng > Tiện lợi; sửa đúng gốc rễ với phạm vi nhỏ nhất; không suy diễn; luôn backtest; bảo mật mặc định; module hoá.

1. **Mọi logic xử lý ảnh nằm trong `WatermarkCore`.** Tầng App không vẽ hay tính toán ảnh. Mọi thay đổi ở lõi phải có hoặc phải cập nhật test trong `Packages/WatermarkCore/Tests`, và chạy `swift test` toàn bộ trước khi báo xong.
2. **Chỉ một hàm vẽ watermark**: `WatermarkRenderer.compose`. Xem trước và xuất thật bắt buộc dùng chung hàm này, không viết đường vẽ thứ hai.
3. **Offline tuyệt đối**: không thêm mã gọi mạng, analytics hay thư viện bên thứ ba khi chưa có chủ dự án đồng ý.
4. **Quyền tối thiểu**: giữ `PhotosPicker` (không quyền đọc) và quyền add-only. Muốn thêm quyền mới (ví dụ để tạo album) phải hỏi chủ dự án trước, vì đó là đánh đổi quyền riêng tư.
5. **Không tin dữ liệu đầu vào**: giá trị thiết lập luôn qua `validated()`/`clamped*`. File ảnh luôn qua `makeSource`/`orientedSize` (có giới hạn kích thước). Tên file kho luôn qua `storedURL`.
6. **Xuất hàng loạt phải tuần tự** và một ảnh lỗi không được dừng cả loạt.
7. **Giao diện**: native iOS, mọi câu chữ có đủ tiếng Việt và tiếng Anh trong `Localizable.xcstrings`, cỡ chữ theo máy. Số kỹ thuật dùng `Text(verbatim:)`. API chỉ có trên iOS bọc `#if os(iOS)` qua modifier trong `Brand.swift`.
8. **Sau khi sửa giao diện**: build lại bằng `xcodebuild`, chạy trên Simulator và chụp màn hình kiểm tra trước khi báo xong.
9. **Mỗi thay đổi** phải cập nhật tệp memory-bank liên quan và thêm mục vào `10-development-history.md`.
