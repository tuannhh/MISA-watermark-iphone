package vn.com.misa.watermark.core

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Watermark đã giải mã, sẵn sàng để vẽ. `portrait` là bản riêng cho ảnh dọc (tuỳ chọn). */
class WatermarkSpec(
    val landscape: Bitmap,
    val portrait: Bitmap? = null,
    val layout: WatermarkLayout = WatermarkLayout(),
) {
    /** Ảnh dọc (cao > ngang) dùng bản dọc nếu có; còn lại dùng bản ngang. */
    fun imageFor(canvas: PixelSize): Bitmap =
        if (canvas.height > canvas.width && portrait != null) portrait else landscape

    /** Trả bộ nhớ ngay khi không dùng nữa. */
    fun recycle() {
        landscape.recycle()
        portrait?.recycle()
    }
}

/** @property watermarkScale watermark bị phóng to bao nhiêu lần khi xuất; trên 1 là kém nét hơn bản gốc. */
class Preview(val image: Bitmap, val exportSize: PixelSize, val watermarkScale: Double)

/**
 * Bộ xử lý ảnh. Mọi đường đi (xem trước + xuất thật) đều vẽ watermark qua [compose]
 * để kết quả xem trước luôn khớp ảnh xuất.
 */
object WatermarkRenderer {
    /** Ảnh gốc lớn hơn ngưỡng này bị từ chối để không làm app hết bộ nhớ. */
    const val MAX_SOURCE_MEGAPIXELS = 200
    const val MAX_WATERMARK_DIMENSION = 10_000
    /** Đo thật: 4 byte/pixel cho ảnh + khoảng 3 byte/pixel lúc nén JPEG (ảnh 108 và 200 MP). */
    private const val BYTES_PER_PIXEL = 7L

    /** Ảnh này do chính app xuất ra (đã có watermark). */
    fun isOwnOutput(stream: InputStream): Boolean = ImageMetadata.isOwnOutput(stream)

    private val SRGB: ColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
    /** Không gian màu giữ nguyên khi xuất; còn lại (HDR, xám…) quy về sRGB. */
    private val KEPT_SPACES = setOf(
        SRGB, ColorSpace.get(ColorSpace.Named.DISPLAY_P3), ColorSpace.get(ColorSpace.Named.ADOBE_RGB),
    )

    // region Đọc ảnh

