package com.example.data

import android.content.Context
import com.example.model.StudioSettings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("pixellab_settings", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(): StudioSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return StudioSettings()
        return runCatching { json.decodeFromString<StudioSettings>(raw) }
            .getOrDefault(StudioSettings())
    }

    fun save(settings: StudioSettings) {
        prefs.edit().putString(KEY_SETTINGS, json.encodeToString(settings)).apply()
    }

    companion object {
        private const val KEY_SETTINGS = "studio_settings_json"
    }
}
