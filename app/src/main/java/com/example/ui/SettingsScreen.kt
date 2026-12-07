package com.example.ui

import com.example.data.LanguagePacks

import com.example.data.appString

import com.example.data.AdvancedSettings
import com.example.data.SettingKey
import com.example.util.ConnectivityObserver
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.*

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.AppFontSize
import com.example.data.AppIconSize
import com.example.data.AppLanguage
import com.example.data.AppTheme
import com.example.ui.theme.Surface3D
import com.example.ui.theme.colorSchemeForTheme

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    radioViewModel: RadioViewModel,
    onBack: () -> Unit,
    currentLanguage: AppLanguage = AppLanguage.SYSTEM,
    onLanguageChange: (AppLanguage) -> Unit = {}
) {
    val currentTheme by viewModel.appTheme.collectAsStateWithLifecycle()
    val currentFontSize by viewModel.appFontSize.collectAsStateWithLifecycle()
    val currentIconSize by viewModel.appIconSize.collectAsStateWithLifecycle()
    val animationsEnabled by viewModel.stationAnimationsEnabled.collectAsStateWithLifecycle()
    val advanced by viewModel.advancedSettings.collectAsStateWithLifecycle()
    val diagnostics by radioViewModel.diagnostics.collectAsStateWithLifecycle()
    val network by radioViewModel.networkStatus.collectAsStateWithLifecycle()
    val playback by radioViewModel.playbackStatus.collectAsStateWithLifecycle()
    val cacheStatus by viewModel.cacheStatus.collectAsStateWithLifecycle()

    SettingsContent(
        currentLanguage = currentLanguage,
        currentTheme = currentTheme,
        currentFontSize = currentFontSize,
        currentIconSize = currentIconSize,
        animationsEnabled = animationsEnabled,
        onBack = onBack,
        onLanguageChange = onLanguageChange,
        onThemeChange = viewModel::setTheme,
        onFontSizeChange = viewModel::setFontSize,
        onIconSizeChange = viewModel::setIconSize,
        onAnimationsChange = viewModel::setStationAnimationsEnabled,
        advanced = advanced,
        onAdvancedChange = viewModel::setAdvanced,
        diagnostics = diagnostics,
        network = network,
        playback = playback,
        cacheStatus = cacheStatus,
        onTrackSelect = radioViewModel::changeAudioTrack,
        onClearCaches = viewModel::clearCaches,
        onReset = { viewModel.resetPreferences { onLanguageChange(AppLanguage.SYSTEM) } }
    )
}

