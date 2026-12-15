package studio.latanvillegas.openradio.ui.components

import studio.latanvillegas.openradio.ui.theme.scaledIconSize
import studio.latanvillegas.openradio.ui.theme.LocalPaperTheme
import studio.latanvillegas.openradio.ui.theme.paperInputSurface
import studio.latanvillegas.openradio.ui.theme.paperRaisedSurface
import studio.latanvillegas.openradio.ui.stringResource

import studio.latanvillegas.openradio.R

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import studio.latanvillegas.openradio.data.StationFilters
import studio.latanvillegas.openradio.data.StationSearch
import studio.latanvillegas.openradio.data.DiscoverMode
import studio.latanvillegas.openradio.data.DiscoverFailure
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.latanvillegas.openradio.data.PlaybackHistory
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.data.StationIdentity
import studio.latanvillegas.openradio.ui.PlaybackStatus
import studio.latanvillegas.openradio.ui.RadioViewModel
import studio.latanvillegas.openradio.ui.tryDocumentLaunch
import studio.latanvillegas.openradio.ui.theme.card3D
import studio.latanvillegas.openradio.ui.theme.heroDashboard3D

@Composable
fun NavigationTabSwitcher(
    activeTab: Int,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    genresList: List<String>,
    selectedGenre: String,
    onGenreSelect: (String) -> Unit,
    focusManager: FocusManager,
    filteredStations: List<RadioStation>,
    recentHistory: List<PlaybackHistory>,
    currentStation: RadioStation?,
    playbackStatus: PlaybackStatus,
    viewModel: RadioViewModel,
    onActiveTabChange: (Int) -> Unit,
    onShare: (RadioStation) -> Unit,
    topBarOffsetHeightPx: Float,
    bottomBarOffsetHeightPx: Float,
    nestedScrollConnection: NestedScrollConnection
) {
    val tabState = rememberSaveableStateHolder()
    val allLocalStations by viewModel.stations.collectAsStateWithLifecycle()
    tabState.SaveableStateProvider(activeTab) {
    when (activeTab) {
        0 -> HomeTab(
            searchQuery = searchQuery,
            onSearchQueryChange = onSearchQueryChange,
            genresList = genresList,
            selectedGenre = selectedGenre,
            onGenreSelect = onGenreSelect,
            filteredStations = filteredStations,
            currentStation = currentStation,
            playbackStatus = playbackStatus,
            viewModel = viewModel,
            onShare = onShare,
            nestedScrollConnection = nestedScrollConnection,
            onDiscover = { viewModel.discoverFromHome(); onActiveTabChange(1) }
        )
        1 -> DiscoverTab(
            viewModel = viewModel,
            currentStation = currentStation,
            playbackStatus = playbackStatus,
            onShare = onShare,
            bottomBarOffsetHeightPx = bottomBarOffsetHeightPx,
            nestedScrollConnection = nestedScrollConnection
        )
        2 -> LibraryTab(
            allStations = allLocalStations,
            recentHistory = recentHistory,
            currentStation = currentStation,
            playbackStatus = playbackStatus,
            viewModel = viewModel,
            onShare = onShare,
            nestedScrollConnection = nestedScrollConnection
        )
        3 -> SyncTab(
            viewModel = viewModel,
            bottomBarOffsetHeightPx = bottomBarOffsetHeightPx
        )
        else -> Unit
    }
    }
}

