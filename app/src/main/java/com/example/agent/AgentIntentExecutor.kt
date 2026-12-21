package com.example.agent

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.ActionType
import java.io.File
import java.io.FileOutputStream

data class ActionExecutionResult(
    val launched: Boolean,
    val statusText: String,
    val fallbackUrl: String? = null,
)

object AgentIntentExecutor {
    private val appAliases = mapOf(
        "youtube" to "com.google.android.youtube",
        "yt" to "com.google.android.youtube",
        "chrome" to "com.android.chrome",
        "browser" to "com.android.chrome",
        "gmail" to "com.google.android.gm",
        "email" to "com.google.android.gm",
        "mail" to "com.google.android.gm",
        "maps" to "com.google.android.apps.maps",
        "google maps" to "com.google.android.apps.maps",
        "photos" to "com.google.android.apps.photos",
        "gallery" to "com.google.android.apps.photos",
        "files" to "com.google.android.documentsui",
        "file manager" to "com.android.documentsui",
        "calculator" to "com.google.android.calculator",
        "calc" to "com.android.calculator2",
        "contacts" to "com.google.android.contacts",
        "messages" to "com.google.android.apps.messaging",
        "sms" to "com.google.android.apps.messaging",
        "phone" to "com.google.android.dialer",
        "dialer" to "com.google.android.dialer",
        "whatsapp" to "com.whatsapp",
        "spotify" to "com.spotify.music",
        "music" to "com.spotify.music",
        "instagram" to "com.instagram.android",
        "insta" to "com.instagram.android",
        "amazon" to "com.amazon.mShop.android.shopping",
        "uber" to "com.ubercab",
        "doordash" to "com.dd.doordash",
        "swiggy" to "in.swiggy.android",
        "zomato" to "com.application.zomato",
        "calendar" to "com.google.android.calendar",
        "clock" to "com.google.android.deskclock",
        "alarm" to "com.google.android.deskclock",
        "play store" to "com.android.vending",
        "playstore" to "com.android.vending",
        "settings" to "com.android.settings",
    )

    private val webFallbacks = mapOf(
        "youtube" to "https://www.youtube.com",
        "yt" to "https://www.youtube.com",
        "amazon" to "https://www.amazon.com",
        "doordash" to "https://www.doordash.com",
        "ubereats" to "https://www.ubereats.com",
        "uber eats" to "https://www.ubereats.com",
        "swiggy" to "https://www.swiggy.com",
        "zomato" to "https://www.zomato.com",
        "instagram" to "https://www.instagram.com",
        "insta" to "https://www.instagram.com",
        "spotify" to "https://open.spotify.com",
        "music" to "https://music.youtube.com",
        "gmail" to "https://mail.google.com",
        "mail" to "https://mail.google.com",
        "maps" to "https://maps.google.com",
        "google maps" to "https://maps.google.com",
        "whatsapp" to "https://web.whatsapp.com",
        "calendar" to "https://calendar.google.com",
        "browser" to "https://www.google.com",
        "chrome" to "https://www.google.com",
        "google" to "https://www.google.com",
    )

    fun resolveAppPackage(nameOrPackage: String): String {
        val cleaned = nameOrPackage.trim().lowercase()
        if (cleaned.contains(".")) return nameOrPackage.trim()
        return appAliases[cleaned] ?: nameOrPackage.trim()
    }

    fun buildOrderUrl(vendor: String?, item: String): String {
        val query = Uri.encode(item.trim())
        val v = vendor.orEmpty().lowercase()
        return when {
            "amazon" in v -> "https://www.amazon.com/s?k=$query"
            "doordash" in v -> "https://www.doordash.com/search/store/$query"
            "uber" in v -> "https://www.ubereats.com/search?q=$query"
            "swiggy" in v -> "https://www.swiggy.com/search?query=$query"
            "zomato" in v -> "https://www.zomato.com/search?q=$query"
            "instacart" in v -> "https://www.instacart.com/store/s?k=$query"
            else -> "https://www.google.com/search?tbm=shop&q=$query"
        }
    }

