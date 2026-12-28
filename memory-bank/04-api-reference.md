# 04 — Giao diện module

Dự án **không có API mạng**. Tệp này ghi giao diện public của lõi `WatermarkCore` và các service của app.

## WatermarkCore (`Packages/WatermarkCore/Sources/WatermarkCore/`)

### `WatermarkRenderer`
| Hàm | Mô tả |
|---|---|
| `export(sourceData:watermark:options:) throws -> Data` | Xử lý trọn một ảnh: giải mã (xoay EXIF) → resize → ghép watermark → mã hoá JPEG/HEIC kèm siêu dữ liệu. **Đường xuất thật.** |
| `renderPreview(sourceData:watermark:options:maxDisplayWidth:) throws -> Preview` | Ảnh kết quả để xem lớn. Vẽ ở chiều ngang ≤ `maxDisplayWidth`, kèm kích thước xuất thật và `watermarkScale` (watermark bị phóng to mấy lần khi xuất) |
| `isOwnOutput(_:) -> Bool` | Ảnh do chính app xuất ra (dấu `MISA Watermark` ở TIFF Software) |
| `decodeThumbnail(sourceData:maxWidth:) throws -> CGImage` | Ảnh nhỏ đã xoay đúng chiều, cho lưới xem trước |
| `compose(base:canvas:watermark:) throws -> CGImage` | **Hàm vẽ watermark duy nhất**, dùng chung cho xem trước và xuất |
| `makeSource`, `orientedSize(of:)`, `decodeOriented(_:maxPixelSize:)` | Hàm cấp thấp: đọc ảnh, kích thước sau xoay, giải mã |
| `maxSourceMegapixels = 200` | Ảnh gốc vượt ngưỡng này bị từ chối |

### `WatermarkGeometry` (thuần toán học)
- `outputSize(source:options:) -> PixelSize`
- `watermarkRect(canvas:watermark:layout:) -> CGRect` (gốc toạ độ góc **dưới**-trái)

### Kiểu dữ liệu
- `ExportOptions`: `targetWidth?` (200–12000), `allowUpscale`, `dpi` (72–1200), `format` (`.jpeg`/`.heic`), `quality` (0.5–1, mặc định 1.0 = 100%), `stripLocation`. Dùng `.default` và `validated()`.
- `WatermarkLayout`: `position`, `opacity`, `marginPercent`, kèm `clampedOpacity`/`clampedMarginPercent`.
- `WatermarkSpec`: `landscape`, `portrait?`, `layout`, kèm `image(forCanvas:)` (ảnh dọc dùng bản dọc nếu có).
- `WatermarkImageLoader.load(data:)` (mỗi cạnh tối đa 10000 px), `pngData(_:)`.
- `RenderError`: thông báo lỗi qua `errorDescription`, tra ở bảng dịch của app.

## Service của app (`MISAWatermark/Services/`)

| Lớp | Trách nhiệm chính |
|---|---|
| `WatermarkLibrary` | `templates`, `selectedID`, `addTemplate`, `update` (tên + bố cục), `replaceLandscape`, `setPortrait(of:data:)` (nil = xoá), `delete`, `spec(for:)`, `image(named:)` (có cache) |
| `ExportSettingsStore` | `options`, `saveToPhotos`, `summary` |
| `PhotoSession` | `items` (PhotosPickerItem), `previews`, `failedKeys`, `markedItems` (ảnh đã có watermark), `keepOnly`, `removeMarked`, `refresh(spec:)` |
| `BatchExporter` | `start(items:spec:options:saveToPhotos:)`, `cancel()`, `saveRemaining() -> Bool`, `markShared()`, `cleanUpIfSafe()`, các trạng thái `phase` (có `.stopping`), `completed/total/outputs/failures/savedCount/unsavedCount/totalBytes/isSaving/shared` |
| `PhotoSaver` | `requestAddAccess()`, `save(fileURL:)` |

## wmcli (chỉ chạy trên macOS)

```bash
cd Packages/WatermarkCore
swift run wmcli -w ../../MISAWatermark/Resources/misa-agentic-ai.png --width 2048 --dpi 300 -o /tmp/out anh1.jpg anh2.heic
```

Các tuỳ chọn: `-p <bản dọc>`, `--upscale`, `--format jpeg|heic`, `--quality`, `--top`, `--margin %`, `--opacity`, `--keep-gps`.