    /**
     * Giải mã ảnh đã xoay đúng chiều theo EXIF, ở kích thước do [target] quyết định.
     * [target] nhận kích thước gốc (đã xoay). Không bao giờ giải mã lớn hơn ảnh gốc.
     */
    private fun decode(data: ByteArray, target: (PixelSize) -> PixelSize): Bitmap = guarded {
        if (data.isEmpty()) throw RenderException.UnreadableImage()
        var rejected: RenderException? = null
        try {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(data))) { decoder, info, _ ->
                val source = PixelSize(info.size.width, info.size.height)
                val megapixels = ceil(source.width.toDouble() * source.height / 1_000_000).toInt()
                val wanted = try {
                    if (megapixels > MAX_SOURCE_MEGAPIXELS) throw RenderException.SourceTooLarge(megapixels)
                    target(source)
                } catch (e: RenderException) {
                    rejected = e
                    throw e
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
                decoder.setTargetSize(min(wanted.width, source.width), min(wanted.height, source.height))
            }
        } catch (e: Exception) {
            throw rejected ?: RenderException.UnreadableImage(e)
        }.also(::dropGainmap)
    }

    /**
     * Ảnh Ultra HDR (Android 14+) mang theo lớp tăng sáng của ảnh GỐC. Nếu giữ lại, màn hình HDR
     * sẽ làm watermark sáng loá theo hình bên dưới, nên bỏ lớp này và xuất ảnh SDR.
     */
    private fun dropGainmap(bitmap: Bitmap) {
        if (Build.VERSION.SDK_INT >= 34) bitmap.gainmap = null
    }

    fun decodeThumbnail(data: ByteArray, maxWidth: Int): Bitmap =
        decode(data) { WatermarkGeometry.scaledToWidth(it, min(it.width, max(1, maxWidth))) }

    /** Nạp ảnh watermark người dùng chọn: kiểm tra kích thước, xoay đúng chiều, giữ nền trong suốt. */
    fun loadWatermark(data: ByteArray): Bitmap = decode(data) {
        if (max(it.width, it.height) > MAX_WATERMARK_DIMENSION) throw RenderException.WatermarkTooLarge()
        it
    }

    fun encodePng(bitmap: Bitmap): ByteArray = guarded {
        ByteArrayOutputStream().also {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) throw RenderException.EncodeFailed()
        }.toByteArray()
    }

    // endregion

    // region Ghép watermark (hàm vẽ DUY NHẤT)

    /**
     * @param reuseBase cho phép vẽ thẳng lên [base] để đỡ một canvas cỡ ảnh gốc (~190 MB với ảnh 48 MP).
     *   Chỉ bật khi không ai dùng [base] nữa.
     */
    fun compose(base: Bitmap, canvasSize: PixelSize, watermark: WatermarkSpec?, reuseBase: Boolean = false): Bitmap = guarded {
        val inPlace = reuseBase && base.isMutable && base.config == Bitmap.Config.ARGB_8888 &&
            base.width == canvasSize.width && base.height == canvasSize.height && base.colorSpace in KEPT_SPACES
        val output = if (inPlace) base else Bitmap.createBitmap(
            canvasSize.width, canvasSize.height, Bitmap.Config.ARGB_8888, true,
            base.colorSpace?.takeIf { it in KEPT_SPACES } ?: SRGB,
        )
        val canvas = Canvas(output)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
        if (!inPlace) {
            canvas.drawBitmap(base, null, RectF(0f, 0f, canvasSize.width.toFloat(), canvasSize.height.toFloat()), paint)
        }
        // Lót nền trắng phía sau: ảnh gốc PNG trong suốt không bị nền đen khi xuất JPEG.
        canvas.drawColor(Color.WHITE, BlendMode.DST_OVER)

        if (watermark != null) {
            val image = watermark.imageFor(canvasSize)
            val rect = WatermarkGeometry.watermarkRect(canvasSize, PixelSize(image.width, image.height), watermark.layout)
            val scaled = halvedTowards(image, rect.width)
            paint.alpha = (watermark.layout.clampedOpacity * 255).roundToInt()
            canvas.drawBitmap(
                scaled, null,
                RectF(rect.left.toFloat(), rect.top.toFloat(), rect.right.toFloat(), rect.bottom.toFloat()), paint,
            )
            if (scaled !== image) scaled.recycle()
        }
        // Canvas giữ tham chiếu tới vùng pixel, không gỡ ra thì recycle() chưa trả được bộ nhớ cho tới khi GC chạy.
        canvas.setBitmap(null)
        output.setHasAlpha(false)
        output
    }

    /** Canvas chỉ nội suy 2×2 điểm nên thu nhỏ quá 2 lần sẽ răng cưa. Chia đôi dần tới gần cỡ cần vẽ. */
    private fun halvedTowards(image: Bitmap, width: Double): Bitmap {
        var current = image
        while (current.width >= width * 2 && current.width >= 2 && current.height >= 2) {
            val next = Bitmap.createScaledBitmap(current, current.width / 2, current.height / 2, true)
            if (current !== image) current.recycle()
            current = next
        }
        return current
    }

    // endregion

    // region Xuất

    /** Ảnh kết quả cho màn xem lớn. [maxDisplayWidth] giới hạn cỡ vẽ; trả kèm kích thước xuất thật. */
    fun renderPreview(data: ByteArray, watermark: WatermarkSpec?, options: ExportOptions, maxDisplayWidth: Int): Preview {
        val valid = options.validated()
        var exportSize = PixelSize(1, 1)
        val display = { size: PixelSize -> WatermarkGeometry.scaledToWidth(size, min(size.width, max(1, maxDisplayWidth))) }
        val base = decode(data) { source ->
            exportSize = WatermarkGeometry.outputSize(source, valid)
            display(exportSize)
        }
        val scale = watermark?.let {
            val image = it.imageFor(exportSize)
            WatermarkGeometry.watermarkRect(exportSize, PixelSize(image.width, image.height), it.layout).width / image.width
        } ?: 0.0
        return Preview(compose(base, display(exportSize), watermark, reuseBase = true), exportSize, scale)
    }

    /**
     * Xử lý trọn 1 ảnh: giải mã → resize → ghép watermark → mã hoá JPEG kèm siêu dữ liệu vào [output].
     * Lỗi giữa chừng sẽ xoá file dở dang.
     *
     * @param availableMemory bộ nhớ máy còn trống (byte). Ảnh cần nhiều hơn mức này bị từ chối trước khi giải mã,
     *   vì cạn bộ nhớ hệ thống sẽ làm Android đóng app mà không ném lỗi nào để bắt.
     */
    fun export(
        data: ByteArray, watermark: WatermarkSpec?, options: ExportOptions, output: File, availableMemory: Long = Long.MAX_VALUE,
    ) {
        val valid = options.validated()
        var size = PixelSize(1, 1)
        val base = decode(data) { source ->
            WatermarkGeometry.outputSize(source, valid).also {
                size = it
                val pixels = it.width.toLong() * it.height
                if (pixels * BYTES_PER_PIXEL > availableMemory) throw RenderException.NotEnoughMemory((pixels / 1_000_000).toInt())
            }
        }
        val composed = compose(base, size, watermark, reuseBase = true)
        if (composed !== base) base.recycle()
        try {
            guarded {
                output.outputStream().use {
                    if (!composed.compress(Bitmap.CompressFormat.JPEG, valid.qualityPercent, it)) throw RenderException.EncodeFailed()
                }
                composed.recycle() // Trả bộ nhớ trước khi đọc lại file để gắn siêu dữ liệu.
                ImageMetadata.write(output, ImageMetadata.readSource(data), size, valid.dpi)
                JpegSegments.finish(output, valid.dpi, JpegSegments.iptcWithoutLocation(data))
            }
        } catch (e: Exception) {
            output.delete()
            throw e as? RenderException ?: RenderException.EncodeFailed(e)
        } finally {
            composed.recycle()
        }
    }

    // endregion

    private inline fun <T> guarded(block: () -> T): T = try {
        block()
    } catch (e: OutOfMemoryError) {
        throw RenderException.OutOfMemory(e)
    }
}
