package vn.com.misa.watermark

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.com.misa.watermark.core.Preview
import vn.com.misa.watermark.core.RenderException
import vn.com.misa.watermark.core.WatermarkRenderer
import vn.com.misa.watermark.core.WatermarkSpec
import vn.com.misa.watermark.data.ExportPhase
import vn.com.misa.watermark.data.ExportSettingsStore
import vn.com.misa.watermark.data.LibraryException
import vn.com.misa.watermark.data.PhotoSession
import vn.com.misa.watermark.data.WatermarkLibrary
import vn.com.misa.watermark.data.readImage
import vn.com.misa.watermark.data.userMessage

/** File watermark người dùng vừa chọn, đã kiểm tra đọc được. */
class PickedWatermark(val data: ByteArray, val width: Int)

/** Trạng thái dùng chung của cả app, sống qua xoay màn hình. */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    val library = WatermarkLibrary(app)
    val settings = ExportSettingsStore(app)
    val photos = PhotoSession(app.contentResolver, viewModelScope)
    val exporter = (app as WatermarkApp).exporter

    private val _message = MutableStateFlow<String?>(null)
    /** Câu thông báo đang chờ hiện cho người dùng. */
    val message: StateFlow<String?> = _message.asStateFlow()

    private var spec: WatermarkSpec? = null

    /** Dấu vết loạt vừa lưu xong, để hỏi lại trước khi tạo bản trùng. */
    private var lastSaved: Any? = null
    var lastSavedCount = 0
        private set
    private var running: Any? = null

    init {
        exporter.takeInterrupted()?.let {
            show(getApplication<Application>().getString(R.string.interrupted, it.completed, it.total, it.saved))
        }
        exporter.cleanUp()
        viewModelScope.launch {
            // Kể cả loạt dừng giữa chừng: xuất lại nguyên loạt cũng tạo bản trùng của phần đã lưu.
            exporter.state.collect {
                if (it.phase != ExportPhase.IDLE && !it.isRunning && it.savedCount > 0) {
                    lastSaved = running
                    lastSavedCount = it.savedCount
                }
            }
        }
        viewModelScope.launch {
            library.load()?.let { show(it) }
            library.state.map { it.selected }.distinctUntilChanged().collect { template ->
                spec = template?.let { runCatchingUser { library.spec(it) } }
                photos.refresh(spec)
            }
        }
    }

    fun show(message: String) { _message.value = message }
    fun dismissMessage() { _message.value = null }

    /** Ảnh vừa chọn trông như đã gắn watermark (do chính app xuất ra), chờ người dùng quyết định. */
    val alreadyMarked = MutableStateFlow<List<Uri>>(emptyList())

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val marked = withContext(Dispatchers.IO) { uris.filter(::isOwnOutput) }
            insert(uris - marked.toSet())
            alreadyMarked.value = marked
        }
    }

    fun resolveMarked(add: Boolean) {
        val marked = alreadyMarked.value
        alreadyMarked.value = emptyList()
        if (add) insert(marked)
    }

    /**
     * Hộp chọn ảnh có thể trả tên file hoặc chỉ mã số (tuỳ máy), nên đọc dấu trong EXIF do app ghi.
     */
    private fun isOwnOutput(uri: Uri): Boolean = try {
        getApplication<Application>().contentResolver.openInputStream(uri)?.use(WatermarkRenderer::isOwnOutput) ?: false
    } catch (_: Exception) {
        false
    }

    private fun insert(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val dropped = photos.add(uris)
        if (dropped > 0) show(getApplication<Application>().getString(R.string.photos_dropped, PhotoSession.MAX_PHOTOS, dropped))
        photos.refresh(spec)
    }

    private fun exportKey() = Triple(photos.items.value.map { it.uri }, library.state.value.selected, settings.state.value)

    /** Đúng loạt ảnh, mẫu và thiết lập này vừa được lưu vào thư viện. */
    fun wouldDuplicate() = lastSaved != null && lastSaved == exportKey()

    /** Trả về `true` nếu đã bắt đầu xuất. */
    fun startExport(): Boolean {
        val template = library.state.value.selected ?: return false
        val uris = photos.items.value.map { it.uri }
        if (uris.isEmpty()) return false
        running = exportKey()
        exporter.start(uris, settings.state.value) { library.spec(template) }
        try {
            ExportService.start(getApplication())
        } catch (_: IllegalStateException) {
            // Hệ thống không cho chạy nền lúc này: vẫn xuất bình thường khi app đang mở.
        }
        return true
    }

    suspend fun preview(uri: Uri): Result<Preview> = withContext(Dispatchers.IO) {
        try {
            val data = getApplication<Application>().contentResolver.readImage(uri)
            Result.success(WatermarkRenderer.renderPreview(data, spec, settings.state.value.options, 2048))
        } catch (e: RenderException) {
            Result.failure(e)
        }
    }

    /** Đọc và kiểm tra ảnh watermark người dùng chọn. Lỗi thì báo và trả về `null`. */
    suspend fun readWatermark(uri: Uri): PickedWatermark? = runCatchingUser {
        withContext(Dispatchers.IO) {
            val data = getApplication<Application>().contentResolver.readImage(uri)
            val image = WatermarkRenderer.loadWatermark(data)
            PickedWatermark(data, image.width).also { image.recycle() }
        }
    }

    /** Chạy thao tác lên kho mẫu, báo lỗi dễ hiểu nếu hỏng. Vẫn chạy xong dù màn hình đã đóng. */
    fun edit(onDone: () -> Unit = {}, action: suspend WatermarkLibrary.() -> Unit) {
        viewModelScope.launch { if (runCatchingUser { library.action() } != null) onDone() }
    }

    private suspend fun <T : Any> runCatchingUser(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: RenderException) {
        show(e.userMessage(getApplication())); null
    } catch (e: LibraryException) {
        show(e.userMessage(getApplication())); null
    } catch (_: java.io.IOException) {
        show(getApplication<Application>().getString(R.string.error_storage)); null
    }
}
