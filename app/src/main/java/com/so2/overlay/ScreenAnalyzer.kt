package com.so2.overlay

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import org.opencv.android.Utils
import org.opencv.core.*
import org.opencv.imgproc.Imgproc
import java.nio.ByteBuffer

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

    // HSV диапазоны для поиска врагов
    private var enemyColorLower = Scalar(0.0, 100.0, 100.0)
    private var enemyColorUpper = Scalar(10.0, 255.0, 255.0)

    // Performance optimization
    private var isAnalyzing = false
    private var lastAnalysisTime = 0L
    private val analysisInterval = 66L // ~15fps instead of 30fps to reduce CPU load

    // Reusable Mats to prevent memory leaks
    private var reusableMat: Mat? = null
    private var reusableHsv: Mat? = null
    private var reusableMask: Mat? = null

    private val handler = Handler(Looper.getMainLooper())
    private var analysisRunnable: Runnable? = null

    private val TAG = "ScreenAnalyzer"

    fun start(resultCode: Int, data: Intent) {
        try {
            val metrics = DisplayMetrics()
            val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            windowManager.defaultDisplay.getMetrics(metrics)

            screenWidth = metrics.widthPixels
            screenHeight = metrics.heightPixels
            screenDensity = metrics.densityDpi

            val projectionManager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjection = projectionManager.getMediaProjection(resultCode, data)

            if (mediaProjection == null) {
                Log.e(TAG, "Failed to get MediaProjection")
                return
            }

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

            // Initialize reusable Mats
            reusableMat = Mat()
            reusableHsv = Mat()
            reusableMask = Mat()

            startAnalysisLoop()
            Log.i(TAG, "ScreenAnalyzer started successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting ScreenAnalyzer", e)
        }
    }

    private fun startAnalysisLoop() {
        analysisRunnable = object : Runnable {
            override fun run() {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastAnalysisTime >= analysisInterval && !isAnalyzing) {
                    isAnalyzing = true
                    lastAnalysisTime = currentTime
                    analyzeFrame()
                    isAnalyzing = false
                }
                handler.postDelayed(this, 16) // Check every 16ms but only analyze at interval
            }
        }
        handler.post(analysisRunnable!!)
    }

    private fun analyzeFrame() {
        var image: Image? = null
        var bitmap: Bitmap? = null

        try {
            image = imageReader?.acquireLatestImage() ?: return

            val planes = image.planes
            val buffer: ByteBuffer = planes[0].buffer
            val pixelStride = planes[0].pixelStride
            val rowStride = planes[0].rowStride
            val rowPadding = rowStride - pixelStride * screenWidth

            bitmap = Bitmap.createBitmap(
                screenWidth + rowPadding / pixelStride,
                screenHeight,
                Bitmap.Config.ARGB_8888
            )
            bitmap.copyPixelsFromBuffer(buffer)

            // Анализируем через OpenCV
            val enemies = detectEnemies(bitmap)

            detectedEnemies = enemies
            onEnemiesDetected?.invoke(enemies)

        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing frame", e)
        } finally {
            image?.close()
            bitmap?.recycle()
        }
    }

    private fun detectEnemies(bitmap: Bitmap): List<OverlayView.EnemyData> {
        val enemies = mutableListOf<OverlayView.EnemyData>()

        try {
            // Bitmap -> Mat (reuse)
            val mat = reusableMat ?: Mat().also { reusableMat = it }
            Utils.bitmapToMat(bitmap, mat)

            // RGBA -> HSV (reuse)
            val hsv = reusableHsv ?: Mat().also { reusableHsv = it }
            Imgproc.cvtColor(mat, hsv, Imgproc.COLOR_RGBA2HSV)

            // Маска по цвету врага (reuse)
            val mask = reusableMask ?: Mat().also { reusableMask = it }
            Core.inRange(hsv, enemyColorLower, enemyColorUpper, mask)

            // Морфология для очистки шума
            val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(5.0, 5.0))
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_CLOSE, kernel)
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_OPEN, kernel)
            kernel.release()

            // Находим контуры
            val contours = mutableListOf<MatOfPoint>()
            val hierarchy = Mat()
            Imgproc.findContours(mask, contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)

            // Фильтруем по размеру и форме
            for (contour in contours) {
                val rect = Imgproc.boundingRect(contour)
                val area = rect.width * rect.height

                if (area > 500 && rect.width > 20 && rect.height > 40) {
                    val aspectRatio = rect.height.toFloat() / rect.width
                    if (aspectRatio > 1.5 && aspectRatio < 4.0) {
                        val distance = estimateDistance(rect.height)

                        enemies.add(
                            OverlayView.EnemyData(
                                x = rect.x.toFloat(),
                                y = rect.y.toFloat(),
                                width = rect.width.toFloat(),
                                height = rect.height.toFloat(),
                                health = 100f,
                                isVisible = true,
                                distance = distance
                            )
                        )
                    }
                }
                contour.release()
            }

            hierarchy.release()

        } catch (e: Exception) {
            Log.e(TAG, "Error detecting enemies", e)
        }

        return enemies
    }

    private fun estimateDistance(enemyHeightPixels: Int): Float {
        return 1000f / enemyHeightPixels
    }

    fun stop() {
        try {
            analysisRunnable?.let { handler.removeCallbacks(it) }
            analysisRunnable = null

            virtualDisplay?.release()
            virtualDisplay = null

            imageReader?.close()
            imageReader = null

            mediaProjection?.stop()
            mediaProjection = null

            // Release reusable Mats
            reusableMat?.release()
            reusableMat = null

            reusableHsv?.release()
            reusableHsv = null

            reusableMask?.release()
            reusableMask = null

            Log.i(TAG, "ScreenAnalyzer stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping ScreenAnalyzer", e)
        }
    }
}
