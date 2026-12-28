# 01 — Tổng quan dự án

## Bài toán

Đội PR của MISA chụp hoặc nhận ảnh sự kiện xong phải chèn watermark (băng nhận diện của chiến dịch) trước khi phát hành. Trước đây cách làm là đẩy ảnh lên **Canva** rồi chèn **từng tấm một**. Cách này có ba vấn đề:

- Canva không tối ưu giao diện cho điện thoại.
- Phải làm online.
- Thao tác thủ công từng ảnh nên dễ lỗi: lệch vị trí, sai kích thước, sót ảnh.

## Giải pháp

**MISA Watermark** là app iPhone native chạy **hoàn toàn offline**:

1. Thiết lập và lưu nhiều **mẫu watermark** trên máy, chọn một mẫu đang dùng.
2. Chọn **1 hoặc nhiều ảnh** (tối đa 100 ảnh mỗi lượt) từ app Ảnh.
3. Khi xuất, watermark **tự co giãn bằng đúng chiều ngang của từng ảnh**, bất kể ảnh to nhỏ hay ngang dọc.
4. Tuỳ chọn **resize** về chiều ngang mong muốn và ghi **DPI** mong muốn vào file.
5. Ảnh xuất được lưu vào app Ảnh và/hoặc chia sẻ hoặc lưu vào app Tệp. Phân phối tiếp qua đâu là việc của người dùng.

## Người dùng

Nhân viên PR/truyền thông MISA, chủ yếu là người không có nền tảng kỹ thuật. Nhánh này (`main`) là bản iPhone/iPad; bản Android nằm ở nhánh `android`. Giao diện tiếng Việt và tiếng Anh, theo phong cách native.

## Phạm vi đã chốt (theo yêu cầu chủ dự án, 2026-12-05)

- Tên app: **MISA Watermark**.
- Chạy 100% offline trên iPhone, không có máy chủ, không thu thập dữ liệu.
- Tài khoản Apple Developer là **tài khoản tổ chức MISA**. Email của tài khoản developer khác email công việc nhưng không ảnh hưởng.
- Watermark mặc định là băng "MISA – Tập đoàn MISA tiên phong xây dựng Agentic AI", PNG 2000×300 nền trong suốt. File nằm ở `MISAWatermark/Resources/misa-agentic-ai.png`.

## Môi trường

| Môi trường | Mô tả |
|---|---|
| Phát triển | Mac có Xcode 27.2, iOS Simulator (iPhone 17, iOS 27.2). Lõi xử lý ảnh còn chạy được trên macOS qua `swift test` / `wmcli` |
| Thử nghiệm nội bộ | Dự kiến qua TestFlight (chưa thực hiện) |
| Sản xuất | Dự kiến App Store (công khai hoặc unlisted) hoặc Custom App qua tài khoản MISA (chưa quyết) |
