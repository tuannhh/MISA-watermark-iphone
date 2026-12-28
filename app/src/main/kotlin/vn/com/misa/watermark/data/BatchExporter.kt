package vn.com.misa.watermark.data

import android.app.ActivityManager
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.content.getSystemService
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import vn.com.misa.watermark.R
import vn.com.misa.watermark.core.RenderException
import vn.com.misa.watermark.core.WatermarkRenderer
import vn.com.misa.watermark.core.WatermarkSpec

enum class ExportPhase { IDLE, RUNNING, STOPPING, FINISHED, CANCELLED }

/** Một ảnh đã xuất. [uri] là ảnh trong thư viện nếu [saved], ngược lại là file tạm của app. */
data class ExportOutput(val name: String, val uri: Uri, val saved: Boolean, val bytes: Long)

/** [photo] là ảnh gốc bị lỗi; `null` nếu lỗi chung cho cả loạt. */
data class ExportFailure(val index: Int, val photo: Uri?, val message: String, val isNotSaved: Boolean = false)

data class ExportState(
    val phase: ExportPhase = ExportPhase.IDLE,
    val total: Int = 0,
    val completed: Int = 0,
    val outputs: List<ExportOutput> = emptyList(),
    val failures: List<ExportFailure> = emptyList(),
    /** Đang lưu bổ sung các ảnh chưa vào thư viện. */
    val isSaving: Boolean = false,
    val shared: Boolean = false,
    /** Người dùng đã đóng màn kết quả của loạt này. */
    val closed: Boolean = false,
    /** Các ảnh gốc của loạt, theo thứ tự đã chọn. */
    val photos: List<Uri> = emptyList(),
) {
    val isRunning get() = phase == ExportPhase.RUNNING || phase == ExportPhase.STOPPING
    val savedCount get() = outputs.count { it.saved }
    val unsavedCount get() = outputs.size - savedCount
    val totalBytes get() = outputs.sumOf { it.bytes }
    /** Ảnh lỗi và ảnh chưa làm tới (bấm Dừng, hết dung lượng). */
    val unfinished get() = photos.filterIndexed { i, uri -> i >= completed || failures.any { it.photo == uri } }
}

/** Dấu vết loạt xuất bị ngắt vì hệ thống đóng app. */
data class InterruptedExport(val completed: Int, val total: Int, val saved: Int)

/** Đọc trọn file ảnh. Mọi lỗi (mất quyền, ảnh trên đám mây khi offline…) quy về "không đọc được". */
fun ContentResolver.readImage(uri: Uri): ByteArray = try {
    openInputStream(uri)?.use { it.readBytes() } ?: throw RenderException.UnreadableImage()
} catch (e: IOException) {
    throw RenderException.UnreadableImage(e)
} catch (e: SecurityException) {
    throw RenderException.UnreadableImage(e)
} catch (e: OutOfMemoryError) {
    throw RenderException.OutOfMemory(e)
}

/**
 * Xuất hàng loạt: xử lý TUẦN TỰ từng ảnh (giới hạn bộ nhớ). Ảnh được ghi vào `cache/exports`,
 * lưu vào thư viện xong thì xoá bản tạm ngay để không chiếm gấp đôi dung lượng.
 * Một ảnh lỗi không làm dừng cả loạt.
 */
class BatchExporter(private val context: Context, private val scope: CoroutineScope) {
    private val folder = File(context.cacheDir, "exports")
    private val _state = MutableStateFlow(ExportState())
    val state: StateFlow<ExportState> = _state.asStateFlow()
    private var job: Job? = null
    private val journal = context.getSharedPreferences("export-journal", Context.MODE_PRIVATE)

    /** Dọn file tạm và quyền đọc ảnh còn sót của tiến trình trước. Loạt của tiến trình này thì để nguyên. */
    fun cleanUp() {
        if (_state.value.phase != ExportPhase.IDLE) return
        scope.launch(Dispatchers.IO) {
            if (_state.value.phase != ExportPhase.IDLE) return@launch
            folder.deleteRecursively()
            releasePhotos()
        }
    }

    /**
     * Quyền đọc ảnh đã chọn mất theo màn hình khi người dùng vuốt app khỏi Đa nhiệm,
     * nên phải giữ riêng trong lúc xuất.
     */
    private fun holdPhotos(photos: List<Uri>) = photos.forEach {
        try {
            context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // Nguồn ảnh không cho giữ quyền: vẫn xuất bình thường khi app chưa bị vuốt.
        }
    }

