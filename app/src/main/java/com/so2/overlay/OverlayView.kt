package com.so2.overlay

import android.content.Context
import android.graphics.*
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

    // Данные обнаруженных врагов (будет заполняться анализатором)
    var detectedEnemies: List<EnemyData> = emptyList()
    var screenWidth = 0
    var screenHeight = 0
    var aimFov = 100f

    data class EnemyData(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val health: Float, // 0-100
        val isVisible: Boolean,
        val distance: Float
    )

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        screenWidth = width
        screenHeight = height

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

    private fun drawEnemyESP(canvas: Canvas, enemy: EnemyData) {
        val left = enemy.x
        val top = enemy.y
        val right = enemy.x + enemy.width
        val bottom = enemy.y + enemy.height

        // Box ESP
        canvas.drawRect(left, top, right, bottom, boxPaint)

        // Line ESP (от низа экрана к врагу)
        val lineStartX = screenWidth / 2f
        val lineStartY = screenHeight.toFloat()
        val lineEndX = enemy.x + enemy.width / 2
        val lineEndY = enemy.y + enemy.height
        canvas.drawLine(lineStartX, lineStartY, lineEndX, lineEndY, linePaint)

        // Health bar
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

        // Текст с дистанцией
        canvas.drawText(
            "${enemy.distance.toInt()}m",
            left, bottom + 25,
            textPaint
        )
    }
}
