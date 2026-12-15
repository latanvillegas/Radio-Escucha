package studio.latanvillegas.openradio.ui

import studio.latanvillegas.openradio.ui.theme.scaledIconSize
import studio.latanvillegas.openradio.ui.theme.LocalPaperTheme
import studio.latanvillegas.openradio.ui.theme.paperRaisedSurface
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import studio.latanvillegas.openradio.ui.theme.Surface3D
import studio.latanvillegas.openradio.ui.theme.colorSchemeForTheme
import studio.latanvillegas.openradio.ui.theme.LocalIconScale
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.collapse

import java.text.Normalizer
import java.util.Locale

internal val LocalSettingsSearch = compositionLocalOf { "" }

internal fun normalizedSettingsText(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT).trim()

internal fun settingsMatches(query: String, vararg values: String): Boolean {
    val tokens = normalizedSettingsText(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
    val haystack = normalizedSettingsText(values.joinToString(" "))
    return tokens.all { it in haystack }
}

@Composable
internal fun SettingsToggle(icon: ImageVector, @StringRes title: Int, @StringRes description: Int?, checked: Boolean,
    modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    val label = stringResource(title)
    val detail = description?.let { stringResource(it) }.orEmpty()
    if (!settingsRowMatches(title)) return
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PreferenceIcon(icon)
        PreferenceText(label, detail, Modifier.weight(1f))
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
internal fun ReadOnlySetting(icon: ImageVector, title: String, value: String, @StringRes searchId: Int) {
    if (!settingsRowMatches(searchId)) return
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        PreferenceIcon(icon)
        PreferenceText(title, value, Modifier.weight(1f))
    }
}

@Composable
internal fun audioTrackLabel(option: AudioTrackOption): String {
    return listOfNotNull(
        option.codec,
        option.bitrate?.let { "${it / 1000} kb/s" },
        option.language?.takeIf { it.isNotBlank() },
        stringResource(R.string.settings_track_number, option.index + 1)
    ).joinToString(" • ")
}

@Composable
internal fun SettingsGroup(id: String, icon: ImageVector, title: String, summary: String, initiallyExpanded: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val query = LocalSettingsSearch.current
    var expanded by rememberSaveable(id) { mutableStateOf(initiallyExpanded) }
    if (query.isNotBlank() && !settingsSectionMatches(id, query)) return
    val visible = expanded || query.isNotBlank()
    val rowQuery = if (query.isNotBlank() && settingsHeadingMatches(id, query)) "" else query
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth().then(
                if (LocalPaperTheme.current?.rose == true) Modifier.paperRaisedSurface(RoundedCornerShape(16.dp))
                else Modifier
            ),
            shape = RoundedCornerShape(16.dp),
            color = if (LocalPaperTheme.current?.rose == true) Color.Transparent else MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = if (LocalPaperTheme.current?.rose == true) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        ) {
            Column {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 72.dp)
                        .clickable(enabled = query.isBlank(), role = Role.Button) { expanded = !expanded }
                        .testTag("settings_group_$id")
                        .semantics {
                            if (query.isBlank()) {
                                if (visible) collapse { expanded = false; true }
                                else expand { expanded = true; true }
                            }
                        }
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
                    Icon(if (visible) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.scaledIconSize())
                }
                if (visible) {
                    CompositionLocalProvider(LocalSettingsSearch provides "", LocalSettingsSection provides id) {
                        SettingsDivider()
                    }
                    CompositionLocalProvider(LocalSettingsSearch provides rowQuery, LocalSettingsSection provides id) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
internal fun PreferenceIcon(icon: ImageVector) {
    val iconScale = LocalIconScale.current
    Box(
        modifier = Modifier.size((40 * iconScale).dp).background(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            RoundedCornerShape(12.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size((22 * iconScale).dp))
    }
}

@Composable
internal fun PreferenceText(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        if (value.isNotBlank()) Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun PreferenceRow(
    icon: ImageVector,
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    external: Boolean = false,
    @StringRes searchId: Int,
    onClick: () -> Unit
) {
    if (!settingsRowMatches(searchId)) return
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
        Icon(if (external) Icons.Default.OpenInNew else Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.scaledIconSize())
    }
}

@Composable
internal fun SettingsDivider() {
    if (LocalSettingsSearch.current.isNotBlank()) return
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    )
}

@Composable
internal fun <T : Enum<T>> PreferencePicker(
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
internal fun ThemeSwatch(theme: AppTheme) {
    val colors = colorSchemeForTheme(theme)
    Row(
        modifier = Modifier
            .background(colors.background, RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.width(42.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.fillMaxWidth().height(14.dp).background(colors.surface, RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center) {
                Box(Modifier.width(22.dp).height(3.dp).background(colors.onSurface, RoundedCornerShape(2.dp)))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(colors.primary, colors.tertiary).forEach { color ->
                    Box(Modifier.size(12.dp).background(color, CircleShape))
                }
            }
        }
    }
}

