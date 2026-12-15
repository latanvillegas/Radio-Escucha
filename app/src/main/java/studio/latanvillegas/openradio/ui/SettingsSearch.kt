package studio.latanvillegas.openradio.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import studio.latanvillegas.openradio.R

/** Each search entry represents one real control; tokens must match within the same entry. */
private data class SearchSection(val heading: List<Int>, val rows: List<List<Int>>)

private val settingsSearchIndex = mapOf(
    "general" to SearchSection(listOf(R.string.settings_general, R.string.settings_section_general), listOf(
        listOf(R.string.settings_language, R.string.language_pack_builtin),
        listOf(R.string.language_pack_manage, R.string.language_pack_description, R.string.settings_language_search, R.string.settings_language_installed_filter, R.string.settings_language_updates_filter, R.string.settings_catalog_offline, R.string.settings_language_current),
        listOf(R.string.settings_startup, R.string.settings_startup_desc),
        listOf(R.string.settings_player_mode, R.string.settings_auto, R.string.settings_compact, R.string.settings_expanded),
        listOf(R.string.settings_auto_hide_navigation, R.string.settings_auto_hide_navigation_desc)
    )),
    "appearance" to SearchSection(listOf(R.string.settings_appearance, R.string.settings_section_appearance), listOf(
        listOf(R.string.settings_theme),
        listOf(R.string.settings_accent, R.string.settings_blue, R.string.settings_green, R.string.settings_violet, R.string.settings_amber, R.string.settings_theme_default),
        listOf(R.string.settings_custom_theme, R.string.settings_palette_library, R.string.settings_palette_name, R.string.settings_palette_hex, R.string.settings_palette_primary, R.string.settings_palette_secondary, R.string.settings_palette_tertiary, R.string.settings_palette_background, R.string.settings_palette_surface, R.string.settings_palette_preview, R.string.settings_palette_light, R.string.settings_palette_dark),
        listOf(R.string.settings_theme_schedule, R.string.settings_schedule_day, R.string.settings_schedule_night, R.string.settings_schedule_start_day, R.string.settings_schedule_start_night, R.string.settings_schedule_local_time)
    )),
    "accessibility" to SearchSection(listOf(R.string.settings_accessibility, R.string.settings_accessibility_desc), listOf(
        listOf(R.string.ui_tamano_de_fuente),
        listOf(R.string.ui_tamano_de_iconos),
        listOf(R.string.settings_density, R.string.settings_compact, R.string.settings_comfortable),
        listOf(R.string.station_animations, R.string.station_animations_description)
    )),
    "playback" to SearchSection(listOf(R.string.settings_playback, R.string.settings_section_playback), listOf(
        listOf(R.string.settings_background_playback),
        listOf(R.string.settings_reconnect, R.string.settings_reconnect_desc),
        listOf(R.string.settings_quality, R.string.settings_auto, R.string.settings_single_track, R.string.settings_quality_unavailable)
    )),
    "music" to SearchSection(listOf(R.string.settings_music_info, R.string.settings_section_music), listOf(
        listOf(R.string.settings_metadata, R.string.settings_metadata_desc),
        listOf(R.string.settings_artwork, R.string.settings_artwork_desc),
        listOf(R.string.settings_copy_format, R.string.settings_copy_full, R.string.settings_copy_artist, R.string.settings_copy_title)
    )),
    "network" to SearchSection(listOf(R.string.settings_network_storage, R.string.settings_section_network), listOf(
        listOf(R.string.settings_data_saver, R.string.settings_data_saver_desc),
        listOf(R.string.settings_wifi_images, R.string.settings_wifi_images_desc),
        listOf(R.string.settings_clear_cache, R.string.settings_cache_cleared, R.string.settings_cache_error, R.string.settings_clear_cache_desc, R.string.settings_cache_busy),
        listOf(R.string.settings_storage_usage, R.string.settings_refresh_storage, R.string.settings_storage_images, R.string.settings_storage_discover, R.string.settings_storage_database, R.string.language_pack_installed),
        listOf(R.string.settings_storage_images),
        listOf(R.string.settings_storage_discover),
        listOf(R.string.settings_storage_database),
        listOf(R.string.language_pack_installed)
    )),
    "notifications" to SearchSection(listOf(R.string.settings_notifications, R.string.settings_notifications_desc), listOf(
        listOf(R.string.settings_notifications, R.string.settings_notifications_desc)
    )),
    "privacy" to SearchSection(listOf(R.string.settings_privacy, R.string.settings_section_privacy), listOf(
        listOf(R.string.settings_history, R.string.settings_history_desc),
        listOf(R.string.settings_external_services, R.string.settings_external_desc),
        listOf(R.string.settings_privacy_policy)
    )),
    "maintenance" to SearchSection(listOf(R.string.settings_backup, R.string.settings_backup_scope), listOf(
        listOf(R.string.settings_backup, R.string.settings_backup_scope, R.string.settings_export_preferences,
            R.string.settings_import_preferences, R.string.settings_reset_category, R.string.settings_undo,
            R.string.settings_profiles, R.string.settings_profiles_desc, R.string.settings_profile_balanced,
            R.string.settings_profile_battery, R.string.settings_profile_night)
    )),
    "advanced" to SearchSection(listOf(R.string.settings_advanced, R.string.settings_section_advanced), listOf(
        listOf(R.string.settings_connection, R.string.settings_connected, R.string.settings_mobile, R.string.settings_losing, R.string.settings_disconnected),
        listOf(R.string.settings_playback_state, R.string.settings_playing, R.string.settings_paused, R.string.settings_buffering, R.string.settings_error, R.string.settings_idle),
        listOf(R.string.settings_codec, R.string.settings_unknown),
        listOf(R.string.settings_available_bitrate),
        listOf(R.string.settings_selected_bitrate, R.string.settings_adaptive),
        listOf(R.string.settings_last_error, R.string.settings_no_error),
        listOf(R.string.settings_copy_diagnostics, R.string.settings_diagnostics_desc),
        listOf(R.string.settings_reset, R.string.settings_reset_desc)
    )),
    "updates" to SearchSection(listOf(R.string.settings_updates, R.string.settings_updates_desc), listOf(
        listOf(R.string.settings_update_notices),
        listOf(R.string.settings_check_updates)
    )),
    "about" to SearchSection(listOf(R.string.ui_acerca_de, R.string.settings_section_about), listOf(
        listOf(R.string.settings_version),
        listOf(R.string.settings_source),
        listOf(R.string.settings_licenses),
        listOf(R.string.settings_support),
        listOf(R.string.feedback_suggest)
    )),
    "support" to SearchSection(listOf(R.string.settings_support_development, R.string.settings_support_development_desc), listOf(
        listOf(R.string.settings_support_coffee, R.string.settings_support_coffee_desc),
        listOf(R.string.settings_share_app)
    ))
)

internal val LocalSettingsSection = compositionLocalOf { "" }

@Composable
private fun matchesResources(query: String, resources: List<Int>): Boolean {
    // The version label contains a format argument; use its unformatted resource string here.
    val values = resources.map { stringResource(it) }
    return settingsMatches(query, *values.toTypedArray())
}

@Composable
internal fun settingsHeadingMatches(section: String, query: String): Boolean =
    settingsSearchIndex[section]?.heading?.let { matchesResources(query, it) } == true

@Composable
internal fun settingsSectionMatches(section: String, query: String): Boolean {
    val index = settingsSearchIndex[section] ?: return false
    return matchesResources(query, index.heading) || index.rows.any { matchesResources(query, it) }
}

@Composable
internal fun settingsRowMatches(resourceId: Int): Boolean {
    val query = LocalSettingsSearch.current
    if (query.isBlank()) return true
    val section = settingsSearchIndex[LocalSettingsSection.current] ?: return false
    return section.rows.any { it.first() == resourceId && matchesResources(query, it) }
}

@Composable
internal fun settingsSearchHasResults(query: String): Boolean =
    settingsSearchIndex.keys.any { settingsSectionMatches(it, query) }
