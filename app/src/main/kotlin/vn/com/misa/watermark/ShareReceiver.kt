package vn.com.misa.watermark

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Hệ thống báo người dùng đã chọn một app trong bảng chia sẻ. */
class ShareReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        (context.applicationContext as WatermarkApp).exporter.markShared()
    }
}
