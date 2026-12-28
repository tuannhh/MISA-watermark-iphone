package vn.com.misa.watermark

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import vn.com.misa.watermark.ui.AppRoot
import vn.com.misa.watermark.ui.MisaTheme


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MisaTheme { AppRoot() } }
    }

    override fun onStart() {
        super.onStart()
        (application as WatermarkApp).isVisible = true
        ExportService.clearDone(this)
    }

    override fun onStop() {
        (application as WatermarkApp).isVisible = false
        super.onStop()
    }

    // Compose tự vẽ lại khi xoay máy, đổi sáng/tối, đổi cỡ chữ (xem configChanges trong manifest),
    // nhờ vậy ảnh đang chọn dở không bị mất. Chỉ cần cập nhật màu thanh hệ thống.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        enableEdgeToEdge()
    }
}
