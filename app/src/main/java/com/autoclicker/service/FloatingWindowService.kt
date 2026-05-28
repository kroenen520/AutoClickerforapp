package com.autoclicker.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.autoclicker.MainActivity
import com.autoclicker.R
import java.util.Random
import kotlin.math.abs

/**
 * 悬浮窗服务 - 显示准星和控制球
 */
class FloatingWindowService : Service() {

    companion object {
        const val ACTION_START = "com.autoclicker.action.START"
        const val ACTION_STOP = "com.autoclicker.action.STOP"
        
        @Volatile
        var isRunning = false
            private set
        
        @Volatile
        var instance: FloatingWindowService? = null
            private set
    }

    private lateinit var windowManager: WindowManager
    private lateinit var controlBallView: View
    private lateinit var crosshairView: View
    
    private var isServiceRunning = false
    private var isAutoClicking = false
    private val handler = Handler(Looper.getMainLooper())
    private val random = Random()
    
    // 准星位置
    private var crosshairX = 0
    private var crosshairY = 0
    private var isCrosshairInitialized = false
    
    // 控制球位置
    private var controlBallX = 100
    private var controlBallY = 200
    
    // 控制球是否隐藏在边缘
    private var isHidden = false
    
    // 点击间隔（毫秒）
    private val minInterval = 1000L
    private val maxInterval = 2000L
    
    // 最大偏移量（像素）
    private val maxOffset = 15

    override fun onCreate() {
        super.onCreate()
        instance = this
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
        
        createControlBall()
        createCrosshair()
        
        isServiceRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                if (!isServiceRunning) {
                    // 服务已在onCreate中初始化
                }
            }
            ACTION_STOP -> {
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        stopAutoClick()
        
        if (::controlBallView.isInitialized) {
            windowManager.removeView(controlBallView)
        }
        if (::crosshairView.isInitialized) {
            windowManager.removeView(crosshairView)
        }
        
        isServiceRunning = false
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "自动点击器服务",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )
        
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("自动点击器")
            .setContentText(if (isAutoClicking) "运行中" else "已暂停")
            .setSmallIcon(android.R.drawable.ic_menu_myplaces)
            .setContentIntent(pendingIntent)
            .build()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createControlBall() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = controlBallX
            y = controlBallY
        }

        controlBallView = createControlBallLayout()
        windowManager.addView(controlBallView, params)
        
        // 设置拖拽和点击逻辑
        setupControlBallTouch(params)
    }

    private fun createControlBallLayout(): View {
        val container = FrameLayout(this)
        
        val ball = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_menu_myplaces)
            setBackgroundColor(0x80000000.toInt())
            val size = (48 * resources.displayMetrics.density).toInt()
            layoutParams = FrameLayout.LayoutParams(size, size)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(8, 8, 8, 8)
        }
        
        container.addView(ball)
        return container
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupControlBallTouch(params: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false
        var touchStartTime = 0L

        controlBallView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    touchStartTime = System.currentTimeMillis()
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initialTouchX
                    val dy = event.rawY - initialTouchY
                    
                    if (abs(dx) > 10 || abs(dy) > 10) {
                        isDragging = true
                    }
                    
                    params.x = initialX + dx.toInt()
                    params.y = initialY + dy.toInt()
                    windowManager.updateViewLayout(controlBallView, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val touchDuration = System.currentTimeMillis() - touchStartTime
                    
                    if (!isDragging && touchDuration < 200) {
                        // 短点击 - 切换自动点击状态
                        toggleAutoClick()
                    } else if (isDragging) {
                        // 拖拽结束 - 检查是否靠近边缘
                        handleEdgeHide(params)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun handleEdgeHide(params: WindowManager.LayoutParams) {
        val screenWidth = resources.displayMetrics.widthPixels
        val edgeThreshold = (30 * resources.displayMetrics.density).toInt()
        
        if (params.x < edgeThreshold) {
            // 靠近左边缘，隐藏
            params.x = -params.width / 2 + edgeThreshold / 2
            isHidden = true
        } else if (params.x > screenWidth - edgeThreshold) {
            // 靠近右边缘，隐藏
            params.x = screenWidth - params.width / 2 - edgeThreshold / 2
            isHidden = true
        } else {
            isHidden = false
        }
        
        controlBallX = params.x
        controlBallY = params.y
        windowManager.updateViewLayout(controlBallView, params)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createCrosshair() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (resources.displayMetrics.widthPixels / 2) - 25
            y = (resources.displayMetrics.heightPixels / 2) - 25
        }

        crosshairView = createCrosshairLayout()
        windowManager.addView(crosshairView, params)
        
        // 设置拖拽逻辑
        setupCrosshairTouch(params)
    }

    private fun createCrosshairLayout(): View {
        val container = FrameLayout(this)
        
        val crosshair = ImageView(this).apply {
            val size = (50 * resources.displayMetrics.density).toInt()
            layoutParams = FrameLayout.LayoutParams(size, size)
            setImageBitmap(createCrosshairBitmap(size))
        }
        
        container.addView(crosshair)
        return container
    }

    private fun createCrosshairBitmap(size: Int): android.graphics.Bitmap {
        val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint().apply {
            color = 0xFFFF0000.toInt() // 红色
            strokeWidth = 3f
            style = android.graphics.Paint.Style.STROKE
            isAntiAlias = true
        }
        
        val centerX = size / 2f
        val centerY = size / 2f
        val radius = size / 3f
        
        // 绘制圆形
        canvas.drawCircle(centerX, centerY, radius, paint)
        
        // 绘制十字线
        canvas.drawLine(centerX, 0f, centerX, size.toFloat(), paint)
        canvas.drawLine(0f, centerY, size.toFloat(), centerY, paint)
        
        // 绘制中心点
        paint.style = android.graphics.Paint.Style.FILL
        canvas.drawCircle(centerX, centerY, 5f, paint)
        
        return bitmap
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupCrosshairTouch(params: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        crosshairView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(crosshairView, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    // 记录准星位置
                    crosshairX = params.x + crosshairView.width / 2
                    crosshairY = params.y + crosshairView.height / 2
                    isCrosshairInitialized = true
                    true
                }
                else -> false
            }
        }
    }

    private fun toggleAutoClick() {
        if (isAutoClicking) {
            stopAutoClick()
        } else {
            startAutoClick()
        }
    }

    private fun startAutoClick() {
        if (!isCrosshairInitialized) {
            // 如果准星位置未初始化，使用当前显示位置
            crosshairX = (resources.displayMetrics.widthPixels / 2)
            crosshairY = (resources.displayMetrics.heightPixels / 2)
            isCrosshairInitialized = true
        }
        
        isAutoClicking = true
        isRunning = true
        updateNotification()
        scheduleNextClick()
    }

    private fun stopAutoClick() {
        isAutoClicking = false
        isRunning = false
        handler.removeCallbacks(clickRunnable)
        updateNotification()
    }

    private fun scheduleNextClick() {
        if (!isAutoClicking) return
        
        val interval = minInterval + random.nextLong() % (maxInterval - minInterval)
        handler.postDelayed(clickRunnable, interval)
    }

    private val clickRunnable = object : Runnable {
        override fun run() {
            if (!isAutoClicking) return
            
            // 执行带随机偏移的点击
            AutoClickAccessibilityService.instance?.performClickWithRandomOffset(
                crosshairX.toFloat(),
                crosshairY.toFloat(),
                maxOffset
            )
            
            // 安排下一次点击
            scheduleNextClick()
        }
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, createNotification())
    }

    private companion object {
        const val CHANNEL_ID = "autoclicker_service"
        const val NOTIFICATION_ID = 1
    }
}
