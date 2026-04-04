package com.example.keyplus.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.keyplus.MainActivity
import com.example.keyplus.R

class FloatingWindowService : android.app.Service() {
    
    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private var isShowing = false
    private val handler = Handler(Looper.getMainLooper())
    
    companion object {
        const val ACTION_SHOW = "com.example.keyplus.SHOW_FLOATING"
        const val ACTION_HIDE = "com.example.keyplus.HIDE_FLOATING"
        private const val NOTIFICATION_CHANNEL_ID = "floating_window_channel"
        private const val NOTIFICATION_ID = 1001
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SHOW -> showFloatingWindow()
            ACTION_HIDE -> hideFloatingWindow()
        }
        return START_NOT_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "悬浮窗服务",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "KeyPlus悬浮窗服务通知"
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        
        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle("KeyPlus")
            .setContentText("悬浮窗正在运行")
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    @SuppressLint("ClickableViewAccessibility", "InflateParams")
    private fun showFloatingWindow() {
        if (isShowing) {
            bringToFront()
            return
        }
        
        startForeground(NOTIFICATION_ID, createNotification())
        
        val layoutParams = WindowManager.LayoutParams(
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
            x = 100
            y = 200
        }
        
        floatingView = createFloatingView(layoutParams)
        
        try {
            windowManager?.addView(floatingView, layoutParams)
            isShowing = true
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "无法显示悬浮窗，请检查权限", Toast.LENGTH_SHORT).show()
        }
    }
    
    @SuppressLint("ClickableViewAccessibility")
    private fun createFloatingView(layoutParams: WindowManager.LayoutParams): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xE0000000.toInt())
            setPadding(16, 16, 16, 16)
        }
        
        val titleView = TextView(this).apply {
            text = "KeyPlus 快捷操作"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 16f
            setPadding(0, 0, 0, 16)
        }
        container.addView(titleView)
        
        val buttons = listOf(
            "锁屏" to { lockScreen() },
            "电源菜单" to { showPowerDialog() },
            "截图" to { takeScreenshot() },
            "关闭" to { hideFloatingWindow() }
        )
        
        buttons.forEach { (text, action) ->
            val button = TextView(this).apply {
                this.text = text
                setTextColor(0xFFFFFFFF.toInt())
                textSize = 14f
                setPadding(24, 16, 24, 16)
                setOnTouchListener { v, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            setBackgroundColor(0x40FFFFFF)
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            setBackgroundColor(0x00000000)
                            action()
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            setBackgroundColor(0x00000000)
                            true
                        }
                        else -> false
                    }
                }
            }
            container.addView(button)
        }
        
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false
        
        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) {
                        isDragging = true
                    }
                    if (isDragging) {
                        layoutParams.x = initialX + dx
                        layoutParams.y = initialY + dy
                        windowManager?.updateViewLayout(floatingView, layoutParams)
                    }
                    true
                }
                else -> false
            }
        }
        
        return container
    }
    
    private fun bringToFront() {
        floatingView?.let {
            it.alpha = 1f
        }
    }
    
    private fun lockScreen() {
        com.example.keyplus.accessibility.KeyPlusAccessibilityService.getInstance()
            ?.let { service ->
                com.example.keyplus.utils.ActionExecutor(service).lockScreen()
            }
    }
    
    private fun showPowerDialog() {
        com.example.keyplus.accessibility.KeyPlusAccessibilityService.getInstance()
            ?.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
    }
    
    private fun takeScreenshot() {
        com.example.keyplus.accessibility.KeyPlusAccessibilityService.getInstance()
            ?.let { service ->
                com.example.keyplus.utils.ActionExecutor(service).takeScreenshot()
            }
    }

    private fun hideFloatingWindow() {
        floatingView?.let {
            try {
                windowManager?.removeView(it)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            floatingView = null
        }
        isShowing = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        hideFloatingWindow()
    }

    override fun onBind(intent: Intent?): android.os.IBinder? = null
}
