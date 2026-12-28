package vn.com.misa.watermark.core

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PixelSize(val width: Int, val height: Int) {
    override fun toString() = "$width×$height"
}

/** Khung vẽ, gốc toạ độ góc TRÊN-trái (quy ước của Android Canvas; bản iOS dùng góc dưới-trái). */
data class PlacementRect(val left: Double, val top: Double, val width: Double, val height: Double) {
    val right get() = left + width
    val bottom get() = top + height
}

/** Vị trí đặt watermark theo chiều dọc. Chiều ngang luôn phủ đủ bề ngang ảnh. */
enum class WatermarkPosition { BOTTOM, TOP }

/** Bố cục watermark: phần lưu được của một mẫu. */
data class WatermarkLayout(
    val position: WatermarkPosition = WatermarkPosition.BOTTOM,
    /** Độ đậm 0.1…1. */
    val opacity: Double = 1.0,
    /** Lề tính theo % chiều ngang ảnh, 0…10. Lề 0 = watermark phủ sát mép. */
    val marginPercent: Double = 0.0,
) {
    val clampedOpacity get() = if (opacity.isFinite()) opacity.coerceIn(OPACITY_RANGE) else 1.0
    val clampedMarginPercent get() = if (marginPercent.isFinite()) marginPercent.coerceIn(MARGIN_RANGE) else 0.0

    companion object {
        val OPACITY_RANGE = 0.1..1.0
        val MARGIN_RANGE = 0.0..10.0
    }
}

/** Toán học thuần (không vẽ), tách riêng để kiểm thử từng nhánh trên JVM. */
object WatermarkGeometry {
    /** Kích thước ảnh xuất: ngang theo thiết lập, cao giữ tỉ lệ gốc. [options] nên đã qua `validated()`. */
    fun outputSize(source: PixelSize, options: ExportOptions): PixelSize {
        val sourceWidth = max(1, source.width)
        val sourceHeight = max(1, source.height)
        var width = options.targetWidth ?: sourceWidth
        if (!options.allowUpscale) width = min(width, sourceWidth)
        return scaledToWidth(PixelSize(sourceWidth, sourceHeight), max(1, width))
    }

    fun scaledToWidth(source: PixelSize, width: Int) =
        PixelSize(width, max(1, (source.height.toDouble() * width / source.width).roundToInt()))

    /**
     * Watermark co giãn bằng chiều ngang canvas trừ 2 lề, giữ tỉ lệ. Nếu ảnh quá dẹt khiến
     * watermark cao hơn ảnh thì thu nhỏ theo chiều cao và căn giữa ngang.
     */
    fun watermarkRect(canvas: PixelSize, watermark: PixelSize, layout: WatermarkLayout): PlacementRect {
        val canvasWidth = max(1, canvas.width).toDouble()
        val canvasHeight = max(1, canvas.height).toDouble()
        val ratio = max(1, watermark.height).toDouble() / max(1, watermark.width)
        val margin = canvasWidth * layout.clampedMarginPercent / 100

        var width = max(1.0, canvasWidth - 2 * margin)
        var height = width * ratio
        val maxHeight = max(1.0, canvasHeight - 2 * margin)
        if (height > maxHeight) {
            height = maxHeight
            width = height / ratio
        }
        val top = if (layout.position == WatermarkPosition.BOTTOM) canvasHeight - margin - height else margin
        return PlacementRect((canvasWidth - width) / 2, top, width, height)
    }
}
