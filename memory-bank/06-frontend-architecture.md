# 06 — Kiến trúc giao diện

App native SwiftUI chạy trên **iPhone và iPad** (`TARGETED_DEVICE_FAMILY = "1,2"`, từ 2026-12-05). iPhone chỉ màn dọc; iPad xoay được cả 4 chiều (bắt buộc nếu muốn hỗ trợ chia đôi màn hình). Giao diện tiếng Việt và tiếng Anh. Theo ghi nhớ của chủ dự án, mobile phải là **native, không dùng PWA/responsive**.

## Phong cách (từ 2026-12-05, bản "Liquid Glass")

Chủ dự án chê bản đầu "đơn giản như Windows 98" và yêu cầu kiểu Liquid Glass, nền màu nhẹ, dùng logo MISA. Nguyên tắc:

- **Nền**: `AmbientBackground`, gồm các vệt màu loang mờ (xanh dương, xanh ngọc, tím nhạt). Ở chế độ tối là xanh đêm. Đặt sau mọi màn, kể cả Form và List (`.ambientFormBackground()`).
- **Thẻ kính**: `.glassCard()`. Từ iOS 26 dùng `glassEffect(.regular)` (Liquid Glass thật). iOS 17–25 dùng `ultraThinMaterial` cộng viền sáng `GlassEdge`. Hàng trong Form/List dùng `.glassRows()` (nền `regularMaterial`).
- **Ô bên trong thẻ**: `.tile()`, gồm nền `Brand.tileFill` và viền `Brand.hairline`. Không lồng kính trong kính.
- **Nút chính**: `BrandButtonStyle`, hình viên thuốc, nền dải màu băng watermark MISA (`Brand.gradient` xanh lá → xanh dương), vệt sáng nửa trên. Khi chưa bấm được thì nền là kính mờ đặc. Nút "Xuất" dùng `.bottomBar` (iOS 26: `safeAreaBar` có mờ dần ở mép).
- **Logo MISA đầy đủ có khẩu hiệu** "Tin cậy – Tiện ích – Tận tình" ở giữa thanh điều hướng (`App/BrandLogoToolbar.swift`, asset `MISALogoFull`; cao 40 pt trên iPad, 32 pt trên iPhone). Chủ dự án chọn kiểu này (mẫu 1 trong 3 mẫu) ngày 2026-12-06 và chấp nhận khẩu hiệu nhỏ trên iPhone. Quy tắc thương hiệu do chủ dự án chốt: **nền sáng/màu nhẹ thì dùng logo bản light** (chữ đen, S đỏ). Chỉ chế độ tối mới dùng logo bản dark (chữ trắng toàn bộ).
- **Bước 1-2-3** trên màn chính: `StepHeader`, vòng số có nền dải màu thương hiệu.
- **Icon app**: nền trắng → xanh rất nhạt, logo MISA **đủ khẩu hiệu** ở giữa (rộng 80% icon, chủ dự án yêu cầu 2026-12-06), băng xanh lá → xanh dương ở đáy (gợi băng watermark). Có bản tối riêng. Dựng bằng `Tools/make-brand-assets.swift`.

## Cỡ chữ theo máy (Dynamic Type)

- Mọi chữ dùng kiểu chữ hệ thống (`.body`, `.headline`, `.footnote`…), nên tự to/nhỏ theo Cài đặt › Màn hình & Độ sáng › Cỡ chữ và cỡ chữ Trợ năng.
- Kích thước có gắn với chữ dùng `@ScaledMetric`: vòng số bước, bề ngang thẻ mẫu, ô icon, vòng tiến trình, huy hiệu kết quả, ảnh thu nhỏ trong danh sách mẫu.
- Đã thử ở mức `accessibility-large` trên Simulator: chữ to, không tràn. Tên mẫu xuống tối đa 2 dòng.

- Ở cỡ chữ Trợ năng, thanh trên của hệ thống cắt cụt tiêu đề, nên hai tab chính chuyển tiêu đề vào nội dung (`titleInContent`) để chữ xuống dòng được.

## Đa ngôn ngữ (từ 2026-12-28)

- Tiếng Việt (gốc, cũng là ngôn ngữ dự phòng cho máy dùng tiếng khác) và tiếng Anh. Bảng dịch: `Resources/Localizable.xcstrings`; câu xin quyền: `Resources/InfoPlist.xcstrings`.
- Khoá dịch **chính là câu tiếng Việt trong code**. Sửa câu tiếng Việt thì phải sửa khoá trong bảng dịch, nếu không bản tiếng Anh sẽ hiện lại tiếng Việt.
- `Text("…")`, `Button("…")`, `Label("…")` tự dịch. Chuỗi kiểu `String` phải bọc `String(localized: "…")`. `Text(verbatim:)` chỉ dùng cho số và dữ liệu người dùng.
- Câu trong `WatermarkCore` được tra ở bảng dịch của app và đánh dấu `manual` (Xcode không tự nhặt được). `swift test`/`wmcli` không có bảng dịch nên hiện tiếng Việt.
- Câu có số đếm dùng biến thể số ít/số nhiều cho tiếng Anh.
- Ngôn ngữ theo máy; đổi riêng cho app ở Cài đặt › MISA Watermark › Ngôn ngữ (hàng "Ngôn ngữ" trong Thiết lập xuất mở thẳng tới đó). iOS chỉ hiện mục này khi máy có từ 2 ngôn ngữ trở lên.

