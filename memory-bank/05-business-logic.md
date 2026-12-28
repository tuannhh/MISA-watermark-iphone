# 05 — Luồng nghiệp vụ cốt lõi

## 1. Watermark tự fit chiều ngang

Đây là yêu cầu gốc của chủ dự án. Mã nằm ở `WatermarkGeometry.watermarkRect`.

- Chiều ngang watermark = chiều ngang ảnh xuất − 2 × lề. Lề tính bằng % chiều ngang ảnh, mặc định **0%**, tức phủ sát mép.
- Chiều cao watermark = chiều ngang watermark × (cao/ngang của ảnh watermark), **giữ đúng tỉ lệ**.
- Vị trí đặt sát **đáy** (mặc định) hoặc sát **đỉnh**, cách mép đúng bằng lề.
- Trường hợp biên: ảnh quá dẹt (ví dụ panorama) khiến watermark cao hơn ảnh. Khi đó watermark thu nhỏ theo chiều cao ảnh và căn giữa theo chiều ngang, để không bị tràn hay cắt.
- Ảnh dọc (cao > ngang) sẽ dùng **bản dọc** của mẫu nếu có. Ảnh vuông hoặc ngang dùng bản chính.
- Độ đậm 10–100% được áp bằng `setAlpha` khi vẽ.

Hệ quả cần biết: với băng watermark 2000×300 (tỉ lệ 0,15), trên ảnh dọc 2:3 băng chỉ chiếm khoảng 10% chiều cao, trông nhỏ hơn so với trên ảnh ngang. Đây là lý do có tuỳ chọn "bản cho ảnh dọc".

## 2. Resize

Mã nằm ở `WatermarkGeometry.outputSize`.

- Nếu không đặt chiều ngang, ảnh giữ nguyên kích thước gốc.
- Nếu có đặt, chiều ngang xuất = giá trị đã chọn, chiều cao giữ tỉ lệ (làm tròn).
- **Mặc định không phóng to.** Ảnh nhỏ hơn mức chọn sẽ giữ nguyên, trừ khi bật "Phóng to ảnh nhỏ hơn".
- Watermark luôn được vẽ **sau** khi resize, nên luôn vừa với kích thước cuối cùng.

## 3. DPI

- DPI là **siêu dữ liệu**, không đổi số pixel. App ghi DPI vào `DPIWidth/Height`, TIFF `X/YResolution` và JFIF density (với JPEG).
- Lựa chọn có sẵn: 72 / 96 / 150 / 300, hoặc tuỳ chỉnh trong khoảng 72–1200.
- Giao diện giải thích rõ rằng DPI không làm ảnh nét hơn, và Zalo/Facebook sẽ xoá thông tin này khi gửi.

## 4. Siêu dữ liệu ảnh xuất

Mã nằm ở `ImageMetadata`.

- **Giữ lại:** EXIF (thông tin máy, ống kính, thời gian chụp), TIFF, IPTC.
- **Cập nhật:** TIFF Software = `MISA Watermark` (dấu của app); `PixelX/YDimension` theo kích thước mới. Orientation đặt về 1, vì pixel đã được xoay đúng chiều.
- **Bật "Xoá vị trí GPS"** (mặc định bật): bỏ toàn bộ GPS và các trường địa danh IPTC (City, SubLocation, ProvinceState, Country).
- **Không giữ:** MakerNote của hãng máy.

## 5. Xuất hàng loạt

Mã nằm ở `BatchExporter`.

1. Nếu bật "Tự lưu vào app Ảnh", xin quyền **add-only** TRƯỚC khi xuất. Bị từ chối thì hỏi: Mở Cài đặt / Vẫn xuất để chia sẻ / Huỷ. Phải hỏi trước vì đổi quyền trong Cài đặt làm iOS đóng app và mất ảnh vừa xuất. Loạt vừa lưu (kể cả lưu một phần) mà xuất lại y hệt thì hỏi xác nhận tạo bản trùng.
2. Tạo mới `tmp/Exports/`. Giữ màn hình sáng và xin thêm ít thời gian chạy nền. Kiểm tra dung lượng trống trước mỗi ảnh.
3. Xử lý **tuần tự từng ảnh**: đọc file gốc → `WatermarkRenderer.export` trên luồng nền, bọc trong `autoreleasepool` → ghi file → lưu vào Ảnh (lưu nguyên file nên giữ được DPI).
4. Một ảnh lỗi **không dừng** cả loạt. Lỗi được ghi vào danh sách theo số thứ tự ảnh.
5. Người dùng có thể **Dừng** giữa chừng: app làm nốt ảnh hiện tại rồi dừng, các ảnh đã xong vẫn giữ lại, và việc dừng không bị tính là lỗi.
6. Màn kết quả cho biết số ảnh, tổng dung lượng, số ảnh đã lưu (nằm cuối app Ảnh), ảnh CHƯA lưu kèm nút lưu lại, và lỗi kèm ảnh nhỏ. Đóng khi còn ảnh chưa lưu, chưa chia sẻ thì phải xác nhận. Chỉ tính là đã chia sẻ khi hệ thống báo chia sẻ xong (`ShareSheet`), mở bảng chia sẻ rồi huỷ thì không tính.
7. "Xong, chọn loạt ảnh mới" xoá danh sách ảnh; "Đóng" giữ nguyên; "Giữ lại N ảnh chưa xuất để làm tiếp" giữ ảnh lỗi và ảnh chưa làm tới (bấm Dừng, hết dung lượng).
8. Ảnh do app xuất ra được ghi dấu. Chọn lại những ảnh đó thì bước 2 viền cam đúng ô ảnh, cảnh báo và cho bỏ nhanh, tránh chèn hai watermark. Ảnh đã gửi qua Zalo/Facebook mất dấu này nên không nhận ra được.

Tên file xuất: `MISA_WM_<thời điểm>_<số thứ tự 3 chữ số>.<jpg|heic>`.

## 6. Xem trước

- Lưới ảnh: giải mã ảnh thu nhỏ chiều ngang 360 px (lưu cache theo ảnh), sau đó `compose` với watermark hiện tại. Khi đổi mẫu hoặc bố cục, app chỉ ghép lại watermark, không đọc lại ảnh gốc.
- Màn xem lớn: `renderPreview` vẽ ở chiều ngang tối đa 1600 px, đúng tỉ lệ ảnh xuất, và hiển thị kích thước xuất thật.
- Xem trước và xuất thật dùng chung `compose`, nên kết quả xem trước luôn khớp với ảnh xuất.
