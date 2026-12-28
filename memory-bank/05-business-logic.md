# 05 — Luồng nghiệp vụ cốt lõi

## 1. Watermark tự fit chiều ngang

- Chiều ngang watermark = chiều ngang ảnh xuất − 2 × lề (lề tính theo % chiều ngang, mặc định 0%). Chiều cao giữ đúng tỉ lệ.
- Đặt sát đáy (mặc định) hoặc sát đỉnh. Ảnh quá dẹt thì watermark thu theo chiều cao và căn giữa.
- Ảnh dọc dùng **bản dọc** của mẫu nếu có. Độ đậm 10–100%.

## 2. Resize và DPI

- Không đặt chiều ngang thì giữ nguyên kích thước. Có đặt thì chiều cao theo tỉ lệ; mặc định không phóng to ảnh nhỏ.
- Watermark vẽ **sau** khi resize.
- Ô số tuỳ chỉnh chỉ ghi khi gõ xong (rời ô, bấm Xong, rời màn); số sai thì trả về giá trị đang dùng.
- DPI chỉ là siêu dữ liệu (72–1200), ghi vào JFIF và EXIF.

## 3. Siêu dữ liệu ảnh xuất

- Giữ thông tin chụp theo danh sách cho phép, giữ IPTC trừ địa danh.
- **Luôn** xoá GPS. Không giữ MakerNote.
- Orientation = 1. Software = `MISA Watermark` (dấu để nhận ra ảnh của app).

## 4. Xuất hàng loạt (`BatchExporter`)

1. Xuất lại y hệt một loạt đã lưu (cả loạt hoặc một phần) thì hỏi xác nhận, nêu rõ số ảnh sẽ bị trùng.
2. Khởi động `ExportService` để việc xuất chạy tiếp khi rời app. Quyền thông báo được hỏi song song; từ chối thì vẫn xuất. Trong lúc xuất app giữ quyền đọc các ảnh nguồn và không cho CPU ngủ (hẹn 10 phút, gia hạn sau mỗi ảnh), nên vuốt app khỏi Đa nhiệm hay tắt màn hình vẫn xuất tiếp; mở lại app thì vào thẳng màn tiến trình/kết quả của loạt đó.
3. Làm **tuần tự** từng ảnh. Trước mỗi ảnh kiểm tra còn ít nhất 300 MB trống. Ghi nhật ký sau mỗi ảnh.
4. Một ảnh lỗi không dừng cả loạt. Bấm Dừng thì làm nốt ảnh hiện tại; việc dừng không bị tính là lỗi.
5. Màn kết quả: số ảnh, dung lượng, dải ảnh (chạm để mở), ảnh CHƯA lưu kèm nút lưu lại, lỗi kèm ảnh nhỏ và "Giữ lại N ảnh chưa xuất để làm tiếp" (ảnh lỗi + ảnh chưa làm tới khi bấm Dừng hoặc hết dung lượng).
6. Đóng khi còn ảnh chưa lưu, chưa chia sẻ thì phải xác nhận. Chỉ tính là đã chia sẻ khi người dùng chọn app đích.
7. App bị hệ thống đóng giữa chừng: lần mở sau báo loạt trước dừng ở ảnh mấy, bao nhiêu ảnh đã lưu.

## 5. Chọn ảnh

- Tối đa 100 ảnh, lọc trùng. Ảnh do app xuất ra (có dấu) thì hỏi Bỏ / Vẫn thêm để tránh hai lớp watermark.
- Lưới giải mã ảnh 360 px và ghép bằng `compose`, nên xem trước luôn khớp ảnh xuất.
