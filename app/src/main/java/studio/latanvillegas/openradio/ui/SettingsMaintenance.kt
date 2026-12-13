package studio.latanvillegas.openradio.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import studio.latanvillegas.openradio.R
import studio.latanvillegas.openradio.data.SettingsBackup
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val profileLabels = linkedMapOf(
    "balanced" to R.string.settings_profile_balanced,
    "battery" to R.string.settings_profile_battery,
    "data" to R.string.settings_data_saver,
    "night" to R.string.settings_profile_night,
    "accessible" to R.string.settings_accessibility
)
private val groupLabels = linkedMapOf(
    "general" to R.string.settings_general, "appearance" to R.string.settings_appearance,
    "accessibility" to R.string.settings_accessibility, "playback" to R.string.settings_playback, "music" to R.string.settings_music_info,
    "network" to R.string.settings_network_storage, "privacy" to R.string.settings_privacy,
    "updates" to R.string.settings_updates
)

@Composable
internal fun SettingsMaintenance(onDismiss: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }
    var undo by remember { mutableStateOf<Pair<Map<String, String>, Map<String, String>>?>(null) }
    var pending by remember { mutableStateOf<Map<String, String>?>(null) }
    var resetGroup by remember { mutableStateOf<String?>(null) }
    var selectedProfile by remember { mutableStateOf<String?>(null) }
    var changes by remember { mutableStateOf<Map<String, Pair<String, String>>>(emptyMap()) }
    var expected by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    fun preview(values: Map<String, String>, current: Map<String, String>) {
        expected = current.filterKeys { it in values }
        changes = values.filter { (key, value) -> current[key] != value }
            .mapValues { (key, value) -> current.getValue(key) to value }
    }

    fun runOperation(operation: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            try { operation() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { message = R.string.settings_operation_error }
            finally { busy = false }
        }
    }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runOperation {
            val (candidate, current) = withContext(Dispatchers.IO) {
                SettingsBackup.read(context, uri) to SettingsBackup.current(context)
            }
            preview(candidate, current)
            pending = candidate
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runOperation {
            withContext(Dispatchers.IO) { SettingsBackup.write(context, uri) }
            message = R.string.language_pack_saved
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.settings_backup)) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_backup_scope), style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = {
                     if (!tryDocumentLaunch { exporter.launch("openradio-settings.json") })
                         message = R.string.settings_operation_error
                 }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_export_preferences))
                }
                OutlinedButton(onClick = {
                     if (!tryDocumentLaunch { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) })
                         message = R.string.settings_operation_error
                 },
                    enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_import_preferences))
                }
                HorizontalDivider()
                Text(stringResource(R.string.settings_profiles), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.settings_profiles_desc), style = MaterialTheme.typography.bodySmall)
                profileLabels.forEach { (id, label) ->
                    OutlinedButton(onClick = {
                        runOperation {
                            val current = withContext(Dispatchers.IO) { SettingsBackup.current(context) }
                            preview(SettingsBackup.profiles.getValue(id), current)
                            selectedProfile = id
                        }
                    }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(label))
                    }
                }
                HorizontalDivider()
                Text(stringResource(R.string.settings_reset_category), style = MaterialTheme.typography.titleMedium)
                groupLabels.forEach { (id, label) ->
                    TextButton(onClick = {
                        runOperation {
                            val current = withContext(Dispatchers.IO) { SettingsBackup.current(context) }
                            preview(SettingsBackup.categoryDefaults(id), current)
                            resetGroup = id
                        }
                    }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(label))
                    }
                }
                if (undo != null) {
                    OutlinedButton(onClick = {
                        val previous = undo ?: return@OutlinedButton
                        runOperation {
                            withContext(Dispatchers.IO) { SettingsBackup.apply(context, previous.first, expected = previous.second) }
                            undo = null
                            message = R.string.done
                        }
                    }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.settings_undo)) }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                message?.let { Text(stringResource(it)) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.ui_cerrar)) } }
    )

    val profile = selectedProfile
    val group = resetGroup
    val candidate = pending
    if (profile != null || group != null || candidate != null) {
        AlertDialog(
            onDismissRequest = { if (!busy) { selectedProfile = null; resetGroup = null; pending = null } },
            title = { Text(stringResource(when {
                profile != null -> profileLabels.getValue(profile)
                group != null -> groupLabels.getValue(group)
                else -> R.string.settings_import_preferences
            })) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(when {
                        profile != null -> R.string.settings_profiles_confirm
                        group != null -> R.string.settings_reset_category_confirm
                        else -> R.string.settings_import_confirm
                    }))
                    if (candidate != null || profile != null || group != null) {
                        Text(stringResource(R.string.settings_changed_count, changes.size))
                        Column(Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            changes.forEach { (key, pair) ->
                                Text(preferenceLabel(key), style = MaterialTheme.typography.labelLarge)
                                Text(preferenceValue(key, pair.first) + " → " + preferenceValue(key, pair.second),
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Text(stringResource(R.string.settings_backup_scope), style = MaterialTheme.typography.bodySmall)
                    message?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    runOperation {
                        val values = when {
                            profile != null -> SettingsBackup.profiles.getValue(profile)
                            group != null -> SettingsBackup.categoryDefaults(group)
                            else -> checkNotNull(candidate)
                        }
                        // Only undo preferences actually changed by this operation.
                        val changed = values.filterKeys { it in changes }
                        if (changed.isNotEmpty()) {
                            val previous = try {
                                withContext(Dispatchers.IO) {
                                    SettingsBackup.apply(context, changed, expected = expected)
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (failure: Exception) {
                                // Refresh the preview, but require a fresh user confirmation before writing.
                                val current = withContext(Dispatchers.IO) { SettingsBackup.current(context) }
                                preview(values, current)
                                throw failure
                            }
                            undo = previous.filterKeys { it in changed } to changed
                        }
                        selectedProfile = null; resetGroup = null; pending = null
                        message = R.string.done
                    }
                }, enabled = !busy) { Text(stringResource(R.string.settings_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { selectedProfile = null; resetGroup = null; pending = null }, enabled = !busy) {
                    Text(stringResource(R.string.ui_cancelar))
                }
            }
        )
    }
}

@Composable
private fun preferenceLabel(key: String): String = stringResource(when (key) {
    "app_theme" -> R.string.settings_theme
    "font_size" -> R.string.ui_tamano_de_fuente
    "icon_size" -> R.string.ui_tamano_de_iconos
    "station_animations_enabled" -> R.string.station_animations
    else -> when (studio.latanvillegas.openradio.data.SettingKey.entries.firstOrNull { it.storageKey.name == key }) {
        studio.latanvillegas.openradio.data.SettingKey.STARTUP -> R.string.settings_startup
        studio.latanvillegas.openradio.data.SettingKey.RECONNECT -> R.string.settings_reconnect
        studio.latanvillegas.openradio.data.SettingKey.METADATA -> R.string.settings_metadata
        studio.latanvillegas.openradio.data.SettingKey.ARTWORK -> R.string.settings_artwork
        studio.latanvillegas.openradio.data.SettingKey.DATA_SAVER -> R.string.settings_data_saver
        studio.latanvillegas.openradio.data.SettingKey.WIFI_IMAGES -> R.string.settings_wifi_images
        studio.latanvillegas.openradio.data.SettingKey.HISTORY -> R.string.settings_history
        null -> R.string.settings_unknown
        else -> settingTitle(studio.latanvillegas.openradio.data.SettingKey.entries.first { it.storageKey.name == key })
    }
})

@Composable
private fun preferenceValue(key: String, value: String): String = when (key) {
    "app_theme" -> stringResource(studio.latanvillegas.openradio.data.AppTheme.valueOf(value).labelRes())
    "font_size" -> stringResource(studio.latanvillegas.openradio.data.AppFontSize.valueOf(value).labelRes())
    "icon_size" -> stringResource(studio.latanvillegas.openradio.data.AppIconSize.valueOf(value).labelRes())
    else -> when (value) {
        "on", "true" -> stringResource(R.string.settings_preference_on)
        "off", "false" -> stringResource(R.string.settings_preference_off)
        else -> {
            val setting = studio.latanvillegas.openradio.data.SettingKey.entries.firstOrNull { it.storageKey.name == key }
            when (setting) {
                studio.latanvillegas.openradio.data.SettingKey.CUSTOM_PALETTE ->
                    studio.latanvillegas.openradio.data.CustomThemePalette.parse(value)?.colors?.joinToString(" · ") ?: value
                studio.latanvillegas.openradio.data.SettingKey.PALETTE_LIBRARY ->
                    studio.latanvillegas.openradio.data.PaletteLibrary.decode(value).orEmpty().joinToString("\n") {
                        it.name + ": " + it.palette.colors.joinToString(" · ")
                    }.ifBlank { "—" }
                studio.latanvillegas.openradio.data.SettingKey.THEME_SCHEDULE -> {
                    val schedule = studio.latanvillegas.openradio.data.ThemeSchedule.parse(value)
                    if (schedule == null) value else
                        "${studio.latanvillegas.openradio.data.ThemeSchedule.formatTime(schedule.dayStart)} ${stringResource(schedule.dayTheme.labelRes())} · " +
                        "${studio.latanvillegas.openradio.data.ThemeSchedule.formatTime(schedule.nightStart)} ${stringResource(schedule.nightTheme.labelRes())}"
                }
                null -> value
                else -> stringResource(settingValueLabel(setting, value))
            }
        }
    }
}
