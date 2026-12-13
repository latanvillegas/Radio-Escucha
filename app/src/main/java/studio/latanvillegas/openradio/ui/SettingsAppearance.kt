package studio.latanvillegas.openradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import studio.latanvillegas.openradio.R
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.data.CustomThemePalette
import studio.latanvillegas.openradio.data.ThemeSchedule
import studio.latanvillegas.openradio.data.PaletteLibrary
import studio.latanvillegas.openradio.data.NamedPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import studio.latanvillegas.openradio.ui.theme.customColorScheme
import kotlin.math.roundToInt

private val paletteRoles = listOf(
    R.string.settings_palette_primary, R.string.settings_palette_secondary,
    R.string.settings_palette_tertiary, R.string.settings_palette_background,
    R.string.settings_palette_surface
)

@Composable
internal fun CustomThemeDialog(
    current: String, isActive: Boolean, isLight: Boolean,
    library: String, onLibraryChange: suspend (String, String) -> Unit,
    onSave: (String) -> Unit, onDismiss: () -> Unit
) {
    val initial = CustomThemePalette.parse(current) ?: if (isLight) CustomThemePalette.lightDefault else CustomThemePalette.darkDefault
    var draft by rememberSaveable { mutableStateOf(initial.encode()) }
    var role by rememberSaveable { mutableStateOf(0) }
    var libraryBusy by remember { mutableStateOf(false) }
    val colors = draft.split('|')
    val selected = colors[role]
    val canonical = CustomThemePalette.canonicalHex(selected)
    val palette = CustomThemePalette.parse(colors.joinToString("|") { CustomThemePalette.canonicalHex(it) ?: it })
    fun change(value: String) {
        draft = colors.toMutableList().also { it[role] = value }.joinToString("|")
    }
    AlertDialog(
        onDismissRequest = { if (!libraryBusy) onDismiss() },
        title = { Text(stringResource(R.string.settings_custom_theme)) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_appearance_mode_desc), style = MaterialTheme.typography.bodySmall)
                PaletteLibraryControls(library, palette, onLibraryChange,
                    onLoad = { draft = it.encode() }, onBusyChange = { libraryBusy = it })
                HorizontalDivider()
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { draft = CustomThemePalette.darkDefault.encode() }) {
                        Text(stringResource(R.string.settings_palette_dark))
                    }
                    OutlinedButton(onClick = { draft = CustomThemePalette.lightDefault.encode() }) {
                        Text(stringResource(R.string.settings_palette_light))
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    paletteRoles.forEachIndexed { index, label ->
                        FilterChip(selected = role == index, onClick = { role = index },
                            label = { Text(stringResource(label)) })
                    }
                }
                OutlinedTextField(
                    value = selected,
                    onValueChange = { if (it.length <= 7 && '|' !in it) change(it) },
                    label = { Text(stringResource(R.string.settings_palette_hex)) },
                    singleLine = true, isError = canonical == null,
                    modifier = Modifier.fillMaxWidth().testTag("settings_palette_hex")
                )
                val rgb = (canonical ?: "#000000").substring(1).toInt(16)
                val channels = intArrayOf((rgb shr 16) and 255, (rgb shr 8) and 255, rgb and 255)
                listOf("R", "G", "B").forEachIndexed { index, name ->
                    Text("$name: ${channels[index]}", style = MaterialTheme.typography.bodyMedium)
                    Slider(value = channels[index].toFloat(), onValueChange = {
                        val values = channels.copyOf()
                        values[index] = it.roundToInt().coerceIn(0, 255)
                        change(CustomThemePalette.rgb(values[0], values[1], values[2]))
                    }, valueRange = 0f..255f, modifier = Modifier.testTag("settings_palette_rgb_$name").semantics { contentDescription = name })
                }
                canonical?.let {
                    Box(Modifier.fillMaxWidth().height(36.dp)
                        .background(Color(0xFF000000 or it.substring(1).toLong(16)), RoundedCornerShape(8.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)))
                }
                if (palette != null) {
                    val scheme = customColorScheme(palette)
                    Column(Modifier.fillMaxWidth().background(scheme.background, RoundedCornerShape(8.dp)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.settings_palette_preview), color = scheme.onBackground)
                        Surface(color = scheme.surface, contentColor = scheme.onSurface,
                            shape = RoundedCornerShape(8.dp)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(stringResource(R.string.settings_palette_surface))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(scheme.primary, scheme.secondary, scheme.tertiary).forEach { color ->
                                        Box(Modifier.weight(1f).height(28.dp).background(color, RoundedCornerShape(4.dp)))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(stringResource(R.string.settings_palette_invalid), color = MaterialTheme.colorScheme.error)
                }
                if (isActive) OutlinedButton(onClick = { onSave("off") }, enabled = !libraryBusy, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_appearance_disable))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = palette != null && !libraryBusy, onClick = { palette?.let { onSave(it.encode()) } }) {
                Text(stringResource(R.string.settings_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !libraryBusy) { Text(stringResource(R.string.ui_cancelar)) } }
    )
}

