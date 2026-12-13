package studio.latanvillegas.openradio.data

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import studio.latanvillegas.openradio.R
import java.util.Locale

/** Independent of the strict v1 pack catalog: no remote key, checksum or installed file changes. */
internal object SettingsTranslations {
    private val ids = listOf(
        R.string.settings_search,
        R.string.settings_search_empty,
        R.string.settings_language_search,
        R.string.settings_language_installed_filter,
        R.string.settings_language_updates_filter,
        R.string.settings_catalog_offline,
        R.string.settings_language_current,
        R.string.settings_backup,
        R.string.settings_backup_scope,
        R.string.settings_export_preferences,
        R.string.settings_import_preferences,
        R.string.settings_profiles,
        R.string.settings_profiles_desc,
        R.string.settings_profile_balanced,
        R.string.settings_profile_battery,
        R.string.settings_profile_night,
        R.string.settings_accessibility,
        R.string.settings_reset_category,
        R.string.settings_undo,
        R.string.settings_operation_error,
        R.string.settings_profiles_confirm,
        R.string.settings_reset_category_confirm,
        R.string.settings_import_confirm,
        R.string.settings_changed_count,
        R.string.settings_accessibility_desc,
        R.string.settings_cache_busy,
        R.string.settings_storage_usage,
        R.string.settings_refresh_storage,
        R.string.settings_storage_images,
        R.string.settings_storage_discover,
        R.string.settings_storage_database,
        R.string.settings_notifications,
        R.string.settings_notifications_desc,
        R.string.settings_copy_diagnostics,
        R.string.settings_diagnostics_desc,
        R.string.settings_diagnostics_copied,
        R.string.settings_preference_on,
        R.string.settings_preference_off,
        R.string.settings_custom_theme,
        R.string.settings_theme_schedule,
        R.string.settings_palette_primary,
        R.string.settings_palette_secondary,
        R.string.settings_palette_tertiary,
        R.string.settings_palette_background,
        R.string.settings_palette_surface,
        R.string.settings_palette_hex,
        R.string.settings_palette_invalid,
        R.string.settings_palette_preview,
        R.string.settings_palette_light,
        R.string.settings_palette_dark,
        R.string.settings_appearance_mode_desc,
        R.string.settings_schedule_day,
        R.string.settings_schedule_night,
        R.string.settings_schedule_start_day,
        R.string.settings_schedule_start_night,
        R.string.settings_schedule_invalid,
        R.string.settings_appearance_disable,
        R.string.settings_schedule_local_time,
        R.string.settings_appearance_mode,
        R.string.settings_appearance_manual,
        R.string.settings_palette_library,
        R.string.settings_palette_name,
        R.string.settings_palette_rename,
        R.string.settings_palette_delete,
        R.string.settings_palette_name_invalid
    )
    private val indices = ids.withIndex().associate { it.value to it.index }
    private val native = setOf("es", "en", "fr", "it", "pt")

    internal val bundled: Map<String, List<String>> by lazy {
        (settingsTranslationsA + settingsTranslationsB + settingsTranslationsC + settingsTranslationsD)
            .mapValues { (tag, values) -> values + paletteLibraryTranslations.getValue(tag) }
    }

    internal fun translationTag(locale: Locale): String {
        if (locale.language == "zh") {
            return if (locale.script == "Hant" || (locale.script.isEmpty() && locale.country in setOf("TW", "HK", "MO"))) "zh-Hant" else "zh-Hans"
        }
        return when (locale.language) {
            "qu" -> if (locale.country.isEmpty() || locale.country == "PE") "qu-PE" else locale.toLanguageTag()
            "iw" -> "he"
            "in" -> "id"
            "tl" -> "fil"
            else -> locale.language
        }
    }

    fun text(context: Context, locale: Locale, id: Int, args: Array<out Any>): String? {
        val index = indices[id] ?: return null
        val tag = translationTag(locale)
        if (tag in native) {
            val localized = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
                setLocales(LocaleList.forLanguageTags(tag))
            })
            return if (args.isEmpty()) localized.getString(id) else localized.getString(id, *args)
        }
        val value = bundled[tag]?.getOrNull(index)?.takeIf { it.isNotBlank() } ?: return null
        return try {
            if (args.isEmpty()) value else String.format(locale, value, *args)
        } catch (_: java.util.IllegalFormatException) {
            null
        }
    }

    internal val stringCount: Int get() = ids.size
}
