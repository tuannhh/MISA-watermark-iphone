# 09 — Bẫy kỹ thuật

Mỗi mục gồm: **Triệu chứng → Nguyên nhân gốc rễ → Cách xử lý/tránh → Bài học**.

---

## 1. Ảnh chụp dọc bị xoay ngang, watermark nằm sai cạnh

**Triệu chứng:** Ảnh iPhone chụp dọc khi xuất bị nằm ngang, hoặc watermark dán vào cạnh trái thay vì cạnh đáy.

**Nguyên nhân gốc rễ:** Camera lưu pixel theo chiều cảm biến (ngang) rồi ghi thêm EXIF `Orientation = 6`. Nếu vẽ thẳng `CGImage` gốc, ảnh bị lệch chiều.

**Cách xử lý/tránh:** Luôn giải mã bằng `CGImageSourceCreateThumbnailAtIndex` với `kCGImageSourceCreateThumbnailWithTransform = true` (`WatermarkRenderer.decodeOriented`). Kích thước dùng `orientedSize`, đổi chỗ ngang/dọc khi orientation 5–8. Ảnh xuất ghi `Orientation = 1`. Test liên quan: `RendererTests.exifRotation`.

**Bài học:** Không bao giờ đọc ảnh bằng `CGImageSourceCreateImageAtIndex` rồi vẽ thẳng khi cần đúng hướng hiển thị.

## 2. Mất DPI/EXIF khi lưu vào app Ảnh

**Triệu chứng:** File xuất có 300 DPI, nhưng sau khi lưu vào Ảnh rồi xuất lại thì chỉ còn 72 DPI.

**Nguyên nhân gốc rễ:** Nếu lưu bằng `UIImage` (ví dụ `UIImageWriteToSavedPhotosAlbum`), iOS mã hoá lại ảnh và bỏ siêu dữ liệu.

**Cách xử lý/tránh:** Lưu **nguyên file** bằng `PHAssetCreationRequest.addResource(with: .photo, fileURL:)` (`PhotoSaver.save`). Đã kiểm chứng trên Simulator ngày 2026-12-05: file trong DCIM giữ đúng kích thước và DPI của file xuất.

**Bài học:** Muốn giữ siêu dữ liệu thì truyền file, không truyền ảnh đã giải mã.

## 3. Ảnh trên iCloud và chế độ offline

**Triệu chứng:** Có ảnh trong lưới báo "Không đọc được" khi máy không có mạng.

**Nguyên nhân gốc rễ:** Với "Tối ưu dung lượng iPhone", ảnh gốc chỉ nằm trên iCloud. `loadTransferable` phải tải ảnh về.

**Cách xử lý/tránh:** Chưa xử lý riêng. Đây là giới hạn của hệ điều hành. Nếu người dùng phản ánh, có thể thêm dòng gợi ý: "Ảnh nằm trên iCloud, hãy kết nối mạng hoặc tải ảnh gốc về máy trước".

**Bài học:** "Offline 100%" chỉ đúng với ảnh đã có bản gốc trên máy.

## 4. Bộ nhớ khi xuất ảnh rất lớn

**Triệu chứng (dự phòng):** App bị hệ thống đóng khi xuất nhiều ảnh 48 MP.

**Nguyên nhân gốc rễ:** Một ảnh 48 MP chiếm khoảng 190 MB khi giải mã, và canvas thêm khoảng 190 MB nữa.

**Cách xử lý/tránh:** Xử lý **tuần tự**, bọc `autoreleasepool`, không giữ `Data` của cả loạt ảnh, lưới xem trước chỉ cache ảnh 360 px, chặn ảnh trên 200 MP. **Chưa đo trên iPhone thật**, cần đo khi có máy thử.

**Bài học:** Không chạy song song nhiều ảnh lớn để "cho nhanh".

## 5. Định dạng số theo locale trong SwiftUI `Text`

**Triệu chứng:** "2048 px" hiển thị thành "2.048 px".

**Nguyên nhân gốc rễ:** `Text("\(int)")` là `LocalizedStringKey`, số được định dạng theo locale tiếng Việt.

**Cách xử lý/tránh:** Dùng `Text(verbatim:)` cho số kỹ thuật (px, DPI, %). Dùng `.number.grouping(.never)` cho `TextField`.

**Bài học:** Số kỹ thuật không nên có dấu phân cách hàng nghìn.

## 6. `xcodebuild -destination 'name=iPhone 16 Pro'` không tìm thấy máy

**Triệu chứng:** `Unable to find a device matching the provided destination specifier`.

**Nguyên nhân gốc rễ:** Có nhiều runtime iOS (18.0 và 27.2), nên tên máy không khớp duy nhất.

**Cách xử lý/tránh:** Build bằng `-destination 'generic/platform=iOS Simulator'` rồi cài app bằng `simctl`/công cụ Simulator, hoặc chỉ định `id=<UDID>`.
