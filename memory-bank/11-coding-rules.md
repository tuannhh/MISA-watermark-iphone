# 11 — Quy tắc riêng khi code dự án này

Áp dụng cùng 6 nguyên tắc nền tảng của `misa-backend-standard`.

1. **Mọi logic xử lý ảnh nằm trong `:core`**, có kiểm thử. Sửa lõi thì chạy cả kiểm thử JVM và kiểm thử trên máy.
2. **Chỉ một hàm vẽ watermark**: `WatermarkRenderer.compose`.
3. **Offline tuyệt đối**: không thêm quyền INTERNET, analytics, thư viện bên thứ ba khi chưa có chủ dự án đồng ý.
4. **Quyền tối thiểu**: không xin quyền đọc thư viện ảnh.
5. **Không tin dữ liệu đầu vào**: thiết lập qua `validated()`/`clamped*`, tên file qua `storedFile`.
6. **Xuất tuần tự**, một ảnh lỗi không dừng cả loạt. Việc xuất phải sống được khi người dùng rời app.
7. **Không viết câu chữ trong code Kotlin.** Thêm vào cả `values` (tiếng Việt) và `values-en` (tiếng Anh). Lõi không chứa câu chữ.
8. **Cỡ chữ dùng `sp`**, không khoá chiều cao phần tử chứa chữ.
9. **Sau khi sửa giao diện**: chạy trên máy ảo, chụp màn hình cả hai ngôn ngữ và cỡ chữ lớn.
10. **Đổi quy tắc nghiệp vụ** thì xem lại bản iOS ở nhánh `main` để hai bản giống nhau.
11. **Mỗi thay đổi** phải cập nhật memory-bank và thêm mục vào `10-development-history.md`.
