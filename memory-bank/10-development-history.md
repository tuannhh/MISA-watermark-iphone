# 10 — Lịch sử phát triển

---

### 1. Đánh giá khả thi (2026-12-05)

**Vấn đề/yêu cầu:** Đội PR phải chèn watermark trên Canva từng tấm một. Canva không tối ưu cho mobile, phải online, dễ sai. Chủ dự án muốn có app iPhone tên "MISA Watermark".

**Đã làm:** Đánh giá: khả thi cao với framework có sẵn của iOS. Chỉ ra ba điểm cần chốt: DPI chỉ là siêu dữ liệu; watermark phủ ngang trông nhỏ trên ảnh dọc (nên có bản dọc); ảnh lớn phải xử lý tuần tự. Trao đổi các phương án phát hành.

**Quyết định của chủ dự án:** Tài khoản Apple Developer là **tổ chức MISA**. Watermark mặc định là băng "Agentic AI" 2000×300. Memory-bank viết theo `misa-backend-standard`.

---

### 2. Phiên bản đầu tiên 1.0 (2026-12-05)

**Đã làm:**
- `Packages/WatermarkCore`: lõi xử lý ảnh (giải mã đúng chiều EXIF, resize, fit watermark theo chiều ngang, độ đậm, lề, bản dọc, DPI, giữ EXIF/xoá GPS, JPEG/HEIC). Có 21 test Swift Testing và công cụ `wmcli`.
- App SwiftUI iOS 17: 2 tab (Chèn watermark, Mẫu watermark), các màn thiết lập xuất, xem trước lớn, tiến trình/kết quả xuất, thêm/sửa mẫu.
- Kho mẫu offline (`templates.json` + PNG), thiết lập lưu bằng UserDefaults.
- Icon app vẽ bằng `Tools/make-app-icon.swift` (đã thay bằng `Tools/make-brand-assets.swift` ở mục 5).

**Kiểm chứng:**
- `swift test`: 21/21 đạt.
- `wmcli` với 3 ảnh thật 2689×4100: resize 2048 px, 300 DPI, khoảng 150–200 ms mỗi ảnh trên Mac.
- Build Simulator thành công, không có cảnh báo từ mã app.
- Chạy trên Simulator iPhone 17 (iOS 27.2): chọn 4 ảnh (ngang, dọc, HEIC), lưới xem trước đúng, xuất 4/4 ảnh, lưu 4 ảnh vào app Ảnh. File xuất giữ đúng kích thước/chiều xoay, bản trong DCIM giữ DPI.

**Chưa kiểm chứng:** chạy trên iPhone thật (bộ nhớ với ảnh 48 MP, tốc độ), TestFlight, luồng thêm mẫu từ app Tệp/Ảnh (mới build được, chưa thao tác hết trên Simulator).

**Tài liệu đã cập nhật kèm theo:** toàn bộ memory-bank (khởi tạo).

**Why:** Yêu cầu trực tiếp của chủ dự án.

---

### 3. Cập nhật thiết lập project theo Xcode 27.2 (2026-12-05)

**Vấn đề/yêu cầu:** Xcode 27.2 báo "Update to recommended settings", vì file project lúc tạo ghi mốc Xcode 16.0 (`LastUpgradeCheck = 1600`).

**Đã làm:** Chủ dự án bấm Perform Changes trong Xcode. Xcode thêm các cờ `CLANG_WARN_*` / `GCC_WARN_*` và `STRING_CATALOG_GENERATE_SYMBOLS = YES`, đặt `LastUpgradeCheck = 2720`. Em đồng bộ thêm `LastSwiftUpdateCheck = 2720`. Mã app không đổi.

**Kiểm chứng:** clean build thành công (iOS Simulator SDK 27.2, không có lỗi/cảnh báo); `swift test` đạt 21/21; app mở bình thường trên Simulator iPhone 17.

**Tài liệu đã cập nhật kèm theo:** `07-deployment-infrastructure.md` (mục phân biệt phiên bản Xcode và iOS tối thiểu).