private enum class SettingsPicker { LANGUAGE, THEME, FONT_SIZE, ICON_SIZE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsContent(
    currentLanguage: AppLanguage,
    currentTheme: AppTheme,
    currentFontSize: AppFontSize,
    currentIconSize: AppIconSize,
    animationsEnabled: Boolean,
    onBack: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (AppTheme) -> Unit,
    onFontSizeChange: (AppFontSize) -> Unit,
    onIconSizeChange: (AppIconSize) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    advanced: AdvancedSettings = AdvancedSettings(),
    onAdvancedChange: (SettingKey, String) -> Unit = { _, _ -> },
    diagnostics: PlaybackDiagnostics = PlaybackDiagnostics(),
    network: ConnectivityObserver.Status = ConnectivityObserver.Status.Unavailable,
    playback: PlaybackStatus = PlaybackStatus.IDLE,
    cacheStatus: Boolean? = null,
    onTrackSelect: (AudioTrackOption?) -> Unit = {},
    onClearCaches: () -> Unit = {},
    onReset: () -> Unit = {}
) {
    var picker by rememberSaveable { mutableStateOf<SettingsPicker?>(null) }
    var showLanguagePacks by rememberSaveable { mutableStateOf(false) }
    val externalLanguage = LocalLanguagePack.current
    var advancedPicker by rememberSaveable { mutableStateOf<SettingKey?>(null) }
    var qualityPicker by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var confirmCache by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    fun openLink(url: String) {
        runCatching { uriHandler.openUri(url) }.onFailure {
            android.widget.Toast.makeText(context, context.appString(R.string.settings_link_error), android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ui_ajustes), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.ui_atras))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = Color.Transparent,
        modifier = Modifier.background(Surface3D.ambientScreenBrush())
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsGroup("general", Icons.Default.Settings, stringResource(R.string.settings_general), stringResource(R.string.settings_section_general), true) {
                    PreferenceRow(
                        icon = Icons.Default.Language,
                        title = stringResource(if (externalLanguage == null) R.string.settings_language else R.string.language_pack_builtin),
                        value = stringResource(currentLanguage.labelRes()),
                        modifier = Modifier.testTag("settings_language"),
                        onClick = { picker = SettingsPicker.LANGUAGE }
                    )
                    SettingsDivider()
                    PreferenceRow(Icons.Default.Language, stringResource(R.string.language_pack_manage),
                        externalLanguage?.name ?: stringResource(R.string.language_pack_description),
                        modifier = Modifier.testTag("settings_language_packs"),
                        onClick = { showLanguagePacks = true })
                    SettingsDivider()
                    SettingsToggle(Icons.Default.PlayCircle, R.string.settings_startup, R.string.settings_startup_desc,
                        advanced.enabled(SettingKey.STARTUP)) { onAdvancedChange(SettingKey.STARTUP, if (it) "on" else "off") }
                    SettingsDivider()
                    PreferenceRow(Icons.Default.ViewCompact, stringResource(R.string.settings_player_mode),
                        stringResource(settingValueLabel(SettingKey.PLAYER_MODE, advanced[SettingKey.PLAYER_MODE])),
                        onClick = { advancedPicker = SettingKey.PLAYER_MODE })
                }
                SettingsGroup("appearance", Icons.Default.Palette, stringResource(R.string.settings_appearance), stringResource(R.string.settings_section_appearance), false) {
                    PreferenceRow(
                        icon = Icons.Default.Palette,
                        title = stringResource(R.string.settings_theme),
                        value = stringResource(currentTheme.labelRes()),
                        modifier = Modifier.testTag("settings_theme"),
                        onClick = { picker = SettingsPicker.THEME }
                    )
                    SettingsDivider()
                    PreferenceRow(
                        icon = Icons.Default.FormatSize,
                        title = stringResource(R.string.ui_tamano_de_fuente),
                        value = stringResource(currentFontSize.labelRes()),
                        modifier = Modifier.testTag("settings_font_size"),
                        onClick = { picker = SettingsPicker.FONT_SIZE }
                    )
                    SettingsDivider()
                    PreferenceRow(
                        icon = Icons.Default.GridView,
                        title = stringResource(R.string.ui_tamano_de_iconos),
                        value = stringResource(currentIconSize.labelRes()),
                        modifier = Modifier.testTag("settings_icon_size"),
                        onClick = { picker = SettingsPicker.ICON_SIZE }
                    )
                    SettingsDivider()
                    PreferenceRow(Icons.Default.ColorLens, stringResource(R.string.settings_accent),
                        stringResource(settingValueLabel(SettingKey.ACCENT, advanced[SettingKey.ACCENT])),
                        onClick = { advancedPicker = SettingKey.ACCENT })
                    SettingsDivider()
                    PreferenceRow(Icons.Default.ViewAgenda, stringResource(R.string.settings_density),
                        stringResource(settingValueLabel(SettingKey.DENSITY, advanced[SettingKey.DENSITY])),
                        onClick = { advancedPicker = SettingKey.DENSITY })
                }
                SettingsGroup("playback", Icons.Default.Headphones, stringResource(R.string.settings_playback), stringResource(R.string.settings_section_playback), false) {
                    SettingsToggle(Icons.Default.Sync, R.string.settings_reconnect, R.string.settings_reconnect_desc,
                        advanced.enabled(SettingKey.RECONNECT)) { onAdvancedChange(SettingKey.RECONNECT, if (it) "on" else "off") }
                    SettingsDivider()
                    if (diagnostics.canSelect) {
                        PreferenceRow(Icons.Default.Equalizer, stringResource(R.string.settings_quality),
                            diagnostics.manualTrack?.let { audioTrackLabel(it) } ?: stringResource(R.string.settings_auto),
                            onClick = { qualityPicker = true })
                    } else {
                        ReadOnlySetting(Icons.Default.Equalizer, stringResource(R.string.settings_quality),
                            stringResource(if (diagnostics.options.size == 1) R.string.settings_single_track else R.string.settings_quality_unavailable))
                    }
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .toggleable(
                                value = animationsEnabled,
                                role = Role.Switch,
                                onValueChange = onAnimationsChange
                            )
                            .testTag("settings_animations")
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PreferenceIcon(Icons.Default.Animation)
                        PreferenceText(
                            title = stringResource(R.string.station_animations),
                            value = stringResource(R.string.station_animations_description),
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = animationsEnabled, onCheckedChange = null)
                    }
                }
                SettingsGroup("music", Icons.Default.MusicNote, stringResource(R.string.settings_music_info), stringResource(R.string.settings_section_music), false) {
                    SettingsToggle(Icons.Default.MusicNote, R.string.settings_metadata, R.string.settings_metadata_desc,
                        advanced.enabled(SettingKey.METADATA)) { onAdvancedChange(SettingKey.METADATA, if (it) "on" else "off") }
                    SettingsDivider()
                    SettingsToggle(Icons.Default.Image, R.string.settings_artwork, R.string.settings_artwork_desc,
                        advanced.enabled(SettingKey.ARTWORK)) { onAdvancedChange(SettingKey.ARTWORK, if (it) "on" else "off") }
                    SettingsDivider()
                    PreferenceRow(Icons.Default.ContentCopy, stringResource(R.string.settings_copy_format),
                        stringResource(settingValueLabel(SettingKey.COPY_FORMAT, advanced[SettingKey.COPY_FORMAT])),
                        onClick = { advancedPicker = SettingKey.COPY_FORMAT })
                }
                SettingsGroup("network", Icons.Default.Wifi, stringResource(R.string.settings_network_storage), stringResource(R.string.settings_section_network), false) {
                    SettingsToggle(Icons.Default.DataSaverOn, R.string.settings_data_saver, R.string.settings_data_saver_desc,
                        advanced.enabled(SettingKey.DATA_SAVER)) { onAdvancedChange(SettingKey.DATA_SAVER, if (it) "on" else "off") }
                    SettingsDivider()
                    SettingsToggle(Icons.Default.Wifi, R.string.settings_wifi_images, R.string.settings_wifi_images_desc,
                        advanced.enabled(SettingKey.WIFI_IMAGES)) { onAdvancedChange(SettingKey.WIFI_IMAGES, if (it) "on" else "off") }
                    SettingsDivider()
                    PreferenceRow(Icons.Default.CleaningServices, stringResource(R.string.settings_clear_cache),
                        stringResource(when (cacheStatus) { true -> R.string.settings_cache_cleared; false -> R.string.settings_cache_error; null -> R.string.settings_clear_cache_desc }),
                        onClick = { confirmCache = true })
                }
                SettingsGroup("privacy", Icons.Default.PrivacyTip, stringResource(R.string.settings_privacy), stringResource(R.string.settings_section_privacy), false) {
                    SettingsToggle(Icons.Default.History, R.string.settings_history, R.string.settings_history_desc,
                        advanced.enabled(SettingKey.HISTORY)) { onAdvancedChange(SettingKey.HISTORY, if (it) "on" else "off") }
                    SettingsDivider()
                    ReadOnlySetting(Icons.Default.PrivacyTip, stringResource(R.string.settings_external_services),
                        stringResource(R.string.settings_external_desc))
                    SettingsDivider()
                    PreferenceRow(Icons.Default.Policy, stringResource(R.string.settings_privacy_policy),
                        "GitHub", onClick = { openLink("https://github.com/latanvillegas/Radio-Escucha/blob/main/docs/PRIVACY.md") })
                }
                SettingsGroup("advanced", Icons.Default.Build, stringResource(R.string.settings_advanced), stringResource(R.string.settings_section_advanced), false) {
                    ReadOnlySetting(Icons.Default.NetworkCheck, stringResource(R.string.settings_connection),
                        stringResource(when (network) {
                            ConnectivityObserver.Status.Available -> R.string.settings_connected
                            ConnectivityObserver.Status.MobileData -> R.string.settings_mobile
                            ConnectivityObserver.Status.Losing -> R.string.settings_losing
                            else -> R.string.settings_disconnected
                        }))
                    SettingsDivider()
                    ReadOnlySetting(Icons.Default.PlayArrow, stringResource(R.string.settings_playback_state),
                        stringResource(when (playback) {
                            PlaybackStatus.PLAYING -> R.string.settings_playing
                            PlaybackStatus.PAUSED -> R.string.settings_paused
                            PlaybackStatus.BUFFERING -> R.string.settings_buffering
                            PlaybackStatus.ERROR -> R.string.settings_error
                            PlaybackStatus.IDLE -> R.string.settings_idle
                        }))
                    SettingsDivider()
                    val selected = diagnostics.options.filter { it.selected }
                    ReadOnlySetting(Icons.Default.AudioFile, stringResource(R.string.settings_codec),
                        selected.mapNotNull { it.codec }.distinct().joinToString(", ").ifBlank { stringResource(R.string.settings_unknown) })
                    SettingsDivider()
                    ReadOnlySetting(Icons.Default.Speed, stringResource(R.string.settings_available_bitrate),
                        diagnostics.options.mapNotNull { it.bitrate }.distinct().sorted().joinToString(" / ") { "${it / 1000} kb/s" }
                            .ifBlank { stringResource(R.string.settings_unknown) })
                    SettingsDivider()
                    ReadOnlySetting(Icons.Default.Speed, stringResource(R.string.settings_selected_bitrate),
                        if (selected.size == 1) selected.first().bitrate?.let { "${it / 1000} kb/s" } ?: stringResource(R.string.settings_unknown)
                        else stringResource(if (selected.size > 1) R.string.settings_adaptive else R.string.settings_unknown))
                    SettingsDivider()
                    ReadOnlySetting(Icons.Default.ErrorOutline, stringResource(R.string.settings_last_error),
                        diagnostics.lastErrorCode ?: stringResource(R.string.settings_no_error))
                    SettingsDivider()
                    PreferenceRow(Icons.Default.RestartAlt, stringResource(R.string.settings_reset),
                        stringResource(R.string.settings_reset_desc), onClick = { confirmReset = true })
                }
                SettingsGroup("about", Icons.Default.Info, stringResource(R.string.ui_acerca_de), stringResource(R.string.settings_section_about), false) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PreferenceIcon(Icons.Default.Info)
                        PreferenceText(
                            title = "OpenRadio",
                            value = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SettingsDivider()
                    PreferenceRow(Icons.Default.Code, "GitHub", stringResource(R.string.settings_source),
                        onClick = { openLink("https://github.com/latanvillegas/Radio-Escucha") })
                    SettingsDivider()
                    PreferenceRow(Icons.Default.Description, stringResource(R.string.settings_licenses), "MIT",
                        onClick = { openLink("https://github.com/latanvillegas/Radio-Escucha/blob/main/LICENSE") })
                    SettingsDivider()
                    PreferenceRow(Icons.Default.HelpOutline, stringResource(R.string.settings_support), "GitHub Issues",
                        onClick = { openLink("https://github.com/latanvillegas/Radio-Escucha/issues") })
                }
            }
        }
    }

    advancedPicker?.let { key ->
        AlertDialog(
            onDismissRequest = { advancedPicker = null },
            title = { Text(stringResource(settingTitle(key))) },
            text = {
                Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                    key.allowed.forEach { value ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .selectable(advanced[key] == value, role = Role.RadioButton) {
                                onAdvancedChange(key, value); advancedPicker = null
                            }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(settingValueLabel(key, value)), Modifier.weight(1f))
                            RadioButton(selected = advanced[key] == value, onClick = null)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { advancedPicker = null }) { Text(stringResource(R.string.ui_cerrar)) } }
        )
    }
    if (qualityPicker) {
        AlertDialog(
            onDismissRequest = { qualityPicker = false },
            title = { Text(stringResource(R.string.settings_quality)) },
            text = {
                Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()).selectableGroup()) {
                    val options = listOf<AudioTrackOption?>(null) + diagnostics.options
                    options.forEach { option ->
                        val selected = if (option == null) diagnostics.manualTrack == null
                            else diagnostics.manualTrack?.let { it.groupId == option.groupId && it.index == option.index } == true
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected,
                            enabled = option == null || diagnostics.canSelect, role = Role.RadioButton) {
                            onTrackSelect(option); qualityPicker = false
                        }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(option?.let { audioTrackLabel(it) } ?: stringResource(R.string.settings_auto), Modifier.weight(1f))
                            RadioButton(selected, onClick = null)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { qualityPicker = false }) { Text(stringResource(R.string.ui_cerrar)) } }
        )
    }
    if (confirmReset || confirmCache) {
        val reset = confirmReset
        AlertDialog(
            onDismissRequest = { confirmReset = false; confirmCache = false },
            title = { Text(stringResource(if (reset) R.string.settings_reset else R.string.settings_clear_cache)) },
            text = { Text(stringResource(if (reset) R.string.settings_reset_confirm else R.string.settings_cache_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false; confirmCache = false
                    if (reset) onReset() else onClearCaches()
                }) { Text(stringResource(R.string.settings_confirm)) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false; confirmCache = false }) { Text(stringResource(R.string.ui_cancelar)) } }
        )
    }

    if (showLanguagePacks) LanguagePackManager(onDismiss = { showLanguagePacks = false })

    when (picker) {
        SettingsPicker.LANGUAGE -> PreferencePicker(
            title = stringResource(R.string.settings_language),
            options = AppLanguage.entries,
            selected = currentLanguage,
            label = { stringResource(it.labelRes()) },
            onDismiss = { picker = null },
            onSelect = { picker = null; if (it != currentLanguage || externalLanguage != null) onLanguageChange(it) }
        )
        SettingsPicker.THEME -> PreferencePicker(
            title = stringResource(R.string.settings_theme),
            options = AppTheme.entries,
            selected = currentTheme,
            label = { stringResource(it.labelRes()) },
            preview = { ThemeSwatch(it) },
            onDismiss = { picker = null },
            onSelect = { picker = null; if (it != currentTheme) onThemeChange(it) }
        )
        SettingsPicker.FONT_SIZE -> PreferencePicker(
            title = stringResource(R.string.ui_tamano_de_fuente),
            options = AppFontSize.entries,
            selected = currentFontSize,
            label = { stringResource(it.labelRes()) },
            onDismiss = { picker = null },
            onSelect = { picker = null; if (it != currentFontSize) onFontSizeChange(it) }
        )
        SettingsPicker.ICON_SIZE -> PreferencePicker(
            title = stringResource(R.string.ui_tamano_de_iconos),
            options = AppIconSize.entries,
            selected = currentIconSize,
            label = { stringResource(it.labelRes()) },
            onDismiss = { picker = null },
            onSelect = { picker = null; if (it != currentIconSize) onIconSizeChange(it) }
        )
        null -> Unit
    }
}

