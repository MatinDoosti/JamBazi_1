package com.example.session

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * سرویس پیش‌زمینه اندروید (Foreground Service از نوع `connectedDevice`) جهت زنده نگه داشتن
 * سوکت‌های شبکه محلی آفلاین، ضربان قلب Raft و کانال رمزنگاری‌شده در زمان جابه‌جایی موقت کاربر
 * یا قفل کوتاه صفحه‌نمایش در میانه بازی.
 *
 * کاملاً سازگار با سیاست‌های Google Play و اندروید ۱۴+ (API 34+):
 * - نوع سرویس: `android:foregroundServiceType="connectedDevice"`
 * - اعلان دائمی فارسی با دکمه صریح «قطع نشست» ([ACTION_STOP_SESSION])
 * - بدون اجرای پس‌زمینه مخفی پس از پایان بازی (در [ACTION_STOP_SESSION] بلافاصله `stopSelf()` می‌شود).
 */
class JamBaziSessionForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_SESSION
        if (action == ACTION_STOP_SESSION) {
            _isRunning.value = false
            _activeRoomLabel.value = null
            onStopRequestedCallback?.invoke()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val roomLabel = intent?.getStringExtra(EXTRA_ROOM_LABEL)?.takeIf { it.isNotBlank() }
            ?: "نشست بازی محلی جمع‌بازی"
        val peerCount = intent?.getIntExtra(EXTRA_PEER_COUNT, 1)?.coerceAtLeast(1) ?: 1

        _isRunning.value = true
        _activeRoomLabel.value = roomLabel

        val notification = buildOngoingNotification(roomLabel, peerCount)
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgType)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        _activeRoomLabel.value = null
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "کانال نشست بازی محلی جمع‌بازی",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "حفظ اتصال آفلاین وای‌فای و بلوتوث در طول بازی گروهی جمع‌بازی"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildOngoingNotification(roomLabel: String, peerCount: Int): Notification {
        val stopIntent = buildStopIntent(this)
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val stopPendingIntent = PendingIntent.getService(
            this,
            STOP_ACTION_REQUEST_CODE,
            stopIntent,
            pendingFlags
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("جمع‌بازی — نشست آفلاین فعال")
            .setContentText("$roomLabel ($peerCount دستگاه متصل)")
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "پایان نشست", stopPendingIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID: String = "jambazi_offline_session_channel"
        const val NOTIFICATION_ID: Int = 7001
        const val ACTION_START_SESSION: String = "com.example.session.ACTION_START_SESSION"
        const val ACTION_STOP_SESSION: String = "com.example.session.ACTION_STOP_SESSION"
        const val EXTRA_ROOM_LABEL: String = "extra_room_label"
        const val EXTRA_PEER_COUNT: String = "extra_peer_count"
        private const val STOP_ACTION_REQUEST_CODE: Int = 7002

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _activeRoomLabel = MutableStateFlow<String?>(null)
        val activeRoomLabel: StateFlow<String?> = _activeRoomLabel.asStateFlow()

        @Volatile
        var onStopRequestedCallback: (() -> Unit)? = null

        fun buildStartIntent(
            context: Context,
            roomLabel: String,
            peerCount: Int = 1
        ): Intent = Intent(context, JamBaziSessionForegroundService::class.java).apply {
            action = ACTION_START_SESSION
            putExtra(EXTRA_ROOM_LABEL, roomLabel)
            putExtra(EXTRA_PEER_COUNT, peerCount)
        }

        fun buildStopIntent(context: Context): Intent =
            Intent(context, JamBaziSessionForegroundService::class.java).apply {
                action = ACTION_STOP_SESSION
            }
    }
}
