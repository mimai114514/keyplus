package com.example.keyplus.utils

import android.accessibilityservice.AccessibilityService
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaActionSound
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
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
    
    companion object {
        private const val TAG = "ActionExecutor"
    }

    fun lockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        } else if (devicePolicyManager.isAdminActive(deviceAdminComponent)) {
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

    fun showRecents() {
        service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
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
            try {
                val sound = MediaActionSound()
                sound.play(MediaActionSound.SHUTTER_CLICK)
                
                service.takeScreenshot(
                    android.view.Display.DEFAULT_DISPLAY,
                    service.mainExecutor,
                    object : AccessibilityService.TakeScreenshotCallback {
                        override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                            try {
                                val hardwareBuffer = screenshot.hardwareBuffer
                                val colorSpace = screenshot.colorSpace
                                
                                val bitmap = Bitmap.wrapHardwareBuffer(hardwareBuffer, colorSpace)
                                
                                if (bitmap != null) {
                                    val softwareBitmap = try {
                                        bitmap.copy(Bitmap.Config.ARGB_8888, false)
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Failed to copy bitmap", e)
                                        null
                                    }
                                    
                                    if (softwareBitmap != null) {
                                        saveScreenshot(softwareBitmap)
                                        handler.post {
                                            Toast.makeText(service, "截图已保存", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        handler.post {
                                            Toast.makeText(service, "截图处理失败", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } else {
                                    handler.post {
                                        Toast.makeText(service, "截图数据无效", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                
                                hardwareBuffer.close()
                            } catch (e: Exception) {
                                Log.e(TAG, "Error processing screenshot", e)
                                handler.post {
                                    Toast.makeText(service, "截图处理出错: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }

                        override fun onFailure(errorCode: Int) {
                            Log.e(TAG, "Screenshot failed with error code: $errorCode")
                            val errorMessage = when (errorCode) {
                                AccessibilityService.ERROR_TAKE_SCREENSHOT_INTERNAL_ERROR -> "内部错误"
                                AccessibilityService.ERROR_TAKE_SCREENSHOT_INVALID_DISPLAY -> "无效的显示屏"
                                else -> "错误代码($errorCode)"
                            }
                            handler.post {
                                Toast.makeText(
                                    service,
                                    "截图失败: $errorMessage",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
            } catch (e: Exception) {
                Log.e(TAG, "Exception during screenshot", e)
                handler.post {
                    Toast.makeText(service, "截图异常: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun takeScreenshotApi28() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val sound = MediaActionSound()
                sound.play(MediaActionSound.SHUTTER_CLICK)
                
                service.takeScreenshot(
                    android.view.Display.DEFAULT_DISPLAY,
                    service.mainExecutor,
                    object : AccessibilityService.TakeScreenshotCallback {
                        override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                            try {
                                val hardwareBuffer = screenshot.hardwareBuffer
                                val colorSpace = screenshot.colorSpace
                                
                                val bitmap = Bitmap.wrapHardwareBuffer(hardwareBuffer, colorSpace)
                                
                                if (bitmap != null) {
                                    val softwareBitmap = try {
                                        bitmap.copy(Bitmap.Config.ARGB_8888, false)
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Failed to copy bitmap", e)
                                        null
                                    }
                                    
                                    if (softwareBitmap != null) {
                                        saveScreenshot(softwareBitmap)
                                        handler.post {
                                            Toast.makeText(service, "截图已保存", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        handler.post {
                                            Toast.makeText(service, "截图处理失败", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } else {
                                    handler.post {
                                        Toast.makeText(service, "截图数据无效", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                
                                hardwareBuffer.close()
                            } catch (e: Exception) {
                                Log.e(TAG, "Error processing screenshot", e)
                                handler.post {
                                    Toast.makeText(service, "截图处理出错: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }

                        override fun onFailure(errorCode: Int) {
                            Log.e(TAG, "Screenshot failed with error code: $errorCode")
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
            } catch (e: Exception) {
                Log.e(TAG, "Exception during screenshot", e)
                handler.post {
                    Toast.makeText(service, "截图异常: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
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
            Log.e(TAG, "Error saving screenshot", e)
        }
    }
}
