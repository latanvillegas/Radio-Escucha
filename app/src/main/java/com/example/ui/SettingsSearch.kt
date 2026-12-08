package com.example.ui

import androidx.compose.runtime.Composable
import com.example.R

// Index section labels and actual setting descriptions, not hard-coded English keywords.
private val settingsSearchResources = mapOf(
    "general" to listOf(R.string.settings_general, R.string.settings_section_general, R.string.settings_language, R.string.language_pack_builtin, R.string.language_pack_manage, R.string.language_pack_description, R.string.settings_startup, R.string.settings_startup_desc, R.string.settings_player_mode),
    "appearance" to listOf(R.string.settings_appearance, R.string.settings_section_appearance, R.string.settings_theme, R.string.settings_accent, R.string.settings_custom_theme,
        R.string.settings_theme_schedule, R.string.settings_palette_hex, R.string.settings_palette_primary,
        R.string.settings_palette_secondary, R.string.settings_palette_tertiary, R.string.settings_palette_background,
        R.string.settings_palette_surface, R.string.settings_schedule_day, R.string.settings_schedule_night,
        R.string.settings_schedule_start_day, R.string.settings_schedule_start_night),
    "accessibility" to listOf(R.string.settings_accessibility, R.string.settings_accessibility_desc, R.string.ui_tamano_de_fuente, R.string.ui_tamano_de_iconos, R.string.settings_density, R.string.station_animations, R.string.station_animations_description),
    "playback" to listOf(R.string.settings_playback, R.string.settings_section_playback, R.string.settings_reconnect, R.string.settings_reconnect_desc, R.string.settings_quality, R.string.settings_auto, R.string.settings_single_track, R.string.settings_quality_unavailable, R.string.settings_quality),
    "music" to listOf(R.string.settings_music_info, R.string.settings_section_music, R.string.settings_metadata, R.string.settings_metadata_desc, R.string.settings_artwork, R.string.settings_artwork_desc, R.string.settings_copy_format),
    "network" to listOf(R.string.settings_network_storage, R.string.settings_section_network, R.string.settings_data_saver, R.string.settings_data_saver_desc, R.string.settings_wifi_images, R.string.settings_wifi_images_desc, R.string.settings_clear_cache, R.string.settings_cache_cleared, R.string.settings_cache_error, R.string.settings_clear_cache_desc, R.string.settings_storage_usage, R.string.settings_storage_images, R.string.settings_storage_discover, R.string.settings_storage_database, R.string.language_pack_installed),
    "notifications" to listOf(R.string.settings_notifications, R.string.settings_notifications_desc),
    "privacy" to listOf(R.string.settings_privacy, R.string.settings_section_privacy, R.string.settings_history, R.string.settings_history_desc, R.string.settings_external_services, R.string.settings_external_desc, R.string.settings_privacy_policy),
    "maintenance" to listOf(R.string.settings_backup, R.string.settings_backup_scope, R.string.settings_profiles, R.string.settings_profiles_desc, R.string.settings_export_preferences, R.string.settings_import_preferences, R.string.settings_reset_category, R.string.settings_accessibility),
    "advanced" to listOf(R.string.settings_advanced, R.string.settings_section_advanced, R.string.settings_connection, R.string.settings_connected, R.string.settings_mobile, R.string.settings_losing, R.string.settings_disconnected, R.string.settings_playback_state, R.string.settings_playing, R.string.settings_paused, R.string.settings_buffering, R.string.settings_error, R.string.settings_idle, R.string.settings_codec, R.string.settings_unknown, R.string.settings_available_bitrate, R.string.settings_selected_bitrate, R.string.settings_adaptive, R.string.settings_last_error, R.string.settings_no_error, R.string.settings_reset, R.string.settings_reset_desc, R.string.settings_copy_diagnostics, R.string.settings_diagnostics_desc),
    "about" to listOf(R.string.ui_acerca_de, R.string.settings_section_about, R.string.settings_version, R.string.settings_source, R.string.settings_licenses, R.string.settings_support),
)

@Composable
internal fun settingsSearchTerms(section: String): List<String> =
    settingsSearchResources[section].orEmpty().map { stringResource(it) }

@Composable
internal fun settingsSearchHasResults(query: String): Boolean =
    settingsSearchResources.keys.any { key -> settingsMatches(query, *settingsSearchTerms(key).toTypedArray()) }