**Why:** Gợi ý chuẩn của Xcode khi mở project ghi mốc phiên bản cũ. Các cờ mới chỉ thêm cảnh báo cho C/Objective-C, không ảnh hưởng mã Swift.

---

### 4. Hỗ trợ iPad (2026-12-05)

**Vấn đề/yêu cầu:** Chủ dự án không có iPhone để thử, chỉ có iPad. Muốn app chạy native trên iPad luôn, vì làm không khó ("không nhiều người dùng iPad nhưng làm luôn cũng được").

**Đã làm:**
- Project: `TARGETED_DEVICE_FAMILY = "1,2"`; thêm `INFOPLIST_KEY_UISupportedInterfaceOrientations_iPad` với đủ 4 chiều. iPhone giữ chỉ màn dọc.
- Giao diện: thêm `Layout` và `.readableWidth()` trong `App/Brand.swift`. Áp vào màn chính, nút Xuất, màn kết quả. Lưới ảnh và xem trước mẫu to hơn khi size class regular.
- Không có màn riêng cho iPad. Dùng chung code với iPhone.

**Kiểm chứng:** build Simulator thành công (Info.plist có `UIDeviceFamily = [1, 2]`); trên iPhone 17 giao diện không đổi. Đã thử trên Simulator iPad Air 11-inch (M4), iOS 27.2:
- Màn dọc hiển thị đúng; lưới 4 ảnh ra 4 cột lớn.
- Xoay ngang: nội dung nằm giữa, rộng tối đa 900 pt; nút xuất tối đa 560 pt.
- Xuất được 4/4 ảnh và lưu cả 4 ảnh vào app Ảnh.
- Nút "Chia sẻ / Lưu vào Tệp" mở bảng chia sẻ dạng cửa sổ nổi gắn vào nút, app không bị treo.

**Chưa thử trên iPad thật.**

**Tài liệu đã cập nhật kèm theo:** `06-frontend-architecture.md`, `07-deployment-infrastructure.md`.

**Why:** Yêu cầu trực tiếp của chủ dự án.

### 5. Giao diện Liquid Glass + logo MISA (2026-12-05)

**Vấn đề/yêu cầu:** Chủ dự án thấy giao diện "đơn giản quá, như Windows 98". Muốn kiểu Liquid Glass, hoặc ít nhất nền màu nhẹ tinh tế. Icon app phải dùng logo MISA. Chủ dự án gửi logo MISA bản light và dark, kèm quy tắc: nền màu nhẹ thì dùng logo light. Có hỏi thêm: cỡ chữ app có theo cỡ chữ cài đặt trên máy không.

**Đã làm:**
- `App/Brand.swift` viết lại thành bộ thành phần giao diện: nền màu loang, thẻ kính (iOS 26+ dùng `glassEffect` thật, máy cũ dùng material), nút dải màu thương hiệu, vòng số bước, logo trên thanh điều hướng. Chi tiết ở `06-frontend-architecture.md`.
- Màn chính chia thành 3 bước dạng thẻ kính. Thêm ô "Thêm mẫu" ngay trong bước 1. Nút Xuất nổi ở đáy.
- Màn kết quả có vòng tiến trình dải màu và huy hiệu thành công. Form/List (Thiết lập xuất, Sửa mẫu, Thêm mẫu, Danh sách mẫu) đặt trên nền màu với hàng kính.
- `Tools/make-brand-assets.swift` (thay `make-app-icon.swift`) lấy logo chính thức trong `Tools/misa-logo-source.png` (light) và `Tools/misa-logo-source-dark.png` (dark), cắt bỏ dòng khẩu hiệu, xuất asset `MISALogo` (sáng/tối) và icon app sáng/tối.
- Dynamic Type: mọi chữ dùng kiểu chữ hệ thống. Kích thước gắn với chữ dùng `@ScaledMetric`.

**Lỗi gặp và cách sửa:**
- Nút Xuất lúc chưa bấm được bị trong suốt, chữ phía sau lộ qua. Đổi sang kính mờ đặc (`thickMaterial`) và thêm `safeAreaBar` (iOS 26).
- Ở cỡ chữ lớn, số bước tràn khỏi vòng tròn cố định 30 pt. Đổi sang `@ScaledMetric`.
- Trên iPad, tiêu đề lớn bị ẩn khi có logo ở giữa thanh trên. Đưa tiêu đề vào nội dung khi size class regular.
- Tiêu đề trong phần đầu List bị hệ thống tô xám. Ép màu bằng `Color(uiColor: .label)`.