@Composable
private fun PaletteLibraryControls(
    library: String,
    palette: CustomThemePalette?,
    onChange: suspend (String, String) -> Unit,
    onLoad: (CustomThemePalette) -> Unit,
    onBusyChange: (Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    var stored by remember { mutableStateOf(library) }
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    // DataStore is authoritative after recreation, import or a conflicting write.
    LaunchedEffect(library) {
        stored = library
        if (PaletteLibrary.decode(library).orEmpty().none { it.name == selectedName }) {
            selectedName = null
        }
    }
    val entries = remember(stored) { PaletteLibrary.decode(stored).orEmpty() }
    val selected = entries.firstOrNull { it.name == selectedName }
    val validNew = PaletteLibrary.available(name, entries)
    val validRename = selected != null && PaletteLibrary.available(name, entries, selected.name) &&
        PaletteLibrary.canonicalName(name) != selected.name
    fun persist(updated: List<NamedPalette>, nextSelection: String?) {
        if (busy) return
        val expected = stored
        val encoded = PaletteLibrary.encode(updated)
        busy = true
        failed = false
        onBusyChange(true)
        scope.launch {
            try {
                onChange(expected, encoded)
                stored = encoded
                selectedName = nextSelection
                name = nextSelection.orEmpty()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
            } finally {
                busy = false
                onBusyChange(false)
            }
        }
    }
    Text(stringResource(R.string.settings_palette_library) + " (${entries.size}/${PaletteLibrary.MAX_ENTRIES})",
        style = MaterialTheme.typography.titleMedium)
    if (entries.isNotEmpty()) {
        Box(Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { expanded = true }, enabled = !busy,
                modifier = Modifier.fillMaxWidth().testTag("settings_palette_select")) {
                Text(selected?.name ?: stringResource(R.string.ui_seleccionar))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 240.dp)) {
                entries.forEach { entry ->
                    DropdownMenuItem(text = { Text(entry.name) }, onClick = {
                        selectedName = entry.name
                        name = entry.name
                        onLoad(entry.palette)
                        expanded = false
                    }, modifier = Modifier.testTag("settings_palette_entry_" + entry.name))
                }
            }
        }
    }
    OutlinedTextField(value = name,
        onValueChange = { if (it.length <= PaletteLibrary.MAX_NAME_LENGTH) name = it },
        label = { Text(stringResource(R.string.settings_palette_name)) },
        singleLine = true, enabled = !busy,
        isError = name.isNotBlank() && !validNew && !validRename && name != selected?.name,
        modifier = Modifier.fillMaxWidth().testTag("settings_palette_name"))
    if (name.isNotBlank() && !validNew && !validRename && name != selected?.name) {
        Text(stringResource(R.string.settings_palette_name_invalid), color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall)
    }
    OutlinedButton(enabled = !busy && palette != null && validNew && entries.size < PaletteLibrary.MAX_ENTRIES,
        onClick = {
            val current = palette ?: return@OutlinedButton
            val newName = PaletteLibrary.canonicalName(name) ?: return@OutlinedButton
            persist(PaletteLibrary.add(entries, newName, current), newName)
        }, modifier = Modifier.fillMaxWidth().testTag("settings_palette_save")) {
        Text(stringResource(R.string.ui_guardar))
    }
    if (selected != null) {
        OutlinedButton(enabled = !busy && validRename, onClick = {
            val newName = PaletteLibrary.canonicalName(name) ?: return@OutlinedButton
            persist(PaletteLibrary.rename(entries, selected.name, newName), newName)
        }, modifier = Modifier.fillMaxWidth().testTag("settings_palette_rename")) {
            Text(stringResource(R.string.settings_palette_rename))
        }
        TextButton(enabled = !busy, onClick = { removing = selected.name },
            modifier = Modifier.fillMaxWidth().testTag("settings_palette_delete")) {
            Text(stringResource(R.string.settings_palette_delete))
        }
    }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (failed) Text(stringResource(R.string.settings_operation_error), color = MaterialTheme.colorScheme.error)
    removing?.let { target ->
        AlertDialog(onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.settings_palette_delete)) },
            text = { Text(target) },
            confirmButton = { TextButton(onClick = {
                removing = null
                if (entries.any { it.name == target }) persist(PaletteLibrary.remove(entries, target), null)
            }) { Text(stringResource(R.string.settings_confirm)) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(stringResource(R.string.ui_cancelar)) } })
    }
}

