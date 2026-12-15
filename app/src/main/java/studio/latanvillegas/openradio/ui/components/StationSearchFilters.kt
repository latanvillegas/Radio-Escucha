package studio.latanvillegas.openradio.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import studio.latanvillegas.openradio.ui.theme.scaledIconSize
import studio.latanvillegas.openradio.R
import studio.latanvillegas.openradio.data.StationFilters
import studio.latanvillegas.openradio.ui.stringResource

@Composable
internal fun ActiveStationFilters(filters: StationFilters, onChange: (StationFilters) -> Unit) {
    val entries = listOf(
        Triple(R.string.ui_pais, filters.country, filters.copy(country = "")),
        Triple(R.string.ui_region_estado, filters.region, filters.copy(region = "")),
        Triple(R.string.station_search_city, filters.city, filters.copy(city = "")),
        Triple(R.string.ui_genero_categoria, filters.genre, filters.copy(genre = "")),
        Triple(R.string.settings_language, filters.language, filters.copy(language = ""))
    ).filter { it.second.isNotBlank() }
    if (entries.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        items(entries, key = { it.first }) { (label, value, cleared) ->
            FilterChip(selected = true, onClick = { onChange(cleared) },
                label = { Text("${stringResource(label)}: $value") },
                trailingIcon = { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.station_search_remove_filter), modifier = Modifier.scaledIconSize()) })
        }
    }
}

@Composable
internal fun LocationChoices(locations: List<StationFilters>, onSelect: (StationFilters) -> Unit) {
    if (locations.size <= 1) return
    Text(stringResource(R.string.station_search_choose_location), style = MaterialTheme.typography.labelMedium)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(locations) { location ->
            AssistChip(onClick = { onSelect(location) },
                label = { Text(listOf(location.city, location.region, location.country).filter { it.isNotBlank() }.joinToString(", ")) })
        }
    }
}

@Composable
internal fun SearchFiltersDialog(filters: StationFilters, includeLanguage: Boolean, onDismiss: () -> Unit,
    onApply: (StationFilters) -> Unit) {
    var draft by remember(filters) { mutableStateOf(filters) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.station_search_filters)) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(draft.country, { draft = draft.copy(country = it.take(100)) },
                    label = { Text(stringResource(R.string.ui_pais)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(draft.region, { draft = draft.copy(region = it.take(100)) },
                    label = { Text(stringResource(R.string.ui_region_estado)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(draft.city, { draft = draft.copy(city = it.take(100)) },
                    label = { Text(stringResource(R.string.station_search_city)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(draft.genre, { draft = draft.copy(genre = it.take(100)) },
                    label = { Text(stringResource(R.string.ui_genero_categoria)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (includeLanguage) OutlinedTextField(draft.language, { draft = draft.copy(language = it.take(100)) },
                    label = { Text(stringResource(R.string.settings_language)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onApply(draft.copy(country = draft.country.trim(), region = draft.region.trim(), city = draft.city.trim(),
                    genre = draft.genre.trim(), language = draft.language.trim()))
            }) { Text(stringResource(R.string.language_pack_apply)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cancelar)) } })
}
