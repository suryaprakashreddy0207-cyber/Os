package com.example.agent

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings

data class InstalledAppItem(
    val label: String,
    val packageName: String,
    val icon: Bitmap?,
)

data class AndroidSystemStatus(
    val androidVersion: String,
    val apiLevel: Int,
    val deviceModel: String,
    val batteryPercent: Int,
    val installedAppCount: Int,
    val isDesktopFormFactor: Boolean = false,
    val hasHardwareKeyboard: Boolean = false,
)

object DeviceAppsHelper {
    private var torchEnabled = false

    fun getSystemStatus(context: Context, appCount: Int): AndroidSystemStatus {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val battery = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: -1
        val config = context.resources.configuration
        val pm = context.packageManager
        val isPc = runCatching { pm.hasSystemFeature(PackageManager.FEATURE_PC) }.getOrDefault(false)
        val isDeskUi = (config.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_DESK
        val hasHwKb = config.keyboard == Configuration.KEYBOARD_QWERTY ||
            config.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
        return AndroidSystemStatus(
            androidVersion = Build.VERSION.RELEASE ?: "17",
            apiLevel = Build.VERSION.SDK_INT,
            deviceModel = "${Build.MANUFACTURER.orEmpty()} ${Build.MODEL.orEmpty()}".trim().ifEmpty { "Android Device" },
            batteryPercent = battery,
            installedAppCount = appCount,
            isDesktopFormFactor = isPc || isDeskUi || config.smallestScreenWidthDp >= 600,
            hasHardwareKeyboard = hasHwKb,
        )
    }

    fun queryInstalledApps(context: Context): List<InstalledAppItem> {
        val pm = context.packageManager
        val myPkg = context.packageName
        val mainIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching { pm.queryIntentActivities(mainIntent, 0) }.getOrDefault(emptyList())
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == myPkg) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isEmpty()) return@mapNotNull null
                val iconBmp = runCatching { drawableToBitmap(info.loadIcon(pm)) }.getOrNull()
                InstalledAppItem(label = label, packageName = pkg, icon = iconBmp)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchInstalledApp(context: Context, packageName: String): Boolean = runCatching {
        val launch = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        true
    }.getOrDefault(false)

    fun toggleFlashlight(context: Context, enable: Boolean? = null): ActionExecutionResult = runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return ActionExecutionResult(false, "Flashlight service unavailable")
        val camId = cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return ActionExecutionResult(false, "No camera flash hardware on this device")
        val next = enable ?: !torchEnabled
        cm.setTorchMode(camId, next)
        torchEnabled = next
        ActionExecutionResult(true, if (next) "Flashlight turned ON" else "Flashlight turned OFF")
    }.getOrElse { err ->
        ActionExecutionResult(false, "Flashlight unavailable: ${err.localizedMessage ?: "No flash"}")
    }

    fun isTorchOn(): Boolean = torchEnabled

    fun openSystemSetting(context: Context, target: String): ActionExecutionResult {
        val lower = target.lowercase()
        val (action, label) = when {
            "wifi" in lower || "wi-fi" in lower || "internet" in lower ->
                Settings.ACTION_WIFI_SETTINGS to "Wi-Fi Settings"
            "bluetooth" in lower ->
                Settings.ACTION_BLUETOOTH_SETTINGS to "Bluetooth Settings"
            "display" in lower || "brightness" in lower || "screen" in lower ->
                Settings.ACTION_DISPLAY_SETTINGS to "Display Settings"
            "sound" in lower || "volume" in lower || "audio" in lower ->
                Settings.ACTION_SOUND_SETTINGS to "Sound Settings"
            "battery" in lower || "power" in lower ->
                Settings.ACTION_BATTERY_SAVER_SETTINGS to "Battery Settings"
            "storage" in lower ->
                Settings.ACTION_INTERNAL_STORAGE_SETTINGS to "Storage Settings"
            "app" in lower ->
                Settings.ACTION_APPLICATION_SETTINGS to "Apps Settings"
            "voice" in lower || "assistant" in lower ->
                Settings.ACTION_VOICE_INPUT_SETTINGS to "Default Assistant Settings"
            "access" in lower ->
                Settings.ACTION_ACCESSIBILITY_SETTINGS to "Accessibility Settings"
            "location" in lower || "gps" in lower ->
                Settings.ACTION_LOCATION_SOURCE_SETTINGS to "Location Settings"
            "notif" in lower ->
                Settings.ACTION_APP_NOTIFICATION_SETTINGS to "Notification Settings"
            else ->
                Settings.ACTION_SETTINGS to "Android Settings"
        }
        return runCatching {
            val intent = Intent(action).apply {
                if (action == Settings.ACTION_APP_NOTIFICATION_SETTINGS) {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionExecutionResult(true, "Opened $label")
        }.getOrElse {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                ActionExecutionResult(true, "Opened Android Settings")
            }.getOrElse { e ->
                ActionExecutionResult(false, "Could not open settings: ${e.localizedMessage}")
            }
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, 96, 96, true)
        }
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp
    }
}
