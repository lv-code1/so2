package com.so2.overlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

class AimbotService : AccessibilityService() {

    private var screenWidth = 0
    private var screenHeight = 0
    private var aimFov = 100f
    private var aimSpeed = 0.5f
    private var aimSmoothness = 0.3f

    private var targetEnemy: OverlayView.EnemyData? = null
    private var isAiming = false
    private var lastAimTime = 0L

    companion object {
        var instance: AimbotService? = null
        private const val TAG = "AimbotService"
        private const val AIM_DELAY = 50L // ms between aim updates
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this

        val metrics = DisplayMetrics()
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager.defaultDisplay.getMetrics(metrics)
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels

        Log.i(TAG, "AimbotService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Можно отслеживать события игры
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        Log.i(TAG, "AimbotService destroyed")
    }

    fun updateTarget(enemies: List<OverlayView.EnemyData>) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastAimTime < AIM_DELAY) return

        val centerX = screenWidth / 2f
        val centerY = screenHeight / 2f

        targetEnemy = enemies
            .filter { isInFov(it, centerX, centerY) }
            .minByOrNull { it.distance }

        if (targetEnemy != null && !isAiming) {
            aimAt(targetEnemy!!)
            lastAimTime = currentTime
        }
    }

    private fun isInFov(enemy: OverlayView.EnemyData, centerX: Float, centerY: Float): Boolean {
        val enemyCenterX = enemy.x + enemy.width / 2
        val enemyCenterY = enemy.y + enemy.height / 2

        val dx = enemyCenterX - centerX
        val dy = enemyCenterY - centerY
        val distance = kotlin.math.sqrt(dx * dx + dy * dy)

        return distance <= aimFov
    }

    private fun aimAt(enemy: OverlayView.EnemyData) {
        isAiming = true

        val centerX = screenWidth / 2f
        val centerY = screenHeight / 2f

        val enemyCenterX = enemy.x + enemy.width / 2
        val enemyCenterY = enemy.y + enemy.height / 2

        // Смещение для свайпа с учётом плавности
        val deltaX = (enemyCenterX - centerX) * aimSpeed * aimSmoothness
        val deltaY = (enemyCenterY - centerY) * aimSpeed * aimSmoothness

        // Создаём жест свайпа
        val path = Path()
        path.moveTo(centerX, centerY)
        path.lineTo(centerX + deltaX, centerY + deltaY)

        val gestureBuilder = GestureDescription.Builder()
        gestureBuilder.addStroke(GestureDescription.StrokeDescription(path, 0, 30))

        try {
            dispatchGesture(gestureBuilder.build(), object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    isAiming = false
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    isAiming = false
                }
            }, null)
        } catch (e: Exception) {
            Log.e(TAG, "Error dispatching gesture", e)
            isAiming = false
        }
    }

    fun setAimFov(fov: Float) {
        aimFov = fov
    }

    fun setAimSpeed(speed: Float) {
        aimSpeed = speed
    }

    fun setAimSmoothness(smoothness: Float) {
        aimSmoothness = smoothness
    }
}
