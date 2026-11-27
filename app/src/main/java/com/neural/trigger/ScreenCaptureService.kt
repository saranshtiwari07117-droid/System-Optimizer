package com.neural.trigger

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.util.DisplayMetrics
import android.view.WindowManager
import kotlin.math.abs

class ScreenCaptureService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var backgroundThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null
    private var lastSwipeTime = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "START_CAPTURE") {
            startForeground(1, createStealthNotification())
            val resultCode = intent.getIntExtra("RESULT_CODE", 0)
            val dataIntent = intent.getParcelableExtra<Intent>("DATA_INTENT")
            if (dataIntent != null) {
                setupMediaProjection(resultCode, dataIntent)
            }
        }
        return START_STICKY
    }

    private fun setupMediaProjection(resultCode: Int, data: Intent) {
        val projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjection = projectionManager.getMediaProjection(resultCode, data)

        val metrics = DisplayMetrics()
        val windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager.defaultDisplay.getRealMetrics(metrics)

        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3)
        
        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "ScreenCapture", width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface, null, null
        )

        backgroundThread = HandlerThread("ImageProcessing").also { it.start() }
        backgroundHandler = Handler(backgroundThread!!.looper)

        imageReader?.setOnImageAvailableListener({ reader ->
            val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * width

                val bitmap = Bitmap.createBitmap(width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888)
                bitmap.copyPixelsFromBuffer(buffer)
                
                backgroundHandler?.post { smartScanAndAim(bitmap) }
                
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                image.close()
            }
        }, backgroundHandler)
    }

    private fun smartScanAndAim(bitmap: Bitmap) {
        val prefs = getSharedPreferences("NeuralPrefs", MODE_PRIVATE)
        val targetHex = prefs.getString("colorHex", "#FF2A2A") ?: "#FF2A2A"
        val tolerance = prefs.getInt("tolerance", 40)
        val boxSize = prefs.getInt("boxSize", 200) 

        val cx = bitmap.width / 2
        val cy = bitmap.height / 2
        val half = boxSize / 2
        val targetColor = Color.parseColor(targetHex)

        var minY = Int.MAX_VALUE 
        var targetX = -1

        for (y in (cy - half) until (cy + half) step 2) {
            for (x in (cx - half) until (cx + half) step 2) {
                val pixel = bitmap.getPixel(x, y)
                val rDiff = abs(Color.red(pixel) - Color.red(targetColor))
                val gDiff = abs(Color.green(pixel) - Color.green(targetColor))
                val bDiff = abs(Color.blue(pixel) - Color.blue(targetColor))

                if (rDiff <= tolerance && gDiff <= tolerance && bDiff <= tolerance) {
                    if (y < minY) {
                        minY = y
                        targetX = x
                    }
                }
            }
        }

        if (minY != Int.MAX_VALUE && targetX != -1) {
            val currentTime = System.currentTimeMillis()
            val cooldown = prefs.getInt("cooldown", 250).toLong() 
            
            if (currentTime - lastSwipeTime >= cooldown) {
                lastSwipeTime = currentTime
                SwipeAccessibilityService.instance?.performHumanSwipe(targetX.toFloat(), minY.toFloat())
            }
        }
        
        bitmap.recycle()
    }

    private fun createStealthNotification(): Notification {
        val channelId = "sys_opt_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "System Optimizer", NotificationManager.IMPORTANCE_MIN)
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
        return Notification.Builder(this, channelId)
            .setContentTitle("System Optimizer") 
            .setContentText("Optimizing memory...")
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        virtualDisplay?.release()
        mediaProjection?.stop()
        imageReader?.close()
        backgroundThread?.quitSafely()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