**Kiểm chứng (Simulator iOS 27.2):**
- iPhone 17: chế độ sáng và tối, chọn 4 ảnh, xuất 4/4, màn kết quả, tab mẫu, màn sửa mẫu, cỡ chữ `accessibility-large`, icon trên màn hình chính.
- iPad Air 11-inch (M4) xoay ngang: màn chính và tab mẫu.
- Chưa thử trên máy thật. Chưa thử trên iOS 17–25, nơi giao diện dùng đường dự phòng material thay cho `glassEffect`.

**Why:** Yêu cầu trực tiếp của chủ dự án; giao diện đẹp giúp đội PR chịu dùng thay Canva.

### 6. Đưa lên GitHub + cài thử lên iPad thật (2026-12-05)

- Commit đầu `fa974c6`, push lên repo **riêng tư** https://github.com/tuannhh/MISA-watermark-iphone (remote `origin`, nhánh `main`).
- Chủ dự án cắm iPad gen 10 (iPadOS 18.7.8) và bật Chế độ nhà phát triển. Đã thêm tài khoản team MISA JSC vào Xcode, nhưng tài khoản này thiếu quyền Certificates, Identifiers & Profiles nên chưa ký được bằng team MISA (chi tiết và cách gỡ ở `07-deployment-infrastructure.md`). Đang chờ Admin MISA cấp quyền.
- Tạm thời ký bằng Personal Team với bundle ID tạm riêng (truyền qua dòng lệnh, không sửa project). Build và cài lên iPad thành công. App chỉ mở được sau khi người dùng bấm Tin cậy chứng chỉ trên iPad.

**Why:** Chủ dự án không có iPhone, cần thử trên máy thật trong lúc chờ quyền team MISA.


### 7. Chốt logo đầu trang + chất lượng xuất 100% (2026-12-06)

- Chủ dự án xem 3 mẫu đặt logo MISA có khẩu hiệu và chọn **mẫu 1**: logo đầy đủ ở giữa thanh điều hướng. Đã bỏ hai mẫu còn lại (thẻ thương hiệu, logo lớn căn giữa) và tham số `-brandHeaderStyle`. Code ở `App/BrandLogoToolbar.swift`. Asset `MISALogo` (chỉ chữ) đã xoá; chữ MISA vẫn được cắt riêng trong `Tools/make-brand-assets.swift` để làm icon app.
- Chất lượng xuất mặc định đổi từ 90% lên **100%** (`ExportOptions.default`; giá trị hỏng cũng rơi về 1.0). Bản đã cài từ trước (lưu 90%) được nâng lên 100% **một lần** khi mở app (cờ `export.migratedQuality100`); sau đó người dùng tự hạ thì app tôn trọng.
- Watermark "MISA – Agentic AI" (`Resources/misa-agentic-ai.png`) đóng sẵn trong app: cài mới là có và được chọn ngay. Đã kiểm chứng bằng cách gỡ rồi cài lại trên Simulator.
- Vẽ 3 mẫu icon app mới không dùng logo MISA (dải băng trên ảnh, giọt nước + dấu tích, chồng ảnh + chữ W), để ở `build/logo-concepts/` (không vào git). Chủ dự án quyết **giữ icon MISA**, nhưng icon phải có đủ khẩu hiệu: icon giờ dùng logo đầy đủ, rộng 80%, khẩu hiệu vẫn đọc được trên màn hình chính iPhone.

**Why:** Chủ dự án muốn logo có đủ khẩu hiệu "Tin cậy – Tiện ích – Tận tình", ảnh xuất nét nhất, và watermark có sẵn ngay lần tải đầu.

### 8. Sửa theo audit + tiếng Anh (2026-12-28)