@Composable
private fun ScheduledThemePicker(label: String, selected: AppTheme, onSelect: (AppTheme) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(selected.labelRes()), Modifier.weight(1f))
            ThemeSwatch(selected)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp)) {
            AppTheme.entries.forEach { theme ->
                DropdownMenuItem(text = { Text(stringResource(theme.labelRes())) },
                    leadingIcon = { ThemeSwatch(theme) },
                    onClick = { expanded = false; onSelect(theme) })
            }
        }
    }
}

@Composable
internal fun ThemeScheduleDialog(current: String, isActive: Boolean, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val initial = ThemeSchedule.parse(current) ?: ThemeSchedule.default
    var dayStart by rememberSaveable { mutableStateOf(ThemeSchedule.formatTime(initial.dayStart)) }
    var nightStart by rememberSaveable { mutableStateOf(ThemeSchedule.formatTime(initial.nightStart)) }
    var dayTheme by rememberSaveable { mutableStateOf(initial.dayTheme) }
    var nightTheme by rememberSaveable { mutableStateOf(initial.nightTheme) }
    val day = ThemeSchedule.parseTime(dayStart)
    val night = ThemeSchedule.parseTime(nightStart)
    val valid = day != null && night != null && day != night
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_theme_schedule)) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_appearance_mode_desc), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.settings_schedule_local_time), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(dayStart, { if (it.length <= 5) dayStart = it },
                    label = { Text(stringResource(R.string.settings_schedule_start_day)) },
                    singleLine = true, isError = day == null || day == night,
                    modifier = Modifier.fillMaxWidth().testTag("settings_schedule_day_start"))
                ScheduledThemePicker(stringResource(R.string.settings_schedule_day), dayTheme) { dayTheme = it }
                OutlinedTextField(nightStart, { if (it.length <= 5) nightStart = it },
                    label = { Text(stringResource(R.string.settings_schedule_start_night)) },
                    singleLine = true, isError = night == null || day == night,
                    modifier = Modifier.fillMaxWidth().testTag("settings_schedule_night_start"))
                ScheduledThemePicker(stringResource(R.string.settings_schedule_night), nightTheme) { nightTheme = it }
                if (!valid) Text(stringResource(R.string.settings_schedule_invalid), color = MaterialTheme.colorScheme.error)
                if (isActive) OutlinedButton(onClick = { onSave("off") }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_appearance_disable))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                if (day != null && night != null && day != night) onSave(ThemeSchedule(day, night, dayTheme, nightTheme).encode())
            }) { Text(stringResource(R.string.settings_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cancelar)) } }
    )
}
