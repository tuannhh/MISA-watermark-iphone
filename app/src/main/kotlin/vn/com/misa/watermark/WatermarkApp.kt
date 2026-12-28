package vn.com.misa.watermark

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import vn.com.misa.watermark.data.BatchExporter

/** Việc xuất ảnh sống theo tiến trình, không theo màn hình, để chạy tiếp khi người dùng rời app. */
class WatermarkApp : Application() {
    val exporter by lazy { BatchExporter(this, CoroutineScope(SupervisorJob() + Dispatchers.Default)) }

    /** Màn hình app đang hiện hay không, do MainActivity cập nhật. */
    @Volatile var isVisible = false
}
