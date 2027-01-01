package com.so2.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: OverlayView? = null
    private var menuView: FloatingMenuView? = null
    private var screenAnalyzer: ScreenAnalyzer? = null
    private var isRunning = false

    // ESP настройки
    var espEnabled = true
    var boxEnabled = true
    var lineEnabled = true
    var healthEnabled = true
    var aimbotEnabled = false
    var aimFov = 100f

    private val handler = Handler(Looper.getMainLooper())

    companion object {
        const val CHANNEL_ID = "so2_overlay_channel"
        const val NOTIFICATION_ID = 1
        const val ACTION_STOP = "com.so2.overlay.STOP"
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        // Start foreground immediately (required for Android 14)
        val notification = createNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (!isRunning) {
            val resultCode = intent?.getIntExtra("resultCode", android.app.Activity.RESULT_CANCELED) ?: android.app.Activity.RESULT_CANCELED
            val data = intent?.getParcelableExtra<Intent>("data")

            if (resultCode == android.app.Activity.RESULT_OK && data != null) {
                startOverlay(resultCode, data)
                isRunning = true
            } else {
                Toast.makeText(this, "MediaProjection permission required", Toast.LENGTH_LONG).show()
                stopSelf()
            }
        }

        return START_STICKY
    }

    private fun startOverlay(resultCode: Int, data: Intent) {
        // Create ESP overlay view
        overlayView = OverlayView(this)

        val overlayParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        overlayParams.gravity = Gravity.TOP or Gravity.START

        windowManager.addView(overlayView, overlayParams)

        // Create floating menu
        createFloatingMenu()

        // Start screen analysis
        startScreenAnalysis(resultCode, data)
    }

    private fun createFloatingMenu() {
        menuView = FloatingMenuView(this) { setting, value ->
            when (setting) {
                "esp" -> {
                    val enabled = value as? Boolean ?: return@FloatingMenuView
                    espEnabled = enabled
                    overlayView?.espEnabled = enabled
                }
                "box" -> {
                    val enabled = value as? Boolean ?: return@FloatingMenuView
                    boxEnabled = enabled
                    overlayView?.boxEnabled = enabled
                }
                "line" -> {
                    val enabled = value as? Boolean ?: return@FloatingMenuView
                    lineEnabled = enabled
                    overlayView?.lineEnabled = enabled
                }
                "health" -> {
                    val enabled = value as? Boolean ?: return@FloatingMenuView
                    healthEnabled = enabled
                    overlayView?.healthEnabled = enabled
                }
                "aimbot" -> {
                    val enabled = value as? Boolean ?: return@FloatingMenuView
                    aimbotEnabled = enabled
                }
                "fov" -> {
                    val fov = value as? Float ?: return@FloatingMenuView
                    aimFov = fov
                    overlayView?.aimFov = fov
                }
            }
        }

        val menuParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        menuParams.gravity = Gravity.TOP or Gravity.START
        menuParams.x = 50
        menuParams.y = 100

        windowManager.addView(menuView, menuParams)
    }

    private fun startScreenAnalysis(resultCode: Int, data: Intent) {
        screenAnalyzer = ScreenAnalyzer(this)
        screenAnalyzer?.onEnemiesDetected = { enemies ->
            overlayView?.detectedEnemies = enemies

            // Update aimbot with new targets
            if (aimbotEnabled) {
                AimbotService.instance?.updateTarget(enemies)
            }
        }
        screenAnalyzer?.start(resultCode, data)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SO2 Overlay Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Overlay service for Standoff 2"
            }

            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val stopIntent = Intent(this, OverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SO2 Overlay")
            .setContentText("Overlay is running")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .addAction(0, "Stop", stopPendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false

        overlayView?.let {
            windowManager.removeView(it)
            overlayView = null
        }

        menuView?.let {
            windowManager.removeView(it)
            menuView = null
        }

        screenAnalyzer?.stop()
        screenAnalyzer = null
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
