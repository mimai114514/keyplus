package com.example.keyplus.utils

import android.accessibilityservice.AccessibilityService
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.hardware.HardwareBuffer
import android.media.MediaActionSound
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.WindowMetrics
import android.widget.Toast
import com.example.keyplus.accessibility.KeyPlusAccessibilityService
import com.example.keyplus.receiver.DeviceAdminReceiver
import com.example.keyplus.service.FloatingWindowService

class ActionExecutor(private val service: KeyPlusAccessibilityService) {
    
    private val devicePolicyManager: DevicePolicyManager by lazy {
        service.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    }
    
    private val deviceAdminComponent: ComponentName by lazy {
        ComponentName(service, DeviceAdminReceiver::class.java)
    }
    
    private val handler = Handler(Looper.getMainLooper())

    fun lockScreen() {
        if (devicePolicyManager.isAdminActive(deviceAdminComponent)) {
            devicePolicyManager.lockNow()
        } else {
            handler.post {
                Toast.makeText(
                    service,
                    "请先激活设备管理员权限以使用锁屏功能",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun showPowerDialog() {
        service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
    }

    fun showFloatingWindow() {
        val intent = Intent(service, FloatingWindowService::class.java).apply {
            action = FloatingWindowService.ACTION_SHOW
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            service.startForegroundService(intent)
        } else {
            service.startService(intent)
        }
    }

    fun takeScreenshot() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            takeScreenshotApi30()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            takeScreenshotApi28()
        } else {
            handler.post {
                Toast.makeText(
                    service,
                    "Android 9以下版本请使用系统截图功能",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    
    private fun takeScreenshotApi30() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val sound = MediaActionSound()
            sound.play(MediaActionSound.SHUTTER_CLICK)
            
            service.takeScreenshot(
                android.view.Display.DEFAULT_DISPLAY,
                service.mainExecutor,
                object : AccessibilityService.TakeScreenshotCallback {
                    override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                        val hardwareBuffer = screenshot.hardwareBuffer
                        val bitmap = Bitmap.wrapHardwareBuffer(
                            hardwareBuffer,
                            screenshot.colorSpace
                        )
                        if (bitmap != null) {
                            val softwareBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, false)
                            saveScreenshot(softwareBitmap)
                            handler.post {
                                Toast.makeText(service, "截图已保存", Toast.LENGTH_SHORT).show()
                            }
                        }
                        hardwareBuffer.close()
                        screenshot.hardwareBuffer.close()
                    }

                    override fun onFailure(errorCode: Int) {
                        handler.post {
                            Toast.makeText(
                                service,
                                "截图失败: $errorCode",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            )
        }
    }
    
    private fun takeScreenshotApi28() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val sound = MediaActionSound()
            sound.play(MediaActionSound.SHUTTER_CLICK)
            
            service.takeScreenshot(
                android.view.Display.DEFAULT_DISPLAY,
                service.mainExecutor,
                object : AccessibilityService.TakeScreenshotCallback {
                    override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                        val hardwareBuffer = screenshot.hardwareBuffer
                        val bitmap = Bitmap.wrapHardwareBuffer(
                            hardwareBuffer,
                            screenshot.colorSpace
                        )
                        if (bitmap != null) {
                            val softwareBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, false)
                            saveScreenshot(softwareBitmap)
                            handler.post {
                                Toast.makeText(service, "截图已保存", Toast.LENGTH_SHORT).show()
                            }
                        }
                        hardwareBuffer.close()
                    }

                    override fun onFailure(errorCode: Int) {
                        handler.post {
                            Toast.makeText(
                                service,
                                "截图失败: $errorCode",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            )
        }
    }
    
    private fun saveScreenshot(bitmap: Bitmap) {
        try {
            val fileName = "KeyPlus_${System.currentTimeMillis()}.png"
            val contentValues = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/KeyPlus")
                }
            }
            
            val uri = service.contentResolver.insert(
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            )
            
            uri?.let {
                service.contentResolver.openOutputStream(it)?.use { outputStream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
