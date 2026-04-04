package com.example.keyplus.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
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
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        keyDetector = KeyDetector()
        actionExecutor = ActionExecutor(this)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Toast.makeText(this, "KeyPlus无障碍服务已启动", Toast.LENGTH_SHORT).show()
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
                return false
            }
            KeyEvent.ACTION_UP -> {
                keyDetector.onVolumeDownKeyUp()
                return false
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
                actionExecutor.showFloatingWindow()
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