## Điều hướng

`TabView` có 2 tab:

1. **Chèn watermark** (`ComposeView`), là màn chính:
   - Các khối được đánh số bước 1-2-3, mỗi khối là một thẻ kính.
   - Khối **1. Chọn watermark**: cuộn ngang các thẻ mẫu, chạm để chọn (viền dải màu + dấu ✓). Ô cuối là "Thêm mẫu", mở `AddWatermarkView` ngay tại đây.
   - Khối **2. Chọn ảnh**: khi chưa có ảnh thì hiện ô lớn "Chạm để chọn ảnh". Khi đã có ảnh thì hiện lưới xem trước 3 cột. Chạm vào ảnh để mở `PhotoPreviewView` (vuốt qua lại giữa các ảnh, chụm để phóng to, nút thùng rác), chạm dấu ✕ ở góc ô để bỏ ảnh. Có nút "Bỏ hết" và nút `+` trên thanh công cụ để thêm ảnh.
   - Khối **3. Thiết lập xuất**: dòng tóm tắt, chạm để mở `ExportSettingsView`.
   - Nút nổi ở đáy **"Xuất N ảnh"**, mở sheet `ExportProgressView`.
2. **Mẫu watermark** (`WatermarkLibraryView`):
   - Danh sách mẫu. Vuốt để xoá mẫu tự thêm (mẫu có sẵn bị khoá). Nút `+` mở `AddWatermarkView`.
   - Chạm vào mẫu để mở `WatermarkEditorView`: dùng mẫu, xem trước trên ảnh mẫu ngang và dọc, đổi tên, thay ảnh, thêm/bỏ bản dọc, đổi vị trí/độ đậm/lề, xoá mẫu (có hộp xác nhận).

## Màn hình lớn (iPad, hoặc iPhone ở size class regular)

- Dùng chung một bộ màn với iPhone, không có màn riêng cho iPad. Màn chính co lại bằng `.readableWidth()`, bề ngang nội dung tối đa `Layout.readableWidth = 900` và căn giữa. Nút "Xuất N ảnh" và màn kết quả tối đa `Layout.actionWidth = 560`.
- Lưới ảnh dùng ô tối thiểu 170 pt khi `horizontalSizeClass == .regular` (iPhone là 96 pt).
- Trên iPad, thanh trên chỉ hiện logo MISA và tiêu đề lớn của hệ thống bị ẩn. Vì vậy hai tab chính đặt tiêu đề trong nội dung (thẳng hàng với thẻ) khi size class regular, còn thanh điều hướng để `.inline`. Danh sách mẫu cũng giới hạn rộng 900 pt.
- Màn sửa mẫu: phần xem trước tối đa 640 pt, ảnh mẫu dọc rộng 160 pt (iPhone là 90 pt).
- Form và List dùng kiểu inset của hệ thống trên nền màu loang, iPad tự thêm lề.

## Thành phần dùng chung (`Views/Components.swift`, `App/Brand.swift`)

- `Brand`: màu nhấn `#245FDF` (MDS brand-600), xanh lá `#0B9F6E`, xanh giữa `#1E7FD6`, `gradient`/`diagonalGradient`, `tileFill`, `hairline`, `shadow` (đổi theo sáng/tối).
- Thành phần: `AmbientBackground`, `BrandButtonStyle`, `StepHeader`, `BrandLogoToolbar`, `GlassRowBackground`.
- Các modifier: `.glassCard()`, `.tile()`, `.ambientFormBackground()`, `.glassRows()`, `.bottomBar {}`, `.readableWidth()`, `.inlineNavigationTitle()`, `.numberKeyboard()`. App chỉ chạy iOS nên dùng thẳng UIKit (`UIColor`).
- `CheckerboardView` và `WatermarkThumbnail`: hiển thị watermark trên nền ô caro để thấy phần trong suốt.
- `WatermarkImagePickerButton`: menu "Chọn từ app Ảnh / app Tệp", trả về `Data` của file gốc.
- `SampleImages`: ảnh mẫu ngang 1200×800 và dọc 800×1200 vẽ bằng code, dùng để xem trước bố cục.

## Trạng thái

- Các `@Observable` dùng chung được đưa vào `environment` từ `MISAWatermarkApp`: `WatermarkLibrary`, `ExportSettingsStore`.
- `PhotoSession` và `BatchExporter` là `@State` riêng của `ComposeView`.
- Mọi thông báo lỗi hiển thị bằng `alert`, nội dung lấy từ `errorDescription`.
