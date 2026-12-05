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
- **Cập nhật:** `PixelX/YDimension` theo kích thước mới. Orientation đặt về 1, vì pixel đã được xoay đúng chiều.
- **Bật "Xoá vị trí GPS"** (mặc định bật): bỏ toàn bộ GPS và các trường địa danh IPTC (City, SubLocation, ProvinceState, Country).
- **Không giữ:** MakerNote của hãng máy.

## 5. Xuất hàng loạt

Mã nằm ở `BatchExporter`.

1. Tạo mới `tmp/Exports/`.
2. Nếu bật "Tự lưu vào app Ảnh", xin quyền **add-only** một lần cho cả lượt.
3. Xử lý **tuần tự từng ảnh**: đọc file gốc → `WatermarkRenderer.export` trên luồng nền, bọc trong `autoreleasepool` → ghi file → lưu vào Ảnh (lưu nguyên file nên giữ được DPI).
4. Một ảnh lỗi **không dừng** cả loạt. Lỗi được ghi vào danh sách theo số thứ tự ảnh.
5. Người dùng có thể **Dừng** giữa chừng. Các ảnh đã xong vẫn giữ lại.
6. Màn kết quả cho biết số ảnh xuất được, số ảnh đã lưu vào Ảnh, lỗi nếu có, và có nút Chia sẻ / Lưu vào Tệp.

Tên file xuất: `MISA_WM_<thời điểm>_<số thứ tự 3 chữ số>.<jpg|heic>`.

## 6. Xem trước

- Lưới ảnh: giải mã ảnh thu nhỏ chiều ngang 360 px (lưu cache theo ảnh), sau đó `compose` với watermark hiện tại. Khi đổi mẫu hoặc bố cục, app chỉ ghép lại watermark, không đọc lại ảnh gốc.
- Màn xem lớn: `renderPreview` vẽ ở chiều ngang tối đa 1600 px, đúng tỉ lệ ảnh xuất, và hiển thị kích thước xuất thật.
- Xem trước và xuất thật dùng chung `compose`, nên kết quả xem trước luôn khớp với ảnh xuất.
