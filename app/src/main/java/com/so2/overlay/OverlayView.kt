package com.so2.overlay

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View

class OverlayView(context: Context) : View(context) {

    private val boxPaint = Paint().apply {
        color = Color.RED
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
    }

    private val linePaint = Paint().apply {
        color = Color.YELLOW
        style = Paint.Style.STROKE
        strokeWidth = 2f
        isAntiAlias = true
    }

    private val healthPaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 28f
        isAntiAlias = true
    }

    private val fovPaint = Paint().apply {
        color = Color.CYAN
        style = Paint.Style.STROKE
        strokeWidth = 2f
        alpha = 100
    }

    private val backgroundPaint = Paint().apply {
        color = Color.BLACK
        alpha = 30
        style = Paint.Style.FILL
    }

    // Settings
    var espEnabled = true
    var boxEnabled = true
    var lineEnabled = true
    var healthEnabled = true
    var aimFov = 100f

    // Данные обнаруженных врагов
    var detectedEnemies: List<EnemyData> = emptyList()
    var screenWidth = 0
    var screenHeight = 0

    // Touch handling for menu
    private var onSettingsClick: (() -> Unit)? = null
    private var settingsButtonRect = RectF()

    data class EnemyData(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val health: Float,
        val isVisible: Boolean,
        val distance: Float
    )

    fun setOnSettingsClickListener(listener: () -> Unit) {
        onSettingsClick = listener
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        screenWidth = width
        screenHeight = height

        if (!espEnabled) return

        // Draw settings button
        drawSettingsButton(canvas)

        // Рисуем FOV круг для aimbot
        if (aimFov > 0) {
            val centerX = screenWidth / 2f
            val centerY = screenHeight / 2f
            canvas.drawCircle(centerX, centerY, aimFov, fovPaint)
        }

        // Рисуем ESP для каждого врага
        for (enemy in detectedEnemies) {
            if (enemy.isVisible) {
                drawEnemyESP(canvas, enemy)
            }
        }
    }

    private fun drawSettingsButton(canvas: Canvas) {
        val buttonSize = 80f
        val margin = 20f

        settingsButtonRect.set(
            margin,
            margin,
            margin + buttonSize,
            margin + buttonSize
        )

        // Background
        canvas.drawRoundRect(settingsButtonRect, 15f, 15f, backgroundPaint)

        // Icon (gear symbol simplified)
        val centerX = settingsButtonRect.centerX()
        val centerY = settingsButtonRect.centerY()
        val radius = 25f

        canvas.drawCircle(centerX, centerY, radius, fovPaint)
        canvas.drawCircle(centerX, centerY, radius * 0.4f, fovPaint)
    }

    private fun drawEnemyESP(canvas: Canvas, enemy: EnemyData) {
        val left = enemy.x
        val top = enemy.y
        val right = enemy.x + enemy.width
        val bottom = enemy.y + enemy.height

        // Box ESP
        if (boxEnabled) {
            canvas.drawRect(left, top, right, bottom, boxPaint)
        }

        // Line ESP
        if (lineEnabled) {
            val lineStartX = screenWidth / 2f
            val lineStartY = screenHeight.toFloat()
            val lineEndX = enemy.x + enemy.width / 2
            val lineEndY = enemy.y + enemy.height
            canvas.drawLine(lineStartX, lineStartY, lineEndX, lineEndY, linePaint)
        }

        // Health bar
        if (healthEnabled) {
            val healthBarWidth = enemy.width
            val healthBarHeight = 8f
            val healthPercent = enemy.health / 100f

            // Фон health bar
            healthPaint.color = Color.BLACK
            canvas.drawRect(left, top - 15, right, top - 15 + healthBarHeight, healthPaint)

            // Заполнение health bar
            healthPaint.color = when {
                healthPercent > 0.6f -> Color.GREEN
                healthPercent > 0.3f -> Color.YELLOW
                else -> Color.RED
            }
            canvas.drawRect(
                left, top - 15,
                left + healthBarWidth * healthPercent,
                top - 15 + healthBarHeight,
                healthPaint
            )
        }

        // Текст с дистанцией
        canvas.drawText(
            "${enemy.distance.toInt()}m",
            left, bottom + 25,
            textPaint
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (settingsButtonRect.contains(event.x, event.y)) {
                    onSettingsClick?.invoke()
                    return true
                }
            }
        }
        return super.onTouchEvent(event)
    }
}