    private fun releasePhotos() = context.contentResolver.persistedUriPermissions.forEach {
        try {
            context.contentResolver.releasePersistableUriPermission(it.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // Quyền đã bị hệ thống thu lại.
        }
    }

    /** Loạt lần trước chưa chạy hết vì app bị đóng. Chỉ trả về một lần. */
    fun takeInterrupted(): InterruptedExport? {
        val total = journal.getInt("total", 0)
        if (total == 0 || _state.value.phase != ExportPhase.IDLE) return null
        val result = InterruptedExport(journal.getInt("completed", 0), total, journal.getInt("saved", 0))
        journal.edit { clear() }
        return result
    }

    fun start(photos: List<Uri>, settings: ExportSettings, loadSpec: suspend () -> WatermarkSpec) {
        if (_state.value.isRunning || _state.value.isSaving || photos.isEmpty()) return
        _state.value = ExportState(ExportPhase.RUNNING, total = photos.size, photos = photos)
        job = scope.launch(Dispatchers.IO) {
            var spec: WatermarkSpec? = null
            try {
                holdPhotos(photos)
                journal.edit { clear().putInt("total", photos.size) }
                folder.deleteRecursively()
                folder.mkdirs()
                val watermark = loadSpec().also { spec = it }
                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                for ((i, uri) in photos.withIndex()) {
                    if (!isActive) break
                    if (folder.usableSpace < MIN_FREE_BYTES) {
                        fail(0, null, context.inAppLanguage().getString(R.string.error_low_storage, i + 1))
                        break
                    }
                    exportOne(uri, i + 1, watermark, settings, stamp)
                    _state.update { it.copy(completed = i + 1) }
                    journal.edit { putInt("completed", i + 1).putInt("saved", _state.value.savedCount) }
                }
            } catch (_: CancellationException) {
                // Người dùng chủ động dừng, không phải lỗi.
            } catch (e: Exception) {
                fail(0, null, e.userMessage(context.inAppLanguage()))
            } finally {
                spec?.recycle()
                releasePhotos()
                journal.edit { clear() }
                // Bấm Dừng đúng lúc ảnh cuối vừa xong thì vẫn là hoàn tất.
                _state.update { it.copy(phase = if (isActive || it.completed == it.total) ExportPhase.FINISHED else ExportPhase.CANCELLED) }
            }
        }
    }

    /** Dừng sau khi xong ảnh đang làm dở. */
    fun cancel() {
        _state.update { if (it.phase == ExportPhase.RUNNING) it.copy(phase = ExportPhase.STOPPING) else it }
        job?.cancel()
    }

    /** Lưu vào thư viện các ảnh đã xuất nhưng chưa lưu được, không phải xuất lại. */
    fun saveRemaining() {
        if (_state.value.isRunning || _state.value.isSaving) return
        _state.update { it.copy(isSaving = true, failures = it.failures.filter { f -> !f.isNotSaved }) }
        scope.launch(Dispatchers.IO) {
            for (output in _state.value.outputs.filterNot { it.saved }) {
                try {
                    val saved = saveToGallery(File(folder, output.name))
                    _state.update { s -> s.copy(outputs = s.outputs.map { if (it.name == output.name) saved else it }) }
                } catch (_: Exception) {
                    fail(0, null, context.inAppLanguage().getString(R.string.error_not_saved), isNotSaved = true)
                    break
                }
            }
            _state.update { it.copy(isSaving = false) }
        }
    }

    /** Người dùng đã xem và đóng màn kết quả, lần mở app sau không hiện lại nữa. */
    fun close() = _state.update { it.copy(closed = true) }

    fun markShared() = _state.update { it.copy(shared = true) }

    private fun exportOne(uri: Uri, index: Int, spec: WatermarkSpec, settings: ExportSettings, stamp: String) {
        val file = File(folder, "MISA_WM_${stamp}_${String.format(Locale.US, "%03d", index)}.jpg")
        try {
            WatermarkRenderer.export(context.contentResolver.readImage(uri), spec, settings.options, file, availableMemory())
        } catch (e: Exception) {
            return fail(index, uri, e.userMessage(context.inAppLanguage()))
        } catch (e: OutOfMemoryError) {
            return fail(index, uri, RenderException.OutOfMemory(e).userMessage(context.inAppLanguage()))
        }
        var output = ExportOutput(file.name, FileProvider.getUriForFile(context, "${context.packageName}.files", file), false, file.length())
        if (settings.saveToGallery) {
            try {
                output = saveToGallery(file)
            } catch (_: Exception) {
                fail(index, null, context.inAppLanguage().getString(R.string.error_not_saved), isNotSaved = true)
            }
        }
        _state.update { it.copy(outputs = it.outputs + output) }
    }

    private fun availableMemory(): Long {
        val info = ActivityManager.MemoryInfo()
        context.getSystemService<ActivityManager>()?.getMemoryInfo(info) ?: return Long.MAX_VALUE
        return info.availMem - info.threshold
    }

    private fun fail(index: Int, photo: Uri?, message: String, isNotSaved: Boolean = false) =
        _state.update { it.copy(failures = it.failures + ExportFailure(index, photo, message, isNotSaved)) }

    /** Lưu nguyên file (giữ DPI/EXIF) vào album "MISA Watermark" rồi xoá bản tạm. Từ Android 10 không cần xin quyền. */
    private fun saveToGallery(file: File): ExportOutput {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MISA Watermark")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values)
            ?: throw IOException("insert")
        try {
            (resolver.openOutputStream(uri) ?: throw IOException("open")).use { out -> file.inputStream().use { it.copyTo(out) } }
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        val bytes = file.length()
        file.delete()
        return ExportOutput(file.name, uri, true, bytes)
    }

    private companion object {
        const val MIN_FREE_BYTES = 300L * 1024 * 1024
    }
}
