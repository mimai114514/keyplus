package com.example.keyplus.utils

class KeyDetector {
    private var lastSosPressTime = 0L
    private var sosPressStartTime = 0L
    private var isSosKeyPressed = false
    private var isVolumeDownPressed = false
    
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
            return KeyAction.COMBO_PRESS
        }
        
        if (pressDuration >= LONG_PRESS_THRESHOLD) {
            return KeyAction.LONG_PRESS
        }
        
        if (currentTime - lastSosPressTime < DOUBLE_PRESS_THRESHOLD) {
            lastSosPressTime = 0L
            return KeyAction.DOUBLE_PRESS
        }
        
        lastSosPressTime = currentTime
        return KeyAction.SINGLE_PRESS
    }

    fun onVolumeDownKeyDown() {
        isVolumeDownPressed = true
    }

    fun onVolumeDownKeyUp() {
        isVolumeDownPressed = false
    }

    fun reset() {
        lastSosPressTime = 0L
        sosPressStartTime = 0L
        isSosKeyPressed = false
        isVolumeDownPressed = false
    }
}
