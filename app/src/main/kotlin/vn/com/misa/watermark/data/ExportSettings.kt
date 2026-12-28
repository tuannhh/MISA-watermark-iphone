package vn.com.misa.watermark.data

import android.content.Context
import android.content.res.Resources
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import vn.com.misa.watermark.R
import vn.com.misa.watermark.core.ExportOptions

data class ExportSettings(val options: ExportOptions = ExportOptions(), val saveToGallery: Boolean = true) {
    fun summary(res: Resources) = with(options.validated()) {
        val width = targetWidth?.let { res.getString(R.string.summary_width, it) } ?: res.getString(R.string.summary_original)
        "$width · $dpi DPI · JPEG $qualityPercent%"
    }
}

/** Thiết lập xuất ảnh, nhớ giữa các lần mở app. */
class ExportSettingsStore(context: Context, name: String = "export") {
    private val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<ExportSettings> = _state.asStateFlow()

    fun set(settings: ExportSettings) {
        val clean = settings.copy(options = settings.options.validated())
        _state.value = clean
        prefs.edit {
            with(clean.options) {
                putInt("targetWidth", targetWidth ?: 0)
                putBoolean("allowUpscale", allowUpscale)
                putInt("dpi", dpi)
                putInt("quality", qualityPercent)
            }
            putBoolean("saveToGallery", clean.saveToGallery)
        }
    }

    private fun read(): ExportSettings {
        val default = ExportOptions()
        return ExportSettings(
            ExportOptions(
                targetWidth = prefs.getInt("targetWidth", 0).takeIf { it > 0 },
                allowUpscale = prefs.getBoolean("allowUpscale", false),
                dpi = prefs.getInt("dpi", default.dpi),
                quality = prefs.getInt("quality", default.qualityPercent) / 100.0,
            ).validated(),
            saveToGallery = prefs.getBoolean("saveToGallery", true),
        )
    }
}
