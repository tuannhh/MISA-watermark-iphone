package vn.com.misa.watermark.core

import kotlin.math.roundToInt

/**
 * Thiết lập khi xuất ảnh. Mọi giá trị đều được kẹp lại bằng [validated] trước khi dùng,
 * không tin giá trị đọc từ bộ nhớ máy hay người dùng gõ vào.
 *
 * Vị trí GPS luôn bị xoá khỏi ảnh xuất: hộp chọn ảnh của Android đã che GPS trước khi đưa ảnh cho app,
 * nên không có lựa chọn "giữ GPS" như bản iOS.
 *
 * Chỉ xuất JPEG: HeifWriter có thể trả về ảnh đen mà không báo lỗi (xem memory-bank/09), và HEIC khó mở trên máy khác.
 */
data class ExportOptions(
    /** Chiều ngang ảnh xuất (pixel). `null` = giữ nguyên chiều ngang gốc. */
    val targetWidth: Int? = null,
    /** Cho phép phóng to ảnh nhỏ hơn [targetWidth]. Mặc định tắt (phóng to làm ảnh mờ). */
    val allowUpscale: Boolean = false,
    /** DPI ghi vào thông tin file (chỉ là siêu dữ liệu dùng khi in, không đổi số pixel). */
    val dpi: Int = 72,
    /** Chất lượng nén 0.5…1.0. Mặc định 1.0 (100%, nét nhất). */
    val quality: Double = 1.0,
) {
    val qualityPercent: Int get() = (quality * 100).roundToInt()

    /** Bản đã kẹp mọi giá trị vào miền hợp lệ. */
    fun validated() = copy(
        targetWidth = targetWidth?.coerceIn(WIDTH_RANGE),
        dpi = dpi.coerceIn(DPI_RANGE),
        quality = if (quality.isFinite()) quality.coerceIn(QUALITY_RANGE) else 1.0,
    )

    companion object {
        val WIDTH_RANGE = 200..12_000
        val DPI_RANGE = 72..1_200
        val QUALITY_RANGE = 0.5..1.0
    }
}