@Composable
fun HomeTab(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    genresList: List<String>,
    selectedGenre: String,
    onGenreSelect: (String) -> Unit,
    filteredStations: List<RadioStation>,
    currentStation: RadioStation?,
    playbackStatus: PlaybackStatus,
    viewModel: RadioViewModel,
    onShare: (RadioStation) -> Unit,
    nestedScrollConnection: NestedScrollConnection,
    onDiscover: () -> Unit = {}
) {
    val homeSuggestions by viewModel.homeSuggestions.collectAsStateWithLifecycle()
    val filters by viewModel.homeFilters.collectAsStateWithLifecycle()
    val home by viewModel.homeSearch.collectAsStateWithLifecycle()
    val current = home.query == searchQuery && home.filters == filters
    val locations = if (current) home.locations else emptyList()
    val matches = if (current) home.hits else emptyList()
    var filterDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
    ) {
        // Search bar (strictly single-line placeholder so it never wraps to 2 lines on Redmi A2)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.ui_buscar_por_nombre_pais_o_genero),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            textStyle = MaterialTheme.typography.bodyMedium,
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.scaledIconSize())
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.ui_borrar_busqueda), modifier = Modifier.scaledIconSize())
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .paperInputSurface(RoundedCornerShape(14.dp))
                .testTag("home_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = if (LocalPaperTheme.current != null) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                unfocusedContainerColor = if (LocalPaperTheme.current != null) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
            )
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { filterDialog = true }) {
                Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.scaledIconSize())
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.station_search_filters))
            }
        }
        ActiveStationFilters(filters, viewModel::setHomeFilters)
        if (locations.size > 1) LocationChoices(locations, viewModel::chooseHomeLocation)
        if (current && home.conflict) Text(stringResource(R.string.station_search_conflict), color = MaterialTheme.colorScheme.error)
        if (current && home.effective.filters != filters && searchQuery.isNotBlank()) {
            val label = listOf(home.effective.filters.city, home.effective.filters.region, home.effective.filters.country)
                .filter(String::isNotBlank).joinToString(", ")
            TextButton(onClick = { viewModel.chooseHomeLocation(home.effective.filters) }) {
                Text(stringResource(R.string.station_search_interpreted, label))
            }
        }
        // Suggestions
        SearchSuggestionsDropdown(
            suggestions = homeSuggestions,
            onSuggestionSelected = { suggestion ->
                onSearchQueryChange(suggestion.query)
            }
        )

        // Genres horizontal filter
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(
                items = genresList,
                key = { it },
                contentType = { "genre_chip" }
            ) { genre ->
                val isSelected = genre == selectedGenre
                FilterChip(
                    selected = isSelected,
                    onClick = { onGenreSelect(genre) },
                    label = { Text(genre, style = MaterialTheme.typography.labelMedium) },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.paperRaisedSurface(RoundedCornerShape(18.dp), isSelected, 1.dp,
                        base = if (isSelected) MaterialTheme.colorScheme.primary else null),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (LocalPaperTheme.current != null) Color.Transparent else MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        if (matches.isNotEmpty() && (searchQuery.isNotBlank() || filters.active)) {
            Text(stringResource(R.string.station_search_confirmed), color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium)
        }
        if (current && matches.isEmpty() && locations.size <= 1 && !home.conflict && (searchQuery.isNotBlank() || filters.active)) {
            TextButton(onClick = onDiscover) { Text(stringResource(R.string.station_search_discover)) }
        }
        if (!current) LinearProgressIndicator(Modifier.fillMaxWidth())
        else if (locations.size <= 1 && !home.conflict) StationsList(
            filteredStations = matches,
            currentStation = currentStation,
            playbackStatus = playbackStatus,
            onStationSelect = { viewModel.playStation(it) },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onDeleteStation = { viewModel.deleteStation(it) },
            onShare = onShare,
            modifier = Modifier.fillMaxSize(), confirmedMatch = searchQuery.isNotBlank() || filters.active
        )
    }
    if (filterDialog) SearchFiltersDialog(filters, includeLanguage = false,
        onDismiss = { filterDialog = false }, onApply = { viewModel.setHomeFilters(it); filterDialog = false })
}

