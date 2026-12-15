package studio.latanvillegas.openradio.ui

import studio.latanvillegas.openradio.ui.theme.scaledIconSize
import studio.latanvillegas.openradio.ui.theme.LocalPaperTheme
import studio.latanvillegas.openradio.data.LanguagePacks

import studio.latanvillegas.openradio.data.appString

import studio.latanvillegas.openradio.data.AdvancedSettings
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.util.ConnectivityObserver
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
import studio.latanvillegas.openradio.BuildConfig
import studio.latanvillegas.openradio.R
import studio.latanvillegas.openradio.data.AppFontSize
import studio.latanvillegas.openradio.data.AppIconSize
import studio.latanvillegas.openradio.data.AppLanguage
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.ui.theme.paperScreenBackground
import studio.latanvillegas.openradio.ui.theme.colorSchemeForTheme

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
    val cacheBusy by viewModel.cacheBusy.collectAsStateWithLifecycle()
    val storageUsage by viewModel.storageUsage.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.refreshStorage() }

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
        onPaletteLibraryChange = viewModel::savePaletteLibrary,
        diagnostics = diagnostics,
        network = network,
        playback = playback,
        cacheStatus = cacheStatus,
        cacheBusy = cacheBusy,
        storageUsage = storageUsage,
        onRefreshStorage = viewModel::refreshStorage,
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
    onPaletteLibraryChange: suspend (String, String) -> Unit = { _, _ -> error("Palette persistence unavailable") },
    diagnostics: PlaybackDiagnostics = PlaybackDiagnostics(),
    network: ConnectivityObserver.Status = ConnectivityObserver.Status.Unavailable,
    playback: PlaybackStatus = PlaybackStatus.IDLE,
    cacheStatus: Boolean? = null,
    cacheBusy: Boolean = false,
    storageUsage: studio.latanvillegas.openradio.data.SettingsStorageUsage? = null,
    onRefreshStorage: () -> Unit = {},
    onTrackSelect: (AudioTrackOption?) -> Unit = {},
    onClearCaches: () -> Unit = {},
    onReset: () -> Unit = {}
) {
    var query by rememberSaveable { mutableStateOf("") }
    var picker by rememberSaveable { mutableStateOf<SettingsPicker?>(null) }
    var showLanguagePacks by rememberSaveable { mutableStateOf(false) }
    var showMaintenance by rememberSaveable { mutableStateOf(false) }
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    var suggestStation by rememberSaveable { mutableStateOf(false) }
    var showCustomTheme by rememberSaveable { mutableStateOf(false) }
    var showThemeSchedule by rememberSaveable { mutableStateOf(false) }
    val customPalette = advanced[SettingKey.CUSTOM_PALETTE]
    val themeSchedule = advanced[SettingKey.THEME_SCHEDULE]
    val customActive = advanced[SettingKey.APPEARANCE_MODE] == "custom"
    val scheduleActive = advanced[SettingKey.APPEARANCE_MODE] == "schedule"
    val externalLanguage = LocalLanguagePack.current
    var advancedPicker by rememberSaveable { mutableStateOf<SettingKey?>(null) }
    var qualityPicker by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var confirmCache by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val updates = LocalAppUpdates.current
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.ui_atras), modifier = Modifier.scaledIconSize())
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (LocalPaperTheme.current != null) Color.Transparent else MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = Color.Transparent,
        modifier = Modifier.paperScreenBackground()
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
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.settings_search)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.scaledIconSize()) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.ui_borrar_busqueda), modifier = Modifier.scaledIconSize())
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_search")
                )
                CompositionLocalProvider(LocalSettingsSearch provides query) {
                if (query.isNotBlank() && !settingsSearchHasResults(query)) {
                    Text(stringResource(R.string.settings_search_empty), Modifier.padding(16.dp))
                }
                SettingsGroup("general", Icons.Default.Settings, stringResource(R.string.settings_general), stringResource(R.string.settings_section_general), false) {
                    PreferenceRow(
                        icon = Icons.Default.Language,
                        title = stringResource(if (externalLanguage == null) R.string.settings_language else R.string.language_pack_builtin),
                        value = stringResource(currentLanguage.labelRes()),
                        modifier = Modifier.testTag("settings_language"),
                        searchId = R.string.settings_language, onClick = { picker = SettingsPicker.LANGUAGE }
                    )
                    SettingsDivider()
                    PreferenceRow(Icons.Default.Language, stringResource(R.string.language_pack_manage),
                        externalLanguage?.name ?: stringResource(R.string.language_pack_description),
                        modifier = Modifier.testTag("settings_language_packs"),
                        searchId = R.string.language_pack_manage, onClick = { showLanguagePacks = true })
                    SettingsDivider()
                    SettingsToggle(Icons.Default.PlayCircle, R.string.settings_startup, R.string.settings_startup_desc,
                        advanced.enabled(SettingKey.STARTUP)) { onAdvancedChange(SettingKey.STARTUP, if (it) "on" else "off") }
                    SettingsDivider()
                    PreferenceRow(Icons.Default.ViewCompact, stringResource(R.string.settings_player_mode),
                        stringResource(settingValueLabel(SettingKey.PLAYER_MODE, advanced[SettingKey.PLAYER_MODE])),
                        searchId = R.string.settings_player_mode, onClick = { advancedPicker = SettingKey.PLAYER_MODE })
                    SettingsDivider()
                    SettingsToggle(Icons.Default.ViewAgenda, R.string.settings_auto_hide_navigation, R.string.settings_auto_hide_navigation_desc,
                        advanced.enabled(SettingKey.AUTO_HIDE_NAVIGATION), modifier = Modifier.testTag("settings_auto_hide_navigation")) {
                        onAdvancedChange(SettingKey.AUTO_HIDE_NAVIGATION, if (it) "on" else "off")
                    }
                }
                SettingsGroup("appearance", Icons.Default.Palette, stringResource(R.string.settings_appearance), stringResource(R.string.settings_section_appearance), false) {
                    PreferenceRow(
                        icon = Icons.Default.Palette,
                        title = stringResource(R.string.settings_theme),
                        value = if (customActive) stringResource(R.string.settings_custom_theme) else stringResource(currentTheme.labelRes()),
                        modifier = Modifier.testTag("settings_theme"),
                        searchId = R.string.settings_theme, onClick = { picker = SettingsPicker.THEME }
                    )
                    SettingsDivider()
                    PreferenceRow(Icons.Default.ColorLens, stringResource(R.string.settings_accent),
                        if (customActive) stringResource(R.string.settings_custom_theme)
                        else stringResource(settingValueLabel(SettingKey.ACCENT, advanced[SettingKey.ACCENT])),
                        searchId = R.string.settings_accent, onClick = { advancedPicker = SettingKey.ACCENT })
                    SettingsDivider()
                    PreferenceRow(Icons.Default.Palette, stringResource(R.string.settings_custom_theme),
                        stringResource(if (customActive) R.string.settings_preference_on else R.string.settings_preference_off),
                        modifier = Modifier.testTag("settings_custom_theme"),
                        searchId = R.string.settings_custom_theme, onClick = { showCustomTheme = true })
                    SettingsDivider()
                    PreferenceRow(Icons.Default.Schedule, stringResource(R.string.settings_theme_schedule),
                        stringResource(if (scheduleActive) R.string.settings_preference_on else R.string.settings_preference_off),
                        modifier = Modifier.testTag("settings_theme_schedule"),
                        searchId = R.string.settings_theme_schedule, onClick = { showThemeSchedule = true })

                }
                SettingsGroup("accessibility", Icons.Default.Visibility, stringResource(R.string.settings_accessibility), stringResource(R.string.settings_accessibility_desc), false) {
                    PreferenceRow(
                        icon = Icons.Default.FormatSize,
                        title = stringResource(R.string.ui_tamano_de_fuente),
                        value = stringResource(currentFontSize.labelRes()),
                        modifier = Modifier.testTag("settings_font_size"),
                        searchId = R.string.ui_tamano_de_fuente, onClick = { picker = SettingsPicker.FONT_SIZE }
                    )
                    SettingsDivider()
                    PreferenceRow(
                        icon = Icons.Default.GridView,
                        title = stringResource(R.string.ui_tamano_de_iconos),
                        value = stringResource(currentIconSize.labelRes()),
                        modifier = Modifier.testTag("settings_icon_size"),
                        searchId = R.string.ui_tamano_de_iconos, onClick = { picker = SettingsPicker.ICON_SIZE }
                    )
                    SettingsDivider()
                    PreferenceRow(Icons.Default.ViewAgenda, stringResource(R.string.settings_density),
                        stringResource(settingValueLabel(SettingKey.DENSITY, advanced[SettingKey.DENSITY])),
                        searchId = R.string.settings_density, onClick = { advancedPicker = SettingKey.DENSITY })
                    SettingsDivider()
                    SettingsToggle(Icons.Default.Animation, R.string.station_animations, R.string.station_animations_description,
                        animationsEnabled, modifier = Modifier.testTag("settings_animations"), onChange = onAnimationsChange)
                }
                SettingsGroup("playback", Icons.Default.Headphones, stringResource(R.string.settings_playback), stringResource(R.string.settings_section_playback), false) {
                    SettingsToggle(Icons.Default.Headphones, R.string.settings_background_playback, null,
                        advanced.enabled(SettingKey.BACKGROUND_PLAYBACK)) { onAdvancedChange(SettingKey.BACKGROUND_PLAYBACK, if (it) "on" else "off") }
                    SettingsDivider()
                    SettingsToggle(Icons.Default.Sync, R.string.settings_reconnect, R.string.settings_reconnect_desc,
                        advanced.enabled(SettingKey.RECONNECT)) { onAdvancedChange(SettingKey.RECONNECT, if (it) "on" else "off") }
                    SettingsDivider()
                    if (diagnostics.canSelect) {
                        PreferenceRow(Icons.Default.Equalizer, stringResource(R.string.settings_quality),
                            diagnostics.manualTrack?.let { audioTrackLabel(it) } ?: stringResource(R.string.settings_auto),
                            searchId = R.string.settings_quality, onClick = { qualityPicker = true })
                    } else {
                        ReadOnlySetting(Icons.Default.Equalizer, stringResource(R.string.settings_quality),
                            stringResource(if (diagnostics.options.size == 1) R.string.settings_single_track else R.string.settings_quality_unavailable), searchId = R.string.settings_quality)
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
                        searchId = R.string.settings_copy_format, onClick = { advancedPicker = SettingKey.COPY_FORMAT })
                }
                SettingsGroup("network", Icons.Default.Wifi, stringResource(R.string.settings_network_storage), stringResource(R.string.settings_section_network), false) {
                    SettingsToggle(Icons.Default.DataSaverOn, R.string.settings_data_saver, R.string.settings_data_saver_desc,
                        advanced.enabled(SettingKey.DATA_SAVER)) { onAdvancedChange(SettingKey.DATA_SAVER, if (it) "on" else "off") }
                    SettingsDivider()
                    SettingsToggle(Icons.Default.Wifi, R.string.settings_wifi_images, R.string.settings_wifi_images_desc,
                        advanced.enabled(SettingKey.WIFI_IMAGES)) { onAdvancedChange(SettingKey.WIFI_IMAGES, if (it) "on" else "off") }
                    SettingsDivider()
                    PreferenceRow(Icons.Default.CleaningServices, stringResource(R.string.settings_clear_cache),
                        stringResource(if (cacheBusy) R.string.settings_cache_busy else when (cacheStatus) { true -> R.string.settings_cache_cleared; false -> R.string.settings_cache_error; null -> R.string.settings_clear_cache_desc }),
                        searchId = R.string.settings_clear_cache, onClick = { if (!cacheBusy) confirmCache = true })
                    if (cacheBusy && settingsRowMatches(R.string.settings_clear_cache)) LinearProgressIndicator(Modifier.fillMaxWidth())
                    SettingsDivider()
                    PreferenceRow(Icons.Default.Storage, stringResource(R.string.settings_storage_usage),
                        stringResource(R.string.settings_refresh_storage), searchId = R.string.settings_storage_usage, onClick = onRefreshStorage)
                    storageUsage?.let { usage ->
                        val format: (Long) -> String = { android.text.format.Formatter.formatFileSize(context, it) }
                        ReadOnlySetting(Icons.Default.Image, stringResource(R.string.settings_storage_images), format(usage.imageBytes), searchId = R.string.settings_storage_images)
                        ReadOnlySetting(Icons.Default.Search, stringResource(R.string.settings_storage_discover), format(usage.discoverBytes), searchId = R.string.settings_storage_discover)
                        ReadOnlySetting(Icons.Default.Storage, stringResource(R.string.settings_storage_database), format(usage.databaseBytes), searchId = R.string.settings_storage_database)
                        ReadOnlySetting(Icons.Default.Language, stringResource(R.string.language_pack_installed), format(usage.languageBytes), searchId = R.string.language_pack_installed)
                    }
                }
                SettingsGroup("notifications", Icons.Default.Notifications, stringResource(R.string.settings_notifications), stringResource(R.string.settings_notifications_desc), false) {
                    PreferenceRow(Icons.Default.Notifications, stringResource(R.string.settings_notifications),
                        stringResource(R.string.settings_notifications_desc), external = true, searchId = R.string.settings_notifications, onClick = {
                            val intent = if (android.os.Build.VERSION.SDK_INT >= 26) {
                                android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                            } else {
                                android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.fromParts("package", context.packageName, null))
                            }
                            runCatching { context.startActivity(intent) }.onFailure {
                                android.widget.Toast.makeText(context, context.appString(R.string.settings_link_error), android.widget.Toast.LENGTH_SHORT).show()
                            }
                        })
                }
                SettingsGroup("privacy", Icons.Default.PrivacyTip, stringResource(R.string.settings_privacy), stringResource(R.string.settings_section_privacy), false) {
                    SettingsToggle(Icons.Default.History, R.string.settings_history, R.string.settings_history_desc,
                        advanced.enabled(SettingKey.HISTORY)) { onAdvancedChange(SettingKey.HISTORY, if (it) "on" else "off") }
                    SettingsDivider()
                    ReadOnlySetting(Icons.Default.PrivacyTip, stringResource(R.string.settings_external_services),
                        stringResource(R.string.settings_external_desc), searchId = R.string.settings_external_services)
                    SettingsDivider()
                    PreferenceRow(Icons.Default.Policy, stringResource(R.string.settings_privacy_policy),
                        "GitHub", external = true, searchId = R.string.settings_privacy_policy, onClick = { openLink("https://github.com/latanvillegas/Radio-Escucha/blob/main/docs/PRIVACY.md") })
                }
                SettingsGroup("maintenance", Icons.Default.Save, stringResource(R.string.settings_backup), stringResource(R.string.settings_backup_scope), false) {
                    PreferenceRow(Icons.Default.Save,
                        stringResource(R.string.settings_backup) + " · " + stringResource(R.string.settings_profiles),
                        stringResource(R.string.settings_backup_scope), searchId = R.string.settings_backup, onClick = { showMaintenance = true })
                }
                SettingsGroup("advanced", Icons.Default.Build, stringResource(R.string.settings_advanced), stringResource(R.string.settings_section_advanced), false) {
                    ReadOnlySetting(Icons.Default.NetworkCheck, stringResource(R.string.settings_connection),
                        stringResource(when (network) {
                            ConnectivityObserver.Status.Available -> R.string.settings_connected
                            ConnectivityObserver.Status.MobileData -> R.string.settings_mobile
                            ConnectivityObserver.Status.Losing -> R.string.settings_losing
                            else -> R.string.settings_disconnected
                        }), searchId = R.string.settings_connection)
                    SettingsDivider()
                    ReadOnlySetting(Icons.Default.PlayArrow, stringResource(R.string.settings_playback_state),
                        stringResource(when (playback) {
                            PlaybackStatus.PLAYING -> R.string.settings_playing
                            PlaybackStatus.PAUSED -> R.string.settings_paused
                            PlaybackStatus.BUFFERING -> R.string.settings_buffering
                            PlaybackStatus.ERROR -> R.string.settings_error
                            PlaybackStatus.IDLE -> R.string.settings_idle
                        }), searchId = R.string.settings_playback_state)
                    SettingsDivider()
                    val selected = diagnostics.options.filter { it.selected }
                    ReadOnlySetting(Icons.Default.AudioFile, stringResource(R.string.settings_codec),
                        selected.mapNotNull { it.codec }.distinct().joinToString(", ").ifBlank { stringResource(R.string.settings_unknown) }, searchId = R.string.settings_codec)
                    SettingsDivider()
                    ReadOnlySetting(Icons.Default.Speed, stringResource(R.string.settings_available_bitrate),
                        diagnostics.options.mapNotNull { it.bitrate }.distinct().sorted().joinToString(" / ") { "${it / 1000} kb/s" }
                            .ifBlank { stringResource(R.string.settings_unknown) }, searchId = R.string.settings_available_bitrate)
                    SettingsDivider()
                    ReadOnlySetting(Icons.Default.Speed, stringResource(R.string.settings_selected_bitrate),
                        if (selected.size == 1) selected.first().bitrate?.let { "${it / 1000} kb/s" } ?: stringResource(R.string.settings_unknown)
                        else stringResource(if (selected.size > 1) R.string.settings_adaptive else R.string.settings_unknown), searchId = R.string.settings_selected_bitrate)
                    SettingsDivider()
                    ReadOnlySetting(Icons.Default.ErrorOutline, stringResource(R.string.settings_last_error),
                        diagnostics.lastErrorCode ?: stringResource(R.string.settings_no_error), searchId = R.string.settings_last_error)
                    SettingsDivider()
                    PreferenceRow(Icons.Default.ContentCopy, stringResource(R.string.settings_copy_diagnostics),
                        stringResource(R.string.settings_diagnostics_desc), searchId = R.string.settings_copy_diagnostics, onClick = {
                            val report = buildString {
                                appendLine("OpenRadio " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")")
                                appendLine("Android " + android.os.Build.VERSION.SDK_INT)
                                appendLine("Network: " + network.name)
                                appendLine("Playback: " + playback.name)
                                appendLine("Audio tracks: " + diagnostics.options.size)
                                diagnostics.options.forEach { option ->
                                    appendLine("Codec: " + (option.codec ?: "-") + "; bitrate: " +
                                        (option.bitrate ?: 0) + "; selected: " + option.selected)
                                }
                                appendLine("Error: " + (diagnostics.lastErrorCode ?: "-"))
                            }
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                            if (clipboard != null) {
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("OpenRadio diagnostics", report))
                                android.widget.Toast.makeText(context, context.appString(R.string.settings_diagnostics_copied), android.widget.Toast.LENGTH_SHORT).show()
                            }
                        })
                    SettingsDivider()
                    PreferenceRow(Icons.Default.RestartAlt, stringResource(R.string.settings_reset),
                        stringResource(R.string.settings_reset_desc), searchId = R.string.settings_reset, onClick = { confirmReset = true })
                }
                SettingsGroup("updates", Icons.Default.SystemUpdate, stringResource(R.string.settings_updates), stringResource(R.string.settings_updates_desc), false) {
                    SettingsToggle(Icons.Default.Notifications, R.string.settings_update_notices, null,
                        advanced.enabled(SettingKey.UPDATE_NOTICES)) { onAdvancedChange(SettingKey.UPDATE_NOTICES, if (it) "on" else "off") }
                    SettingsDivider()
                    PreferenceRow(Icons.Default.Refresh, stringResource(R.string.settings_check_updates), "",
                        searchId = R.string.settings_check_updates, onClick = { updates?.requestManual() })
                    if (settingsRowMatches(R.string.settings_check_updates)) UpdateNotice(showStatus = true)
                }
                SettingsGroup("about", Icons.Default.Info, stringResource(R.string.ui_acerca_de), stringResource(R.string.settings_section_about), false) {
                    if (settingsRowMatches(R.string.settings_version)) Row(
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
                        external = true, searchId = R.string.settings_source, onClick = { openLink("https://github.com/latanvillegas/Radio-Escucha") })
                    SettingsDivider()
                    PreferenceRow(Icons.Default.Description, stringResource(R.string.settings_licenses), "MIT · Apache-2.0 · BSD-3-Clause",
                        modifier = Modifier.testTag("settings_licenses"), searchId = R.string.settings_licenses,
                        onClick = { showLicenses = true })
                    SettingsDivider()
                    PreferenceRow(Icons.Default.HelpOutline, stringResource(R.string.settings_support), "GitHub Issues",
                        external = true, searchId = R.string.settings_support, onClick = { openLink("https://github.com/latanvillegas/Radio-Escucha/issues") })
                    SettingsDivider()
                    PreferenceRow(Icons.Default.AddCircleOutline, stringResource(R.string.feedback_suggest), "",
                        searchId = R.string.feedback_suggest, onClick = { suggestStation = true })
                }
                SettingsGroup("support", Icons.Default.FavoriteBorder, stringResource(R.string.settings_support_development),
                    stringResource(R.string.settings_support_development_desc), false) {
                    PreferenceRow(Icons.Default.LocalCafe, stringResource(R.string.settings_support_coffee),
                        stringResource(R.string.settings_support_coffee_desc), external = true,
                        modifier = Modifier.testTag("settings_support_paypal"), searchId = R.string.settings_support_coffee,
                        onClick = { openLink(VoluntarySupport.payPalUrl) })
                    SettingsDivider()
                    PreferenceRow(Icons.Default.Share, stringResource(R.string.settings_share_app), "",
                        searchId = R.string.settings_share_app, onClick = { shareOpenRadio(context) })
                }
                }
            }
        }
    }

    if (suggestStation) StationFeedbackDialog(onDismiss = { suggestStation = false })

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
    if (showMaintenance) SettingsMaintenance(onDismiss = { showMaintenance = false })
    if (showLicenses) ThirdPartyLicensesDialog(onDismiss = { showLicenses = false })
    if (showCustomTheme) CustomThemeDialog(customPalette, customActive, currentTheme.isLight,
        library = advanced[SettingKey.PALETTE_LIBRARY],
        onLibraryChange = onPaletteLibraryChange,
        onSave = { onAdvancedChange(SettingKey.CUSTOM_PALETTE, it); showCustomTheme = false },
        onDismiss = { showCustomTheme = false })
    if (showThemeSchedule) ThemeScheduleDialog(themeSchedule, scheduleActive,
        onSave = { onAdvancedChange(SettingKey.THEME_SCHEDULE, it); showThemeSchedule = false },
        onDismiss = { showThemeSchedule = false })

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
            onSelect = { picker = null; if (it != currentTheme || customActive || scheduleActive) onThemeChange(it) }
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

