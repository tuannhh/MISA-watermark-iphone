package vn.com.misa.watermark.core

/** Lỗi xử lý ảnh. Câu hiển thị cho người dùng nằm ở app (`Throwable.userMessage`) để dịch được. */
sealed class RenderException(cause: Throwable? = null) : Exception(cause) {
    class UnreadableImage(cause: Throwable? = null) : RenderException(cause)
    class OutOfMemory(cause: Throwable? = null) : RenderException(cause)
    /** Máy không còn đủ bộ nhớ trống để xuất ảnh ở kích thước này. */
    class NotEnoughMemory(val megapixels: Int) : RenderException()
    class EncodeFailed(cause: Throwable? = null) : RenderException(cause)
    class SourceTooLarge(val megapixels: Int) : RenderException()
    class WatermarkTooLarge : RenderException()
}