@Composable
fun DiscoverTab(
    viewModel: RadioViewModel,
    currentStation: RadioStation?,
    playbackStatus: PlaybackStatus,
    onShare: (RadioStation) -> Unit,
    bottomBarOffsetHeightPx: Float,
    nestedScrollConnection: NestedScrollConnection? = null
) {
    val result by viewModel.discover.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.ensureDiscoverLoaded() }
    val localStations by viewModel.stations.collectAsStateWithLifecycle()
    val searchQuery = result.criteria.query
    val selectedProvider = result.criteria.provider
    val filters = result.criteria.filters
    val effective = result.effectiveCriteria
    val remoteOrigins = remember(result.hits) { result.hits.mapNotNull { StationIdentity.origin(it.station) }.toSet() }
    val localMatches = remember(localStations, effective, result.locations, result.locationConflict, remoteOrigins) {
        if (effective.constrained && effective.filters.language.isBlank() && selectedProvider != "Curadas" &&
            result.locations.size <= 1 && !result.locationConflict)
            StationSearch.localResults(localStations, effective.query, effective.filters)
                .filterNot { StationIdentity.origin(it)?.let { origin -> origin in remoteOrigins } == true }
        else emptyList()
    }
    var filterDialog by remember { mutableStateOf(false) }
    var suggestStation by rememberSaveable { mutableStateOf(false) }
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current

    val savedOrigins = remember(localStations) {
        localStations.mapNotNull(StationIdentity::origin).toSet()
    }

    var showLocationDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (nestedScrollConnection != null) Modifier.nestedScroll(nestedScrollConnection) else Modifier)
            .padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Search Input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.searchRadioBrowser(it) },
            placeholder = {
                Text(
                    text = stringResource(R.string.search_provider, localizedProviderName(selectedProvider)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            textStyle = MaterialTheme.typography.bodyMedium,
            leadingIcon = {
                Icon(Icons.Default.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.scaledIconSize())
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.searchRadioBrowser("") }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear_discover_search), modifier = Modifier.scaledIconSize())
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .paperInputSurface(RoundedCornerShape(14.dp))
                .testTag("discover_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = if (LocalPaperTheme.current != null) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                unfocusedContainerColor = if (LocalPaperTheme.current != null) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
            )
        )

        // Multi-Source Provider Selector Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(viewModel.availableProviders) { provider ->
                val isSelected = provider == selectedProvider
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.setRadioProvider(provider) },
                    label = { Text(localizedProviderName(provider), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.scaledIconSize(16.dp)) }
                    } else null,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.paperRaisedSurface(RoundedCornerShape(20.dp), isSelected, 1.dp,
                        base = if (isSelected) MaterialTheme.colorScheme.primary else null),
                    colors = if (LocalPaperTheme.current != null) FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent, selectedContainerColor = Color.Transparent,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                    ) else FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { filterDialog = true }) {
                Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.scaledIconSize())
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.station_search_filters))
            }
        }
        ActiveStationFilters(filters, viewModel::setDiscoverFilters)
        if (effective.filters != filters && searchQuery.isNotBlank()) {
            val interpreted = listOf(effective.filters.city, effective.filters.region, effective.filters.country)
                .filter { it.isNotBlank() }.joinToString(", ")
            if (interpreted.isNotBlank()) {
                TextButton(onClick = { viewModel.chooseDiscoverLocation(effective.filters) }) {
                    Text(stringResource(R.string.station_search_interpreted, interpreted))
                }
            }
        }
        // Quick Category Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    modifier = if (LocalPaperTheme.current?.rose == true) Modifier.paperRaisedSurface(RoundedCornerShape(8.dp), elevation = 1.dp) else Modifier,
                    selected = selectedProvider == "RadioBrowser" && result.criteria.mode == DiscoverMode.VOTED,
                    onClick = { viewModel.loadRadioBrowserTopVoted() },
                    label = { Text(stringResource(R.string.ui_mas_votadas)) },
                    leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.scaledIconSize(16.dp)) }
                )
            }
            item {
                FilterChip(
                    modifier = if (LocalPaperTheme.current?.rose == true) Modifier.paperRaisedSurface(RoundedCornerShape(8.dp), elevation = 1.dp) else Modifier,
                    selected = selectedProvider == "RadioBrowser" && result.criteria.mode == DiscoverMode.TRENDING,
                    onClick = { viewModel.loadRadioBrowserTopClicked() },
                    label = { Text(stringResource(R.string.ui_tendencias)) },
                    leadingIcon = { Icon(Icons.Default.TrendingUp, contentDescription = null, modifier = Modifier.scaledIconSize(16.dp)) }
                )
            }
            item {
                AssistChip(
                    modifier = if (LocalPaperTheme.current?.rose == true) Modifier.paperRaisedSurface(RoundedCornerShape(8.dp), elevation = 1.dp) else Modifier,
                    onClick = { showLocationDialog = true },
                    label = {
                        val locLabel = listOf(filters.city, filters.region, filters.country).filter { it.isNotBlank() }.joinToString(", ")
                        Text(if (locLabel.isBlank()) stringResource(R.string.ui_seleccionar_ubicacion) else locLabel)
                    },
                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.scaledIconSize(16.dp)) }
                )
            }
            item {
                FilterChip(
                    modifier = if (LocalPaperTheme.current?.rose == true) Modifier.paperRaisedSurface(RoundedCornerShape(8.dp), elevation = 1.dp) else Modifier,
                    selected = StationSearch.normalize(filters.genre) == "rock",
                    onClick = { viewModel.fetchRadioBrowserByTag(if (StationSearch.normalize(filters.genre) == "rock") "" else "rock") },
                    label = { Text("Rock") }
                )
            }
            item {
                FilterChip(
                    modifier = if (LocalPaperTheme.current?.rose == true) Modifier.paperRaisedSurface(RoundedCornerShape(8.dp), elevation = 1.dp) else Modifier,
                    selected = StationSearch.normalize(filters.genre) == "news",
                    onClick = { viewModel.fetchRadioBrowserByTag(if (StationSearch.normalize(filters.genre) == "news") "" else "news") },
                    label = { Text(stringResource(R.string.ui_noticias)) }
                )
            }
            item {
                FilterChip(
                    modifier = if (LocalPaperTheme.current?.rose == true) Modifier.paperRaisedSurface(RoundedCornerShape(8.dp), elevation = 1.dp) else Modifier,
                    selected = StationSearch.normalize(filters.genre) == "pop",
                    onClick = { viewModel.fetchRadioBrowserByTag(if (StationSearch.normalize(filters.genre) == "pop") "" else "pop") },
                    label = { Text("Pop") }
                )
            }
            item {
                FilterChip(
                    modifier = if (LocalPaperTheme.current?.rose == true) Modifier.paperRaisedSurface(RoundedCornerShape(8.dp), elevation = 1.dp) else Modifier,
                    selected = StationSearch.normalize(filters.genre) == "jazz",
                    onClick = { viewModel.fetchRadioBrowserByTag(if (StationSearch.normalize(filters.genre) == "jazz") "" else "jazz") },
                    label = { Text("Jazz") }
                )
            }
            item {
                FilterChip(
                    modifier = if (LocalPaperTheme.current?.rose == true) Modifier.paperRaisedSurface(RoundedCornerShape(8.dp), elevation = 1.dp) else Modifier,
                    selected = StationSearch.normalize(filters.genre) == "latin",
                    onClick = { viewModel.fetchRadioBrowserByTag(if (StationSearch.normalize(filters.genre) == "latin") "" else "latin") },
                    label = { Text(stringResource(R.string.ui_latina)) }
                )
            }
        }

        if (result.locationConflict) Text(stringResource(R.string.station_search_conflict), color = MaterialTheme.colorScheme.error)
        if (result.locationFailed) Text(stringResource(R.string.station_search_location_failed), color = MaterialTheme.colorScheme.error)
        if (result.locations.size > 1) {
            LocationChoices(result.locations, viewModel::chooseDiscoverLocation)
        }
        if (result.unsupported.isNotEmpty()) {
            val fields = result.unsupported.map { field ->
                stringResource(when (field) {
                    "city" -> R.string.station_search_city
                    "region" -> R.string.ui_region_estado
                    "country" -> R.string.ui_pais
                    else -> R.string.settings_language
                })
            }.joinToString(", ")
            Text(stringResource(R.string.station_search_unsupported, fields), style = MaterialTheme.typography.bodySmall)
        }
        if (effective.constrained && selectedProvider in setOf("SomaFM", "iHeartRadio", "FMStream")) {
            Text(stringResource(R.string.station_search_partial), style = MaterialTheme.typography.bodySmall)
        }
        if (result.cached) Text(stringResource(R.string.station_search_cached), style = MaterialTheme.typography.bodySmall)
        if (result.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (result.failure != null) {
            Text(stringResource(when (result.failure) {
                DiscoverFailure.OFFLINE -> R.string.station_search_offline
                DiscoverFailure.DATA_SAVER -> R.string.station_search_data_saver
                else -> R.string.station_search_source_error
            }), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = {
                if (result.offset > 0 && !result.cached && result.hasMore) viewModel.loadMoreDiscoverChunk()
                else viewModel.loadOnlineStationsForCurrentProvider()
            }) { Text(stringResource(R.string.ui_reintentar)) }
        }
        val displayed = result.hits.take(result.visibleCount)
        var expandedAlternatives by rememberSaveable(result.criteria.cacheKey) { mutableStateOf(false) }
        var expandedLocal by rememberSaveable(result.criteria.cacheKey) { mutableStateOf(true) }
        androidx.compose.runtime.key(result.criteria.cacheKey) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            if (localMatches.isNotEmpty() && result.locations.size <= 1) {
                item {
                    TextButton(onClick = { expandedLocal = !expandedLocal }) {
                        Icon(if (expandedLocal) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.scaledIconSize())
                        Text(stringResource(R.string.station_search_local_matches))
                    }
                }
                if (expandedLocal) items(localMatches, key = { "local:${it.id}" }) { station ->
                    StationItem(station = station,
                        isPlaying = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.PLAYING,
                        isBuffering = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.BUFFERING,
                        onSelect = viewModel::playStation, onToggleFavorite = viewModel::toggleFavorite,
                        onDelete = viewModel::deleteStation, onShare = onShare, confirmedMatch = true, discoverLogo = true)
                }
            }
            if (result.initialized && displayed.isEmpty() && localMatches.isEmpty() && !result.loading && result.failure == null && result.locations.size <= 1 && !result.locationConflict) {
                item {
                    Text(stringResource(if (result.hasMore) R.string.station_search_empty_page else R.string.ui_no_se_encontraron_radios))
                    result.corrections.forEach { correction ->
                        TextButton(onClick = { viewModel.searchRadioBrowser(correction) }) {
                            Text(stringResource(R.string.station_search_did_you_mean, correction))
                        }
                    }
                    TextButton(onClick = { filterDialog = true }) { Text(stringResource(R.string.station_search_change_filters)) }
                    if (!result.hasMore) {
                        TextButton(onClick = { suggestStation = true }) {
                            Text(stringResource(R.string.feedback_suggest))
                        }
                    }
                    if (!result.hasMore && selectedProvider == "RadioBrowser") {
                        TextButton(onClick = { uriHandler.openUri("https://www.radio-browser.info/add") }) {
                            Text(stringResource(R.string.station_search_radio_browser_request))
                        }
                    }
                }
            }
            if (displayed.isNotEmpty() && effective.constrained) item {
                Text(stringResource(R.string.station_search_confirmed), color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium)
            }
            items(displayed, key = { "hit:${it.key}" }, contentType = { "discover_station" }) { hit ->
                val station = hit.station
                RadioBrowserStationItem(station,
                    isPlaying = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.PLAYING,
                    isBuffering = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.BUFFERING,
                    isSaved = StationIdentity.origin(station)?.let { it in savedOrigins } == true,
                    onSelect = viewModel::playStation, onSave = { viewModel.saveRadioBrowserStation(station, refresh = !result.cached) }, onShare = onShare,
                    confirmedMatch = effective.constrained)
            }
            if (!result.cached && (result.hasMore || result.hits.size > result.visibleCount)) item {
                OutlinedButton(onClick = viewModel::loadMoreDiscoverChunk, enabled = !result.loading,
                    modifier = Modifier.fillMaxWidth().testTag("load_more_discover_button")) {
                    Text(stringResource(R.string.station_search_more))
                }
            }
            if (result.alternatives.isNotEmpty()) {
                item {
                    TextButton(onClick = { expandedAlternatives = !expandedAlternatives }) {
                        Icon(if (expandedAlternatives) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.scaledIconSize())
                        Text(stringResource(R.string.station_search_alternatives))
                    }
                }
                if (expandedAlternatives) items(result.alternatives, key = { "other:${it.key}" }) { hit ->
                    val station = hit.station
                    RadioBrowserStationItem(station,
                        isPlaying = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.PLAYING,
                        isBuffering = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.BUFFERING,
                        isSaved = StationIdentity.origin(station)?.let { it in savedOrigins } == true,
                        onSelect = viewModel::playStation, onSave = { viewModel.saveRadioBrowserStation(station, refresh = !result.cached) }, onShare = onShare)
                }
            }

        }
        }
    }
    if (suggestStation) {
        val f = effective.filters
        val location = listOf(f.city, f.region, f.country).filter(String::isNotBlank).distinct().joinToString(", ")
        studio.latanvillegas.openradio.ui.StationFeedbackDialog(
            initial = studio.latanvillegas.openradio.data.StationFeedback(studio.latanvillegas.openradio.data.FeedbackKind.SUGGEST,
                name = effective.query.take(150), location = location.take(240), genre = f.genre.take(100),
                language = f.language.take(100)),
            onDismiss = { suggestStation = false }
        )
    }
    if (filterDialog) SearchFiltersDialog(filters, includeLanguage = true,
        onDismiss = { filterDialog = false }, onApply = { viewModel.setDiscoverFilters(it); filterDialog = false })

    if (showLocationDialog) {
        LocationSelectorDialog(
            currentLocation = filters.country,
            onDismiss = { showLocationDialog = false },
            onSelectLocation = { country, code, _ ->
                showLocationDialog = false
                viewModel.setUserManualLocation(country, code, "", "")
            },
            onResetAutoIp = {
                showLocationDialog = false
                viewModel.resetToAutoIpLocation()
            }
        )
    }
}

