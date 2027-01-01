package com.so2.overlay

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View

class FloatingMenuView(
    context: Context,
    private val onSettingChanged: (String, Any) -> Unit
) : View(context) {

    private val backgroundPaint = Paint().apply {
        color = Color.BLACK
        alpha = 180
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val borderPaint = Paint().apply {
        color = Color.CYAN
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
    }

    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 32f
        isAntiAlias = true
    }

    private val switchOnPaint = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val switchOffPaint = Paint().apply {
        color = Color.GRAY
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val switchTrackPaint = Paint().apply {
        color = Color.DKGRAY
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    // Menu state
    private var isExpanded = false
    private var menuWidth = 400
    private var menuHeight = 100

    // Settings
    private var espEnabled = true
    private var boxEnabled = true
    private var lineEnabled = true
    private var healthEnabled = true
    private var aimbotEnabled = false
    private var aimFov = 100f

    // Touch areas
    private val headerRect = RectF()
    private val espSwitchRect = RectF()
    private val boxSwitchRect = RectF()
    private val lineSwitchRect = RectF()
    private val healthSwitchRect = RectF()
    private val aimbotSwitchRect = RectF()
    private val fovSliderRect = RectF()

    // Dragging
    private var isDragging = false
    private var dragStartX = 0f
    private var dragStartY = 0f
    private var viewStartX = 0
    private var viewStartY = 0

    var onPositionChanged: ((Int, Int) -> Unit)? = null

    init {
        updateMenuSize()
    }

    private fun updateMenuSize() {
        menuHeight = if (isExpanded) 600 else 100
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = menuWidth.toFloat()
        val height = menuHeight.toFloat()

        // Draw background
        canvas.drawRoundRect(0f, 0f, width, height, 20f, 20f, backgroundPaint)
        canvas.drawRoundRect(0f, 0f, width, height, 20f, 20f, borderPaint)

        // Header
        headerRect.set(0f, 0f, width, 100f)
        canvas.drawText("SO2 Overlay", 20f, 65f, textPaint)

        // Expand/collapse indicator
        val indicator = if (isExpanded) "▼" else "▲"
        canvas.drawText(indicator, width - 60f, 65f, textPaint)

        if (isExpanded) {
            drawExpandedMenu(canvas)
        }
    }

    private fun drawExpandedMenu(canvas: Canvas) {
        var yPos = 140f

        // ESP Switch
        drawSwitch(canvas, "ESP", espEnabled, 20f, yPos, espSwitchRect)
        yPos += 80f

        // Box Switch
        drawSwitch(canvas, "Box", boxEnabled, 20f, yPos, boxSwitchRect)
        yPos += 80f

        // Line Switch
        drawSwitch(canvas, "Line", lineEnabled, 20f, yPos, lineSwitchRect)
        yPos += 80f

        // Health Switch
        drawSwitch(canvas, "Health", healthEnabled, 20f, yPos, healthSwitchRect)
        yPos += 80f

        // Aimbot Switch
        drawSwitch(canvas, "Aimbot", aimbotEnabled, 20f, yPos, aimbotSwitchRect)
        yPos += 80f

        // FOV Slider
        drawSlider(canvas, "FOV", aimFov, 50f, 300f, 20f, yPos, fovSliderRect)
    }

    private fun drawSwitch(
        canvas: Canvas,
        label: String,
        isOn: Boolean,
        x: Float,
        y: Float,
        rect: RectF
    ) {
        canvas.drawText(label, x, y + 35f, textPaint)

        val switchWidth = 80f
        val switchHeight = 40f
        val switchX = menuWidth - switchWidth - 30f

        rect.set(switchX, y, switchX + switchWidth, y + switchHeight)

        // Track
        canvas.drawRoundRect(rect, 20f, 20f, switchTrackPaint)

        // Thumb
        val thumbRadius = 15f
        val thumbX = if (isOn) rect.right - 25f else rect.left + 25f
        val thumbY = rect.centerY()
        canvas.drawCircle(thumbX, thumbY, thumbRadius, if (isOn) switchOnPaint else switchOffPaint)
    }

    private fun drawSlider(
        canvas: Canvas,
        label: String,
        value: Float,
        min: Float,
        max: Float,
        x: Float,
        y: Float,
        rect: RectF
    ) {
        canvas.drawText("$label: ${value.toInt()}", x, y + 35f, textPaint)

        val sliderWidth = menuWidth - 60f
        val sliderHeight = 20f

        rect.set(x + 20f, y + 50f, x + 20f + sliderWidth, y + 50f + sliderHeight)

        // Track
        canvas.drawRoundRect(rect, 10f, 10f, switchTrackPaint)

        // Fill
        val fillPercent = (value - min) / (max - min)
        val fillWidth = sliderWidth * fillPercent
        canvas.drawRoundRect(
            rect.left, rect.top,
            rect.left + fillWidth, rect.bottom,
            10f, 10f, switchOnPaint
        )

        // Thumb
        val thumbX = rect.left + fillWidth
        val thumbY = rect.centerY()
        canvas.drawCircle(thumbX, thumbY, 18f, switchOnPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                when {
                    headerRect.contains(event.x, event.y) -> {
                        isDragging = true
                        dragStartX = event.rawX
                        dragStartY = event.rawY
                        viewStartX = x.toInt()
                        viewStartY = y.toInt()
                        return true
                    }
                    espSwitchRect.contains(event.x, event.y) -> {
                        espEnabled = !espEnabled
                        onSettingChanged("esp", espEnabled)
                        invalidate()
                        return true
                    }
                    boxSwitchRect.contains(event.x, event.y) -> {
                        boxEnabled = !boxEnabled
                        onSettingChanged("box", boxEnabled)
                        invalidate()
                        return true
                    }
                    lineSwitchRect.contains(event.x, event.y) -> {
                        lineEnabled = !lineEnabled
                        onSettingChanged("line", lineEnabled)
                        invalidate()
                        return true
                    }
                    healthSwitchRect.contains(event.x, event.y) -> {
                        healthEnabled = !healthEnabled
                        onSettingChanged("health", healthEnabled)
                        invalidate()
                        return true
                    }
                    aimbotSwitchRect.contains(event.x, event.y) -> {
                        aimbotEnabled = !aimbotEnabled
                        onSettingChanged("aimbot", aimbotEnabled)
                        invalidate()
                        return true
                    }
                    fovSliderRect.contains(event.x, event.y) -> {
                        val percent = (event.x - fovSliderRect.left) / fovSliderRect.width()
                        aimFov = 50f + percent * 250f
                        onSettingChanged("fov", aimFov)
                        invalidate()
                        return true
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDragging) {
                    val dx = (event.rawX - dragStartX).toInt()
                    val dy = (event.rawY - dragStartY).toInt()
                    onPositionChanged?.invoke(viewStartX + dx, viewStartY + dy)
                    return true
                }
            }
            MotionEvent.ACTION_UP -> {
                if (isDragging) {
                    isDragging = false
                    // Toggle expand on tap (not drag)
                    val dx = kotlin.math.abs(event.rawX - dragStartX)
                    val dy = kotlin.math.abs(event.rawY - dragStartY)
                    if (dx < 10 && dy < 10 && headerRect.contains(event.x, event.y)) {
                        isExpanded = !isExpanded
                        updateMenuSize()
                        requestLayout()
                        invalidate()
                    }
                    return true
                }
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(menuWidth, menuHeight)
    }
}
