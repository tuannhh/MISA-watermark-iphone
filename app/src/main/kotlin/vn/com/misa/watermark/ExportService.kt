package vn.com.misa.watermark

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.com.misa.watermark.data.ExportState
import vn.com.misa.watermark.data.inAppLanguage

/**
 * Giữ app chạy khi người dùng chuyển sang app khác giữa lúc xuất (không có service này,
 * Android đóng băng app sau vài giây). Việc xuất nằm ở BatchExporter; service chỉ giữ app sống và hiện tiến độ.
 */
class ExportService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var watching = false
    /** Tắt màn hình thì máy có thể ngủ giữa chừng dù service vẫn sống. */
    private val awake by lazy { getSystemService<PowerManager>()!!.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MISAWatermark:export").apply { setReferenceCounted(false) } }
    private val exporter get() = (application as WatermarkApp).exporter
    private val notifications get() = getSystemService<NotificationManager>()!!

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) exporter.cancel()
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL, inAppLanguage().getString(R.string.channel_export), NotificationManager.IMPORTANCE_LOW),
        )
        // Hệ thống yêu cầu gọi ngay sau startForegroundService, kể cả khi loạt ảnh đã xong trước đó.
        ServiceCompat.startForeground(this, ID, progress(exporter.state.value), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        if (!watching) {
            watching = true
            scope.launch {
                exporter.state.collect { state ->
                    if (state.isRunning) {
                        awake.acquire(MAX_AWAKE_MS) // Mỗi ảnh xong lại hẹn lại, loạt dài bao lâu cũng được.
                        notifications.notify(ID, progress(state))
                        delay(500) // Android bỏ bớt thông báo nếu cập nhật quá dày.
                    } else {
                        ServiceCompat.stopForeground(this@ExportService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        if (!(application as WatermarkApp).isVisible) notifications.notify(ID_DONE, done(state))
                        stopSelf()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    /** Android 15 giới hạn 6 giờ mỗi ngày cho loại service này; hết giờ thì dừng gọn gàng. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        exporter.cancel()
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        if (awake.isHeld) awake.release()
    }

    private fun base() = NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_photo_down)
        .setColor(0xFF245FDF.toInt())
        .setContentIntent(
            PendingIntent.getActivity(
                this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE,
            ),
        )

    private fun progress(state: ExportState): Notification = base()
        .setContentTitle(inAppLanguage().getString(R.string.notification_progress, state.completed, state.total))
        .setProgress(state.total, state.completed, false)
        .setOngoing(true)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .addAction(
            0, inAppLanguage().getString(R.string.stop),
            PendingIntent.getService(this, 1, Intent(this, ExportService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE),
        )
        .build()

    private fun done(state: ExportState): Notification = base()
        .setContentTitle(inAppLanguage().getString(R.string.exported_count, state.outputs.size, state.total))
        .setContentText(if (state.failures.isEmpty()) inAppLanguage().getString(R.string.notification_done) else inAppLanguage().resources.getQuantityString(R.plurals.notification_failures, state.failures.size, state.failures.size))
        .setAutoCancel(true)
        .build()

    companion object {
        private const val CHANNEL = "export"
        private const val ID = 1
        private const val ID_DONE = 2
        private const val MAX_AWAKE_MS = 10 * 60_000L
        private const val ACTION_STOP = "vn.com.misa.watermark.STOP"

        /** Người dùng đã mở app thì không cần thông báo "đã xong" nữa. */
        fun clearDone(context: Context) = context.getSystemService<NotificationManager>()?.cancel(ID_DONE)

        fun start(context: Context) {
            clearDone(context)
            ContextCompat.startForegroundService(context, Intent(context, ExportService::class.java))
        }

        /** Chỉ để hiện tiến độ ngoài app; bị từ chối thì việc xuất vẫn chạy bình thường. */
        fun needsNotificationPermission(context: Context) = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    }
}
