package vn.com.misa.watermark.data

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import vn.com.misa.watermark.R
import vn.com.misa.watermark.core.RenderException
import vn.com.misa.watermark.core.WatermarkRenderer

/** Đổi lỗi thành câu dễ hiểu theo ngôn ngữ đang dùng. Lõi xử lý ảnh chỉ báo loại lỗi, không chứa câu chữ. */
fun Throwable.userMessage(context: Context): String = when (this) {
    is RenderException.UnreadableImage -> context.getString(R.string.error_unreadable)
    is RenderException.OutOfMemory -> context.getString(R.string.error_memory)
    is RenderException.NotEnoughMemory -> context.getString(R.string.error_memory_size, megapixels)
    is RenderException.EncodeFailed -> context.getString(R.string.error_encode)
    is RenderException.SourceTooLarge -> context.getString(R.string.error_source_size, megapixels, WatermarkRenderer.MAX_SOURCE_MEGAPIXELS)
    is RenderException.WatermarkTooLarge -> context.getString(R.string.error_watermark_size, WatermarkRenderer.MAX_WATERMARK_DIMENSION)
    is LibraryException -> context.getString(text, *args)
    else -> context.getString(R.string.error_unknown)
}

/**
 * Khi màn hình app đã đóng hẳn (bị vuốt khỏi Đa nhiệm), tiến trình quay về ngôn ngữ của máy.
 * Hàm này lấy lại ngôn ngữ người dùng chọn riêng cho app, dùng cho chữ sinh ra lúc chạy nền.
 */
fun Context.inAppLanguage(): Context {
    if (Build.VERSION.SDK_INT < 33) return this
    val locales = getSystemService(LocaleManager::class.java)?.applicationLocales
    return if (locales == null || locales.isEmpty) this else createConfigurationContext(Configuration().apply { setLocales(locales) })
}