@StringRes
internal fun settingTitle(key: SettingKey): Int = when (key) {
    SettingKey.PLAYER_MODE -> R.string.settings_player_mode
    SettingKey.AUTO_HIDE_NAVIGATION -> R.string.settings_auto_hide_navigation
    SettingKey.DENSITY -> R.string.settings_density
    SettingKey.ACCENT -> R.string.settings_accent
    SettingKey.CUSTOM_PALETTE -> R.string.settings_custom_theme
    SettingKey.PALETTE_LIBRARY -> R.string.settings_palette_library
    SettingKey.THEME_SCHEDULE -> R.string.settings_theme_schedule
    SettingKey.APPEARANCE_MODE -> R.string.settings_appearance_mode
    SettingKey.COPY_FORMAT -> R.string.settings_copy_format
    SettingKey.BACKGROUND_PLAYBACK -> R.string.settings_background_playback
    SettingKey.UPDATE_NOTICES -> R.string.settings_update_notices
    else -> R.string.ui_ajustes
}

@StringRes
internal fun settingValueLabel(key: SettingKey, value: String): Int = when (value) {
    "auto" -> R.string.settings_auto
    "compact" -> R.string.settings_compact
    "expanded" -> R.string.settings_expanded
    "normal" -> R.string.size_normal
    "comfortable" -> R.string.settings_comfortable
    "theme" -> R.string.settings_theme_default
    "manual" -> R.string.settings_appearance_manual
    "custom" -> R.string.settings_custom_theme
    "schedule" -> R.string.settings_theme_schedule
    "blue" -> R.string.settings_blue
    "green" -> R.string.settings_green
    "violet" -> R.string.settings_violet
    "amber" -> R.string.settings_amber
    "full" -> R.string.settings_copy_full
    "title_artist" -> R.string.settings_copy_artist
    "title" -> R.string.settings_copy_title
    else -> R.string.settings_unknown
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
internal fun AppTheme.labelRes(): Int = when (this) {
    AppTheme.COSMICO -> R.string.theme_cosmico
    AppTheme.MEDIANOCHE_AZUL -> R.string.theme_medianoche_azul
    AppTheme.AMBAR_CALIDO -> R.string.theme_ambar_calido
    AppTheme.ESMERALDA_3D -> R.string.theme_esmeralda_3d
    AppTheme.AMOLED_PURE -> R.string.theme_amoled_pure
    AppTheme.VIVID_VIOLET -> R.string.theme_vivid_violet
    AppTheme.PAPER_SOFT_SEPIA -> R.string.theme_paper_soft_sepia
    AppTheme.PAPER_AMBER_SEPIA -> R.string.theme_paper_amber_sepia
    AppTheme.PAPER_MODERN -> R.string.theme_paper_modern
    AppTheme.PEARL_ROSE_LIGHT -> R.string.theme_pearl_rose_light
    AppTheme.PEARL_ROSE_DARK -> R.string.theme_pearl_rose_dark
}

@StringRes
internal fun AppFontSize.labelRes(): Int = when (this) {
    AppFontSize.PEQUENO -> R.string.size_small
    AppFontSize.NORMAL -> R.string.size_normal
    AppFontSize.GRANDE -> R.string.size_large
    AppFontSize.MUY_GRANDE -> R.string.size_extra_large
}

@StringRes
internal fun AppIconSize.labelRes(): Int = when (this) {
    AppIconSize.PEQUENO -> R.string.size_small
    AppIconSize.NORMAL -> R.string.size_normal
    AppIconSize.GRANDE -> R.string.size_large
}
