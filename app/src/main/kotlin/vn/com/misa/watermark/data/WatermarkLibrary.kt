package vn.com.misa.watermark.data

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.util.AtomicFile
import androidx.annotation.StringRes
import androidx.core.content.edit
import java.io.File
import java.io.FileNotFoundException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import vn.com.misa.watermark.R
import vn.com.misa.watermark.core.WatermarkLayout
import vn.com.misa.watermark.core.WatermarkPosition
import vn.com.misa.watermark.core.WatermarkRenderer
import vn.com.misa.watermark.core.WatermarkSpec

/**
 * Một mẫu watermark lưu trên máy. `landscapeFile`/`portraitFile` là TÊN file trong thư mục
 * watermarks của app, hoặc `asset:<tên>` cho mẫu có sẵn đóng gói trong app.
 */
data class WatermarkTemplate(
    val id: String,
    val name: String,
    val landscapeFile: String,
    val portraitFile: String? = null,
    val layout: WatermarkLayout = WatermarkLayout(),
    val isBuiltIn: Boolean = false,
) {
    fun summary(res: Resources) = buildList {
        add(res.getString(if (layout.position == WatermarkPosition.BOTTOM) R.string.summary_bottom else R.string.summary_top))
        if (layout.clampedOpacity < 1) add(res.getString(R.string.summary_opacity, (layout.clampedOpacity * 100).roundToInt()))
        if (layout.clampedMarginPercent > 0) add(res.getString(R.string.summary_margin, layout.clampedMarginPercent.roundToInt()))
        if (portraitFile != null) add(res.getString(R.string.summary_portrait))
    }.joinToString(" · ")
}

/** Lỗi thao tác kho mẫu, kèm câu hiển thị cho người dùng. */
class LibraryException(@param:StringRes val text: Int, vararg val args: Any) : Exception()

data class LibraryState(
    val templates: List<WatermarkTemplate> = emptyList(),
    val selectedId: String? = null,
) {
    val selected get() = templates.firstOrNull { it.id == selectedId } ?: templates.firstOrNull()
}

/**
 * Kho mẫu watermark lưu offline trong `files/watermarks`:
 * - `templates.json`: danh sách mẫu (ghi nguyên tử).
 * - `<uuid>.png`: ảnh watermark đã chuẩn hoá PNG.
 */