    fun execute(
        context: Context,
        type: ActionType,
        target: String,
        vendor: String? = null,
        detail: String? = null,
    ): ActionExecutionResult = runCatching {
        when (type) {
            ActionType.SYSTEM_CONTROL -> executeSystemControl(context, target)
            ActionType.OPEN_APP -> launchApp(context, target)
            ActionType.ORDER_ITEM -> {
                val url = if (target.startsWith("http://") || target.startsWith("https://")) {
                    target
                } else {
                    buildOrderUrl(vendor, target.ifBlank { detail.orEmpty() })
                }
                openUrl(context, url, "Opened order search for ${target.ifBlank { vendor ?: "item" }}")
            }
            ActionType.WEB_SEARCH -> {
                val url = if (target.startsWith("http://") || target.startsWith("https://")) {
                    target
                } else {
                    "https://www.google.com/search?q=${Uri.encode(target)}"
                }
                openUrl(context, url, "Opened search for \"$target\"")
            }
            ActionType.NAVIGATE_MAPS -> {
                val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(target)}")
                val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    setPackage("com.google.android.apps.maps")
                }
                if (mapsIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(mapsIntent)
                    ActionExecutionResult(true, "Opened Google Maps for \"$target\"")
                } else {
                    openUrl(
                        context,
                        "https://www.google.com/maps/search/?api=1&query=${Uri.encode(target)}",
                        "Opened Maps in browser for \"$target\""
                    )
                }
            }
            ActionType.SET_ALARM -> {
                val parts = Regex("(\\d{1,2})[:.]?(\\d{2})?\\s*(am|pm)?", RegexOption.IGNORE_CASE)
                    .find(target)
                var hour = parts?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 7
                val minute = parts?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
                val meridian = parts?.groupValues?.getOrNull(3)?.lowercase().orEmpty()
                if (meridian == "pm" && hour in 1..11) hour += 12
                if (meridian == "am" && hour == 12) hour = 0
                hour = hour.coerceIn(0, 23)
                val safeMinute = minute.coerceIn(0, 59)
                val alarmIntent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, hour)
                    putExtra(AlarmClock.EXTRA_MINUTES, safeMinute)
                    putExtra(AlarmClock.EXTRA_MESSAGE, detail?.ifBlank { "MyGen Alarm" } ?: "MyGen Alarm")
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (alarmIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(alarmIntent)
                    ActionExecutionResult(true, "Alarm set for %02d:%02d".format(hour, safeMinute))
                } else {
                    launchApp(context, "clock")
                }
            }
            ActionType.CALL_PHONE -> {
                val number = target.replace(Regex("[^+0-9*#]"), "")
                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(dialIntent)
                ActionExecutionResult(true, "Opened dialer${if (number.isNotBlank()) " for $number" else ""}")
            }
            ActionType.SEND_EMAIL -> {
                val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:${Uri.encode(target)}")
                    putExtra(Intent.EXTRA_SUBJECT, "From MyGen")
                    putExtra(Intent.EXTRA_TEXT, detail.orEmpty())
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (mailIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(mailIntent)
                    ActionExecutionResult(true, "Opened email composer for $target")
                } else {
                    openUrl(context, "https://mail.google.com", "Opened Gmail web composer")
                }
            }
            ActionType.CONTINUE_CODE -> ActionExecutionResult(true, "Code continuation ready in Code Vault")
        }
    }.getOrElse { err ->
        ActionExecutionResult(false, "Could not launch directly: ${err.localizedMessage ?: "No handler app found"}")
    }

    private fun executeSystemControl(context: Context, target: String): ActionExecutionResult {
        val lower = target.lowercase()
        return when {
            "flash" in lower || "torch" in lower || "light" in lower -> {
                val enable = when {
                    "off" in lower || "disable" in lower -> false
                    "on" in lower || "enable" in lower -> true
                    else -> null
                }
                DeviceAppsHelper.toggleFlashlight(context, enable)
            }
            "camera" in lower -> launchApp(context, "camera")
            "alarm" in lower || "clock" in lower -> launchApp(context, "clock")
            "calc" in lower -> launchApp(context, "calculator")
            "file" in lower -> launchApp(context, "files")
            "photo" in lower || "gallery" in lower -> launchApp(context, "gallery")
            else -> DeviceAppsHelper.openSystemSetting(context, target)
        }
    }

    private fun launchApp(context: Context, nameOrPackage: String): ActionExecutionResult {
        val lower = nameOrPackage.trim().lowercase()
        val pm = context.packageManager

        // Real Android system intents first (always work reliably on Android 17 & emulators!)
        when {
            "wifi" in lower || "wi-fi" in lower || "bluetooth" in lower ||
                "display" in lower || "battery" in lower || "sound" in lower ||
                "storage" in lower || "assistant" in lower -> {
                return DeviceAppsHelper.openSystemSetting(context, lower)
            }
            "flash" in lower || "torch" in lower -> {
                return DeviceAppsHelper.toggleFlashlight(context)
            }
            lower == "settings" -> return DeviceAppsHelper.openSystemSetting(context, "settings")
            lower == "camera" -> {
                val camIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (camIntent.resolveActivity(pm) != null) {
                    context.startActivity(camIntent)
                    return ActionExecutionResult(true, "Opened Camera")
                }
            }
            lower == "phone" || lower == "dialer" || lower == "call" -> {
                val dial = Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (dial.resolveActivity(pm) != null) {
                    context.startActivity(dial)
                    return ActionExecutionResult(true, "Opened Phone")
                }
            }
            lower == "messages" || lower == "sms" -> {
                val sms = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (sms.resolveActivity(pm) != null) {
                    context.startActivity(sms)
                    return ActionExecutionResult(true, "Opened Messages")
                }
            }
            lower == "contacts" -> {
                val contacts = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (contacts.resolveActivity(pm) != null) {
                    context.startActivity(contacts)
                    return ActionExecutionResult(true, "Opened Contacts")
                }
            }
            lower == "files" || lower == "file manager" -> {
                val files = Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "*/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (files.resolveActivity(pm) != null) {
                    context.startActivity(files)
                    return ActionExecutionResult(true, "Opened Files")
                }
            }
            lower == "gallery" || lower == "photos" -> {
                val gal = Intent(Intent.ACTION_VIEW).apply {
                    type = "image/*"
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (gal.resolveActivity(pm) != null) {
                    context.startActivity(gal)
                    return ActionExecutionResult(true, "Opened Gallery")
                }
            }
            lower == "clock" || lower == "alarm" -> {
                val clock = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (clock.resolveActivity(pm) != null) {
                    context.startActivity(clock)
                    return ActionExecutionResult(true, "Opened Clock & Alarms")
                }
            }
            lower == "browser" || lower == "chrome" -> {
                val pkg = resolveAppPackage(lower)
                val launch = pm.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launch)
                    return ActionExecutionResult(true, "Opened Browser")
                }
                return openUrl(context, "https://www.google.com", "Opened Browser")
            }
        }

        // Direct package launch
        val pkg = resolveAppPackage(nameOrPackage)
        val launchIntent = pm.getLaunchIntentForPackage(pkg)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            return ActionExecutionResult(true, "Launched $nameOrPackage")
        }

        // Fuzzy match across every real installed app on the device
        val mainIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val installed = runCatching { pm.queryIntentActivities(mainIntent, 0) }.getOrDefault(emptyList())
        val matched = installed.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase()
            label == lower || label.contains(lower) || lower.contains(label)
        }
        if (matched != null) {
            val explicit = pm.getLaunchIntentForPackage(matched.activityInfo.packageName)
            if (explicit != null) {
                explicit.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(explicit)
                return ActionExecutionResult(true, "Launched ${matched.loadLabel(pm)}")
            }
        }

        // Instant web-app fallback (works even on clean emulators without 3rd-party APKs)
        val fallback = webFallbacks[lower] ?: "https://www.google.com/search?q=${Uri.encode(nameOrPackage)}"
        return openUrl(context, fallback, "$nameOrPackage isn't installed — opened instant web app")
    }

    private fun openUrl(context: Context, url: String, message: String): ActionExecutionResult {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            ActionExecutionResult(true, message, url)
        } else {
            ActionExecutionResult(false, "No browser available to open $url", url)
        }
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, prompt: String) {
        val dir = File(context.cacheDir, "generated").apply { mkdirs() }
        val file = File(dir, "mygen_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, prompt)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share MyGen Creation"))
    }
}
