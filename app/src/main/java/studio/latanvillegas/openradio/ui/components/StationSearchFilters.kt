package studio.latanvillegas.openradio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import studio.latanvillegas.openradio.ui.theme.scaledIconSize
import studio.latanvillegas.openradio.ui.theme.LocalPaperTheme
import studio.latanvillegas.openradio.ui.theme.paperInputSurface
import studio.latanvillegas.openradio.R
import studio.latanvillegas.openradio.data.StationFilters
import studio.latanvillegas.openradio.ui.stringResource

internal fun activeStationFilterCount(filters: StationFilters): Int =
    listOf(filters.country, filters.region, filters.city, filters.genre, filters.language)
        .count { it.isNotBlank() }

@Composable
internal fun StationSearchRow(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    leadingTint: Color,
    clearLabel: String,
    filters: StationFilters,
    onOpenFilters: () -> Unit,
    searchTag: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val paper = LocalPaperTheme.current != null
    val activeCount = activeStationFilterCount(filters)
    // The search field takes the remaining pane width; the filter action never wraps.
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium)
            },
            textStyle = MaterialTheme.typography.bodyMedium,
            leadingIcon = {
                Icon(leadingIcon, contentDescription = null, tint = leadingTint,
                    modifier = Modifier.scaledIconSize())
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = clearLabel,
                            modifier = Modifier.scaledIconSize())
                    }
                }
            },
            singleLine = true,
            shape = shape,
            modifier = Modifier.weight(1f)
                .paperInputSurface(shape)
                .testTag(searchTag),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = if (paper) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                unfocusedContainerColor = if (paper) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
            )
        )
        OutlinedButton(
            onClick = onOpenFilters,
            modifier = Modifier
                .sizeIn(minWidth = 56.dp, minHeight = 56.dp)
                .paperInputSurface(shape)
                .testTag("${searchTag}_filters"),
            shape = shape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (paper) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                contentColor = MaterialTheme.colorScheme.primary
            ),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Default.FilterList,
                contentDescription = stringResource(R.string.station_search_filters),
                modifier = Modifier.scaledIconSize())
            if (activeCount > 0) {
                Spacer(Modifier.width(4.dp))
                Badge(
                    modifier = Modifier.testTag("${searchTag}_filter_count"),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Text(activeCount.toString(), maxLines = 1) }
            }
        }
    }
}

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
