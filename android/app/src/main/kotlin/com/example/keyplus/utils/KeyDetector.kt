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
    
    private val handler = Handler(Looper.getMainLooper())
    
    var onKeyActionListener: ((KeyAction) -> Unit)? = null
    
    companion object {
        private const val LONG_PRESS_THRESHOLD = 500L
        private const val DOUBLE_PRESS_THRESHOLD = 300L
    }

    fun onSosKeyDown() {
        sosPressStartTime = System.currentTimeMillis()
        isSosKeyPressed = true
    }

    fun onSosKeyUp(): KeyAction? {
        if (!isSosKeyPressed) return null
        
        isSosKeyPressed = false
        val pressDuration = System.currentTimeMillis() - sosPressStartTime
        val currentTime = System.currentTimeMillis()
        
        if (isVolumeDownPressed) {
            cancelPendingSinglePress()
            return KeyAction.COMBO_PRESS
        }
        
        if (pressDuration >= LONG_PRESS_THRESHOLD) {
            cancelPendingSinglePress()
            return KeyAction.LONG_PRESS
        }
        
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
    
    private fun cancelPendingSinglePress() {
        pendingSinglePress = false
        pendingRunnable?.let { handler.removeCallbacks(it) }
        pendingRunnable = null
    }

    fun onVolumeDownKeyDown() {
        isVolumeDownPressed = true
    }

    fun onVolumeDownKeyUp() {
        isVolumeDownPressed = false
    }

    fun reset() {
        cancelPendingSinglePress()
        lastSosPressTime = 0L
        sosPressStartTime = 0L
        isSosKeyPressed = false
        isVolumeDownPressed = false
    }
}
