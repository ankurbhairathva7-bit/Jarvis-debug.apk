package com.jarvis.assistant.tools

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.jarvis.assistant.service.JarvisNotificationListener
import java.net.URLEncoder

class DeviceTools(private val context: Context) {

    fun openApp(appNameOrPackage: String): String {
        val query = appNameOrPackage.trim()
        if (query.isEmpty()) return "Please specify an app name."
        if (BlockedApps.isBlocked(query, query)) {
            return "Blocked for safety: banking, payment, wallet, authenticator, and password apps cannot be controlled."
        }
        val pm = context.packageManager
        val directIntent = pm.getLaunchIntentForPackage(query)
        if (directIntent != null) {
            directIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(directIntent)
            return "Opened $query."
        }

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcherIntent, 0)
        val match = apps.firstOrNull {
            val label = it.loadLabel(pm).toString()
            label.equals(query, ignoreCase = true) || label.contains(query, ignoreCase = true)
        } ?: return "Could not find installed app matching \"$query\"."

        val pkg = match.activityInfo.packageName
        val label = match.loadLabel(pm).toString()
        if (BlockedApps.isBlocked(pkg, label)) {
            return "Blocked for safety: $label is a protected financial or security app."
        }
        val launch = pm.getLaunchIntentForPackage(pkg)
            ?: return "Unable to launch $label."
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        return "Opened $label."
    }

    fun openUrl(url: String): String {
        val clean = url.trim().let {
            if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            "Opened $clean."
        }.getOrElse { "Could not open URL: ${it.message}" }
    }

    fun openCamera(): String = runCatching {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        "Opened Camera."
    }.getOrElse { "Could not open Camera: ${it.message}" }

    fun openGallery(): String = runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            type = "image/*"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Opened Gallery."
    }.getOrElse { "Could not open Gallery: ${it.message}" }

    fun openMaps(query: String?): String = runCatching {
        val uri = if (query.isNullOrBlank()) {
            Uri.parse("geo:0,0?q=")
        } else {
            Uri.parse("geo:0,0?q=${URLEncoder.encode(query.trim(), "UTF-8")}")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        if (query.isNullOrBlank()) "Opened Maps." else "Opened Maps for \"$query\"."
    }.getOrElse { "Could not open Maps: ${it.message}" }

    fun openSettings(section: String?): String = runCatching {
        val action = when (section?.lowercase()?.trim()) {
            "wifi", "wi-fi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound", "audio" -> Settings.ACTION_SOUND_SETTINGS
            "battery" -> Intent.ACTION_POWER_USAGE_SUMMARY
            "apps" -> Settings.ACTION_APPLICATION_SETTINGS
            "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            "notification", "notifications" -> Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        "Opened Settings (${section ?: "main"})."
    }.getOrElse { "Could not open Settings: ${it.message}" }

    fun setAlarm(hour: Int, minute: Int, label: String?): String {
        if (hour !in 0..23 || minute !in 0..59) {
            return "Hour must be 0..23 and minute 0..59."
        }
        return runCatching {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                if (!label.isNullOrBlank()) putExtra(AlarmClock.EXTRA_MESSAGE, label)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            String.format("Alarm requested for %02d:%02d%s.", hour, minute, if (!label.isNullOrBlank()) " ($label)" else "")
        }.getOrElse { "No clock app could set the alarm." }
    }

    fun setTimer(seconds: Int, label: String?): String {
        if (seconds <= 0) return "Timer seconds must be positive."
        return runCatching {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                if (!label.isNullOrBlank()) putExtra(AlarmClock.EXTRA_MESSAGE, label)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Timer requested for $seconds seconds."
        }.getOrElse { "No clock app could set the timer." }
    }

    fun setReminder(title: String, minutesFromNow: Int = 60): String = runCatching {
        val start = System.currentTimeMillis() + minutesFromNow.coerceAtLeast(1) * 60_000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 30 * 60_000L)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Opened reminder draft: \"$title\"."
    }.getOrElse { "Could not open calendar reminder: ${it.message}" }

    fun setVolume(percent: Int?, direction: String?): String {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (percent != null) {
            val clamped = percent.coerceIn(0, 100)
            val target = (max * clamped / 100f).toInt().coerceIn(0, max)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            return "Media volume set to $clamped%."
        }
        return when (direction?.lowercase()) {
            "up" -> {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                "Increased media volume."
            }
            "down" -> {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                "Decreased media volume."
            }
            "mute" -> {
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI)
                "Muted media volume."
            }
            else -> "Specify percent or direction (up/down/mute)."
        }
    }

    fun mediaControl(action: String): String {
        val keyCode = when (action.lowercase().trim()) {
            "play" -> KeyEvent.KEYCODE_MEDIA_PLAY
            "pause" -> KeyEvent.KEYCODE_MEDIA_PAUSE
            "toggle" -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            "next" -> KeyEvent.KEYCODE_MEDIA_NEXT
            "previous" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            "stop" -> KeyEvent.KEYCODE_MEDIA_STOP
            else -> return "Unknown media action: $action"
        }
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        return "Sent media command: $action."
    }

    fun getBatteryInfo(): String {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return "Battery status unavailable."
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
        return "Battery: $pct% (${if (charging) "Charging" else "Not charging"}), Temperature: ${tempC}°C."
    }

    fun getDeviceInfo(): String {
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = stat.availableBytes / (1024f * 1024f * 1024f)
        val totalGb = stat.totalBytes / (1024f * 1024f * 1024f)
        return String.format(
            "Device: %s %s | Android %s (API %d) | Storage free: %.1f GB / %.1f GB",
            Build.MANUFACTURER, Build.MODEL, Build.VERSION.RELEASE, Build.VERSION.SDK_INT, freeGb, totalGb
        )
    }

    fun readNotifications(): String {
        if (!JarvisNotificationListener.isConnected.value) {
            return "Notification Access is disabled. Enable JARVIS Notification Reader in Permission Manager."
        }
        val list = JarvisNotificationListener.recent.value
        if (list.isEmpty()) return "No recent notifications."
        return list.take(10).joinToString("\n") { n ->
            "• [${n.packageName.substringAfterLast('.')}] ${n.title}: ${n.text}"
        }
    }

    fun resolvePhoneNumber(target: String): String? {
        val trimmed = target.trim()
        if (trimmed.matches(Regex("""^[+\d\s\-()]{5,}$"""))) {
            return trimmed.replace(Regex("""[^\d+]"""), "")
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        context.contentResolver.query(
            uri, projection,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$trimmed%"),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                return cursor.getString(1)?.replace(Regex("""[^\d+]"""), "")
            }
        }
        return null
    }

    @SuppressLint("MissingPermission")
    fun executeConfirmedCall(phoneNumber: String): String {
        val canCall = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
            PackageManager.PERMISSION_GRANTED
        val intent = if (canCall) {
            Intent(Intent.ACTION_CALL, Uri.parse("tel:$phoneNumber"))
        } else {
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            if (canCall) "Calling $phoneNumber." else "Opened dialer with $phoneNumber."
        }.getOrElse { "Could not place call: ${it.message}" }
    }

    fun prepareSms(target: String, message: String): String {
        val number = resolvePhoneNumber(target) ?: target.trim()
        return runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}")).apply {
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Prepared SMS draft to $number for your approval."
        }.getOrElse { "Could not open Messages app: ${it.message}" }
    }

    fun prepareWhatsApp(target: String, message: String): String {
        val number = resolvePhoneNumber(target)?.replace("+", "")
        return runCatching {
            val uri = if (!number.isNullOrBlank() && number.all { it.isDigit() }) {
                Uri.parse("https://wa.me/$number?text=${URLEncoder.encode(message, "UTF-8")}")
            } else {
                Uri.parse("https://wa.me/?text=${URLEncoder.encode(message, "UTF-8")}")
            }
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Prepared WhatsApp message draft for your approval."
        }.getOrElse { "Could not open WhatsApp: ${it.message}" }
    }
}
