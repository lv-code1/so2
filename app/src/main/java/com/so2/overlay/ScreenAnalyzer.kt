package com.so2.overlay

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import org.opencv.android.Utils
import org.opencv.core.*
import org.opencv.imgproc.Imgproc

class ScreenAnalyzer(private val context: Context) {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private var screenWidth = 0
    private var screenHeight = 0
    private var screenDensity = 0

    // Данные для ESP
    var detectedEnemies: List<OverlayView.EnemyData> = emptyList()
    var onEnemiesDetected: ((List<OverlayView.EnemyData>) -> Unit)? = null

    // HSV диапазоны для поиска врагов (настраиваются под игру)
    private var enemyColorLower = Scalar(0.0, 100.0, 100.0) // красный
    private var enemyColorUpper = Scalar(10.0, 255.0, 255.0)

    fun start(resultCode: Int, data: Intent) {
        val metrics = DisplayMetrics()
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager.defaultDisplay.getMetrics(metrics)

        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        screenDensity = metrics.densityDpi

        val projectionManager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjection = projectionManager.getMediaProjection(resultCode, data)

        imageReader = ImageReader.newInstance(
            screenWidth, screenHeight,
            PixelFormat.RGBA_8888, 2
        )

        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "ScreenAnalyzer",
            screenWidth, screenHeight, screenDensity,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface, null, null
        )

        startAnalysisLoop()
    }

    private fun startAnalysisLoop() {
        val handler = Handler(Looper.getMainLooper())
        val runnable = object : Runnable {
            override fun run() {
                analyzeFrame()
                handler.postDelayed(this, 33) // ~30fps анализ
            }
        }
        handler.post(runnable)
    }

    private fun analyzeFrame() {
        val image = imageReader?.acquireLatestImage() ?: return

        val planes = image.planes
        val buffer = planes[0].buffer
        val pixelStride = planes[0].pixelStride
        val rowStride = planes[0].rowStride
        val rowPadding = rowStride - pixelStride * screenWidth

        // Создаём Bitmap
        val bitmap = Bitmap.createBitmap(
            screenWidth + rowPadding / pixelStride,
            screenHeight,
            Bitmap.Config.ARGB_8888
        )
        bitmap.copyPixelsFromBuffer(buffer)
        image.close()

        // Анализируем через OpenCV
        val enemies = detectEnemies(bitmap)

        detectedEnemies = enemies
        onEnemiesDetected?.invoke(enemies)
    }

    private fun detectEnemies(bitmap: Bitmap): List<OverlayView.EnemyData> {
        val enemies = mutableListOf<OverlayView.EnemyData>()

        try {
            // Bitmap -> Mat
            val mat = Mat()
            Utils.bitmapToMat(bitmap, mat)

            // RGBA -> RGB -> HSV
            val rgb = Mat()
            Imgproc.cvtColor(mat, rgb, Imgproc.COLOR_RGBA2RGB)
            val hsv = Mat()
            Imgproc.cvtColor(rgb, hsv, Imgproc.COLOR_RGB2HSV)

            // Маска по цвету врага
            val mask = Mat()
            Core.inRange(hsv, enemyColorLower, enemyColorUpper, mask)

            // Морфология для очистки шума
            val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(5.0, 5.0))
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_CLOSE, kernel)
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_OPEN, kernel)

            // Находим контуры
            val contours = mutableListOf<MatOfPoint>()
            val hierarchy = Mat()
            Imgproc.findContours(mask, contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)

            // Фильтруем по размеру и форме
            for (contour in contours) {
                val rect = Imgproc.boundingRect(contour)
                val area = rect.width * rect.height

                // Фильтр по минимальному размеру (убираем шум)
                if (area > 500 && rect.width > 20 && rect.height > 40) {
                    // Проверяем соотношение сторон (человек = выше чем шире)
                    val aspectRatio = rect.height.toFloat() / rect.width
                    if (aspectRatio > 1.5 && aspectRatio < 4.0) {

                        // Оценка дистанции по размеру
                        val distance = estimateDistance(rect.height)

                        enemies.add(
                            OverlayView.EnemyData(
                                x = rect.x.toFloat(),
                                y = rect.y.toFloat(),
                                width = rect.width.toFloat(),
                                height = rect.height.toFloat(),
                                health = 100f, // TODO: распознавание HP
                                isVisible = true,
                                distance = distance
                            )
                        )
                    }
                }
            }

            // Очистка
            mat.release()
            hsv.release()
            mask.release()
            hierarchy.release()

        } catch (e: Exception) {
            e.printStackTrace()
        }

        return enemies
    }

    private fun estimateDistance(enemyHeightPixels: Int): Float {
        // Простая оценка: чем меньше модель, тем дальше
        // Калибровка под стендофф нужна
        return 1000f / enemyHeightPixels
    }

    fun stop() {
        virtualDisplay?.release()
        imageReader?.close()
        mediaProjection?.stop()
    }
}