**Yêu cầu của chủ dự án:** mỗi bản làm xong thì Fable 5.2 audit, tối đa 3 vòng, tranh luận theo hướng xây dựng, phát hiện phải có bằng chứng và đề xuất. Thêm đa ngôn ngữ (tiếng Việt, tiếng Anh), cỡ chữ theo thiết bị. Làm bản Android ở nhánh riêng `android`, nhánh này chỉ dành cho iPhone/iPad.

**Audit vòng 1 (12 mục) và cách xử lý:** hỏi quyền trước khi xuất và báo rõ ảnh chưa lưu; ghi chú watermark kém nét; giữ màn hình sáng khi xuất; dọn file tạm và kiểm tra dung lượng; VoiceOver cho lưới ảnh; nút "Xong, chọn loạt ảnh mới" và cảnh báo xuất trùng; trạng thái "Đang dừng…"; nút Xong cho bàn phím số; ảnh lưu nằm cuối app Ảnh (`creationDate` là lúc xuất, ngày chụp vẫn trong EXIF); danh sách lỗi có ảnh nhỏ và xuất lại; ghi nhận bộ nhớ và HDR; xem trước vuốt và phóng to được.

**Thêm:** bảng dịch tiếng Anh (mục "Đa ngôn ngữ" ở `06`); ảnh do app xuất có dấu riêng để cảnh báo khi chọn lại; nhãn "Thêm mẫu" bị chìm vào nền kính trên iOS 18, đổi sang màu nhấn; tiêu đề không còn bị cắt ở cỡ chữ Trợ năng.

**Audit vòng 2 (12 mục cũ đạt, 8 phát hiện mới, đồng ý cả 8):** mở bảng chia sẻ rồi huỷ không còn bị tính là đã chia sẻ; ô số tuỳ chỉnh chỉ ghi khi gõ xong; làm tiếp được sau khi Dừng; số thứ tự ở màn xem lớn đọc được; đánh dấu đúng ô ảnh đã có watermark; hàng Ngôn ngữ có biểu tượng; tiêu đề bước xếp dọc và nút Xuất chặn cỡ chữ ở cỡ Trợ năng; hộp quyền báo trước là app sẽ mở lại.

**Audit vòng 3 (vòng cuối): cả 8 mục đạt, không có mục nào phải sửa trước khi commit.** Đã làm thêm góp ý nhỏ: số sai trong ô "Số pixel" được trả về cả khi đang chọn "Giữ nguyên" (sửa theo suy luận từ mã, chưa chạy riêng ca này); ẩn mục "Lưu hình ảnh" trong bảng chia sẻ khi ảnh đã nằm trong app Ảnh, tránh bản trùng; tên tab tiếng Anh đổi thành "Watermark photos". Giữ nguyên: "Sao chép" vẫn tính là đã chia sẻ.

**Chưa kiểm được qua cả ba vòng, cần thử trước khi phát hành:** iPad (bảng chia sẻ dạng popover, bố cục rộng) với bản này; iOS 26 trở lên (`glassEffect`, `safeAreaBar`); máy thật với ảnh 48 MP, khoá màn hình khi đang xuất, ảnh iCloud khi mất mạng, hết dung lượng; VoiceOver thật; hộp xin quyền lần đầu của hệ thống.

**Why:** Yêu cầu trực tiếp của chủ dự án.

### 9. Bàn giao phát hành (2026-12-28)

Chủ dự án báo đã nhờ được bên dự án mobile kiểm tra và phát hành. Viết `12-release-handover.md`: việc bắt buộc trước khi phát hành (ký, bundle ID, khai báo quyền riêng tư của Apple) và những ca chưa kiểm trên máy thật.

Theo yêu cầu của chủ dự án: thêm `Resources/PrivacyInfo.xcprivacy` (không thu thập dữ liệu, không theo dõi; `UserDefaults` lý do CA92.1, dung lượng trống lý do E174.1) và chuyển repo GitHub sang **công khai**. Đã bỏ mã thiết bị iPad khỏi tài liệu.

**Why:** Bên phát hành là đội khác, cần một chỗ ghi rõ những gì còn thiếu; Apple từ chối bản tải lên nếu thiếu khai báo.
