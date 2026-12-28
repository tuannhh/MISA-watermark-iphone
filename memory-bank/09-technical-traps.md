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

**Cách xử lý/tránh:** Giới hạn của hệ điều hành. `PhotosPickerItem.loadImageData()` đổi lỗi thành `RenderError.sourceUnavailable`, câu báo gợi ý kết nối mạng rồi thử lại.

**Bài học:** "Offline 100%" chỉ đúng với ảnh đã có bản gốc trên máy.

## 4. Bộ nhớ khi xuất ảnh rất lớn

**Triệu chứng (dự phòng):** App bị hệ thống đóng khi xuất nhiều ảnh 48 MP.

**Nguyên nhân gốc rễ:** Một ảnh 48 MP chiếm khoảng 190 MB mỗi bộ đệm. Đo trên Mac (audit 2026-12-28), đỉnh khoảng **970 MB**, tức cỡ 5 bộ đệm chứ không phải 2 như từng ghi.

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

## 7. Ảnh xuất mất hiệu ứng HDR

**Triệu chứng:** Ảnh iPhone đời mới nhìn "kém rực" hơn ảnh gốc khi xem trong app Ảnh.

**Nguyên nhân gốc rễ:** Ảnh iPhone kèm một lớp HDR gain map. App vẽ lại ảnh nên lớp này không còn.

**Cách xử lý/tránh:** Chấp nhận: ảnh xuất là ảnh SDR, hiển thị giống nhau trên mọi máy và mạng xã hội. Muốn giữ HDR phải ghép watermark vào cả gain map.

**Bài học:** Ảnh có nhiều lớp phụ; vẽ lại là chỉ còn lớp chính.

## 8. Watermark kém nét trên ảnh lớn

**Triệu chứng:** Chữ trong băng watermark mềm hơn ảnh.

**Nguyên nhân gốc rễ:** File watermark mặc định chỉ rộng 2000 px, phải phóng 2 lần trên ảnh 12 MP và 4 lần trên ảnh 48 MP.

**Cách xử lý/tránh:** App ghi chú ở màn xem lớn khi phóng quá 1,5 lần và khi thêm mẫu hẹp hơn 4000 px. **Cần chủ dự án cấp file rộng từ 4096 px (tốt nhất 8192 px) hoặc file vector** để thay `Resources/misa-agentic-ai.png`.

**Bài học:** Chất lượng 100% không bù được file nguồn nhỏ.

## 9. Đổi quyền Ảnh trong Cài đặt làm app khởi động lại

**Triệu chứng:** Người dùng sang Cài đặt cấp quyền rồi quay lại thì mất màn kết quả.

**Nguyên nhân gốc rễ:** iOS đóng app khi quyền riêng tư của app thay đổi.

**Cách xử lý/tránh:** Hỏi quyền trước khi xuất. Ở màn kết quả, nếu chưa có quyền thì khuyên chia sẻ/lưu vào Tệp trước.

**Bài học:** Không dẫn người dùng sang Cài đặt khi app đang giữ dữ liệu chưa lưu.

## 10. Đổi cỡ chữ khi app đang mở làm tiêu đề hiện hai lần

**Triệu chứng:** Tiêu đề lớn của hệ thống còn nguyên dù code đã chuyển sang `.inline`.

**Nguyên nhân gốc rễ:** `navigationBarTitleDisplayMode` không cập nhật khi giá trị đổi lúc màn đang hiện.

**Cách xử lý/tránh:** Dùng `toolbarTitleDisplayMode` cho hai tab chính. Tương tự, `toolbarColorScheme` không có tác dụng khi thanh trên trong suốt, nên màn xem lớn tự đặt chữ trắng.

**Bài học:** Kiểm cả trường hợp đổi cài đặt khi app đang chạy, không chỉ lúc mở mới.

## 11. Ảnh JPEG bị cắt cụt vẫn xuất được, phần thiếu thành màu xám

**Triệu chứng:** File JPEG tải dở vẫn xuất ra bình thường nhưng có mảng xám, không báo lỗi.

**Nguyên nhân gốc rễ:** ImageIO tự lấp phần thiếu và `CGImageSourceGetStatus` vẫn báo đầy đủ.

**Cách xử lý/tránh:** Chưa xử lý (đã thống nhất khi audit): ảnh lấy từ app Ảnh hiếm khi cụt và lưới xem trước đã lộ mảng xám. Nếu gặp thật: bỏ byte 0 ở cuối file, thiếu `FF D9` thì gắn huy hiệu cảnh báo, không chặn.

**Bài học:** Giải mã không lỗi không có nghĩa là ảnh nguyên vẹn.
