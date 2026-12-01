package com.example.toodo.data.local.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object PreferencesKeys {
    val DARK_MODE = stringPreferencesKey("dark_mode")
    val DAILY_RESET_HOUR = intPreferencesKey("daily_reset_hour")
    val DAILY_RESET_MINUTE = intPreferencesKey("daily_reset_minute")
    val DEFAULT_REMINDER_OFFSETS = stringPreferencesKey("default_reminder_offsets")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val WEEK_START_DAY = intPreferencesKey("week_start_day")

    // ── App background ───────────────────────────────────────────────────────
    val BACKGROUND_MODE = stringPreferencesKey("background_mode")
    val BACKGROUND_IMAGE = stringPreferencesKey("background_image")
    val BACKGROUND_DIM = floatPreferencesKey("background_dim")
    val BACKGROUND_BLUR = intPreferencesKey("background_blur")
}
