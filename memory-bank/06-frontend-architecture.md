# 06 — Kiến trúc giao diện

Compose, một `MainActivity`. Giữ phong cách kính mờ chủ dự án đã duyệt ở bản iOS: nền màu loang, thẻ kính, nút dải màu xanh lá → xanh dương, logo MISA đủ khẩu hiệu ở giữa thanh trên (bản đen đỏ cho nền sáng, bản trắng cho chế độ tối). Icon: Tabler nét 1.5, dạng vector.

## Màn hình

- Hai tab: **Chèn watermark** (`ComposeTab`: bước 1 mẫu, bước 2 ảnh, bước 3 thiết lập, nút Xuất ở đáy) và **Mẫu watermark** (`LibraryTab`).
- `OutputScreens`: xem lớn (vuốt, phóng to), Thiết lập xuất, tiến trình và kết quả xuất.
- `LibraryScreens`: thêm mẫu, sửa mẫu.
- Điện thoại xoay ngang (cao dưới 480 dp): thanh tab, logo và nút thêm mẫu chuyển sang bên trái (`NavigationRail`); chữ to từ 1,3 lần thì nút Xuất cuộn cùng nội dung; hai nút ở màn kết quả nằm cạnh nhau.
- Máy tính bảng: nội dung giới hạn bề ngang và căn giữa.

`MainActivity` tự xử lý xoay máy, đổi sáng/tối, cỡ chữ, ngôn ngữ (`configChanges`) nên dữ liệu đang nhập dở không mất.

## Cỡ chữ theo máy

Mọi chữ dùng `sp`/kiểu chữ Material nên theo cài đặt của máy. Kích thước gắn với chữ dùng `scaledWithFont()`. Đã thử tới 200%.

## Đa ngôn ngữ

- `res/values/strings.xml` là **tiếng Việt** (gốc, cũng là dự phòng cho máy dùng tiếng khác), `res/values-en/strings.xml` là tiếng Anh. Câu có số đếm dùng `plurals`.
- `generateLocaleConfig` + `res/resources.properties` cho phép chọn ngôn ngữ riêng cho app từ Android 13. Hàng "Ngôn ngữ" trong Thiết lập xuất mở thẳng màn đó; máy cũ hơn thì mở cài đặt ngôn ngữ của máy.
- Trong composable dùng `stringResource`; trong lambda không phải composable dùng `LocalResources.current`; ngoài giao diện dùng `context.getString`; chữ sinh ra lúc chạy nền phải qua `inAppLanguage()` (bẫy 10).
- `:app:lintDebug` báo lỗi nếu thiếu bản dịch.
