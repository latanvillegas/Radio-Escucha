package studio.latanvillegas.openradio.ui.components

import studio.latanvillegas.openradio.ui.theme.scaledIconSize
import studio.latanvillegas.openradio.ui.theme.paperHeading
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.ui.theme.LocalAdvancedSettings

import studio.latanvillegas.openradio.ui.theme.LocalFlatTheme

import studio.latanvillegas.openradio.ui.stringResource
import studio.latanvillegas.openradio.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.latanvillegas.openradio.data.PlaybackHistory
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.data.StationIdentity
import studio.latanvillegas.openradio.ui.PlaybackStatus
import studio.latanvillegas.openradio.ui.theme.card3D
import studio.latanvillegas.openradio.ui.theme.glassCircle3D
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Reserve enough space for the thumbnail, text and accessible 48 dp actions.
@Composable
private fun stackStationActions(
    width: Dp,
    horizontalPadding: Dp,
    thumbnailSize: Dp,
    textGap: Dp,
    actionCount: Int,
    titleSize: TextUnit
): Boolean {
    val titleWidth = with(LocalDensity.current) { titleSize.toDp() } * 6f
    val minimumTextWidth = maxOf(96.dp, titleWidth)
    val requiredWidth = horizontalPadding * 2 + thumbnailSize + textGap +
        48.dp * actionCount + minimumTextWidth
    return width < requiredWidth
}

@Composable
private fun stationVerticalPadding(): Dp = when (LocalAdvancedSettings.current[SettingKey.DENSITY]) {
    "compact" -> 4.dp
    "comfortable" -> 14.dp
    else -> 8.dp
}

@Composable
fun StationItem(
    station: RadioStation,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onSelect: (RadioStation) -> Unit,
    onToggleFavorite: (RadioStation) -> Unit,
    onDelete: (RadioStation) -> Unit,
    onShare: (RadioStation) -> Unit,
    onTogglePinned: ((RadioStation) -> Unit)? = null,
    confirmedMatch: Boolean = false,
    discoverLogo: Boolean = false
) {
    val savedState = stringResource(if (station.isFavorite) R.string.a11y_favorite_on else R.string.a11y_favorite_off)
    val playbackState = stringResource(when {
        isBuffering -> R.string.settings_buffering
        isPlaying -> R.string.settings_playing
        else -> R.string.settings_idle
    })
    val playLabel = stringResource(R.string.ui_reproducir)
    val statusLabel = listOfNotNull(playbackState, savedState,
        if (confirmedMatch) stringResource(R.string.station_search_match_label) else null).joinToString(" · ")
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .card3D(
                shape = RoundedCornerShape(16.dp),
                isSelectedOrPlaying = isPlaying,
                elevation = if (isPlaying) 9.dp else 4.dp
            )
            .then(if (confirmedMatch) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier)
            .clickable(role = Role.Button, onClickLabel = playLabel) { onSelect(station) }
            .semantics { stateDescription = statusLabel }
            .testTag("station_card_${station.id}")
    ) {
        val actionCount = 2 + (if (station.isCustom) 1 else 0) +
            (if (onTogglePinned != null && station.isFavorite) 1 else 0)
        val stacked = stackStationActions(maxWidth, 10.dp, 44.dp, 10.dp,
            actionCount, MaterialTheme.typography.bodyMedium.fontSize)
        val controls: @Composable () -> Unit = {
            if (onTogglePinned != null && station.isFavorite) {
                IconButton(
                    onClick = { onTogglePinned(station) },
                    modifier = Modifier.testTag("pin_button_${station.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = stringResource(if (station.isPinned) R.string.unpin_station else R.string.pin_station),
                        tint = if (station.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.scaledIconSize()
                    )
                }
            }

            // Right action buttons: Share, Heart (Favorite) & Delete (If custom)
            IconButton(
                onClick = { onShare(station) },
                modifier = Modifier
                    .testTag("share_button_${station.id}")
                    .minimumInteractiveComponentSize()
            ) {
                Icon(
                    Icons.Default.Share,
                    contentDescription = stringResource(R.string.a11y_share_station, station.name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.scaledIconSize(20.dp)
                )
            }

            IconButton(
                onClick = { onToggleFavorite(station) },
                modifier = Modifier
                    .testTag("favorite_button_${station.id}")
                    .semantics { stateDescription = savedState }
                    .minimumInteractiveComponentSize()
            ) {
                Icon(
                    if (station.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (station.isFavorite) stringResource(R.string.ui_quitar_de_favoritos) else stringResource(R.string.ui_agregar_a_favoritos),
                    tint = if (station.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.scaledIconSize(22.dp)
                )
            }

            if (station.isCustom) {
                IconButton(
                    onClick = { onDelete(station) },
                    modifier = Modifier
                        .testTag("delete_button_${station.id}")
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = stringResource(R.string.a11y_delete_station, station.name),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        modifier = Modifier.scaledIconSize()
                    )
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = stationVerticalPadding())) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // 3D Raised Radio Thumbnail
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(
                        elevation = if (LocalFlatTheme.current) 0.dp else 5.dp,
                        shape = RoundedCornerShape(12.dp),
                        ambientColor = MaterialTheme.colorScheme.primary,
                        spotColor = MaterialTheme.colorScheme.primary
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isPlaying) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                StationLogo(
                    stationName = station.name,
                    stationUrl = station.url,
                    faviconUrl = station.faviconUrl,
                    stationSource = station.source,
                    stationSourceId = station.sourceId,
                    discoverLogo = discoverLogo,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                )

                // Overlay for playing/buffering states
                if (isPlaying && !isBuffering) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        MiniVisualizer(color = Color.White)
                    }
                } else if (isBuffering) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Text core infos
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    style = paperHeading(MaterialTheme.typography.bodyMedium).copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                    ),
                    maxLines = if (stacked) 3 else 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = station.genre,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    val geoLabel = remember(station.country, station.region, station.province, station.district) {
                        listOf(station.country, station.region, station.province, station.district)
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .distinctBy { it.lowercase() }
                            .joinToString(" / ")
                    }

                    if (geoLabel.isNotEmpty()) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        )
                        Text(
                            text = geoLabel,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = MaterialTheme.typography.bodySmall.fontSize
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(2f, fill = false)
                        )
                    }
                }
            }
                if (!stacked) controls()
            }
            if (confirmedMatch) Text(stringResource(R.string.station_search_match_label),
                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
            if (stacked) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically) { controls() }
        }
    }
}

