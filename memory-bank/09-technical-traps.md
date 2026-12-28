# 09 — Bẫy kỹ thuật

Mỗi mục gồm: **Triệu chứng → Nguyên nhân → Cách xử lý → Bài học**.

## 1. HEIC xuất ra ảnh đen

**Triệu chứng:** File HEIC ghi bằng `HeifWriter` trên máy ảo đen toàn bộ, không báo lỗi. **Nguyên nhân:** phụ thuộc bộ mã hoá phần cứng của từng máy. **Xử lý:** bỏ HEIC, chỉ xuất JPEG. **Bài học:** không giao cho người dùng định dạng có thể hỏng mà app không phát hiện được.

## 2. Rời app là loạt xuất đứng im

**Triệu chứng:** xuất 21 ảnh, bấm Home, dừng ở ảnh 10. **Nguyên nhân:** Android đóng băng app nền sau vài giây. **Xử lý:** `ExportService` + `BatchExporter` sống theo tiến trình + nhật ký để báo nếu vẫn bị đóng. Thử lại: đủ 21/21. **Bài học:** việc lâu hơn vài giây phải có foreground service.

## 3. Ảnh rất lớn làm hệ thống đóng app

**Triệu chứng:** ảnh 200 MP nguyên cỡ chiếm khoảng 1,5 GB. **Nguyên nhân:** khoảng 4 byte/pixel cho ảnh và 3 byte/pixel lúc nén JPEG. Khi cạn bộ nhớ hệ thống, app bị đóng mà không có lỗi để bắt. **Xử lý:** so với bộ nhớ trống trước khi giải mã, thiếu thì báo chọn chiều ngang nhỏ hơn. File JPEG được sửa siêu dữ liệu theo luồng, không đọc cả file. **Bài học:** `catch OutOfMemoryError` không đủ.

## 4. Mất ảnh watermark vừa chọn khi xoay máy hoặc đổi chế độ tối

**Nguyên nhân:** Activity bị tạo lại. **Xử lý:** khai báo `configChanges`, gọi lại `enableEdgeToEdge()` trong `onConfigurationChanged`.

## 5. Chữ không đổi theo ngôn ngữ ở vài chỗ

**Nguyên nhân:** vì Activity không tạo lại khi đổi ngôn ngữ, chữ lấy một lần từ `LocalContext` sẽ cũ. **Xử lý:** dùng `stringResource`/`LocalResources.current`.

## 6. Watermark kém nét trên ảnh lớn

**Nguyên nhân:** file watermark mặc định chỉ rộng 2000 px, phóng 2 lần trên ảnh 12 MP. **Xử lý:** app có ghi chú. **Cần chủ dự án cấp file rộng từ 4096 px (tốt nhất 8192 px)** để thay `app/src/main/assets/misa-agentic-ai.png`.

## 7. AGP đòi compileSdk 37.1

**Xử lý:** `compileSdk { version = release(37) { minorApiLevel = 1 } }`.

## 8. Xuất xong ảnh lớn mà bộ nhớ không giảm

**Triệu chứng:** sau ảnh 200 MP app vẫn chiếm khoảng 965 MB dù đã `recycle()`. **Nguyên nhân:** `Canvas` còn giữ tham chiếu tới vùng pixel cho tới khi GC chạy. **Xử lý:** `canvas.setBitmap(null)` ở cuối `compose`, `WatermarkSpec.recycle()` khi loạt xong. **Bài học:** đo RssAnon bằng `/proc/<pid>/status`, không dùng `dumpsys meminfo` vì nó tự kích hoạt GC và che mất lỗi.

## 9. Vuốt app khỏi Đa nhiệm lúc đang xuất thì các ảnh còn lại hỏng

**Nguyên nhân:** quyền đọc ảnh từ hộp chọn gắn với màn hình, mất khi task bị gỡ. **Xử lý:** `takePersistableUriPermission` khi bắt đầu xuất, trả lại khi xong. Thử lại: đủ 9/9.

## 10. Thông báo đổi sang tiếng Anh khi app đang chạy nền

**Triệu chứng:** app đặt tiếng Việt, máy đặt tiếng Anh; gỡ task thì thông báo tiến độ thành tiếng Anh. **Nguyên nhân:** không còn màn hình nào thì tiến trình quay về ngôn ngữ của máy. **Xử lý:** `Context.inAppLanguage()` lấy ngôn ngữ riêng của app từ `LocaleManager`.
