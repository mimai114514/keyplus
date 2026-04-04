package com.example.keyplus.utils

import android.os.Handler
import android.os.Looper

class KeyDetector {
    private var pressCount = 0
    private var isSosKeyPressed = false
    private var isVolumeDownPressed = false
    private var longPressTriggered = false
    private var longPressRunnable: Runnable? = null
    private var comboMode = false
    private var multiPressRunnable: Runnable? = null
    
    private val handler = Handler(Looper.getMainLooper())
    
    var onKeyActionListener: ((KeyAction) -> Unit)? = null
    
    companion object {
        private const val LONG_PRESS_THRESHOLD = 500L
        private const val MULTI_PRESS_THRESHOLD = 300L
    }

    fun onSosKeyDown() {
        isSosKeyPressed = true
        longPressTriggered = false
        
        if (isVolumeDownPressed) {
            enterComboMode()
            return
        }
        
        if (pressCount == 0) {
            longPressRunnable = Runnable {
                if (isSosKeyPressed && !longPressTriggered && !comboMode) {
                    longPressTriggered = true
                    cancelMultiPressCheck()
                    pressCount = 0
                    onKeyActionListener?.invoke(KeyAction.LONG_PRESS)
                }
            }
            handler.postDelayed(longPressRunnable!!, LONG_PRESS_THRESHOLD)
        }
    }
    
    private fun enterComboMode() {
        comboMode = true
        cancelLongPressCheck()
        cancelMultiPressCheck()
        pressCount = 0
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
        
        pressCount++
        
        cancelMultiPressCheck()
        
        multiPressRunnable = Runnable {
            when (pressCount) {
                1 -> onKeyActionListener?.invoke(KeyAction.SINGLE_PRESS)
                2 -> onKeyActionListener?.invoke(KeyAction.DOUBLE_PRESS)
                3 -> onKeyActionListener?.invoke(KeyAction.TRIPLE_PRESS)
            }
            pressCount = 0
        }
        handler.postDelayed(multiPressRunnable!!, MULTI_PRESS_THRESHOLD)
        
        return null
    }
    
    private fun cancelLongPressCheck() {
        longPressRunnable?.let { handler.removeCallbacks(it) }
        longPressRunnable = null
    }
    
    private fun cancelMultiPressCheck() {
        multiPressRunnable?.let { handler.removeCallbacks(it) }
        multiPressRunnable = null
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
        cancelMultiPressCheck()
        pressCount = 0
        isSosKeyPressed = false
        isVolumeDownPressed = false
        longPressTriggered = false
        comboMode = false
    }
    
    fun isInComboMode(): Boolean = comboMode
}
