package com.jarvis.assistant.tools

import com.google.gson.JsonObject
import com.jarvis.assistant.data.ConversationStore
import com.jarvis.assistant.data.JarvisConstants
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

data class PendingConfirmation(
    val title: String,
    val message: String,
    val onConfirm: suspend () -> String
)

class ToolDispatcher(
    private val deviceTools: DeviceTools,
    private val screenInspector: ScreenInspector,
    private val conversationStore: ConversationStore,
    private val onConfirmationNeeded: (PendingConfirmation) -> Unit
) {
    suspend fun dispatch(name: String, args: JsonObject): String {
        val result = withTimeoutOrNull(JarvisConstants.TOOL_TIMEOUT_MS) {
            runCatching { execute(name, args) }
                .getOrElse { "Tool error ($name): ${it.message}" }
        }
        return result ?: "Tool timed out after ${JarvisConstants.TOOL_TIMEOUT_MS / 1000} seconds."
    }

    private suspend fun execute(name: String, args: JsonObject): String {
        fun str(k: String) = if (args.has(k) && !args.get(k).isJsonNull) args.get(k).asString else ""
        fun intOrNull(k: String) = if (args.has(k) && !args.get(k).isJsonNull) args.get(k).asInt else null
        fun floatOr(k: String, d: Float) = if (args.has(k) && !args.get(k).isJsonNull) args.get(k).asFloat else d

        return when (name) {
            "open_app" -> deviceTools.openApp(str("app_name"))
            "open_url" -> deviceTools.openUrl(str("url"))
            "open_camera" -> deviceTools.openCamera()
            "open_gallery" -> deviceTools.openGallery()
            "open_maps" -> deviceTools.openMaps(str("query").ifBlank { null })
            "open_settings" -> deviceTools.openSettings(str("section").ifBlank { null })
            "set_alarm" -> deviceTools.setAlarm(intOrNull("hour") ?: -1, intOrNull("minute") ?: -1, str("label").ifBlank { null })
            "set_timer" -> deviceTools.setTimer(intOrNull("seconds") ?: -1, str("label").ifBlank { null })
            "set_reminder" -> deviceTools.setReminder(str("title").ifBlank { "Reminder" }, intOrNull("minutes_from_now") ?: 60)
            "set_volume" -> deviceTools.setVolume(intOrNull("percent"), str("direction").ifBlank { null })
            "media_control" -> deviceTools.mediaControl(str("action"))
            "get_battery_info" -> deviceTools.getBatteryInfo()
            "get_device_info" -> deviceTools.getDeviceInfo()
            "read_notifications" -> deviceTools.readNotifications()
            "prepare_sms" -> deviceTools.prepareSms(str("target"), str("message"))
            "prepare_whatsapp" -> deviceTools.prepareWhatsApp(str("phone_or_contact"), str("message"))
            "remember_preference" -> {
                val mem = str("memory")
                if (mem.isBlank()) "Nothing to save."
                else {
                    conversationStore.addMemory(mem)
                    "Saved memory: \"$mem\"."
                }
            }
            "call_contact" -> {
                val target = str("target")
                if (target.isBlank()) return "Missing contact name or number."
                val resolved = deviceTools.resolvePhoneNumber(target)
                    ?: return "Could not find \"$target\" in Contacts (grant Contacts permission or provide phone number)."
                onConfirmationNeeded(
                    PendingConfirmation(
                        title = "Confirm Phone Call",
                        message = "Call $target ($resolved)?",
                        onConfirm = { deviceTools.executeConfirmedCall(resolved) }
                    )
                )
                "Waiting for user confirmation before calling \"$target\" ($resolved)."
            }
            "inspect_screen" -> screenInspector.inspect().fold(
                onSuccess = { snap ->
                    if (snap.elements.isEmpty()) "Screen (${snap.packageName}) has no labeled interactive elements."
                    else "Screen (${snap.packageName}):\n" + snap.elements.joinToString("\n") {
                        "[${it.id}] ${it.label}${if (it.editable) " (editable)" else ""}"
                    }
                },
                onFailure = { it.message ?: "Screen inspection failed." }
            )
            "tap" -> {
                val label = str("label")
                val longPress = str("action").equals("long_press", ignoreCase = true)
                if (BlockedApps.isSensitiveTapLabel(label)) {
                    onConfirmationNeeded(
                        PendingConfirmation(
                            title = "Confirm Screen Action",
                            message = "Allow JARVIS to tap \"$label\"?",
                            onConfirm = { screenInspector.tapLabel(label, longPress).getOrElse { it.message ?: "Tap failed" } }
                        )
                    )
                    "Asked user to confirm before tapping \"$label\"."
                } else {
                    screenInspector.tapLabel(label, longPress).getOrElse { it.message ?: "Tap failed." }
                }
            }
            "type_text" -> screenInspector.typeText(str("label"), str("text")).getOrElse { it.message ?: "Typing failed." }
            "scroll" -> screenInspector.scroll(str("direction"), floatOr("distance", 0.6f)).getOrElse { it.message ?: "Scroll failed." }
            "wait_screen" -> {
                val ms = (intOrNull("ms") ?: 600).coerceIn(200, 3000)
                delay(ms.toLong())
                "Waited ${ms}ms."
            }
            else -> "Unknown tool: $name"
        }
    }
}
