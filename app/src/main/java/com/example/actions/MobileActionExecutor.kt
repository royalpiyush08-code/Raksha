package com.example.actions

import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.data.model.DeviceActionResult
import com.example.data.model.DeviceTelemetry
import com.example.data.model.RakshaActionType
import com.example.data.model.RakshaCommandPlan
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "MobileActionExecutor"

class MobileActionExecutor(
    private val context: Context,
    private val onSaveNote: suspend (title: String, body: String) -> Unit,
) {
    @Volatile
    var isFlashlightOn: Boolean = false
        private set

    fun readTelemetry(): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val networkLabel = cm?.activeNetwork?.let { network ->
            val caps = cm.getNetworkCapabilities(network)
            when {
                caps == null -> "Offline"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Connected"
            }
        } ?: "Offline"

        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val maxVol = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 1
        val curVol = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val volPct = (curVol * 100) / maxVol

        val now = Date()
        val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            networkLabel = networkLabel,
            mediaVolumePercent = volPct,
            isFlashlightOn = isFlashlightOn,
            localTime = timeFmt.format(now),
            localDate = dateFmt.format(now),
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
        )
    }

    suspend fun execute(plan: RakshaCommandPlan): DeviceActionResult {
        return try {
            when (plan.action) {
                RakshaActionType.NONE -> DeviceActionResult(
                    actionType = RakshaActionType.NONE,
                    success = true,
                    summary = "",
                )

                RakshaActionType.TOGGLE_FLASHLIGHT -> toggleFlashlight(plan.target)
                RakshaActionType.OPEN_APP -> openApp(plan.target)
                RakshaActionType.DIAL_NUMBER -> dialNumber(plan.target)
                RakshaActionType.SEND_SMS -> draftSms(plan.target, plan.secondary)
                RakshaActionType.SET_ALARM -> setAlarm(plan.numericValue, plan.numericValue2, plan.target)
                RakshaActionType.SET_TIMER -> setTimer(plan.numericValue, plan.target)
                RakshaActionType.WEB_SEARCH -> webSearch(plan.target)
                RakshaActionType.OPEN_URL -> openUrl(plan.target)
                RakshaActionType.OPEN_MAPS -> openMaps(plan.target)
                RakshaActionType.PLAY_MEDIA -> playMedia(plan.target)
                RakshaActionType.OPEN_CAMERA -> openCamera()
                RakshaActionType.CREATE_CALENDAR_EVENT -> createCalendarEvent(plan.target, plan.secondary)
                RakshaActionType.OPEN_SETTINGS -> openSettings(plan.target)
                RakshaActionType.ADJUST_VOLUME -> adjustVolume(plan.target, plan.numericValue)
                RakshaActionType.DEVICE_STATUS -> reportDeviceStatus()
                RakshaActionType.COPY_CLIPBOARD -> copyToClipboard(plan.target.ifBlank { plan.displayReply })
                RakshaActionType.SHARE_TEXT -> shareText(plan.target.ifBlank { plan.displayReply })
                RakshaActionType.SAVE_NOTE -> {
                    val title = plan.target.ifBlank { "Raksha Note" }
                    val body = plan.secondary.ifBlank { plan.target }
                    onSaveNote(title, body)
                    DeviceActionResult(
                        actionType = RakshaActionType.SAVE_NOTE,
                        success = true,
                        summary = "Saved note: $title",
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Action ${plan.action} failed", e)
            DeviceActionResult(
                actionType = plan.action,
                success = false,
                summary = "Couldn't complete ${plan.action.displayLabel}: ${e.localizedMessage ?: "Unsupported on this device"}",
            )
        }
    }

    fun toggleFlashlight(mode: String = "toggle"): DeviceActionResult {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return DeviceActionResult(RakshaActionType.TOGGLE_FLASHLIGHT, false, "Camera service unavailable.")

        val torchCameraId = cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return DeviceActionResult(
            RakshaActionType.TOGGLE_FLASHLIGHT,
            false,
            "No flashlight hardware found on this device.",
        )

        val desired = when (mode.lowercase().trim()) {
            "on", "enable", "true", "start" -> true
            "off", "disable", "false", "stop" -> false
            else -> !isFlashlightOn
        }
        return try {
            cameraManager.setTorchMode(torchCameraId, desired)
            isFlashlightOn = desired
            DeviceActionResult(
                RakshaActionType.TOGGLE_FLASHLIGHT,
                true,
                if (desired) "Flashlight turned on" else "Flashlight turned off",
            )
        } catch (e: Exception) {
            Log.e(TAG, "Torch toggle failed", e)
            DeviceActionResult(
                RakshaActionType.TOGGLE_FLASHLIGHT,
                false,
                "Flashlight unavailable right now.",
            )
        }
    }

    private fun openApp(requestedName: String): DeviceActionResult {
        val query = requestedName.trim().lowercase()
        if (query.isEmpty()) {
            return DeviceActionResult(RakshaActionType.OPEN_APP, false, "Please name an app to open.")
        }

        // Fast shortcuts for core system apps
        when {
            query.contains("setting") -> return openSettings("main")
            query.contains("camera") -> return openCamera()
            query.contains("phone") || query.contains("dialer") -> return dialNumber("")
            query.contains("map") -> return openMaps("")
            query.contains("alarm") || query.contains("clock") -> {
                val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS)
                return launchIntent(intent, RakshaActionType.OPEN_APP, "Opened Clock")
            }
        }

        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val installed = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)

        val match = installed.firstOrNull { resolve ->
            val label = resolve.loadLabel(pm).toString().lowercase()
            label == query
        } ?: installed.firstOrNull { resolve ->
            val label = resolve.loadLabel(pm).toString().lowercase()
            label.contains(query) || resolve.activityInfo.packageName.lowercase().contains(query)
        }

        if (match != null) {
            val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            if (launch != null) {
                val appLabel = match.loadLabel(pm).toString()
                return launchIntent(launch, RakshaActionType.OPEN_APP, "Opened $appLabel")
            }
        }

        // Graceful web fallback for well-known services
        val fallbackUrl = when {
            query.contains("youtube") -> "https://www.youtube.com"
            query.contains("instagram") -> "https://www.instagram.com"
            query.contains("whatsapp") -> "https://web.whatsapp.com"
            query.contains("gmail") || query.contains("mail") -> "https://mail.google.com"
            query.contains("spotify") -> "https://open.spotify.com"
            query.contains("github") -> "https://github.com"
            query.contains("calendar") -> "https://calendar.google.com"
            else -> null
        }
        if (fallbackUrl != null) {
            return openUrl(fallbackUrl, customLabel = "Opened $requestedName in browser")
        }

        return DeviceActionResult(
            RakshaActionType.OPEN_APP,
            false,
            "$requestedName isn't installed on this device.",
        )
    }

    private fun dialNumber(target: String): DeviceActionResult {
        val cleaned = target.replace(Regex("[^+0-9*#]"), "")
        val uri = if (cleaned.isNotEmpty()) Uri.parse("tel:$cleaned") else Uri.parse("tel:")
        val intent = Intent(Intent.ACTION_DIAL, uri)
        val label = if (cleaned.isNotEmpty()) "Dialer ready: $cleaned" else "Opened Phone Dialer"
        return launchIntent(intent, RakshaActionType.DIAL_NUMBER, label)
    }

    private fun draftSms(recipient: String, message: String): DeviceActionResult {
        val cleaned = recipient.replace(Regex("[^+0-9]"), "")
        val uri = Uri.parse("smsto:$cleaned")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            if (message.isNotBlank()) putExtra("sms_body", message)
        }
        val label = if (cleaned.isNotEmpty()) "SMS draft ready for $cleaned" else "Opened Messages draft"
        return launchIntent(intent, RakshaActionType.SEND_SMS, label)
    }

    private fun setAlarm(hourRaw: Int?, minuteRaw: Int?, label: String): DeviceActionResult {
        val hour = (hourRaw ?: 7).coerceIn(0, 23)
        val minute = (minuteRaw ?: 0).coerceIn(0, 59)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Raksha Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        val display = String.format(Locale.getDefault(), "Alarm set for %02d:%02d", hour, minute)
        return launchIntent(intent, RakshaActionType.SET_ALARM, display)
    }

    private fun setTimer(secondsRaw: Int?, label: String): DeviceActionResult {
        val seconds = (secondsRaw ?: 60).coerceIn(1, 86_400)
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Raksha Timer" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        val readable = if (seconds >= 60 && seconds % 60 == 0) {
            "${seconds / 60} min timer"
        } else {
            "$seconds sec timer"
        }
        return launchIntent(intent, RakshaActionType.SET_TIMER, "Started $readable")
    }

    private fun webSearch(query: String): DeviceActionResult {
        val clean = query.trim()
        if (clean.isEmpty()) {
            return openUrl("https://www.google.com", "Opened Google")
        }
        val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, clean)
        }
        val res = launchIntent(searchIntent, RakshaActionType.WEB_SEARCH, "Searched: $clean")
        if (res.success) return res
        val encoded = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString())
        return openUrl("https://www.google.com/search?q=$encoded", "Searched: $clean")
    }

    private fun openUrl(rawUrl: String, customLabel: String? = null): DeviceActionResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return DeviceActionResult(RakshaActionType.OPEN_URL, false, "Missing web address.")
        }
        val safeUrl = when {
            trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            else -> "https://$trimmed"
        }
        val uri = Uri.parse(safeUrl)
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            return DeviceActionResult(RakshaActionType.OPEN_URL, false, "Unsafe URL scheme blocked.")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri)
        return launchIntent(intent, RakshaActionType.OPEN_URL, customLabel ?: "Opened $safeUrl")
    }

    private fun openMaps(query: String): DeviceActionResult {
        val clean = query.trim()
        val uri = if (clean.isNotEmpty()) {
            Uri.parse("geo:0,0?q=${Uri.encode(clean)}")
        } else {
            Uri.parse("geo:0,0?q=")
        }
        val res = launchIntent(
            Intent(Intent.ACTION_VIEW, uri),
            RakshaActionType.OPEN_MAPS,
            if (clean.isNotEmpty()) "Maps: $clean" else "Opened Maps",
        )
        if (res.success) return res
        val encoded = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString())
        return openUrl(
            if (clean.isNotEmpty()) "https://maps.google.com/?q=$encoded" else "https://maps.google.com",
            if (clean.isNotEmpty()) "Maps: $clean" else "Opened Maps",
        )
    }

    private fun playMedia(query: String): DeviceActionResult {
        val clean = query.trim()
        if (clean.isNotEmpty()) {
            val mediaIntent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                putExtra(SearchManager.QUERY, clean)
            }
            val result = launchIntent(mediaIntent, RakshaActionType.PLAY_MEDIA, "Playing: $clean")
            if (result.success) return result
            val encoded = URLEncoder.encode(clean, StandardCharsets.UTF_8.toString())
            return openUrl("https://www.youtube.com/results?search_query=$encoded", "YouTube: $clean")
        }
        return openApp("YouTube")
    }

    private fun openCamera(): DeviceActionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        return launchIntent(intent, RakshaActionType.OPEN_CAMERA, "Opened Camera")
    }

    private fun createCalendarEvent(title: String, description: String): DeviceActionResult {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title.ifBlank { "New Event" })
            if (description.isNotBlank()) {
                putExtra(CalendarContract.Events.DESCRIPTION, description)
            }
        }
        return launchIntent(
            intent,
            RakshaActionType.CREATE_CALENDAR_EVENT,
            "Calendar event ready: ${title.ifBlank { "New Event" }}",
        )
    }

    fun openSettings(section: String): DeviceActionResult {
        val s = section.lowercase().trim()
        val (action, label) = when {
            s.contains("wifi") || s.contains("wi-fi") || s.contains("internet") ->
                Settings.ACTION_WIFI_SETTINGS to "Wi-Fi Settings"
            s.contains("bluetooth") ->
                Settings.ACTION_BLUETOOTH_SETTINGS to "Bluetooth Settings"
            s.contains("display") || s.contains("bright") || s.contains("screen") ->
                Settings.ACTION_DISPLAY_SETTINGS to "Display Settings"
            s.contains("sound") || s.contains("volume") || s.contains("audio") ->
                Settings.ACTION_SOUND_SETTINGS to "Sound Settings"
            s.contains("battery") || s.contains("power") ->
                Settings.ACTION_BATTERY_SAVER_SETTINGS to "Battery Settings"
            s.contains("app") ->
                Settings.ACTION_APPLICATION_SETTINGS to "App Settings"
            s.contains("location") || s.contains("gps") ->
                Settings.ACTION_LOCATION_SOURCE_SETTINGS to "Location Settings"
            s.contains("airplane") || s.contains("flight") ->
                Settings.ACTION_AIRPLANE_MODE_SETTINGS to "Airplane Mode"
            s.contains("date") || s.contains("time") ->
                Settings.ACTION_DATE_SETTINGS to "Date & Time Settings"
            else -> Settings.ACTION_SETTINGS to "System Settings"
        }
        return launchIntent(Intent(action), RakshaActionType.OPEN_SETTINGS, "Opened $label")
    }

    private fun adjustVolume(direction: String, levelPercent: Int?): DeviceActionResult {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return DeviceActionResult(RakshaActionType.ADJUST_VOLUME, false, "Audio manager unavailable.")

        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val dir = direction.lowercase().trim()
        return when {
            levelPercent != null && levelPercent in 0..100 -> {
                val targetVol = ((levelPercent / 100f) * maxVol).toInt().coerceIn(0, maxVol)
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, AudioManager.FLAG_SHOW_UI)
                DeviceActionResult(RakshaActionType.ADJUST_VOLUME, true, "Media volume set to $levelPercent%")
            }
            dir.contains("mute") || dir.contains("silent") || dir.contains("zero") -> {
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI)
                DeviceActionResult(RakshaActionType.ADJUST_VOLUME, true, "Media volume muted")
            }
            dir.contains("max") || dir.contains("full") -> {
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, maxVol, AudioManager.FLAG_SHOW_UI)
                DeviceActionResult(RakshaActionType.ADJUST_VOLUME, true, "Media volume set to maximum")
            }
            dir.contains("down") || dir.contains("lower") || dir.contains("decrease") || dir.contains("quiet") -> {
                audio.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_LOWER,
                    AudioManager.FLAG_SHOW_UI,
                )
                val nowPct = (audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100) / maxVol
                DeviceActionResult(RakshaActionType.ADJUST_VOLUME, true, "Volume lowered ($nowPct%)")
            }
            else -> {
                audio.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_RAISE,
                    AudioManager.FLAG_SHOW_UI,
                )
                val nowPct = (audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100) / maxVol
                DeviceActionResult(RakshaActionType.ADJUST_VOLUME, true, "Volume raised ($nowPct%)")
            }
        }
    }

    private fun reportDeviceStatus(): DeviceActionResult {
        val t = readTelemetry()
        val chargingText = if (t.isCharging) "charging" else "on battery"
        val summary = "Battery ${t.batteryPercent}% ($chargingText) • ${t.networkLabel} • Vol ${t.mediaVolumePercent}%"
        return DeviceActionResult(
            actionType = RakshaActionType.DEVICE_STATUS,
            success = true,
            summary = summary,
            extraContext = "Live device status: Battery is ${t.batteryPercent}% and $chargingText. Network is ${t.networkLabel}. Media volume is ${t.mediaVolumePercent}%. Flashlight is ${if (t.isFlashlightOn) "ON" else "OFF"}. Local time is ${t.localTime} on ${t.localDate}.",
        )
    }

    fun copyToClipboard(text: String): DeviceActionResult {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return DeviceActionResult(RakshaActionType.COPY_CLIPBOARD, false, "Clipboard unavailable.")
        clipboard.setPrimaryClip(ClipData.newPlainText("Raksha", text))
        return DeviceActionResult(RakshaActionType.COPY_CLIPBOARD, true, "Copied to clipboard")
    }

    fun shareText(text: String): DeviceActionResult {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Share via Raksha")
        return launchIntent(chooser, RakshaActionType.SHARE_TEXT, "Opened share sheet")
    }

    private fun launchIntent(
        intent: Intent,
        type: RakshaActionType,
        successMessage: String,
    ): DeviceActionResult {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            DeviceActionResult(type, true, successMessage)
        } else {
            DeviceActionResult(type, false, "No compatible app found for ${type.displayLabel}.")
        }
    }
}
