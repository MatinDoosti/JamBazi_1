package com.example.data.local.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * کلیدهای تایپ‌شده برای تنظیمات سبک و غیرحساس برنامه در DataStore Preferences.
 * هرگز نباید گذرواژه، کلید خصوصی رمزنگاری، راز اتاق یا پاسخ مخفی بازی در این فایل ذخیره شود.
 */
object AppPreferencesKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val TABLETOP_ANIMATIONS_ENABLED = booleanPreferencesKey("tabletop_animations_enabled")
    val GAME_ANIMATION_SPEED = stringPreferencesKey("game_animation_speed")
    val GAME_SPEED_PERCENT = intPreferencesKey("game_speed_percent")
    val CARD_BACK_STYLE = stringPreferencesKey("card_back_style")
    val CHAHAR_BARG_TABLE_STYLE = stringPreferencesKey("chahar_barg_table_style")
    val BOT_DIFFICULTY = stringPreferencesKey("bot_difficulty")
    val TABLE_THEME_OVERRIDE = stringPreferencesKey("table_theme_override")
    val CARD_BACK_THEME = stringPreferencesKey("card_back_theme")
    val LARGE_CARD_MODE = booleanPreferencesKey("large_card_mode")
    val PLAYER_STATS_ARCHIVE_JSON = stringPreferencesKey("player_stats_archive_json")
    val PLAYER_DISPLAY_NAME = stringPreferencesKey("player_display_name")
    val PLAYER_AVATAR_TOKEN = stringPreferencesKey("player_avatar_token")
    val SAVED_PARTY_ROSTERS_JSON = stringPreferencesKey("saved_party_rosters_json")
    val PARTY_TOURNAMENT_ARCHIVE_JSON = stringPreferencesKey("party_tournament_archive_v1")
    val ONLINE_RELAY_ENDPOINT = stringPreferencesKey("online_relay_endpoint")
}