@Composable
fun LibraryTab(
    allStations: List<RadioStation>,
    recentHistory: List<PlaybackHistory>,
    currentStation: RadioStation?,
    playbackStatus: PlaybackStatus,
    viewModel: RadioViewModel,
    onShare: (RadioStation) -> Unit,
    nestedScrollConnection: NestedScrollConnection? = null
) {
    var selectedSection by rememberSaveable { mutableStateOf(0) }
    val favorites = remember(allStations) { allStations.filter { it.isFavorite }.sortedByDescending { it.isPinned } }
    val savedStations = remember(allStations) { allStations.filter { it.isCustom } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (nestedScrollConnection != null) Modifier.nestedScroll(nestedScrollConnection) else Modifier),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Section selector
        ScrollableTabRow(
            selectedTabIndex = selectedSection,
            edgePadding = 0.dp,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Tab(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                text = { Text(stringResource(R.string.favorites_count, favorites.size)) },
                icon = { Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.scaledIconSize(18.dp)) }
            )
            Tab(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                text = { Text(stringResource(R.string.history_count, recentHistory.size)) },
                icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.scaledIconSize(18.dp)) }
            )
            Tab(
                selected = selectedSection == 2,
                onClick = { selectedSection = 2 },
                text = { Text(stringResource(R.string.library_saved_count, savedStations.size)) },
                icon = { Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.scaledIconSize(18.dp)) }
            )
        }

        if (selectedSection == 2) {
            if (savedStations.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.library_saved_empty), style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)) {
                    items(savedStations, key = { it.id }, contentType = { "saved_station" }) { station ->
                        StationItem(station = station,
                            isPlaying = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.PLAYING,
                            isBuffering = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.BUFFERING,
                            onSelect = viewModel::playStation, onToggleFavorite = viewModel::toggleFavorite,
                            onDelete = viewModel::deleteStation, onShare = onShare, onTogglePinned = viewModel::togglePinned)
                    }
                }
            }
        } else if (selectedSection == 0) {
            if (favorites.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = stringResource(R.string.ui_no_tienes_emisoras_favoritas),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.ui_toca_el_corazon_en_cualquier_emisora_para_guardarla_aqui),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(
                        items = favorites,
                        key = { it.id },
                        contentType = { "favorite_station" }
                    ) { station ->
                        val isPlaying = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.PLAYING
                        val isBuffering = StationIdentity.same(currentStation, station) && playbackStatus == PlaybackStatus.BUFFERING

                        StationItem(
                            station = station,
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            onSelect = { viewModel.playStation(it) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onDelete = { viewModel.deleteStation(it) },
                            onShare = onShare,
                            onTogglePinned = { viewModel.togglePinned(it) }
                        )
                    }
                }
            }
        } else {
            // Historial
            if (recentHistory.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.ui_el_historial_de_reproduccion_esta_vacio),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { viewModel.clearHistory() }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.scaledIconSize(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.ui_borrar_historial))
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        items(
                            items = recentHistory,
                            key = { it.id },
                            contentType = { "history_item" }
                        ) { item ->
                            val matched = StationIdentity.historyStation(item, allStations)
                            HistoryItem(
                                historyItem = item,
                                faviconUrl = matched?.faviconUrl.orEmpty(),
                                enabled = matched != null,
                                onSelect = {
                                    if (matched != null) {
                                        viewModel.playStation(matched)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SyncTab(
    viewModel: RadioViewModel,
    bottomBarOffsetHeightPx: Float
) {
    val context = LocalContext.current
    val allStations by viewModel.stations.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val syncStatusMessage by viewModel.syncStatusMessage.collectAsStateWithLifecycle()

    val favoritesCount = remember(allStations) { allStations.count { it.isFavorite } }
    val customCount = remember(allStations) { allStations.count { it.isCustom } }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let { viewModel.exportFavoritesToJsonUri(context, it) }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.importFavoritesFromJsonUri(context, it) }
    }

    val exportM3uLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri: Uri? ->
        uri?.let { viewModel.exportPlaylistToM3uUri(context, it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
            .padding(bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Card with Live Stats in 3D
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heroDashboard3D(shape = RoundedCornerShape(18.dp), elevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.scaledIconSize(30.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.ui_centro_de_respaldo_y_sincronizacion),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.ui_base_de_datos_sqlite_room_cache_de_descubrimiento),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBadgeCard(
                        label = stringResource(R.string.ui_emisoras),
                        value = allStations.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatBadgeCard(
                        label = stringResource(R.string.ui_favoritas),
                        value = favoritesCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatBadgeCard(
                        label = stringResource(R.string.ui_propias),
                        value = customCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatBadgeCard(
                        label = stringResource(R.string.ui_historial),
                        value = recentHistory.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (!syncStatusMessage.isNullOrBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = syncStatusMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.clearSyncStatusMessage() }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.ui_cerrar_aviso),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.scaledIconSize()
                        )
                    }
                }
            }
        }

        // Direct Actions in 3D Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .card3D(shape = RoundedCornerShape(18.dp), isSelectedOrPlaying = false, elevation = 6.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.ui_portabilidad_de_biblioteca),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Button(
                    onClick = {
                        if (!tryDocumentLaunch { exportJsonLauncher.launch("openradio_favoritos.json") })
                            viewModel.exportFavoritesToJsonUri(context, null)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_export_json_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.scaledIconSize())
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.export_favorites, favoritesCount))
                }

                OutlinedButton(
                    onClick = {
                        if (!tryDocumentLaunch { importJsonLauncher.launch(arrayOf("application/json", "*/*")) })
                            viewModel.reportSyncImportUnavailable()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_import_json_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.scaledIconSize())
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ui_importar_y_fusionar_desde_json))
                }

                FilledTonalButton(
                    onClick = {
                        if (!tryDocumentLaunch { exportM3uLauncher.launch("openradio_playlist.m3u") })
                            viewModel.exportPlaylistToM3uUri(context, null)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_export_m3u_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.QueueMusic, contentDescription = null, modifier = Modifier.scaledIconSize())
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ui_exportar_lista_universal_m3u_vlc_auto))
                }
            }
        }
    }
}

