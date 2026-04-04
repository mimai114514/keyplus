package com.example.keyplus.utils

import android.os.Handler
import android.os.Looper

class KeyDetector {
    private var lastSosPressTime = 0L
    private var sosPressStartTime = 0L
    private var isSosKeyPressed = false
    private var isVolumeDownPressed = false
    private var pendingSinglePress = false
    private var pendingRunnable: Runnable? = null
    private var longPressTriggered = false
    private var longPressRunnable: Runnable? = null
    private var comboMode = false
    
    private val handler = Handler(Looper.getMainLooper())
    
    var onKeyActionListener: ((KeyAction) -> Unit)? = null
    
    companion object {
        private const val LONG_PRESS_THRESHOLD = 500L
        private const val DOUBLE_PRESS_THRESHOLD = 300L
    }

    fun onSosKeyDown() {
        sosPressStartTime = System.currentTimeMillis()
        isSosKeyPressed = true
        longPressTriggered = false
        
        if (isVolumeDownPressed) {
            enterComboMode()
            return
        }
        
        longPressRunnable = Runnable {
            if (isSosKeyPressed && !longPressTriggered && !comboMode) {
                longPressTriggered = true
                cancelPendingSinglePress()
                onKeyActionListener?.invoke(KeyAction.LONG_PRESS)
            }
        }
        handler.postDelayed(longPressRunnable!!, LONG_PRESS_THRESHOLD)
    }
    
    private fun enterComboMode() {
        comboMode = true
        cancelLongPressCheck()
        cancelPendingSinglePress()
    }

    fun onSosKeyUp(): KeyAction? {
        if (!isSosKeyPressed) return null
        
        isSosKeyPressed = false
        cancelLongPressCheck()
        
        if (comboMode) {
            if (!isVolumeDownPressed && !isSosKeyPressed) {
                comboMode = false
                return KeyAction.COMBO_PRESS
            }
            return null
        }
        
        if (longPressTriggered) {
            return null
        }
        
        val currentTime = System.currentTimeMillis()
        
        if (currentTime - lastSosPressTime < DOUBLE_PRESS_THRESHOLD) {
            cancelPendingSinglePress()
            lastSosPressTime = 0L
            return KeyAction.DOUBLE_PRESS
        }
        
        lastSosPressTime = currentTime
        
        pendingRunnable = Runnable {
            if (pendingSinglePress) {
                pendingSinglePress = false
                onKeyActionListener?.invoke(KeyAction.SINGLE_PRESS)
            }
        }
        pendingSinglePress = true
        handler.postDelayed(pendingRunnable!!, DOUBLE_PRESS_THRESHOLD)
        
        return null
    }
    
    private fun cancelLongPressCheck() {
        longPressRunnable?.let { handler.removeCallbacks(it) }
        longPressRunnable = null
    }
    
    private fun cancelPendingSinglePress() {
        pendingSinglePress = false
        pendingRunnable?.let { handler.removeCallbacks(it) }
        pendingRunnable = null
    }

    fun onVolumeDownKeyDown() {
        isVolumeDownPressed = true
        
        if (isSosKeyPressed && !comboMode) {
            enterComboMode()
        }
    }

    fun onVolumeDownKeyUp() {
        isVolumeDownPressed = false
        
        if (comboMode && !isSosKeyPressed && !isVolumeDownPressed) {
            comboMode = false
            onKeyActionListener?.invoke(KeyAction.COMBO_PRESS)
        }
    }

    fun reset() {
        cancelLongPressCheck()
        cancelPendingSinglePress()
        lastSosPressTime = 0L
        sosPressStartTime = 0L
        isSosKeyPressed = false
        isVolumeDownPressed = false
        longPressTriggered = false
        comboMode = false
    }
    
    fun isInComboMode(): Boolean = comboMode
}
