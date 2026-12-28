# 10 — Lịch sử phát triển

Lịch sử bản iOS nằm ở nhánh `main`.

### 1. Bản Android đầu tiên (2026-12-28)

**Yêu cầu của chủ dự án:** làm app cho cả Android, trên nhánh riêng; nhánh `main` chỉ dành cho iPhone/iPad. Đồng ý cài công cụ (~3 GB), app native Kotlin/Compose, thử trên máy ảo, tạo APK.

**Đã làm:** lõi `:core` viết lại theo đúng quy tắc của bản iOS, app Compose đủ các màn, giữ phong cách và logo đã duyệt.

### 2. Audit vòng 1 và sửa (2026-12-28)

**Yêu cầu của chủ dự án:** mỗi bản làm xong thì Fable 5.2 audit, tối đa 3 vòng, tranh luận xây dựng, phát hiện phải có bằng chứng và đề xuất.

Đã sửa cả 5 mục: xuất chạy nền (AND-01), chốt chặn bộ nhớ (AND-02), cảnh báo ảnh đã có watermark (AND-03; dùng dấu EXIF thay cho tên file vì hộp chọn ảnh có thể không trả tên thật), dải ảnh ở màn kết quả và chỉ tính chia sẻ khi chọn app (AND-04), chữ và TalkBack (AND-05).

### 3. Tiếng Việt và tiếng Anh (2026-12-28)

Theo yêu cầu của chủ dự án: tách toàn bộ câu chữ ra bảng dịch, chọn được ngôn ngữ riêng cho app, cỡ chữ theo máy.

### 4. Audit vòng 2 và 3 (2026-12-28)

**Vòng 2 (6 phát hiện, đồng ý cả 6):** trả bộ nhớ ngay sau ảnh lớn (AND-06), vuốt app khỏi Đa nhiệm vẫn xuất tiếp và mở lại thấy đúng loạt (AND-07), không ngủ khi tắt màn hình (AND-08), tên tab tiếng Anh (AND-09), bố cục xoay ngang (AND-10), dọn thông báo "đã xong" (AND-11). Mang từ bản iOS sang: làm tiếp ảnh chưa xuất sau khi Dừng, cảnh báo trùng cả khi mới lưu một phần, ô số chỉ ghi khi gõ xong. Tự phát hiện thêm: thông báo đổi ngôn ngữ khi chạy nền (bẫy 10); trước Android 12 phím Quay lại ở màn chính làm mất ảnh đang chọn.

**Vòng 3 (vòng cuối): không còn mục Nặng hay Vừa, không có gì phải sửa trước khi phát hành.** Ảnh 200 MP: bộ nhớ đỉnh 1.539 MB, xong về 145 MB. Loạt 26 ảnh bị gỡ task giữa chừng vẫn đủ 26/26. Đã làm góp ý gia hạn wake lock theo từng ảnh. Chưa làm (chấp nhận được): sau khi vuốt app rồi mở lại, danh sách ảnh đã mất nên người dùng tự chọn lại ảnh lỗi.

**Cần làm trước khi phát hành:** khoá ký chính thức của MISA; xác nhận `applicationId`; thử máy thật: Android 10–12 (hộp chọn ảnh, phím Quay lại), máy 4–6 GB RAM với ảnh 48–108 MP, tắt màn hình giữa lúc xuất, hết dung lượng, TalkBack, ảnh HEIC/Ultra HDR.

**Why:** Yêu cầu trực tiếp của chủ dự án.

### 5. Bộ cài thử và bàn giao phát hành (2026-12-28)

- Chủ dự án nhận APK để thử trên điện thoại của mình và phản hồi tốt.
- Đưa bộ cài lên [GitHub Releases](https://github.com/tuannhh/MISA-watermark-iphone/releases/tag/android-v1.0-ban-thu), không đưa vào lịch sử git.
- Chủ dự án báo đã nhờ được bên dự án mobile kiểm tra và phát hành. Viết `12-release-handover.md`.
- Theo yêu cầu của chủ dự án, repo GitHub chuyển sang **công khai**.

**Why:** Bên phát hành là đội khác, cần một chỗ ghi rõ việc bắt buộc và những ca chưa kiểm trên máy thật.