@Composable
private fun SettingsToggle(icon: ImageVector, @StringRes title: Int, @StringRes description: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PreferenceIcon(icon)
        PreferenceText(stringResource(title), stringResource(description), Modifier.weight(1f))
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
private fun ReadOnlySetting(icon: ImageVector, title: String, value: String) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        PreferenceIcon(icon)
        PreferenceText(title, value, Modifier.weight(1f))
    }
}

@Composable
private fun audioTrackLabel(option: AudioTrackOption): String {
    return listOfNotNull(
        option.codec,
        option.bitrate?.let { "${it / 1000} kb/s" },
        option.language?.takeIf { it.isNotBlank() },
        stringResource(R.string.settings_track_number, option.index + 1)
    ).joinToString(" • ")
}

@StringRes
private fun settingTitle(key: SettingKey): Int = when (key) {
    SettingKey.PLAYER_MODE -> R.string.settings_player_mode
    SettingKey.DENSITY -> R.string.settings_density
    SettingKey.ACCENT -> R.string.settings_accent
    SettingKey.COPY_FORMAT -> R.string.settings_copy_format
    else -> R.string.ui_ajustes
}

@StringRes
private fun settingValueLabel(key: SettingKey, value: String): Int = when (value) {
    "auto" -> R.string.settings_auto
    "compact" -> R.string.settings_compact
    "expanded" -> R.string.settings_expanded
    "normal" -> R.string.size_normal
    "comfortable" -> R.string.settings_comfortable
    "theme" -> R.string.settings_theme_default
    "blue" -> R.string.settings_blue
    "green" -> R.string.settings_green
    "violet" -> R.string.settings_violet
    "amber" -> R.string.settings_amber
    "full" -> R.string.settings_copy_full
    "title_artist" -> R.string.settings_copy_artist
    "title" -> R.string.settings_copy_title
    else -> R.string.settings_unknown
}

