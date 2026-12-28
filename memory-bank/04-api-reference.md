# 04 — Giao diện module

Dự án **không có API mạng**.

## `:core` — `WatermarkRenderer`

| Hàm | Mô tả |
|---|---|
| `export(data, watermark, options, output, availableMemory)` | Đường xuất thật: giải mã, resize, ghép, ghi JPEG kèm siêu dữ liệu ra file. Ảnh cần nhiều bộ nhớ hơn mức trống thì ném `NotEnoughMemory` trước khi giải mã |
| `renderPreview(data, watermark, options, maxDisplayWidth): Preview` | Ảnh xem lớn, kích thước xuất thật, `watermarkScale` |
| `decodeThumbnail(data, maxWidth)` | Ảnh nhỏ cho lưới |
| `compose(base, canvasSize, watermark)` | **Hàm vẽ watermark duy nhất** |
| `loadWatermark(data)`, `encodePng(bitmap)` | Kiểm tra và chuẩn hoá ảnh watermark |
| `isOwnOutput(stream)` | Ảnh do chính app xuất ra |

- `WatermarkGeometry`: `outputSize`, khung watermark. Thuần toán học.
- `RenderException`: chỉ mang **loại lỗi**. Câu hiển thị nằm ở `data/UserMessage.kt` của app.

## `:app`

| Lớp | Trách nhiệm |
|---|---|
| `AppViewModel` | Nối kho mẫu, ảnh, thiết lập, việc xuất; giữ câu thông báo đang chờ |
| `BatchExporter` | `start`, `cancel`, `saveRemaining`, `markShared`, `takeInterrupted`, `cleanUp`; trạng thái `ExportState` |
| `ExportService` | Foreground service `dataSync`: giữ app sống khi xuất, thông báo tiến độ, nút Dừng |
| `ShareReceiver` | Nhận tín hiệu người dùng đã chọn app trong bảng chia sẻ |
| `WatermarkLibrary`, `ExportSettingsStore`, `PhotoSession` | Mẫu, thiết lập, danh sách ảnh |
