package com.example.ui.components

import androidx.compose.ui.res.stringResource

import com.example.R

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
import com.example.data.PlaybackHistory
import com.example.data.RadioStation
import com.example.ui.PlaybackStatus
import com.example.ui.RadioViewModel
import com.example.ui.theme.card3D
import com.example.ui.theme.heroDashboard3D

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
            nestedScrollConnection = nestedScrollConnection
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
            allStations = filteredStations,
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
    nestedScrollConnection: NestedScrollConnection
) {
    val homeSuggestions by viewModel.homeSuggestions.collectAsStateWithLifecycle()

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
                Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.ui_borrar_busqueda))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .testTag("home_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
            )
        )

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
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        StationsList(
            filteredStations = filteredStations,
            currentStation = currentStation,
            playbackStatus = playbackStatus,
            onStationSelect = { viewModel.playStation(it) },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onDeleteStation = { viewModel.deleteStation(it) },
            onShare = onShare,
            modifier = Modifier.fillMaxSize()
        )
    }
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
    val onlineStations by viewModel.radioBrowserStations.collectAsStateWithLifecycle()
    val localStations by viewModel.stations.collectAsStateWithLifecycle()
    val isLoading by viewModel.radioBrowserLoading.collectAsStateWithLifecycle()
    val errorMsg by viewModel.radioBrowserError.collectAsStateWithLifecycle()
    val searchQuery by viewModel.radioBrowserSearchQuery.collectAsStateWithLifecycle()
    val userCountry by viewModel.userLocationCountry.collectAsStateWithLifecycle()
    val userCity by viewModel.userLocationCity.collectAsStateWithLifecycle()
    val selectedProvider by viewModel.selectedRadioProvider.collectAsStateWithLifecycle()
    val visibleCount by viewModel.visibleDiscoverCount.collectAsStateWithLifecycle()

    val savedUrls = remember(localStations) {
        localStations.filter { it.isFavorite }.map { it.url.lowercase() }.toSet()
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
                Icon(Icons.Default.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.searchRadioBrowser("") }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear_discover_search))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("discover_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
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
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    shape = RoundedCornerShape(20.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        // Quick Category Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                AssistChip(
                    onClick = { viewModel.loadRadioBrowserTopVoted() },
                    label = { Text(stringResource(R.string.ui_mas_votadas)) },
                    leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            item {
                AssistChip(
                    onClick = { viewModel.loadRadioBrowserTopClicked() },
                    label = { Text(stringResource(R.string.ui_tendencias)) },
                    leadingIcon = { Icon(Icons.Default.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            item {
                AssistChip(
                    onClick = { showLocationDialog = true },
                    label = {
                        val locLabel = if (userCity.isNotBlank()) "$userCountry ($userCity)" else userCountry
                        Text(stringResource(R.string.country_label, locLabel))
                    },
                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            item {
                AssistChip(
                    onClick = { viewModel.fetchRadioBrowserByTag("rock") },
                    label = { Text("Rock") }
                )
            }
            item {
                AssistChip(
                    onClick = { viewModel.fetchRadioBrowserByTag("news") },
                    label = { Text(stringResource(R.string.ui_noticias)) }
                )
            }
            item {
                AssistChip(
                    onClick = { viewModel.fetchRadioBrowserByTag("pop") },
                    label = { Text("Pop") }
                )
            }
            item {
                AssistChip(
                    onClick = { viewModel.fetchRadioBrowserByTag("jazz") },
                    label = { Text("Jazz") }
                )
            }
            item {
                AssistChip(
                    onClick = { viewModel.fetchRadioBrowserByTag("latin") },
                    label = { Text(stringResource(R.string.ui_latina)) }
                )
            }
        }

        if (isLoading && onlineStations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (errorMsg != null && onlineStations.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = errorMsg ?: stringResource(R.string.ui_error_de_conexion), color = MaterialTheme.colorScheme.onErrorContainer)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.loadOnlineStationsForCurrentProvider() }) {
                        Text(stringResource(R.string.ui_reintentar))
                    }
                }
            }
        } else {
            val displayedStations = remember(onlineStations, visibleCount) {
                onlineStations.take(visibleCount)
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 88.dp)
            ) {
                items(
                    items = displayedStations,
                    key = { "${it.id}_${it.url}" },
                    contentType = { "discover_station" }
                ) { station ->
                    val isPlaying = currentStation?.url == station.url && playbackStatus == PlaybackStatus.PLAYING
                    val isBuffering = currentStation?.url == station.url && playbackStatus == PlaybackStatus.BUFFERING
                    val isSaved = savedUrls.contains(station.url.lowercase())

                    RadioBrowserStationItem(
                        station = station,
                        isPlaying = isPlaying,
                        isBuffering = isBuffering,
                        isSaved = isSaved,
                        onSelect = { viewModel.playStation(it) },
                        onSave = { viewModel.toggleSaveRadioBrowserStation(station) },
                        onShare = onShare
                    )
                }

                if (onlineStations.size > visibleCount) {
                    item {
                        OutlinedButton(
                            onClick = { viewModel.loadMoreDiscoverChunk() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .testTag("load_more_discover_button")
                        ) {
                            Icon(Icons.Default.ExpandMore, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.more_stations, onlineStations.size - visibleCount))
                        }
                    }
                }
            }
        }
    }

    if (showLocationDialog) {
        LocationSelectorDialog(
            currentLocation = userCountry,
            onDismiss = { showLocationDialog = false },
            onSelectLocation = { country, code, city ->
                showLocationDialog = false
                viewModel.setUserManualLocation(country, code, "", city)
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
    var selectedSection by remember { mutableStateOf(0) }
    val favorites = remember(allStations) { allStations.filter { it.isFavorite }.sortedByDescending { it.isPinned } }
    val stationsById = remember(allStations) { allStations.associateBy { it.id.toLong() } }
    val stationsByName = remember(allStations) { allStations.associateBy { it.name.lowercase() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (nestedScrollConnection != null) Modifier.nestedScroll(nestedScrollConnection) else Modifier),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Section selector
        TabRow(
            selectedTabIndex = selectedSection,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Tab(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                text = { Text(stringResource(R.string.favorites_count, favorites.size)) },
                icon = { Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                text = { Text(stringResource(R.string.history_count, recentHistory.size)) },
                icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        if (selectedSection == 0) {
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
                        val isPlaying = currentStation?.id == station.id && playbackStatus == PlaybackStatus.PLAYING
                        val isBuffering = currentStation?.id == station.id && playbackStatus == PlaybackStatus.BUFFERING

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
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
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
                            val matched = stationsById[item.stationId] ?: stationsByName[item.stationName.lowercase()]
                            HistoryItem(
                                historyItem = item,
                                faviconUrl = matched?.faviconUrl.orEmpty(),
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
                        modifier = Modifier.size(30.dp)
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
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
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
                    onClick = { exportJsonLauncher.launch("openradio_favoritos.json") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_export_json_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.export_favorites, favoritesCount))
                }

                OutlinedButton(
                    onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_import_json_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ui_importar_y_fusionar_desde_json))
                }

                FilledTonalButton(
                    onClick = { exportM3uLauncher.launch("openradio_playlist.m3u") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_export_m3u_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.QueueMusic, contentDescription = null)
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
        Triple("España", "ES", "Madrid"),
        Triple("México", "MX", "Ciudad de México"),
        Triple("Argentina", "AR", "Buenos Aires"),
        Triple("Colombia", "CO", "Bogotá"),
        Triple("Perú", "PE", "Lima"),
        Triple("Chile", "CL", "Santiago"),
        Triple("Venezuela", "VE", "Caracas"),
        Triple("Guatemala", "GT", "Ciudad de Guatemala"),
        Triple("Costa Rica", "CR", "San José"),
        Triple("Estados Unidos", "US", "Miami"),
        Triple("Francia", "FR", "París"),
        Triple("Alemania", "DE", "Berlín")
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
                        Icon(Icons.Default.MyLocation, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ui_detectar_automaticamente_por_ip))
                    }
                }

                HorizontalDivider()

                countries.forEach { (country, code, city) ->
                    val isSelected = country == currentLocation
                    Surface(
                        onClick = { onSelectLocation(country, code, city) },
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
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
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