@Composable
private fun SettingsGroup(id: String, icon: ImageVector, title: String, summary: String, initiallyExpanded: Boolean, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable(id) { mutableStateOf(initiallyExpanded) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        ) {
            Column {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 72.dp)
                        .clickable(role = Role.Button) { expanded = !expanded }
                        .testTag("settings_group_$id")
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PreferenceIcon(icon)
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.semantics { heading() })
                        Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null)
                }
                if (expanded) {
                    SettingsDivider()
                    content()
                }
            }
        }
    }
}

@Composable
private fun PreferenceIcon(icon: ImageVector) {
    Box(
        modifier = Modifier.size(40.dp).background(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            RoundedCornerShape(12.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun PreferenceText(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PreferenceRow(
    icon: ImageVector,
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PreferenceIcon(icon)
        PreferenceText(title, value, Modifier.weight(1f))
        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    )
}

@Composable
private fun <T : Enum<T>> PreferencePicker(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
    preview: (@Composable (T) -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
                    .selectableGroup()
                    .testTag("settings_picker"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEach { option ->
                    val isSelected = option == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f) else Color.Transparent,
                                RoundedCornerShape(12.dp)
                            )
                            .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                            .testTag("option_${option.name}")
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (preview != null) preview(option)
                        Text(
                            text = label(option),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        RadioButton(selected = isSelected, onClick = null)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cerrar)) }
        }
    )
}

@Composable
private fun ThemeSwatch(theme: AppTheme) {
    val colors = colorSchemeForTheme(theme)
    Row(
        modifier = Modifier
            .background(colors.background, RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(colors.primary, colors.tertiary).forEach { color ->
            Box(Modifier.size(12.dp).background(color, CircleShape))
        }
    }
}

@StringRes
private fun AppLanguage.labelRes(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.language_system
    AppLanguage.SPANISH -> R.string.language_spanish
    AppLanguage.ENGLISH -> R.string.language_english
    AppLanguage.PORTUGUESE -> R.string.language_portuguese
    AppLanguage.FRENCH -> R.string.language_french
    AppLanguage.ITALIAN -> R.string.language_italian
}

@StringRes
private fun AppTheme.labelRes(): Int = when (this) {
    AppTheme.COSMICO -> R.string.theme_cosmico
    AppTheme.AMOLED -> R.string.theme_amoled
    AppTheme.MEDIANOCHE_AZUL -> R.string.theme_medianoche_azul
    AppTheme.AMBAR_CALIDO -> R.string.theme_ambar_calido
    AppTheme.ESMERALDA_3D -> R.string.theme_esmeralda_3d
    AppTheme.CYBER_NEON_3D -> R.string.theme_cyber_neon_3d
    AppTheme.AMOLED_PURE -> R.string.theme_amoled_pure
    AppTheme.ELECTRIC_BLUE -> R.string.theme_electric_blue
    AppTheme.VIVID_FUCHSIA -> R.string.theme_vivid_fuchsia
    AppTheme.VIVID_LIME -> R.string.theme_vivid_lime
    AppTheme.VIVID_SUNSET -> R.string.theme_vivid_sunset
    AppTheme.VIVID_VIOLET -> R.string.theme_vivid_violet
    AppTheme.FLAT_COBALT -> R.string.theme_flat_cobalt
    AppTheme.FLAT_CRIMSON -> R.string.theme_flat_crimson
    AppTheme.PAPER_SOFT_SEPIA -> R.string.theme_paper_soft_sepia
    AppTheme.PAPER_AMBER_SEPIA -> R.string.theme_paper_amber_sepia
    AppTheme.PAPER_MODERN -> R.string.theme_paper_modern
}

@StringRes
private fun AppFontSize.labelRes(): Int = when (this) {
    AppFontSize.PEQUENO -> R.string.size_small
    AppFontSize.NORMAL -> R.string.size_normal
    AppFontSize.GRANDE -> R.string.size_large
    AppFontSize.MUY_GRANDE -> R.string.size_extra_large
}

@StringRes
private fun AppIconSize.labelRes(): Int = when (this) {
    AppIconSize.PEQUENO -> R.string.size_small
    AppIconSize.NORMAL -> R.string.size_normal
    AppIconSize.GRANDE -> R.string.size_large
}
