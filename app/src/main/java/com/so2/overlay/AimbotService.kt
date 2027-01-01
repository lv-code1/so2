package com.so2.overlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.Display
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

class AimbotService : AccessibilityService() {

    private var screenWidth = 0
    private var screenHeight = 0
    private var aimFov = 100f
    private var aimSpeed = 0.5f

    private var targetEnemy: OverlayView.EnemyData? = null
    private var isAiming = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        val metrics = android.util.DisplayMetrics()
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager.defaultDisplay.getMetrics(metrics)
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Можно отслеживать события игры
    }

    override fun onInterrupt() {}

    fun updateTarget(enemies: List<OverlayView.EnemyData>) {
        // Выбираем ближайшего врага в FOV
        val centerX = screenWidth / 2f
        val centerY = screenHeight / 2f

        targetEnemy = enemies
            .filter { isInFov(it, centerX, centerY) }
            .minByOrNull { it.distance }

        if (targetEnemy != null && !isAiming) {
            aimAt(targetEnemy!!)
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

        // Смещение для свайпа
        val deltaX = (enemyCenterX - centerX) * aimSpeed
        val deltaY = (enemyCenterY - centerY) * aimSpeed

        // Создаём жест свайпа (имитация драга для наведения)
        val path = Path()
        path.moveTo(centerX, centerY)
        path.lineTo(centerX + deltaX, centerY + deltaY)

        val gestureBuilder = GestureDescription.Builder()
        gestureBuilder.addStroke(GestureDescription.StrokeDescription(path, 0, 50))

        dispatchGesture(gestureBuilder.build(), object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                isAiming = false
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                isAiming = false
            }
        }, null)
    }

    // Настройки aimbot
    fun setAimFov(fov: Float) {
        aimFov = fov
    }

    fun setAimSpeed(speed: Float) {
        aimSpeed = speed
    }
}
