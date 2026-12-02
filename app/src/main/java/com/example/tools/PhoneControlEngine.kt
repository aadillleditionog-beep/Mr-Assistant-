package com.example.tools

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
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import com.example.core.ActionResult
import com.example.core.RiskLevel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class InstalledAppSummary(
    val label: String,
    val packageName: String
)

data class DeviceTelemetry(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val freeStorageGb: Double,
    val totalStorageGb: Double,
    val networkSummary: String,
    val volumePercent: Int
)

class PhoneControlEngine(private val context: Context) {

    fun classifyRisk(toolName: String): RiskLevel = when (toolName.lowercase()) {
        "get_battery", "get_storage", "get_time", "get_wifi_status", "get_bluetooth_status" ->
            RiskLevel.L0_READ_ONLY
        "open_app", "toggle_flashlight", "set_volume", "open_settings_panel", "create_timer", "add_task" ->
            RiskLevel.L1_REVERSIBLE_LOCAL
        "call_contact", "draft_whatsapp", "draft_sms", "create_calendar_event", "share_content" ->
            RiskLevel.L2_CONSEQUENTIAL
        else -> RiskLevel.L3_FORBIDDEN
    }

    fun readTelemetry(): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
        val totalGb = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val netLabel = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
            else -> "Connected"
        }

        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)

        return DeviceTelemetry(
            batteryPercent = pct,
            isCharging = charging,
            freeStorageGb = freeGb,
            totalStorageGb = totalGb,
            networkSummary = netLabel,
            volumePercent = (curVol * 100) / maxVol
        )
    }

    fun listLaunchableApps(): List<InstalledAppSummary> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val pm = context.packageManager
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved.map { info ->
            InstalledAppSummary(
                label = info.loadLabel(pm).toString(),
                packageName = info.activityInfo.packageName
            )
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }

    fun executeImmediateTool(toolName: String, argument: String): ActionResult {
        return when (toolName.lowercase()) {
            "get_battery" -> {
                val t = readTelemetry()
                val chargeText = if (t.isCharging) "and charging" else "on battery"
                ActionResult.SucceededVerified("Battery is at ${t.batteryPercent}% ($chargeText).")
            }
            "get_storage" -> {
                val t = readTelemetry()
                ActionResult.SucceededVerified(
                    String.format(Locale.US, "Available storage: %.1f GB free out of %.1f GB.", t.freeStorageGb, t.totalStorageGb)
                )
            }
            "get_time" -> {
                val fmt = SimpleDateFormat("EEEE, d MMM yyyy • h:mm a", Locale.getDefault())
                ActionResult.SucceededVerified("Current time is ${fmt.format(Date())}.")
            }
            "get_wifi_status" -> {
                val t = readTelemetry()
                ActionResult.SucceededVerified("Network status: ${t.networkSummary}. (Android restricts apps from silently toggling Wi-Fi; say 'open internet panel' to toggle it.)")
            }
            "open_app" -> openAppByLabel(argument)
            "toggle_flashlight" -> toggleFlashlight(argument.equals("on", ignoreCase = true))
            "set_volume" -> adjustVolume(argument)
            "open_settings_panel" -> openSettingsPanel(argument)
            "create_timer" -> createTimer(argument.toIntOrNull() ?: 60)
            else -> ActionResult.Failed("Unsupported or confirmation-gated tool: $toolName")
        }
    }

    fun openAppByLabel(query: String): ActionResult {
        val target = query.trim()
        if (target.isEmpty()) return ActionResult.Failed("Please specify which app to open.")
        val apps = listLaunchableApps()
        val match = apps.firstOrNull { it.label.equals(target, ignoreCase = true) }
            ?: apps.firstOrNull { it.label.contains(target, ignoreCase = true) }
            ?: return ActionResult.Failed("Could not find an installed app matching \"$target\" on this device.")

        return try {
            val launch = context.packageManager.getLaunchIntentForPackage(match.packageName)
                ?: return ActionResult.Failed("${match.label} cannot be launched directly.")
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            ActionResult.DispatchedUnverified("Android को ${match.label} खोलने का अनुरोध भेज दिया है।")
        } catch (e: Exception) {
            ActionResult.Failed("Unable to launch ${match.label}: ${e.localizedMessage}")
        }
    }

    fun toggleFlashlight(turnOn: Boolean): ActionResult {
        return try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val torchCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return ActionResult.Failed("This device does not expose a camera flashlight.")

            cameraManager.setTorchMode(torchCameraId, turnOn)
            ActionResult.SucceededVerified(if (turnOn) "Flashlight turned ON." else "Flashlight turned OFF.")
        } catch (e: Exception) {
            ActionResult.Failed("Could not toggle flashlight: ${e.localizedMessage}")
        }
    }

    fun adjustVolume(direction: String): ActionResult {
        return try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val dir = when (direction.lowercase()) {
                "up" -> AudioManager.ADJUST_RAISE
                "down" -> AudioManager.ADJUST_LOWER
                "mute" -> AudioManager.ADJUST_MUTE
                else -> AudioManager.ADJUST_SAME
            }
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI)
            val pct = readTelemetry().volumePercent
            ActionResult.SucceededVerified("Media volume adjusted ($pct%).")
        } catch (e: Exception) {
            ActionResult.Failed("Unable to adjust volume: ${e.localizedMessage}")
        }
    }

    fun openSettingsPanel(panelType: String): ActionResult {
        return try {
            val action = when {
                panelType.contains("volume", ignoreCase = true) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                    Settings.Panel.ACTION_VOLUME
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                    Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                else -> Settings.ACTION_WIFI_SETTINGS
            }
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionResult.DispatchedUnverified("Opened Android system settings panel.")
        } catch (e: Exception) {
            ActionResult.Failed("Could not open settings panel: ${e.localizedMessage}")
        }
    }

    fun createTimer(seconds: Int): ActionResult {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceIn(5, 86400))
                putExtra(AlarmClock.EXTRA_MESSAGE, "Mr Timer")
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionResult.DispatchedUnverified("Sent timer request (${seconds}s) to your Clock app.")
        } catch (e: Exception) {
            ActionResult.Failed("No Clock app handled the timer request.")
        }
    }

    // --- L2 Consequential Handoffs (ONLY called after ConfirmationGate approval) ---
    fun openDialer(phoneOrQuery: String): ActionResult {
        return try {
            val cleaned = phoneOrQuery.filter { it.isDigit() || it == '+' }
            val uri = Uri.parse("tel:$cleaned")
            val intent = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionResult.DispatchedUnverified("Opened your Phone dialer for $phoneOrQuery. Tap Call to place the call.")
        } catch (e: Exception) {
            ActionResult.Failed("Could not open dialer: ${e.localizedMessage}")
        }
    }

    fun openWhatsAppDraft(phone: String, message: String): ActionResult {
        return try {
            val digits = phone.filter { it.isDigit() }
            val encoded = Uri.encode(message)
            val url = if (digits.isNotEmpty()) "https://wa.me/$digits?text=$encoded" else "https://wa.me/?text=$encoded"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionResult.DispatchedUnverified("Prepared WhatsApp draft. Please review and tap Send.")
        } catch (e: Exception) {
            ActionResult.Failed("Could not open WhatsApp handoff: ${e.localizedMessage}")
        }
    }

    fun openSmsDraft(phone: String, message: String): ActionResult {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${phone.trim()}")).apply {
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionResult.DispatchedUnverified("Prepared SMS draft in your messaging app. Please tap Send.")
        } catch (e: Exception) {
            ActionResult.Failed("Could not open SMS app: ${e.localizedMessage}")
        }
    }

    fun openCalendarEventInsert(title: String, description: String): ActionResult {
        return try {
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, title)
                putExtra(CalendarContract.Events.DESCRIPTION, description)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionResult.DispatchedUnverified("Opened Calendar event editor for \"$title\".")
        } catch (e: Exception) {
            ActionResult.Failed("No Calendar app available to insert event.")
        }
    }

    fun shareTextContent(text: String, subject: String = "Shared from Mr"): ActionResult {
        return try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(shareIntent, "Share via").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            ActionResult.DispatchedUnverified("Opened Android Share Sheet.")
        } catch (e: Exception) {
            ActionResult.Failed("Could not open Share Sheet: ${e.localizedMessage}")
        }
    }

    fun openAppDetailsSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}
