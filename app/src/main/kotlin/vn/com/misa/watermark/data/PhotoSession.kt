package vn.com.misa.watermark.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import vn.com.misa.watermark.core.PixelSize
import vn.com.misa.watermark.core.WatermarkRenderer
import vn.com.misa.watermark.core.WatermarkSpec

sealed interface PhotoPreview {
    data object Loading : PhotoPreview
    data object Failed : PhotoPreview
    class Ready(val image: Bitmap) : PhotoPreview
}

data class PhotoItem(val uri: Uri, val preview: PhotoPreview = PhotoPreview.Loading)

/**
 * Danh sách ảnh đang chọn + ảnh xem trước (đã gắn watermark) cho lưới.
 * Ảnh gốc chỉ được đọc khi cần, không giữ cả loạt ảnh cỡ lớn trong bộ nhớ.
 */
class PhotoSession(private val resolver: ContentResolver, private val scope: CoroutineScope) {
    private val _items = MutableStateFlow<List<PhotoItem>>(emptyList())
    val items: StateFlow<List<PhotoItem>> = _items.asStateFlow()

    private val bases = ConcurrentHashMap<Uri, Bitmap>()
    private var refreshJob: Job? = null

    /** Thêm ảnh, bỏ ảnh trùng. Trả về số ảnh bị bỏ vì vượt giới hạn mỗi lượt. */
    fun add(uris: List<Uri>): Int {
        val current = _items.value
        val fresh = uris.distinct() - current.map { it.uri }.toSet()
        val accepted = fresh.take(MAX_PHOTOS - current.size)
        _items.value = current + accepted.map { PhotoItem(it) }
        return fresh.size - accepted.size
    }

    fun remove(uri: Uri) {
        _items.update { list -> list.filter { it.uri != uri } }
        bases.remove(uri)
    }

    fun clear() {
        refreshJob?.cancel()
        _items.value = emptyList()
        bases.clear()
    }

    /** Chỉ giữ lại các ảnh trong [uris] (dùng để xuất lại những ảnh bị lỗi). */
    fun keepOnly(uris: Set<Uri>) {
        _items.update { list -> list.filter { it.uri in uris } }
        bases.keys.retainAll(uris)
    }

    /** Dựng lại ảnh xem trước cho cả danh sách với watermark hiện tại. */
    fun refresh(spec: WatermarkSpec?) {
        refreshJob?.cancel()
        refreshJob = scope.launch(Dispatchers.IO) {
            val slots = Semaphore(3)
            for (item in _items.value) launch {
                slots.withPermit {
                    val preview = try {
                        val base = bases[item.uri]
                            ?: WatermarkRenderer.decodeThumbnail(resolver.readImage(item.uri), THUMBNAIL_WIDTH).also { bases[item.uri] = it }
                        PhotoPreview.Ready(WatermarkRenderer.compose(base, PixelSize(base.width, base.height), spec))
                    } catch (_: Exception) {
                        PhotoPreview.Failed
                    }
                    ensureActive()
                    _items.update { list -> list.map { if (it.uri == item.uri) it.copy(preview = preview) else it } }
                }
            }
        }
    }

    companion object {
        const val MAX_PHOTOS = 100
        private const val THUMBNAIL_WIDTH = 360
    }
}