@Composable
fun StationsList(
    filteredStations: List<RadioStation>,
    currentStation: RadioStation?,
    playbackStatus: PlaybackStatus,
    onStationSelect: (RadioStation) -> Unit,
    onToggleFavorite: (RadioStation) -> Unit,
    onDeleteStation: (RadioStation) -> Unit,
    onShare: (RadioStation) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 80.dp),
    confirmedMatch: Boolean = false
) {
    if (filteredStations.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 40.dp)
                .testTag("empty_stations_state"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.Radio,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    stringResource(R.string.ui_no_se_encontraron_radios),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                )
                Text(
                    stringResource(R.string.ui_agrega_una_radio_nueva_o_limpia_los_filtros),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                )
            }
        }
    } else {
        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val useGrid = maxWidth >= 680.dp
            if (useGrid) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 320.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stations_lazy_grid"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = contentPadding
                ) {
                    items(
                        items = filteredStations,
                        key = { it.id },
                        contentType = { "station_item" }
                    ) { station ->
                        StationItem(
                            station = station,
                            isPlaying = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.PLAYING,
                            isBuffering = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.BUFFERING,
                            onSelect = onStationSelect,
                            onToggleFavorite = onToggleFavorite,
                            onDelete = onDeleteStation,
                            onShare = onShare, confirmedMatch = confirmedMatch
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stations_lazy_list"),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = contentPadding
                ) {
                    items(
                        items = filteredStations,
                        key = { it.id },
                        contentType = { "station_item" }
                    ) { station ->
                        StationItem(
                            station = station,
                            isPlaying = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.PLAYING,
                            isBuffering = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.BUFFERING,
                            onSelect = onStationSelect,
                            onToggleFavorite = onToggleFavorite,
                            onDelete = onDeleteStation,
                            onShare = onShare, confirmedMatch = confirmedMatch
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RadioBrowserStationItem(
    station: RadioStation,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isSaved: Boolean,
    onSelect: (RadioStation) -> Unit,
    onSave: () -> Unit,
    onShare: (RadioStation) -> Unit,
    confirmedMatch: Boolean = false
) {
    val savedState = stringResource(if (isSaved) R.string.ui_guardada else R.string.ui_guardar_radio)
    val playbackState = stringResource(when {
        isBuffering -> R.string.settings_buffering
        isPlaying -> R.string.settings_playing
        else -> R.string.settings_idle
    })
    val playLabel = stringResource(R.string.ui_reproducir)
    val statusLabel = listOfNotNull(playbackState, savedState,
        if (confirmedMatch) stringResource(R.string.station_search_match_label) else null).joinToString(" · ")
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .card3D(
                shape = RoundedCornerShape(16.dp),
                isSelectedOrPlaying = isPlaying,
                elevation = if (isPlaying) 9.dp else 4.dp
            )
            .then(if (confirmedMatch) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier)
            .clickable(role = Role.Button, onClickLabel = playLabel) { onSelect(station) }
            .semantics { stateDescription = statusLabel }
            .testTag("radio_browser_item_${station.id}")
    ) {
        val stacked = stackStationActions(maxWidth, 12.dp, 48.dp, 12.dp,
            2, MaterialTheme.typography.bodyLarge.fontSize)
        val controls: @Composable () -> Unit = {
            IconButton(
                onClick = { onShare(station) },
                modifier = Modifier
                    .testTag("share_browser_button_${station.id}")
                    .minimumInteractiveComponentSize()
            ) {
                Icon(
                    Icons.Default.Share,
                    contentDescription = stringResource(R.string.a11y_share_station, station.name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.scaledIconSize(20.dp)
                )
            }

            IconButton(
                onClick = onSave,
                modifier = Modifier
                    .testTag("save_browser_button_${station.id}")
                    .minimumInteractiveComponentSize()
            ) {
                Icon(
                    if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = if (isSaved) stringResource(R.string.ui_guardada) else stringResource(R.string.ui_guardar_radio),
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.scaledIconSize(22.dp)
                )
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = stationVerticalPadding())) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(
                        elevation = if (LocalFlatTheme.current) 0.dp else 5.dp,
                        shape = RoundedCornerShape(12.dp),
                        ambientColor = MaterialTheme.colorScheme.primary,
                        spotColor = MaterialTheme.colorScheme.primary
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                StationLogo(
                    stationName = station.name,
                    stationUrl = station.url,
                    faviconUrl = station.faviconUrl,
                    stationSource = station.source,
                    stationSourceId = station.sourceId,
                    discoverLogo = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                )

                if (isPlaying && !isBuffering) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        MiniVisualizer(color = Color.White)
                    }
                } else if (isBuffering) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    style = paperHeading(MaterialTheme.typography.bodyLarge).copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                    ),
                    maxLines = if (stacked) 3 else 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (station.genre.isNotBlank()) station.genre else stringResource(R.string.ui_global_radio),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (station.country.isNotBlank()) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        )
                        Text(
                            text = station.country,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = MaterialTheme.typography.bodySmall.fontSize
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
                if (!stacked) controls()
            }
            if (confirmedMatch) Text(stringResource(R.string.station_search_match_label),
                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
            if (stacked) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically) { controls() }
        }
    }
}

@Composable
fun HistoryItem(
    historyItem: PlaybackHistory,
    faviconUrl: String = "",
    enabled: Boolean = true,
    onSelect: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
    val formattedDate = remember(historyItem.timestamp) { dateFormat.format(Date(historyItem.timestamp)) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .card3D(shape = RoundedCornerShape(14.dp), isSelectedOrPlaying = false, elevation = 3.dp)
            .clickable(enabled = enabled) { onSelect() }
            .testTag("history_item_${historyItem.id}")
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = when (LocalAdvancedSettings.current[SettingKey.DENSITY]) { "compact" -> 6.dp; "comfortable" -> 18.dp; else -> 12.dp })
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(if (LocalFlatTheme.current) 0.dp else 4.dp, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                StationLogo(
                    stationName = historyItem.stationName,
                    stationUrl = historyItem.stationUrl,
                    faviconUrl = faviconUrl,
                    stationSource = historyItem.stationSource,
                    stationSourceId = historyItem.stationSourceId,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = historyItem.stationName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}
