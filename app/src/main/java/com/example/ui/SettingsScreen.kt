package com.example.ui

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
import androidx.compose.ui.res.stringResource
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
    onBack: () -> Unit,
    currentLanguage: AppLanguage = AppLanguage.SYSTEM,
    onLanguageChange: (AppLanguage) -> Unit = {}
) {
    val currentTheme by viewModel.appTheme.collectAsStateWithLifecycle()
    val currentFontSize by viewModel.appFontSize.collectAsStateWithLifecycle()
    val currentIconSize by viewModel.appIconSize.collectAsStateWithLifecycle()
    val animationsEnabled by viewModel.stationAnimationsEnabled.collectAsStateWithLifecycle()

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
        onAnimationsChange = viewModel::setStationAnimationsEnabled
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
    onAnimationsChange: (Boolean) -> Unit
) {
    var picker by rememberSaveable { mutableStateOf<SettingsPicker?>(null) }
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
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                SettingsGroup(stringResource(R.string.settings_general)) {
                    PreferenceRow(
                        icon = Icons.Default.Language,
                        title = stringResource(R.string.settings_language),
                        value = stringResource(currentLanguage.labelRes()),
                        modifier = Modifier.testTag("settings_language"),
                        onClick = { picker = SettingsPicker.LANGUAGE }
                    )
                }
                SettingsGroup(stringResource(R.string.settings_appearance)) {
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
                }
                SettingsGroup(stringResource(R.string.settings_playback)) {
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
                SettingsGroup(stringResource(R.string.ui_acerca_de)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PreferenceIcon(Icons.Default.Info)
                        PreferenceText(
                            title = "OpenRadio 3D",
                            value = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    when (picker) {
        SettingsPicker.LANGUAGE -> PreferencePicker(
            title = stringResource(R.string.settings_language),
            options = AppLanguage.entries,
            selected = currentLanguage,
            label = { stringResource(it.labelRes()) },
            onDismiss = { picker = null },
            onSelect = { picker = null; if (it != currentLanguage) onLanguageChange(it) }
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
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() }
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        ) {
            Column(content = content)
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
