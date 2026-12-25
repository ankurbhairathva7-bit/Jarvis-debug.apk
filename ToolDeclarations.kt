package com.jarvis.assistant.live

import com.google.gson.JsonArray
import com.google.gson.JsonObject

object ToolDeclarations {

    private data class PropDef(
        val name: String,
        val type: String,
        val description: String,
        val required: Boolean = false
    )

    private fun fn(name: String, description: String, props: List<PropDef> = emptyList()): JsonObject {
        val properties = JsonObject()
        val required = JsonArray()
        for (p in props) {
            properties.add(p.name, JsonObject().apply {
                addProperty("type", p.type)
                addProperty("description", p.description)
            })
            if (p.required) required.add(p.name)
        }
        return JsonObject().apply {
            addProperty("name", name)
            addProperty("description", description)
            add("parameters", JsonObject().apply {
                addProperty("type", "OBJECT")
                add("properties", properties)
                if (required.size() > 0) add("required", required)
            })
        }
    }

    fun buildGeminiFunctionDeclarations(): JsonArray = JsonArray().apply {
        // Preserved Jarvis v1.0 tools
        add(fn("open_app", "Open an installed app by display name or package hint.", listOf(
            PropDef("app_name", "STRING", "Display name or package hint of the app.", true)
        )))
        add(fn("open_url", "Open an http or https URL in the browser.", listOf(
            PropDef("url", "STRING", "Full http/https URL.", true)
        )))
        add(fn("call_contact", "Initiate a phone call after user confirmation.", listOf(
            PropDef("target", "STRING", "Contact name or phone number.", true)
        )))
        add(fn("set_alarm", "Set an alarm for an hour (0..23) and minute (0..59).", listOf(
            PropDef("hour", "INTEGER", "Hour 0..23.", true),
            PropDef("minute", "INTEGER", "Minute 0..59.", true),
            PropDef("label", "STRING", "Optional alarm label.")
        )))
        add(fn("set_timer", "Start a countdown timer in seconds.", listOf(
            PropDef("seconds", "INTEGER", "Duration in seconds.", true),
            PropDef("label", "STRING", "Optional timer label.")
        )))
        add(fn("set_volume", "Adjust or set media volume (0..100).", listOf(
            PropDef("percent", "INTEGER", "Target volume percentage 0..100."),
            PropDef("direction", "STRING", "up, down, or mute.")
        )))
        add(fn("media_control", "Control active media playback.", listOf(
            PropDef("action", "STRING", "play, pause, toggle, next, previous, or stop.", true)
        )))
        add(fn("inspect_screen", "Read visible labeled elements on the current screen (requires Accessibility Service)."))
        add(fn("tap", "Tap or long-press a labeled element from the latest inspect_screen list.", listOf(
            PropDef("label", "STRING", "Exact label from latest inspect_screen list.", true),
            PropDef("action", "STRING", "tap or long_press (default tap).")
        )))
        add(fn("type_text", "Type non-sensitive text into an editable field from latest inspect_screen list.", listOf(
            PropDef("label", "STRING", "Exact field label.", true),
            PropDef("text", "STRING", "Text to type. Never passwords, PINs, or cards.", true)
        )))
        add(fn("scroll", "Scroll the current screen in a direction.", listOf(
            PropDef("direction", "STRING", "up, down, left, or right.", true),
            PropDef("distance", "NUMBER", "Relative distance 0.2..1.0 (default 0.6).")
        )))
        add(fn("wait_screen", "Wait briefly while the screen finishes loading.", listOf(
            PropDef("ms", "INTEGER", "Milliseconds to wait (200..3000).")
        )))

        // Upgraded Jarvis v2.0 Android control tools
        add(fn("open_camera", "Open the device camera app."))
        add(fn("open_gallery", "Open the photo gallery."))
        add(fn("open_maps", "Open Maps with an optional destination query.", listOf(
            PropDef("query", "STRING", "Place or address to search or navigate to.")
        )))
        add(fn("open_settings", "Open Android device Settings or a specific section.", listOf(
            PropDef("section", "STRING", "wifi, bluetooth, display, sound, battery, apps, or main.")
        )))
        add(fn("get_battery_info", "Check battery level, charging state, and temperature."))
        add(fn("get_device_info", "Get Android version, manufacturer, model, and available storage."))
        add(fn("read_notifications", "Read recent notifications if user granted Notification Access."))
        add(fn("set_reminder", "Create a calendar reminder/event draft for user approval.", listOf(
            PropDef("title", "STRING", "Reminder title.", true),
            PropDef("minutes_from_now", "INTEGER", "Minutes from now (default 60).")
        )))
        add(fn("prepare_sms", "Prepare an SMS draft in the Messages app for user approval.", listOf(
            PropDef("target", "STRING", "Contact name or phone number.", true),
            PropDef("message", "STRING", "Message text.", true)
        )))
        add(fn("prepare_whatsapp", "Prepare a WhatsApp message draft for user approval.", listOf(
            PropDef("phone_or_contact", "STRING", "Phone number with country code or contact name.", true),
            PropDef("message", "STRING", "Message text.", true)
        )))
        add(fn("remember_preference", "Save a personal fact or preference to long-term memory with user consent.", listOf(
            PropDef("memory", "STRING", "Concise fact/preference to remember.", true)
        )))
    }
}