class WatermarkLibrary(
    private val context: Context,
    private val directory: File = File(context.filesDir, "watermarks"),
    prefsName: String = "library",
) {
    private val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    private val index = AtomicFile(File(directory, "templates.json"))
    private val mutex = Mutex()
    private val thumbnails = ConcurrentHashMap<String, Bitmap>()

    private val _state = MutableStateFlow(LibraryState())
    val state: StateFlow<LibraryState> = _state.asStateFlow()

    /** Đọc kho lúc khởi động. Trả về câu cảnh báo nếu danh sách mẫu bị hỏng và phải đặt lại. */
    suspend fun load(): String? = locked {
        directory.mkdirs()
        var warning: String? = null
        val stored = try {
            parse(index.readFully().decodeToString())
        } catch (_: FileNotFoundException) {
            emptyList()
        } catch (_: Exception) {
            // Không ghi đè file hỏng: đổi tên để còn khôi phục bằng tay.
            index.baseFile.renameTo(File(directory, "templates.corrupt-${System.currentTimeMillis()}.json"))
            warning = context.getString(R.string.library_reset)
            emptyList()
        }
        val all = if (stored.any { it.id == BUILT_IN_ID }) stored else listOf(BUILT_IN) + stored
        _state.value = LibraryState(all, prefs.getString(KEY_SELECTED, null))
        warning
    }

    fun select(id: String) {
        prefs.edit { putString(KEY_SELECTED, id) }
        _state.update { it.copy(selectedId = id) }
    }

    suspend fun add(name: String, landscape: ByteArray, portrait: ByteArray?, layout: WatermarkLayout) = locked {
        val clean = cleanName(name)
        val stored = mutableListOf<String>()
        try {
            val template = WatermarkTemplate(
                id = UUID.randomUUID().toString(), name = clean,
                landscapeFile = storeImage(landscape).also(stored::add),
                portraitFile = portrait?.let { storeImage(it).also(stored::add) },
                layout = layout,
            )
            persist(_state.value.templates + template)
            select(template.id)
        } catch (e: Exception) {
            stored.forEach(::removeImage)
            throw e
        }
    }

    /** Cập nhật tên + bố cục (không đổi file ảnh). */
    suspend fun update(id: String, name: String, layout: WatermarkLayout) =
        locked { replace(id) { it.copy(name = cleanName(name), layout = layout) } }

    suspend fun replaceLandscape(id: String, data: ByteArray) = locked {
        val old = find(id)
        if (old.isBuiltIn) throw LibraryException(R.string.error_built_in)
        swapImage(storeImage(data), old.landscapeFile) { file -> replace(id) { it.copy(landscapeFile = file!!) } }
    }

    /** Đặt ([data] khác null) hoặc bỏ ([data] null) bản watermark cho ảnh dọc. */
    suspend fun setPortrait(id: String, data: ByteArray?) = locked {
        val old = find(id).portraitFile
        swapImage(data?.let(::storeImage), old) { file -> replace(id) { it.copy(portraitFile = file) } }
    }

    suspend fun delete(id: String) = locked {
        val template = find(id)
        if (template.isBuiltIn) throw LibraryException(R.string.error_built_in)
        persist(_state.value.templates.filter { it.id != id })
        removeImage(template.landscapeFile)
        template.portraitFile?.let(::removeImage)
        if (_state.value.selectedId == id) select(BUILT_IN_ID)
    }

    /** Ảnh watermark đúng cỡ gốc + bố cục, để ghép vào ảnh. */
    suspend fun spec(template: WatermarkTemplate): WatermarkSpec = withContext(Dispatchers.IO) {
        WatermarkSpec(
            landscape = WatermarkRenderer.loadWatermark(readImage(template.landscapeFile)),
            portrait = template.portraitFile?.let { WatermarkRenderer.loadWatermark(readImage(it)) },
            layout = template.layout,
        )
    }

    suspend fun thumbnail(file: String): Bitmap? = thumbnails[file] ?: withContext(Dispatchers.IO) {
        try {
            WatermarkRenderer.decodeThumbnail(readImage(file), THUMBNAIL_WIDTH).also { thumbnails[file] = it }
        } catch (_: Exception) {
            null // Giao diện hiện biểu tượng thay thế.
        }
    }

    private suspend fun <T> locked(block: () -> T): T = withContext(Dispatchers.IO) { mutex.withLock { block() } }

    private fun find(id: String) = _state.value.templates.firstOrNull { it.id == id }
        ?: throw LibraryException(R.string.error_template_missing)

    private fun replace(id: String, change: (WatermarkTemplate) -> WatermarkTemplate) {
        find(id)
        persist(_state.value.templates.map { if (it.id == id) change(it) else it })
    }

    private fun swapImage(new: String?, old: String?, save: (String?) -> Unit) {
        try {
            save(new)
        } catch (e: Exception) {
            new?.let(::removeImage)
            throw e
        }
        old?.let(::removeImage)
    }

    private fun persist(templates: List<WatermarkTemplate>) {
        val stream = index.startWrite()
        try {
            stream.write(serialize(templates).encodeToByteArray())
            index.finishWrite(stream)
        } catch (e: Exception) {
            index.failWrite(stream)
            throw e
        }
        _state.update { it.copy(templates = templates) }
    }

    /** Giải mã rồi ghi lại thành PNG mới với tên UUID, không giữ nguyên file người dùng đưa vào. */
    private fun storeImage(data: ByteArray): String {
        val image = WatermarkRenderer.loadWatermark(data)
        val file = "${UUID.randomUUID()}.png"
        storedFile(file).writeBytes(WatermarkRenderer.encodePng(image))
        image.recycle()
        return file
    }

    private fun readImage(file: String): ByteArray = try {
        if (file.startsWith(ASSET)) context.assets.open(file.removePrefix(ASSET)).use { it.readBytes() }
        else storedFile(file).readBytes()
    } catch (_: java.io.IOException) {
        throw LibraryException(R.string.error_image_missing, file)
    }

    private fun removeImage(file: String) {
        thumbnails.remove(file)
        if (!file.startsWith(ASSET)) runCatching { storedFile(file).delete() }
    }

    /** Chỉ chấp nhận tên file phẳng do app tự đặt, chặn đường dẫn kiểu "../". */
    private fun storedFile(file: String): File {
        if (!SAFE_NAME.matches(file) || ".." in file) throw LibraryException(R.string.error_file_name)
        return File(directory, file)
    }

    companion object {
        const val BUILT_IN_ID = "6c1b7e2a-0000-4000-8000-00000000a001"
        private const val ASSET = "asset:"
        private const val KEY_SELECTED = "selectedId"
        private const val THUMBNAIL_WIDTH = 640
        private val SAFE_NAME = Regex("[A-Za-z0-9-][A-Za-z0-9.-]*")
        private val BUILT_IN = WatermarkTemplate(
            id = BUILT_IN_ID, name = "MISA – Agentic AI", landscapeFile = "${ASSET}misa-agentic-ai.png", isBuiltIn = true,
        )

        private fun cleanName(name: String) = name.trim().take(60).ifEmpty { throw LibraryException(R.string.error_name_empty) }

        private fun serialize(templates: List<WatermarkTemplate>) = JSONArray(templates.map {
            JSONObject()
                .put("id", it.id).put("name", it.name)
                .put("landscapeFile", it.landscapeFile).putOpt("portraitFile", it.portraitFile)
                .put("position", it.layout.position.name)
                .put("opacity", it.layout.clampedOpacity).put("marginPercent", it.layout.clampedMarginPercent)
                .put("isBuiltIn", it.isBuiltIn)
        }).toString()

        private fun parse(text: String): List<WatermarkTemplate> {
            val array = JSONArray(text)
            return List(array.length()) { i ->
                val o = array.getJSONObject(i)
                WatermarkTemplate(
                    id = o.getString("id"), name = o.getString("name"),
                    landscapeFile = o.getString("landscapeFile"),
                    portraitFile = if (o.has("portraitFile")) o.getString("portraitFile") else null,
                    layout = WatermarkLayout(
                        WatermarkPosition.valueOf(o.getString("position")), o.getDouble("opacity"), o.getDouble("marginPercent"),
                    ),
                    isBuiltIn = o.getBoolean("isBuiltIn"),
                )
            }
        }
    }
}