@Composable
private fun StatBadgeCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .card3D(shape = RoundedCornerShape(12.dp), isSelectedOrPlaying = false, elevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LocationSelectorDialog(
    currentLocation: String,
    onDismiss: () -> Unit,
    onSelectLocation: (country: String, code: String, city: String) -> Unit,
    onResetAutoIp: () -> Unit
) {
    val countries = listOf(
        "España" to "ES", "México" to "MX", "Argentina" to "AR", "Colombia" to "CO",
        "Perú" to "PE", "Chile" to "CL", "Venezuela" to "VE", "Guatemala" to "GT",
        "Costa Rica" to "CR", "Estados Unidos" to "US", "Francia" to "FR", "Alemania" to "DE"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ui_seleccionar_ubicacion), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(
                    onClick = onResetAutoIp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.scaledIconSize())
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ui_detectar_automaticamente_por_ip))
                    }
                }

                HorizontalDivider()

                countries.forEach { (country, code) ->
                    val isSelected = country == currentLocation
                    Surface(
                        onClick = { onSelectLocation(country, code, "") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(java.util.Locale("", code).getDisplayCountry(androidx.compose.ui.platform.LocalConfiguration.current.locales[0]), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.scaledIconSize())
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.ui_cancelar))
            }
        }
    )
}

@Composable
private fun localizedProviderName(provider: String): String =
    if (provider == "Curadas") stringResource(R.string.curated_provider) else provider
