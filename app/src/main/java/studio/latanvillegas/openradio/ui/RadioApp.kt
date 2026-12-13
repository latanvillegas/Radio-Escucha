package studio.latanvillegas.openradio.ui

import studio.latanvillegas.openradio.ui.theme.LocalPaperTheme
import studio.latanvillegas.openradio.ui.theme.paperNavigationSurface
import studio.latanvillegas.openradio.data.appString

import studio.latanvillegas.openradio.data.SettingKey
import androidx.compose.runtime.saveable.rememberSaveable



import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.latanvillegas.openradio.R
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.ui.components.*
import studio.latanvillegas.openradio.ui.theme.LocalIconScale
import studio.latanvillegas.openradio.ui.theme.paperScreenBackground
import studio.latanvillegas.openradio.ui.theme.glassCircle3D
import studio.latanvillegas.openradio.ui.theme.orbButton3D
import kotlin.math.roundToInt

private fun formatTimeLeft(seconds: Int?): String {
    if (seconds == null) return "00:00"
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", mins, secs)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadioApp(
    viewModel: RadioViewModel,
    onNavigateToSettings: () -> Unit
) {
    val iconScale = LocalIconScale.current
    val currentStation by viewModel.currentStation.collectAsStateWithLifecycle()
    val currentTrackTitle by viewModel.currentTrackTitle.collectAsStateWithLifecycle()
    val currentTrackArtist by viewModel.currentTrackArtist.collectAsStateWithLifecycle()
    val currentTrackAlbum by viewModel.currentTrackAlbum.collectAsStateWithLifecycle()
    val currentTrackArtworkUrl by viewModel.currentTrackArtworkUrl.collectAsStateWithLifecycle()
    val playbackStatus by viewModel.playbackStatus.collectAsStateWithLifecycle()
    val volume by viewModel.volume.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val sleepSecondsLeft by viewModel.sleepSecondsLeft.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()

    val filteredStations by viewModel.filteredStations.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
    val genresList by viewModel.genresList.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()

    val context = LocalContext.current

    val shareStation: (RadioStation) -> Unit = { station ->
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_SUBJECT, context.appString(R.string.share_subject, station.name))
            putExtra(android.content.Intent.EXTRA_TEXT, context.appString(R.string.share_message, station.name, station.genre, station.url))
        }
        context.startActivity(android.content.Intent.createChooser(intent, context.appString(R.string.share_chooser)))
    }

    val uriHandler = LocalUriHandler.current
    var showAddOptionsDialog by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showSleepTimerMenu by remember { mutableStateOf(false) }
    var showEqualizerDialog by remember { mutableStateOf(false) }
    var showFullPlayer by remember { mutableStateOf(false) }
    var activeTab by rememberSaveable { mutableStateOf(0) }

    val equalizerEnabled by viewModel.equalizerEnabled.collectAsStateWithLifecycle()
    val selectedEqPreset by viewModel.selectedEqPreset.collectAsStateWithLifecycle()
    val bassBoostStrength by viewModel.bassBoostStrength.collectAsStateWithLifecycle()

    // Handle system back button to return to first tab or close modals
    BackHandler(enabled = activeTab != 0 || showAddOptionsDialog || showAddDialog || showSleepTimerMenu || showEqualizerDialog || showFullPlayer) {
        when {
            showFullPlayer -> showFullPlayer = false
            showEqualizerDialog -> showEqualizerDialog = false
            showAddOptionsDialog -> showAddOptionsDialog = false
            showAddDialog -> showAddDialog = false
            showSleepTimerMenu -> showSleepTimerMenu = false
            activeTab != 0 -> activeTab = 0
        }
    }

    val density = LocalDensity.current
    val topBarHeight = 160.dp
    val topBarHeightPx = with(density) { topBarHeight.toPx() }
    var topBarOffsetHeightPx by remember { mutableStateOf(0f) }

    val bottomBarHeight = 80.dp
    val bottomBarHeightPx = with(density) { bottomBarHeight.toPx() }
    var bottomBarOffsetHeightPx by remember { mutableStateOf(0f) }

    val advanced by viewModel.advancedSettings.collectAsStateWithLifecycle()
    val playerMode = advanced[SettingKey.PLAYER_MODE]
    var isDashboardCompact by rememberSaveable(playerMode) { mutableStateOf(playerMode == "compact") }

    val nestedScrollConnection = remember(playerMode) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y

                // Auto-collapse dashboard into compact mini-player when scrolling down the list
                if (playerMode == "auto" && delta < -12f && !isDashboardCompact) {
                    isDashboardCompact = true
                }

                val newTopOffset = topBarOffsetHeightPx + delta
                topBarOffsetHeightPx = newTopOffset.coerceIn(-topBarHeightPx, 0f)

                val newBottomOffset = bottomBarOffsetHeightPx - delta
                bottomBarOffsetHeightPx = newBottomOffset.coerceIn(0f, bottomBarHeightPx)

                return Offset.Zero
            }
        }
    }

    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage, playbackStatus) {
        val msg = errorMessage
        if (msg != null && playbackStatus == PlaybackStatus.ERROR) {
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = "Reintentar",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                currentStation?.let { viewModel.playStation(it) }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .paperScreenBackground()
    ) {
        val isTablet = maxWidth >= 600.dp
        val isCompactScreenHeight = maxHeight < 780.dp

        LaunchedEffect(isCompactScreenHeight, playerMode) {
            if (playerMode == "auto" && isCompactScreenHeight) {
                isDashboardCompact = true
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .orbButton3D(baseColor = MaterialTheme.colorScheme.primaryContainer, elevation = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_openradio_logo),
                                    contentDescription = stringResource(R.string.ui_openradio_logo),
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(24.dp * iconScale)
                                )
                            }
                            Text(
                                "OpenRadio",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.5).sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showEqualizerDialog = true },
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(48.dp)
                                .glassCircle3D(elevation = if (equalizerEnabled) 6.dp else 3.dp)
                                .testTag("equalizer_top_button")
                        ) {
                            Icon(
                                Icons.Default.GraphicEq,
                                contentDescription = stringResource(R.string.ui_ecualizador),
                                tint = if (equalizerEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp * iconScale)
                            )
                        }

                        IconButton(
                            onClick = { showSleepTimerMenu = true },
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(48.dp)
                                .glassCircle3D(elevation = 3.dp)
                                .testTag("sleep_timer_top_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (sleepSecondsLeft != null) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ) {
                                            Text(formatTimeLeft(sleepSecondsLeft), fontSize = 9.sp)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    if (sleepSecondsLeft != null) Icons.Filled.Timer else Icons.Outlined.Timer,
                                    contentDescription = stringResource(R.string.sleep_timer),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp * iconScale)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp, start = 4.dp)
                                .size(48.dp)
                                .glassCircle3D(elevation = 4.dp)
                                .clickable(role = Role.Button) { onNavigateToSettings() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = stringResource(R.string.ui_ajustes),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp * iconScale)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
                if (advanced.enabled(SettingKey.UPDATE_NOTICES)) UpdateNotice(showStatus = false)
                }
            },
            floatingActionButton = {
                if (!isTablet) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .orbButton3D(baseColor = MaterialTheme.colorScheme.primary, elevation = 12.dp)
                            .clickable { showAddOptionsDialog = true }
                            .testTag("add_radio_fab"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = stringResource(R.string.ui_agregar_radio),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp * iconScale)
                        )
                    }
                }
            },
            bottomBar = {
                if (!isTablet) {
                    NavigationBar(
                        containerColor = if (LocalPaperTheme.current != null) Color.Transparent else MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        modifier = Modifier.paperNavigationSurface(),
                        tonalElevation = if (LocalPaperTheme.current != null) 0.dp else 8.dp
                    ) {
                        val navItems = listOf(
                            Triple(Icons.Filled.Home, Icons.Outlined.Home, stringResource(R.string.ui_inicio)),
                            Triple(Icons.Filled.Explore, Icons.Outlined.Explore, stringResource(R.string.ui_descubrir)),
                            Triple(Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, stringResource(R.string.ui_biblioteca)),
                            Triple(Icons.Filled.Sync, Icons.Outlined.Sync, stringResource(R.string.ui_sincronizar))
                        )
                        navItems.forEachIndexed { index, item ->
                            val isSelected = activeTab == index
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { activeTab = index },
                                icon = {
                                    Icon(
                                        if (isSelected) item.first else item.second,
                                        contentDescription = item.third,
                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp * iconScale)
                                    )
                                },
                                label = {
                                    Text(
                                        item.third,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            if (isTablet) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding()),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1400.dp)
                    ) {
                        NavigationRail(
                            containerColor = if (LocalPaperTheme.current != null) Color.Transparent else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(80.dp)
                                .paperNavigationSurface(),
                            header = {
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .orbButton3D(baseColor = MaterialTheme.colorScheme.primary, elevation = 10.dp)
                                        .clickable { showAddOptionsDialog = true }
                                        .testTag("add_radio_fab_rail"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = stringResource(R.string.ui_agregar_radio),
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        ) {
                            val navItems = listOf(
                                Triple(Icons.Filled.Home, Icons.Outlined.Home, stringResource(R.string.ui_inicio)),
                                Triple(Icons.Filled.Explore, Icons.Outlined.Explore, stringResource(R.string.ui_descubrir)),
                                Triple(Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, stringResource(R.string.ui_biblioteca)),
                                Triple(Icons.Filled.Sync, Icons.Outlined.Sync, stringResource(R.string.ui_sincronizar))
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            navItems.forEachIndexed { index, item ->
                                val isSelected = activeTab == index
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = { activeTab = index },
                                    icon = {
                                        Icon(
                                            if (isSelected) item.first else item.second,
                                            contentDescription = item.third,
                                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp * iconScale)
                                        )
                                    },
                                    label = {
                                        Text(
                                            item.third,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(0.38f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.Top
                            ) {
                                PlaybackDashboard(
                                    currentStation = currentStation,
                                    currentTrackTitle = currentTrackTitle,
                                    currentTrackArtist = currentTrackArtist,
                                    currentTrackAlbum = currentTrackAlbum,
                                    currentTrackArtworkUrl = currentTrackArtworkUrl,
                                    playbackStatus = playbackStatus,
                                    volume = volume,
                                    errorMessage = errorMessage,
                                    sleepSecondsLeft = sleepSecondsLeft,
                                    networkStatus = networkStatus,
                                    onTogglePlay = { viewModel.togglePlayPause() },
                                    onStopPlayback = { viewModel.stopPlayback() },
                                    onPreviousStation = { viewModel.playPreviousStation() },
                                    onNextStation = { viewModel.playNextStation() },
                                    onRandomStation = { viewModel.playRandomStation() },
                                    onVolumeChange = { viewModel.setVolume(it) },
                                    onCancelSleepTimer = { viewModel.cancelSleepTimer() },
                                    onShare = shareStation,
                                    onOpenFullScreen = { showFullPlayer = true }
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                TabletSidePanel(
                                    recentHistory = recentHistory,
                                    allStations = filteredStations,
                                    onSelectStation = { viewModel.playStation(it) }
                                )

                                Spacer(modifier = Modifier.height(24.dp))
                            }

                            Column(
                                modifier = Modifier
                                    .weight(0.62f)
                                    .fillMaxHeight()
                            ) {
                                NavigationTabSwitcher(
                                    activeTab = activeTab,
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                    genresList = genresList,
                                    selectedGenre = selectedGenre,
                                    onGenreSelect = { viewModel.updateGenreFilter(it) },
                                    focusManager = focusManager,
                                    filteredStations = filteredStations,
                                    recentHistory = recentHistory,
                                    currentStation = currentStation,
                                    playbackStatus = playbackStatus,
                                    viewModel = viewModel,
                                    onActiveTabChange = { activeTab = it },
                                    onShare = shareStation,
                                    topBarOffsetHeightPx = topBarOffsetHeightPx,
                                    bottomBarOffsetHeightPx = bottomBarOffsetHeightPx,
                                    nestedScrollConnection = nestedScrollConnection
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        Spacer(modifier = Modifier.height(4.dp))

                        PlaybackDashboard(
                            currentStation = currentStation,
                            currentTrackTitle = currentTrackTitle,
                            currentTrackArtist = currentTrackArtist,
                            currentTrackAlbum = currentTrackAlbum,
                            currentTrackArtworkUrl = currentTrackArtworkUrl,
                            playbackStatus = playbackStatus,
                            volume = volume,
                            errorMessage = errorMessage,
                            sleepSecondsLeft = sleepSecondsLeft,
                            networkStatus = networkStatus,
                            isCompact = isDashboardCompact,
                            onToggleCompact = { isDashboardCompact = !isDashboardCompact },
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onStopPlayback = { viewModel.stopPlayback() },
                            onPreviousStation = { viewModel.playPreviousStation() },
                            onNextStation = { viewModel.playNextStation() },
                            onRandomStation = { viewModel.playRandomStation() },
                            onVolumeChange = { viewModel.setVolume(it) },
                            onCancelSleepTimer = { viewModel.cancelSleepTimer() },
                            onShare = shareStation,
                            onOpenFullScreen = { showFullPlayer = true }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        NavigationTabSwitcher(
                            activeTab = activeTab,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                            genresList = genresList,
                            selectedGenre = selectedGenre,
                            onGenreSelect = { viewModel.updateGenreFilter(it) },
                            focusManager = focusManager,
                            filteredStations = filteredStations,
                            recentHistory = recentHistory,
                            currentStation = currentStation,
                            playbackStatus = playbackStatus,
                            viewModel = viewModel,
                            onActiveTabChange = { activeTab = it },
                            onShare = shareStation,
                            topBarOffsetHeightPx = topBarOffsetHeightPx,
                            bottomBarOffsetHeightPx = bottomBarOffsetHeightPx,
                            nestedScrollConnection = nestedScrollConnection
                        )
                    }
                }
            }

            if (showAddOptionsDialog) {
                AddStationOptionsDialog(
                    onDismiss = { showAddOptionsDialog = false },
                    onAddLocal = { showAddDialog = true },
                    onOpenRadioBrowserAdd = { uriHandler.openUri("https://www.radio-browser.info/add") }
                )
            }

            if (showAddDialog) {
                AddStationDialog(
                    onDismiss = { showAddDialog = false },
                    onAddStation = { name, url, faviconUrl, genre, country, region, province, district ->
                        viewModel.addCustomStation(name, url, faviconUrl, genre, country, region, province, district)
                        showAddDialog = false
                    }
                )
            }

            if (showSleepTimerMenu) {
                SleepTimerDialog(
                    currentSecondsLeft = sleepSecondsLeft,
                    onDismiss = { showSleepTimerMenu = false },
                    onSelectMinutes = { minutes ->
                        if (minutes == 0) {
                            viewModel.cancelSleepTimer()
                        } else {
                            viewModel.startSleepTimer(minutes)
                        }
                        showSleepTimerMenu = false
                    }
                )
            }

            if (showEqualizerDialog) {
                EqualizerDialog(
                    enabled = equalizerEnabled,
                    presets = viewModel.eqPresets,
                    selectedPreset = selectedEqPreset,
                    bassBoostStrength = bassBoostStrength,
                    onToggleEnabled = { viewModel.setEqualizerEnabled(it) },
                    onSelectPreset = { viewModel.selectEqualizerPreset(it) },
                    onBassBoostChange = { viewModel.setBassBoost(it) },
                    onDismiss = { showEqualizerDialog = false }
                )
            }

            val activeStation = currentStation
            AnimatedVisibility(
                visible = showFullPlayer && activeStation != null,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(10f),
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(durationMillis = 350)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(durationMillis = 300))
            ) {
                if (activeStation != null) {
                    FullPlayerScreen(
                        currentStation = activeStation,
                        currentTrackTitle = currentTrackTitle,
                        currentTrackArtist = currentTrackArtist,
                        currentTrackAlbum = currentTrackAlbum,
                        currentTrackArtworkUrl = currentTrackArtworkUrl,
                        playbackStatus = playbackStatus,
                        volume = volume,
                        sleepSecondsLeft = sleepSecondsLeft,
                        networkStatus = networkStatus,
                        isFavorite = activeStation.isFavorite,
                        equalizerEnabled = equalizerEnabled,
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onTogglePlay = { viewModel.togglePlayPause() },
                        onStopPlayback = { viewModel.stopPlayback() },
                        onPreviousStation = { viewModel.playPreviousStation() },
                        onNextStation = { viewModel.playNextStation() },
                        onRandomStation = { viewModel.playRandomStation() },
                        onVolumeChange = { viewModel.setVolume(it) },
                        onOpenSleepTimer = { showSleepTimerMenu = true },
                        onOpenEqualizer = { showEqualizerDialog = true },
                        onShare = shareStation,
                        onDismiss = { showFullPlayer = false }
                    )
                }
            }
        }
    }
}
