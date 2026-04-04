package com.example.keyplus.accessibility

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.keyplus.MainActivity
import com.example.keyplus.R
import com.example.keyplus.service.FloatingWindowService
import com.example.keyplus.utils.ActionExecutor
import com.example.keyplus.utils.KeyDetector
import com.example.keyplus.utils.KeyAction

class KeyPlusAccessibilityService : AccessibilityService() {

    private lateinit var keyDetector: KeyDetector
    private lateinit var actionExecutor: ActionExecutor
    private val handler = Handler(Looper.getMainLooper())

    companion object {
        private var instance: KeyPlusAccessibilityService? = null
        
        fun getInstance(): KeyPlusAccessibilityService? = instance
        
        fun isServiceEnabled(): Boolean = instance != null
        
        const val SOS_KEY_CODE = 133
        private const val NOTIFICATION_CHANNEL_ID = "keyplus_accessibility_channel"
        private const val NOTIFICATION_ID = 1000
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        keyDetector = KeyDetector()
        actionExecutor = ActionExecutor(this)
        
        keyDetector.onKeyActionListener = { action ->
            executeAction(action)
        }
        
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Toast.makeText(this, "KeyPlus无障碍服务已启动", Toast.LENGTH_SHORT).show()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "KeyPlus无障碍服务",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "KeyPlus无障碍服务运行中"
                setShowBadge(false)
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
            .setContentText("无障碍服务运行中")
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) return false
        
        val keyCode = event.keyCode
        val action = event.action
        
        when (keyCode) {
            SOS_KEY_CODE -> {
                return handleSosKey(event)
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                return handleVolumeDownKey(event)
            }
        }
        
        return false
    }

    private fun handleSosKey(event: KeyEvent): Boolean {
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                keyDetector.onSosKeyDown()
                return true
            }
            KeyEvent.ACTION_UP -> {
                val keyAction = keyDetector.onSosKeyUp()
                if (keyAction != null) {
                    executeAction(keyAction)
                }
                return true
            }
        }
        return false
    }

    private fun handleVolumeDownKey(event: KeyEvent): Boolean {
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                keyDetector.onVolumeDownKeyDown()
                return keyDetector.isInComboMode()
            }
            KeyEvent.ACTION_UP -> {
                keyDetector.onVolumeDownKeyUp()
                return keyDetector.isInComboMode()
            }
        }
        return false
    }

    private fun executeAction(action: KeyAction) {
        when (action) {
            KeyAction.SINGLE_PRESS -> {
                actionExecutor.lockScreen()
            }
            KeyAction.LONG_PRESS -> {
                actionExecutor.showPowerDialog()
            }
            KeyAction.DOUBLE_PRESS -> {
                actionExecutor.showRecents()
            }
            KeyAction.TRIPLE_PRESS -> {
                actionExecutor.takeScreenshot()
            }
            KeyAction.COMBO_PRESS -> {
                actionExecutor.takeScreenshot()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }

    override fun onInterrupt() {
        Toast.makeText(this, "KeyPlus无障碍服务被中断", Toast.LENGTH_SHORT).show()
    }
}
