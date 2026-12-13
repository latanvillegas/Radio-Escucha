package studio.latanvillegas.openradio.ui

import studio.latanvillegas.openradio.data.appString

import studio.latanvillegas.openradio.util.ConnectionSnapshot

import studio.latanvillegas.openradio.data.AdvancedPreferences
import studio.latanvillegas.openradio.data.AdvancedSettings
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.data.allowExternalLookup
import studio.latanvillegas.openradio.data.allowImages
import studio.latanvillegas.openradio.data.StationNowPlaying
import studio.latanvillegas.openradio.data.StationLogoIdentity
import androidx.media3.common.Tracks

import studio.latanvillegas.openradio.data.AppLanguagePreferences

import studio.latanvillegas.openradio.R

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import studio.latanvillegas.openradio.data.DiscoverCacheManager
import studio.latanvillegas.openradio.data.MultiSourceRadioClients
import studio.latanvillegas.openradio.data.MusicMetadata
import studio.latanvillegas.openradio.data.MusicMetadataState
import studio.latanvillegas.openradio.data.PlaybackTrackState
import studio.latanvillegas.openradio.data.PlaybackHistory
import studio.latanvillegas.openradio.data.RadioBrowserApiClient
import studio.latanvillegas.openradio.data.RadioRepository
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.data.StationIdentity
import studio.latanvillegas.openradio.data.StationTransfer
import studio.latanvillegas.openradio.data.StationFilters
import studio.latanvillegas.openradio.data.StationSearch
import studio.latanvillegas.openradio.data.HomeSearchResult
import studio.latanvillegas.openradio.data.DiscoverCriteria
import studio.latanvillegas.openradio.data.DiscoverMode
import studio.latanvillegas.openradio.data.DiscoverResult
import studio.latanvillegas.openradio.data.DiscoverFailure
import studio.latanvillegas.openradio.data.DiscoverSearchSource
import studio.latanvillegas.openradio.data.SearchHit
import studio.latanvillegas.openradio.service.PlaybackService
import studio.latanvillegas.openradio.util.ConnectivityObserver
import studio.latanvillegas.openradio.util.NetworkConnectivityObserver
import studio.latanvillegas.openradio.util.RadioAudioDspEngine
import studio.latanvillegas.openradio.util.StreamFormatHelper
import studio.latanvillegas.openradio.util.LogoImageLoader
import studio.latanvillegas.openradio.util.PlaybackRequestGeneration
import studio.latanvillegas.openradio.util.PlaybackRequestPolicy
import kotlinx.coroutines.CancellationException
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.Futures
import kotlinx.coroutines.guava.await
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.util.Locale

enum class PlaybackStatus {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR
}

class RadioViewModel(
    application: Application,
    private val repository: RadioRepository
) : AndroidViewModel(application) {

    enum class SuggestionType {
        STATION,
        GENRE,
        LOCATION,
        COUNTRY,
        REGION,
        LANGUAGE,
        KEYWORD
    }

    @androidx.compose.runtime.Immutable
    data class SearchSuggestion(
        val title: String,
        val subtitle: String,
        val query: String,
        val type: SuggestionType,
        val station: RadioStation? = null
    )

    private val advancedPreferences = AdvancedPreferences(application)
    val advancedSettings = advancedPreferences.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AdvancedSettings())
    private val _diagnostics = MutableStateFlow(PlaybackDiagnostics())
    val diagnostics = _diagnostics.asStateFlow()
    private var resumeAfterNetworkLoss = false
    private var startupChecked = false
    private var userRequestedPlayback = false
    private var appVisible = true
    private var pauseOnControllerReady = false
    private var visibilityJob: Job? = null

    fun changeAudioTrack(option: AudioTrackOption?) {
        val player = getActivePlayer() ?: return
        if (selectAudioTrack(player, option)) {
            _diagnostics.value = readDiagnostics(player, _diagnostics.value.lastErrorCode)
        }
    }

    private fun maybeResumeLastStation(player: Player?) {
        if (startupChecked || player == null) return
        startupChecked = true
        viewModelScope.launch {
            val settings = advancedPreferences.settings.first()
            if ((!appVisible && !settings.enabled(SettingKey.BACKGROUND_PLAYBACK)) ||
                !settings.enabled(SettingKey.STARTUP) || userRequestedPlayback ||
                player.currentMediaItem != null || _currentStation.value != null) return@launch
            val last = repository.recentHistory.first().firstOrNull() ?: return@launch
            val station = repository.resolveHistory(last) ?: return@launch
            if (!userRequestedPlayback && player.currentMediaItem == null && _currentStation.value == null &&
                (appVisible || settings.enabled(SettingKey.BACKGROUND_PLAYBACK))) playStation(station)
        }
    }

    private val connectivityObserver = NetworkConnectivityObserver(application)
    val networkDetails = connectivityObserver.observeDetails().stateIn(viewModelScope, SharingStarted.Eagerly, ConnectionSnapshot())
    val networkStatus: StateFlow<ConnectivityObserver.Status> = networkDetails.map { it.status }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ConnectivityObserver.Status.Unavailable)

    private val _currentStation = MutableStateFlow<RadioStation?>(null)
    val currentStation: StateFlow<RadioStation?> = _currentStation.asStateFlow()

    private val _currentTrackTitle = MutableStateFlow<String?>(null)
    val currentTrackTitle: StateFlow<String?> = _currentTrackTitle.asStateFlow()

    private val _currentTrackArtist = MutableStateFlow<String?>(null)
    val currentTrackArtist: StateFlow<String?> = _currentTrackArtist.asStateFlow()

    private val _currentTrackAlbum = MutableStateFlow<String?>(null)
    val currentTrackAlbum: StateFlow<String?> = _currentTrackAlbum.asStateFlow()

    private val _currentTrackArtworkUrl = MutableStateFlow<String?>(null)
    val currentTrackArtworkUrl: StateFlow<String?> = _currentTrackArtworkUrl.asStateFlow()

    private val _playbackStatus = MutableStateFlow(PlaybackStatus.IDLE)
    val playbackStatus: StateFlow<PlaybackStatus> = _playbackStatus.asStateFlow()

    private val _volume = MutableStateFlow(1f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Audio Equalizer, 5-Band Biquad DSP, Bass Boost & Loudness state
    val eqPresets: List<String> = RadioAudioDspEngine.presetProfilesDb.keys.toList()
    val eqBandLabels: List<String> = RadioAudioDspEngine.bandLabels
    val equalizerEnabled: StateFlow<Boolean> = RadioAudioDspEngine.enabled
    val selectedEqPreset: StateFlow<String> = RadioAudioDspEngine.selectedPreset
    val eqBandGainsDb: StateFlow<List<Float>> = RadioAudioDspEngine.bandGainsDb
    val bassBoostStrength: StateFlow<Float> = RadioAudioDspEngine.bassBoostStrength
    val loudnessBoost: StateFlow<Float> = RadioAudioDspEngine.loudnessBoost

    val stations: StateFlow<List<RadioStation>> = repository.allStations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentHistory: StateFlow<List<PlaybackHistory>> = repository.recentHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedGenre = MutableStateFlow("Todas")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _homeFilters = MutableStateFlow(StationFilters())
    internal val homeFilters = _homeFilters.asStateFlow()
    internal fun setHomeFilters(filters: StationFilters) {
        _homeFilters.value = filters
        _selectedGenre.value = filters.genre.ifBlank { "Todas" }
        generateHomeSuggestions(_searchQuery.value)
    }
    internal val homeSearch = combine(stations, _searchQuery, _homeFilters) { local, query, filters ->
        StationSearch.homeResult(local, query, filters)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeSearchResult())

    val filteredStations: StateFlow<List<RadioStation>> = homeSearch.map { it.hits }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genresList: StateFlow<List<String>> = stations.map { list ->
        val genres = list.map { it.genre }
            .flatMap { it.split("/", ",").map { g -> g.trim() } }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
        listOf("Todas") + genres
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("Todas"))

    private val _sleepSecondsLeft = MutableStateFlow<Int?>(null)
    val sleepSecondsLeft: StateFlow<Int?> = _sleepSecondsLeft.asStateFlow()
    private var sleepTimerJob: Job? = null

    val availableProviders = listOf("RadioBrowser", "SomaFM", "iHeartRadio", "FMStream", "Curadas")
    private val _discover = MutableStateFlow(DiscoverResult())
    internal val discover = _discover.asStateFlow()
    private val knownSearchCatalog by lazy { RadioRepository.getDefaultStations() }
    private var discoverGeneration = 0L
    private var locationJob: Job? = null

    private val _homeSuggestions = MutableStateFlow<List<SearchSuggestion>>(emptyList())
    val homeSuggestions: StateFlow<List<SearchSuggestion>> = _homeSuggestions.asStateFlow()

    // Country is derived locally; network geolocation requires an explicit request.
    private val deviceCountryCode = java.util.Locale.getDefault().country.ifBlank { "ES" }
    private val deviceCountryName = java.util.Locale("", deviceCountryCode)
        .getDisplayCountry(java.util.Locale.forLanguageTag("es")).ifBlank { "España" }

    private val _userLocationCity = MutableStateFlow("")
    val userLocationCity: StateFlow<String> = _userLocationCity.asStateFlow()

    private val _userLocationCountry = MutableStateFlow(deviceCountryName)
    val userLocationCountry: StateFlow<String> = _userLocationCountry.asStateFlow()

    private val _userLocationCountryCode = MutableStateFlow(deviceCountryCode)
    val userLocationCountryCode: StateFlow<String> = _userLocationCountryCode.asStateFlow()

    private val _isManualLocation = MutableStateFlow(false)
    val isManualLocation: StateFlow<Boolean> = _isManualLocation.asStateFlow()

    private val _syncStatusMessage = MutableStateFlow<String?>(null)
    val syncStatusMessage: StateFlow<String?> = _syncStatusMessage.asStateFlow()

    private var localPlayer: ExoPlayer? = null
    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private val playbackGeneration = PlaybackRequestGeneration()
    private var playbackSelectionJob: Job? = null
    private var selectedMediaId: String? = null
    private var searchJob: Job? = null
    private var suggestionJob: Job? = null
    private var artworkFetchJob: Job? = null
    private var serviceTrackJob: Job? = null
    private var localStationNowPlayingJob: Job? = null
    private val localMusic = MusicMetadataState()
    private var localRawTitleReceived = false
    private var localLookupAllowed = true
    private var localImagesAllowed = true
    private var reconnectJob: Job? = null
    private var retryAttempt = 0

    private val normalizeCache = android.util.LruCache<String, String>(512)

    companion object {
        private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    }

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()
    private val stationListType = Types.newParameterizedType(List::class.java, RadioStation::class.java)
    private val stationListAdapter = moshi.adapter<List<RadioStation>>(stationListType)

    init {
        RadioAudioDspEngine.init(application)
        viewModelScope.launch {
            repository.checkAndPrepopulate()
        }
        viewModelScope.launch {
            repository.allStations.collect { local ->
                val current = _currentStation.value ?: return@collect
                val saved = StationIdentity.localMatch(current, local)
                _currentStation.value = current.copy(
                    isFavorite = saved?.isFavorite ?: false, isPinned = saved?.isPinned ?: false
                )
            }
        }
        initPlayer(application)
        viewModelScope.launch {
            advancedSettings.collect { settings ->
                if (!settings.enabled(SettingKey.RECONNECT)) {
                    reconnectJob?.cancel()
                    resumeAfterNetworkLoss = false
                }
                refreshLocalMetadataPolicy()
            }
        }
        viewModelScope.launch {
            networkStatus.collect { status ->
                refreshLocalMetadataPolicy()
                val online = status == ConnectivityObserver.Status.Available || status == ConnectivityObserver.Status.MobileData
                val player = localPlayer.takeIf { mediaController == null }
                if (online && resumeAfterNetworkLoss && advancedSettings.value.enabled(SettingKey.RECONNECT) &&
                    _currentStation.value != null && player != null && player.playWhenReady &&
                    player.currentMediaItem?.mediaId == selectedMediaId) {
                    resumeAfterNetworkLoss = false
                    retryAttempt = 0
                    player.prepare()
                    player.play()
                }
            }
        }
    }

    private fun initPlayer(application: Application) {
        try {
            val sessionToken = SessionToken(
                application,
                ComponentName(application, PlaybackService::class.java)
            )
            controllerFuture = MediaController.Builder(application, sessionToken).buildAsync()
            controllerFuture?.addListener({
                try {
                    stopLocalStationNowPlaying()
                    mediaController = controllerFuture?.get()
                    setupPlayerListener(mediaController)
                    serviceTrackJob?.cancel()
                    serviceTrackJob = viewModelScope.launch {
                        PlaybackTrackState.snapshots.collect { syncServiceTrack() }
                    }
                    syncServiceTrack()
                    if (pauseOnControllerReady && !appVisible) {
                        pauseOnControllerReady = false
                        pauseForBackground()
                    }
                    maybeResumeLastStation(mediaController)
                } catch (e: Exception) {
                    setupFallbackExoPlayer(application)
                }
            }, androidx.core.content.ContextCompat.getMainExecutor(application))
        } catch (e: Exception) {
            setupFallbackExoPlayer(application)
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun setupFallbackExoPlayer(application: Application) {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(4000, 30000, 2000, 4000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        val mediaSourceFactory = StreamFormatHelper.createMediaSourceFactory(application)
        val renderersFactory = StreamFormatHelper.createAudioOnlyRenderersFactory(application)
        localPlayer = ExoPlayer.Builder(application, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setHandleAudioBecomingNoisy(true)
            .build().also {
                StreamFormatHelper.applyAudioOnlyRadioMode(it)
                RadioAudioDspEngine.bindAudioSession(it.audioSessionId)
            }
        setupPlayerListener(localPlayer)
        maybeResumeLastStation(localPlayer)
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun setupPlayerListener(player: Player?) {
        if (player != null) _diagnostics.value = readDiagnostics(player)
        if (player == null) return
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                _diagnostics.value = readDiagnostics(player, _diagnostics.value.lastErrorCode)
            }

            override fun onTrackSelectionParametersChanged(parameters: androidx.media3.common.TrackSelectionParameters) {
                _diagnostics.value = readDiagnostics(player, _diagnostics.value.lastErrorCode)
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (selectedMediaId != null && player.currentMediaItem?.mediaId != selectedMediaId) return
                when (state) {
                    Player.STATE_BUFFERING -> _playbackStatus.value = PlaybackStatus.BUFFERING
                    Player.STATE_READY -> {
                        retryAttempt = 0
                        reconnectJob?.cancel()
                        _playbackStatus.value = if (player.isPlaying) PlaybackStatus.PLAYING else PlaybackStatus.PAUSED
                        bindAudioEffectsIfAvailable()
                    }
                    Player.STATE_ENDED -> {
                        resetLocalTrack()
                        _playbackStatus.value = PlaybackStatus.IDLE
                    }
                    Player.STATE_IDLE -> {
                        resetLocalTrack()
                        if (_playbackStatus.value != PlaybackStatus.ERROR) {
                            _playbackStatus.value = PlaybackStatus.IDLE
                        }
                    }
                }
                if (mediaController == null) refreshLocalStationNowPlaying()
                else syncServiceTrack()
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) {
                    if (mediaController == null) stopLocalStationNowPlaying()
                    reconnectJob?.cancel()
                    resumeAfterNetworkLoss = false
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (selectedMediaId != null && player.currentMediaItem?.mediaId != selectedMediaId) return
                if (isPlaying) {
                    retryAttempt = 0
                    _playbackStatus.value = PlaybackStatus.PLAYING
                    _errorMessage.value = null
                } else if (_playbackStatus.value != PlaybackStatus.ERROR) {
                    _playbackStatus.value = when (player.playbackState) {
                        Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
                        Player.STATE_IDLE, Player.STATE_ENDED -> PlaybackStatus.IDLE
                        else -> PlaybackStatus.PAUSED
                    }
                }
                if (mediaController == null) refreshLocalStationNowPlaying()
                else syncServiceTrack()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                _diagnostics.value = PlaybackDiagnostics()
                if (mediaItem == null) {
                    resetLocalTrack()
                    return
                }
                if (mediaController == null) selectAudioTrack(player, null)
                _diagnostics.value = readDiagnostics(player)
                if (playbackSelectionJob?.isActive == true && mediaItem.mediaId != selectedMediaId) return
                if (mediaItem.mediaId == selectedMediaId && _currentStation.value != null) {
                    if (mediaController == null) refreshLocalStationNowPlaying()
                    else syncServiceTrack()
                    return
                }
                val extras = mediaItem.mediaMetadata.extras
                val matched = PlaybackRequestPolicy.catalogStation(mediaItem.mediaId, stations.value)
                val originalUrl = extras?.getString("station_original_url")
                    ?: extras?.getString("station_url") ?: mediaItem.localConfiguration?.uri?.toString().orEmpty()
                val station = matched ?: originalUrl.takeIf { it.isNotBlank() }?.let { url ->
                    RadioStation(
                        id = extras?.getInt("station_original_id") ?: mediaItem.mediaId.toIntOrNull() ?: 0,
                        name = extras?.getString("station_name") ?: mediaItem.mediaMetadata.station?.toString()
                            ?: mediaItem.mediaMetadata.title?.toString()
                            ?: AppLanguagePreferences.localizedContext(getApplication<Application>()).appString(R.string.ui_radio_en_vivo),
                        url = url,
                        genre = extras?.getString("station_genre") ?: mediaItem.mediaMetadata.subtitle?.toString().orEmpty(),
                        country = extras?.getString("station_country").orEmpty(),
                        region = extras?.getString("station_region").orEmpty(),
                        faviconUrl = extras?.getString("station_favicon") ?: mediaItem.mediaMetadata.artworkUri?.toString().orEmpty(),
                        province = extras?.getString("station_province").orEmpty(),
                        district = extras?.getString("station_district").orEmpty(),
                        source = extras?.getString("station_source"),
                        sourceId = extras?.getString("station_source_id")
                    )
                }
                if (station != null) {
                    selectedMediaId = mediaItem.mediaId
                    resetLocalTrack()
                    _currentStation.value = station
                    onPlaybackStateChanged(player.playbackState)
                    syncServiceTrack()
                }
            }

            override fun onMetadata(metadata: androidx.media3.common.Metadata) {
                if (mediaController != null || (selectedMediaId != null && player.currentMediaItem?.mediaId != selectedMediaId)) return
                val builder = MediaMetadata.Builder()
                for (i in 0 until metadata.length()) {
                    metadata.get(i).populateMediaMetadata(builder)
                }
                val populated = builder.build()
                if (populated.title != null) localRawTitleReceived = true
                handleIncomingStreamMetadata(
                    rawTitle = populated.title?.toString(),
                    rawArtist = populated.artist?.toString(),
                    rawAlbum = populated.albumTitle?.toString(),
                    rawArtworkUri = populated.artworkUri?.toString()
                )
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                if (mediaController != null) {
                    // The service's replayable snapshot, not callback delivery/order, is authoritative.
                    syncServiceTrack()
                    return
                }
                if (selectedMediaId != null && player.currentMediaItem?.mediaId != selectedMediaId) return
                if (localRawTitleReceived) {
                    val station = _currentStation.value ?: return
                    val event = MusicMetadata.parse(mediaMetadata.title?.toString(),
                        mediaMetadata.artist?.toString(), mediaMetadata.albumTitle?.toString(), null,
                        station.name, station.genre, station.faviconUrl)
                    if (localMusic.acceptSupplementalMetadata(event)) {
                        artworkFetchJob?.cancel()
                        publishLocalTrack()
                        fetchTrackMetadataFromItunes()
                    }
                    return
                }
                handleIncomingStreamMetadata(
                    rawTitle = mediaMetadata.title?.toString(),
                    rawArtist = mediaMetadata.artist?.toString(),
                    rawAlbum = mediaMetadata.albumTitle?.toString(),
                    rawArtworkUri = mediaMetadata.artworkUri?.toString()
                )
            }

            override fun onPlayerError(error: PlaybackException) {
                if (selectedMediaId != null && player.currentMediaItem?.mediaId != selectedMediaId) return
                if (mediaController == null) stopLocalStationNowPlaying()
                _diagnostics.value = readDiagnostics(player, error.errorCodeName)
                val station = _currentStation.value
                val currentNet = networkStatus.value
                val hasNetwork = currentNet == ConnectivityObserver.Status.Available ||
                    currentNet == ConnectivityObserver.Status.MobileData
                val reconnect = mediaController == null && advancedSettings.value.enabled(SettingKey.RECONNECT)
                resumeAfterNetworkLoss = reconnect && station != null && !hasNetwork && player.playWhenReady
                if (reconnect && station != null && hasNetwork && retryAttempt < 3 && player.playWhenReady) {
                    retryAttempt++
                    val delayMs = retryAttempt * 2500L
                    _playbackStatus.value = PlaybackStatus.BUFFERING
                    _errorMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.reconnect, retryAttempt)
                    reconnectJob?.cancel()
                    val failedItem = player.currentMediaItem
                    reconnectJob = viewModelScope.launch {
                        delay(delayMs)
                        val activePlayer = getActivePlayer()
                        if (advancedSettings.value.enabled(SettingKey.RECONNECT) && activePlayer?.playWhenReady == true &&
                            activePlayer.currentMediaItem == failedItem) {
                            if (!networkDetails.value.online) { resumeAfterNetworkLoss = true; return@launch }
                            activePlayer.prepare()
                            activePlayer.play()
                        }
                    }
                } else {
                    _playbackStatus.value = PlaybackStatus.ERROR
                    _errorMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.play_error, error.errorCodeName)
                }
            }
        }
        player.addListener(listener)
        // A newly connected controller may already be playing, with no new transition event.
        player.currentMediaItem?.let { listener.onMediaItemTransition(it, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) }
        listener.onPlaybackStateChanged(player.playbackState)
    }

    private fun syncServiceTrack() {
        val controller = mediaController ?: return
        val snapshot = PlaybackTrackState.matching(PlaybackTrackState.snapshots.value,
            selectedMediaId, controller.currentMediaItem?.mediaId,
            controller.playbackState != Player.STATE_IDLE && controller.playbackState != Player.STATE_ENDED)
            ?: return
        val track = snapshot.track
        _currentTrackTitle.value = track?.title
        _currentTrackArtist.value = track?.artist
        _currentTrackAlbum.value = track?.album
        _currentTrackArtworkUrl.value = track?.artwork?.takeIf {
            advancedSettings.value.allowImages(getApplication<Application>())
        }
    }

    private fun resetLocalTrack() {
        artworkFetchJob?.cancel()
        localStationNowPlayingJob?.cancel()
        localStationNowPlayingJob = null
        localMusic.reset()
        localRawTitleReceived = false
        publishLocalTrack()
    }

    private fun publishLocalTrack() {
        val track = localMusic.visible
        _currentTrackTitle.value = track?.title
        _currentTrackArtist.value = track?.artist
        _currentTrackAlbum.value = track?.album
        _currentTrackArtworkUrl.value = track?.artwork?.takeIf { localImagesAllowed }
    }

    private fun refreshLocalMetadataPolicy() {
        if (mediaController != null) return
        val context = getApplication<Application>()
        val lookup = advancedSettings.value.allowExternalLookup(context)
        val images = advancedSettings.value.allowImages(context)
        if (lookup == localLookupAllowed && images == localImagesAllowed) return
        localLookupAllowed = lookup
        localImagesAllowed = images
        artworkFetchJob?.cancel()
        stopLocalStationNowPlaying()
        localMusic.discardEnrichment()
        publishLocalTrack()
        if (lookup) fetchTrackMetadataFromItunes()
        refreshLocalStationNowPlaying()
    }

    private fun handleIncomingStreamMetadata(rawTitle: String?, rawArtist: String?, rawAlbum: String?, rawArtworkUri: String?) {
        if (getActivePlayer()?.playbackState == Player.STATE_IDLE) return
        val station = _currentStation.value ?: return
        val safeArtwork = rawArtworkUri?.takeIf { LogoImageLoader.buildCandidateUrls(it).isNotEmpty() }
        val event = MusicMetadata.parse(rawTitle, rawArtist, rawAlbum, safeArtwork,
            station.name, station.genre, station.faviconUrl)
        if (!localMusic.accept(event)) return
        artworkFetchJob?.cancel()
        refreshLocalStationNowPlaying()
        publishLocalTrack()
        fetchTrackMetadataFromItunes()
    }

    private fun stopLocalStationNowPlaying() {
        localStationNowPlayingJob?.cancel()
        localStationNowPlayingJob = null
        if (localMusic.applyStationSnapshot(localMusic.generation, null, false) && mediaController == null) {
            publishLocalTrack()
        }
    }

    private fun refreshLocalStationNowPlaying() {
        val context = getApplication<Application>()
        val station = _currentStation.value
        val player = localPlayer
        val mediaId = selectedMediaId
        if (mediaController != null || station == null || player?.isPlaying != true ||
            !player.playWhenReady || mediaId == null || player.currentMediaItem?.mediaId != mediaId ||
            !localLookupAllowed || !advancedSettings.value.allowExternalLookup(context) ||
            localMusic.original != null) {
            stopLocalStationNowPlaying()
            return
        }
        val identity = StationLogoIdentity(station.name, station.url, station.source, station.sourceId)
        if (studio.latanvillegas.openradio.data.StationNowPlayingPolicy.endpoint(identity) == null) {
            stopLocalStationNowPlaying()
            return
        }
        if (localStationNowPlayingJob?.isActive == true) return
        val generation = localMusic.generation
        val allowArtwork = localImagesAllowed
        fun current(): Boolean = mediaController == null && localPlayer === player &&
            player.isPlaying && player.playWhenReady && selectedMediaId == mediaId &&
            player.currentMediaItem?.mediaId == mediaId && localMusic.generation == generation &&
            localMusic.original == null && localLookupAllowed &&
            advancedSettings.value.allowExternalLookup(context)
        localStationNowPlayingJob = viewModelScope.launch {
            StationNowPlaying.followWithoutStreamTitle(identity, allowArtwork,
                permitted = { current() && advancedPreferences.settings.first().allowExternalLookup(context) },
                publish = { track ->
                    if (current() && localMusic.applyStationSnapshot(generation, track,
                            advancedSettings.value.allowImages(context))) publishLocalTrack()
                })
        }
    }

    private fun fetchTrackMetadataFromItunes() {
        artworkFetchJob?.cancel()
        val track = localMusic.original ?: return
        if (!localLookupAllowed ||
            (track.artist != null && track.album != null && (track.artwork != null || !localImagesAllowed))) return
        val station = _currentStation.value ?: return
        val identity = StationLogoIdentity(station.name, station.url, station.source, station.sourceId)
        val allowArtwork = localImagesAllowed
        val expected = localMusic.generation
        val mediaId = selectedMediaId
        artworkFetchJob = viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                if (!advancedPreferences.settings.first().allowExternalLookup(context)) return@launch
                val resolved = withContext(Dispatchers.IO) {
                    StationNowPlaying.enrich(identity, track, allowArtwork) {
                        advancedPreferences.settings.first().allowExternalLookup(context)
                    }
                }
                if (mediaController != null || selectedMediaId != mediaId || localMusic.generation != expected ||
                    !advancedPreferences.settings.first().allowExternalLookup(context)) return@launch
                if (localMusic.applyResolved(expected, resolved, advancedSettings.value.allowImages(context))) publishLocalTrack()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* Keep original stream information. */ }
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun bindAudioEffectsIfAvailable() {
        val sessionId = localPlayer?.audioSessionId ?: return
        if (sessionId > 0) {
            RadioAudioDspEngine.bindAudioSession(sessionId)
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        RadioAudioDspEngine.setEnabled(enabled)
    }

    fun selectEqualizerPreset(presetName: String) {
        RadioAudioDspEngine.selectPreset(presetName)
    }

    fun setEqualizerBandGain(bandIndex: Int, gainDb: Float) {
        RadioAudioDspEngine.setBandGainDb(bandIndex, gainDb)
    }

    fun setBassBoost(strength: Float) {
        RadioAudioDspEngine.setBassBoost(strength)
    }

    fun setLoudnessBoost(strength: Float) {
        RadioAudioDspEngine.setLoudnessBoost(strength)
    }

    private fun getActivePlayer(): Player? = mediaController ?: localPlayer

    private fun cancelPlaybackSelection() {
        playbackGeneration.next()
        playbackSelectionJob?.cancel()
        playbackSelectionJob = null
    }

    /** The Activity is the foreground boundary; navigation inside it is not a departure. */
    fun setAppVisible(visible: Boolean) {
        appVisible = visible
        visibilityJob?.cancel()
        if (visible) {
            pauseOnControllerReady = false
            syncServiceTrack()
            return
        }
        visibilityJob = viewModelScope.launch {
            val settings = advancedPreferences.settings.first()
            if (!appVisible && !settings.enabled(SettingKey.BACKGROUND_PLAYBACK)) {
                pauseForBackground()
                pauseOnControllerReady = getActivePlayer() == null
            }
        }
    }

    private fun pauseForBackground() {
        val player = getActivePlayer()
        val pending = playbackSelectionJob?.isActive == true
        val active = player?.playWhenReady == true || player?.isPlaying == true
        userRequestedPlayback = true
        cancelPlaybackSelection()
        reconnectJob?.cancel()
        resumeAfterNetworkLoss = false
        player?.pause()
        if ((active || pending) && _currentStation.value != null) {
            _playbackStatus.value = PlaybackStatus.PAUSED
        }
    }

    fun playStation(station: RadioStation) {
        cancelPlaybackSelection()
        val request = playbackGeneration.next()
        userRequestedPlayback = true
        resumeAfterNetworkLoss = false
        reconnectJob?.cancel()
        artworkFetchJob?.cancel()
        retryAttempt = 0
        // Do not keep playing an old station while the new selection is resolving.
        getActivePlayer()?.pause()
        selectedMediaId = PlaybackRequestPolicy.mediaId(station, stations.value)
        val mediaId = checkNotNull(selectedMediaId)
        val saved = StationIdentity.localMatch(station, stations.value)
        _currentStation.value = station.copy(isFavorite = saved?.isFavorite ?: false, isPinned = saved?.isPinned ?: false)
        _errorMessage.value = null
        _playbackStatus.value = PlaybackStatus.BUFFERING
        resetLocalTrack()

        playbackSelectionJob = viewModelScope.launch {
            try {
                val normalized = StreamFormatHelper.normalizeStreamUrl(station.url)
                require(PlaybackRequestPolicy.validStreamUrl(normalized)) { "INVALID_STREAM_URL" }
                val playableUrl = StreamFormatHelper.resolvePlayableStreamUrl(normalized)
                require(PlaybackRequestPolicy.validStreamUrl(playableUrl)) { "INVALID_STREAM_URL" }
                if (!playbackGeneration.isCurrent(request)) return@launch
                val player = getActivePlayer() ?: controllerFuture?.let { pending ->
                    try {
                        Futures.nonCancellationPropagating(pending).await()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        getActivePlayer()
                    }
                } ?: error("PLAYER_UNAVAILABLE")
                if (!playbackGeneration.isCurrent(request)) return@launch
                if (!appVisible && !advancedPreferences.settings.first().enabled(SettingKey.BACKGROUND_PLAYBACK)) {
                    if (playbackGeneration.isCurrent(request)) pauseForBackground()
                    return@launch
                }
                if (!playbackGeneration.isCurrent(request)) return@launch
                val extras = Bundle().apply {
                    putString("station_name", station.name)
                    putString("station_genre", station.genre)
                    putString("station_url", playableUrl)
                    putString("station_original_url", station.url)
                    putInt("station_original_id", station.id)
                    putString("station_country", station.country)
                    putString("station_region", station.region)
                    putString("station_province", station.province)
                    putString("station_district", station.district)
                    putString("station_source", station.source)
                    putString("station_source_id", station.sourceId)
                    putString("station_favicon", station.faviconUrl)
                }
                val metadata = MediaMetadata.Builder()
                    .setStation(station.name)
                    .setSubtitle(station.genre)
                    .setGenre(station.genre)
                    .setArtworkUri(if (advancedSettings.value.allowImages(getApplication<Application>()))
                        LogoImageLoader.buildCandidateUrls(station.faviconUrl).firstOrNull()
                            ?.takeIf { it.startsWith("https://", ignoreCase = true) }?.let(Uri::parse) else null)
                    .setExtras(extras)
                    .build()
                val mediaItem = StreamFormatHelper.buildMediaItem(mediaId, playableUrl, metadata)
                StreamFormatHelper.applyAudioOnlyRadioMode(player)
                player.setMediaItem(mediaItem)
                player.prepare()
                player.play()
                // History persistence must not turn successful playback into a stream error.
                viewModelScope.launch {
                    if (advancedPreferences.settings.first().enabled(SettingKey.HISTORY)) {
                        // Repository resolves the local ID by origin; remote history retains its snapshot.
                        repository.insertHistory(station)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (playbackGeneration.isCurrent(request)) {
                    _playbackStatus.value = PlaybackStatus.ERROR
                    val reason = when (error.message) {
                        "PLAYER_UNAVAILABLE", "INVALID_STREAM_URL" -> error.message.orEmpty()
                        else -> "STREAM_RESOLUTION_FAILED"
                    }
                    _errorMessage.value = AppLanguagePreferences.localizedContext(getApplication<Application>())
                        .appString(R.string.play_error, reason)
                }
            }
        }
    }

    fun togglePlayPause() {
        val player = getActivePlayer()
        if (playbackSelectionJob?.isActive == true ||
            (player?.playWhenReady == true && (player.isPlaying || player.playbackState == Player.STATE_BUFFERING || resumeAfterNetworkLoss))) {
            cancelPlaybackSelection()
            resumeAfterNetworkLoss = false
            reconnectJob?.cancel()
            player?.pause()
            _playbackStatus.value = PlaybackStatus.PAUSED
            return
        }
        val station = _currentStation.value
        if (station != null) {
            if (player == null || player.currentMediaItem?.mediaId != selectedMediaId) {
                playStation(station)
            } else {
                if (player.playbackState == Player.STATE_IDLE) player.prepare()
                player.play()
            }
        } else {
            filteredStations.value.firstOrNull()?.let(::playStation)
        }
    }

    fun stopPlayback() {
        cancelPlaybackSelection()
        userRequestedPlayback = true
        resumeAfterNetworkLoss = false
        reconnectJob?.cancel()
        artworkFetchJob?.cancel()
        getActivePlayer()?.let { it.pause(); it.stop() }
        _playbackStatus.value = PlaybackStatus.IDLE
        resetLocalTrack()
    }

    fun playNextStation() {
        val list = filteredStations.value
        if (list.isEmpty()) return
        val current = _currentStation.value
        val currentIndex = list.indexOfFirst { StationIdentity.same(it, current) }
        val nextIndex = if (currentIndex in 0 until list.size - 1) currentIndex + 1 else 0
        playStation(list[nextIndex])
    }

    fun playPreviousStation() {
        val list = filteredStations.value
        if (list.isEmpty()) return
        val current = _currentStation.value
        val currentIndex = list.indexOfFirst { StationIdentity.same(it, current) }
        val prevIndex = if (currentIndex > 0) currentIndex - 1 else list.size - 1
        playStation(list[prevIndex])
    }

    fun playRandomStation() {
        val list = filteredStations.value
        if (list.isNotEmpty()) {
            playStation(list.random())
        }
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        _volume.value = clamped
        getActivePlayer()?.volume = clamped
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        sendSleepTimerToService(minutes)
        if (minutes <= 0) {
            _sleepSecondsLeft.value = null
            return
        }
        var seconds = minutes * 60
        _sleepSecondsLeft.value = seconds
        sleepTimerJob = viewModelScope.launch {
            while (seconds > 0) {
                delay(1000)
                seconds--
                _sleepSecondsLeft.value = seconds
            }
            stopPlayback()
            _sleepSecondsLeft.value = null
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sendSleepTimerToService(0)
        _sleepSecondsLeft.value = null
    }

    private fun sendSleepTimerToService(minutes: Int) {
        try {
            val args = Bundle().apply {
                putInt(PlaybackService.ARG_SLEEP_MINUTES, minutes)
            }
            mediaController?.sendCustomCommand(
                SessionCommand(PlaybackService.CUSTOM_COMMAND_SLEEP_TIMER, Bundle.EMPTY),
                args
            )
        } catch (_: Exception) {}
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query.take(200)
        generateHomeSuggestions(_searchQuery.value)
    }

    fun updateGenreFilter(genre: String) {
        setHomeFilters(_homeFilters.value.copy(genre = genre.takeUnless { it == "Todas" }.orEmpty()))
    }

    fun addCustomStation(
        name: String,
        url: String,
        faviconUrl: String,
        genre: String,
        country: String,
        region: String,
        province: String,
        district: String
    ) {
        viewModelScope.launch {
            val station = RadioStation(
                id = 0,
                name = name,
                url = url,
                faviconUrl = faviconUrl,
                genre = genre.ifBlank { "Personalizada" },
                country = country,
                region = region,
                province = province,
                district = district,
                isCustom = true,
                isFavorite = true
            )
            repository.insert(station)
        }
    }

    fun toggleFavorite(station: RadioStation) {
        viewModelScope.launch {
            repository.saveFavorite(station)
        }
    }

    fun togglePinned(station: RadioStation) {
        viewModelScope.launch {
            repository.findLocal(station)?.let { repository.togglePinned(it.id) }
        }
    }

    fun deleteStation(station: RadioStation) {
        viewModelScope.launch {
            repository.findLocal(station)?.takeIf { it.isCustom }?.let { repository.delete(it) }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    internal fun ensureDiscoverLoaded() {
        if (!_discover.value.initialized) startDiscover(_discover.value.criteria, automatic = true)
    }

    private fun startDiscover(criteria: DiscoverCriteria, debounce: Boolean = false, automatic: Boolean = false) {
        searchJob?.cancel()
        locationJob?.cancel()
        val generation = ++discoverGeneration
        val known = stations.value + knownSearchCatalog
        val (effective, choices) = StationSearch.effective(criteria, known)
        val unsupported = StationSearch.unsupported(effective)
        val conflict = StationSearch.locationConflict(criteria, known)
        val context = getApplication<Application>()
        _discover.value = DiscoverResult(criteria = criteria, effectiveCriteria = effective, locations = choices, unsupported = unsupported,
            loading = choices.size <= 1 && !conflict, locationConflict = conflict, initialized = true)
        if (choices.size > 1 || conflict) return
        searchJob = viewModelScope.launch {
            try {
                if (debounce) delay(350)
                if (criteria.provider != "Curadas") {
                    val cached = try { DiscoverCacheManager.readPage(context, effective) }
                        catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) { null }
                    if (!StationSearch.isCurrentGeneration(generation, discoverGeneration)) return@launch
                    if (cached != null) {
                        _discover.value = _discover.value.copy(
                            hits = StationSearch.rank(StationSearch.append(emptyList(), cached.hits), effective.query),
                            alternatives = StationSearch.append(emptyList(), cached.alternatives),
                            cached = true
                        )
                    }
                }
                if (automatic && criteria.provider != "Curadas" &&
                    advancedPreferences.settings.first().enabled(SettingKey.DATA_SAVER) &&
                    !networkDetails.value.unmetered) {
                    if (StationSearch.isCurrentGeneration(generation, discoverGeneration)) {
                        _discover.value = _discover.value.copy(failure = if (networkDetails.value.online)
                            DiscoverFailure.DATA_SAVER else DiscoverFailure.OFFLINE)
                    }
                    return@launch
                }
                val page = withContext(Dispatchers.IO) { DiscoverSearchSource.fetch(effective, 0) }
                val corrections = if (page.hits.isEmpty() && criteria.query.isNotBlank()) withContext(Dispatchers.Default) {
                    StationSearch.corrections(criteria.query, known, criteria.filters)
                } else emptyList()
                if (!StationSearch.isCurrentGeneration(generation, discoverGeneration)) return@launch
                _discover.value = StationSearch.mergePage(_discover.value, page, appendPage = false)
                    .copy(corrections = corrections)
                if (criteria.provider != "Curadas") {
                    try { DiscoverCacheManager.writePage(context, effective, page) }
                    catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: Exception) { /* A cache failure cannot change a successful response. */ }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (StationSearch.isCurrentGeneration(generation, discoverGeneration)) {
                    _discover.value = _discover.value.copy(failure =
                        if (!networkDetails.value.online) DiscoverFailure.OFFLINE else DiscoverFailure.SOURCE)
                }
            } finally {
                _discover.value = StationSearch.updateIfCurrent(_discover.value, generation, discoverGeneration) {
                    it.copy(loading = false)
                }
            }
        }
    }

    fun setRadioProvider(provider: String) {
        if (provider in availableProviders) startDiscover(_discover.value.criteria.copy(provider = provider))
    }
    fun loadOnlineStationsForCurrentProvider() = startDiscover(_discover.value.criteria)
    fun searchRadioBrowser(query: String) = startDiscover(_discover.value.criteria.copy(query = query.take(200)), debounce = true)
    fun loadRadioBrowserTopVoted() = startDiscover(_discover.value.criteria.copy(provider = "RadioBrowser", mode = DiscoverMode.VOTED))
    fun loadRadioBrowserTopClicked() = startDiscover(_discover.value.criteria.copy(provider = "RadioBrowser", mode = DiscoverMode.TRENDING))
    fun fetchRadioBrowserByTag(tag: String) = setDiscoverFilters(_discover.value.criteria.filters.copy(genre = tag))
    fun fetchRadioBrowserByCountry(country: String) = setDiscoverFilters(_discover.value.criteria.filters.copy(country = country, region = "", city = ""))
    fun fetchRadioBrowserByState(state: String) = setDiscoverFilters(_discover.value.criteria.filters.copy(region = state, city = ""))
    fun fetchRadioBrowserByLanguage(language: String) = setDiscoverFilters(_discover.value.criteria.filters.copy(language = language))
    internal fun setDiscoverFilters(filters: StationFilters) = startDiscover(_discover.value.criteria.copy(filters = filters))
    internal fun chooseDiscoverLocation(location: StationFilters) = startDiscover(_discover.value.criteria.let {
        it.copy(query = "", filters = StationSearch.mergeLocation(it.filters, location))
    })
    internal fun chooseHomeLocation(location: StationFilters) {
        setHomeFilters(StationSearch.mergeLocation(_homeFilters.value, location))
        updateSearchQuery("")
    }
    internal fun discoverFromHome() = startDiscover(_discover.value.criteria.copy(query = _searchQuery.value, filters = _homeFilters.value))
    fun fetchRadioBrowserByDeviceLocation() = fetchRadioBrowserByCountry(_userLocationCountry.value)
    fun fetchRadioBrowserByIpLocation(forceRefresh: Boolean = false) = detectAutoIpLocation(triggerFetch = true)

    fun setUserManualLocation(countryName: String, countryCode: String, stateName: String, cityName: String) {
        _userLocationCountry.value = countryName
        _userLocationCountryCode.value = countryCode
        _userLocationCity.value = cityName
        _isManualLocation.value = true
        setDiscoverFilters(_discover.value.criteria.filters.copy(country = countryName, region = stateName, city = cityName))
    }

    fun resetToAutoIpLocation() {
        _isManualLocation.value = false
        detectAutoIpLocation(triggerFetch = true)
    }

    private fun detectAutoIpLocation(triggerFetch: Boolean) {
        locationJob?.cancel()
        _discover.value = _discover.value.copy(locationFailed = false)
        val generation = discoverGeneration
        locationJob = viewModelScope.launch {
            val geo = try {
                withContext(Dispatchers.IO) {
                    val primary = try { MultiSourceRadioClients.ipApiCoService.getGeoLocation() }
                    catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: Exception) { null }
                    primary?.takeIf { it.resolvedCountry().isNotBlank() }
                        ?: MultiSourceRadioClients.ipWhoIsService.getGeoLocation()
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { null }
            if (!StationSearch.isCurrentGeneration(generation, discoverGeneration) || _isManualLocation.value) return@launch
            val country = geo?.resolvedCountry().orEmpty()
            if (country.isBlank()) {
                _discover.value = _discover.value.copy(locationFailed = true)
                return@launch
            }
            _discover.value = _discover.value.copy(locationFailed = false)
            _userLocationCountry.value = country
            geo?.resolvedCountryCode()?.takeIf { it.isNotBlank() }?.let { _userLocationCountryCode.value = it }
            _userLocationCity.value = geo?.resolvedCity().orEmpty()
            if (triggerFetch) {
                // An IP-derived locality is a search choice, not a proof of coverage.
                locationJob = null
                // IP geolocation is approximate. Search by country until a city is explicitly selected.
                setDiscoverFilters(_discover.value.criteria.filters.copy(country = country, region = "", city = ""))
            }
        }
    }

    fun loadMoreStations() = loadMoreDiscoverChunk()
    fun loadMoreDiscoverChunk() {
        val current = _discover.value
        if (current.loading || current.cached || current.locations.size > 1 || current.locationConflict) return
        if (current.failure == null && current.visibleCount < current.hits.size) {
            _discover.value = current.copy(visibleCount = current.visibleCount + StationSearch.PAGE_SIZE)
            return
        }
        if (!current.hasMore) return
        val effective = current.effectiveCriteria
        val generation = discoverGeneration
        _discover.value = current.copy(loading = true, failure = null)
        searchJob = viewModelScope.launch {
            try {
                val page = withContext(Dispatchers.IO) { DiscoverSearchSource.fetch(effective, current.offset) }
                if (!StationSearch.isCurrentGeneration(generation, discoverGeneration)) return@launch
                _discover.value = StationSearch.mergePage(_discover.value, page, appendPage = true)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                if (StationSearch.isCurrentGeneration(generation, discoverGeneration)) _discover.value = _discover.value.copy(failure =
                    if (!networkDetails.value.online) DiscoverFailure.OFFLINE else DiscoverFailure.SOURCE)
            } finally {
                _discover.value = StationSearch.updateIfCurrent(_discover.value, generation, discoverGeneration) {
                    it.copy(loading = false)
                }
            }
        }
    }
    fun resetDiscoverChunk() { _discover.value = _discover.value.copy(visibleCount = StationSearch.PAGE_SIZE) }

    fun toggleSaveRadioBrowserStation(station: RadioStation) = saveRadioBrowserStation(station)

    fun saveRadioBrowserStation(station: RadioStation, refresh: Boolean = true) {
        viewModelScope.launch {
            repository.saveToLibrary(station, refresh)
        }
    }

    // Export / Import for SyncTab
    fun exportFavoritesToJsonUri(context: Context, uri: Uri?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val favs = stations.value.filter { it.isFavorite }
                val json = stationListAdapter.toJson(favs)
                if (uri == null) {
                    shareStationExport(context, SharedStationExport.Format.JSON, json)
                } else {
                    requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use {
                        it.write(json.toByteArray(Charsets.UTF_8))
                    }
                    _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.export_success, favs.size)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.export_error, e.localizedMessage.orEmpty())
            }
        }
    }

    fun importFavoritesFromJsonUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = requireNotNull(context.contentResolver.openInputStream(uri)).use(StationTransfer::readText)
                if (!json.isNullOrBlank()) {
                    val imported = StationTransfer.decode(json, stationListAdapter)
                    val addedCount = StationTransfer.importFavorites(repository, imported)
                    _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.import_success, addedCount)
                } else {
                    _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.empty_file)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.invalid_file)
            }
        }
    }

    fun exportPlaylistToM3uUri(context: Context, uri: Uri?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val favs = stations.value.filter { it.isFavorite }.ifEmpty { stations.value }
                val (playlist, count) = StationTransfer.playlist(favs)
                if (uri == null) {
                    shareStationExport(context, SharedStationExport.Format.M3U, playlist)
                } else {
                    requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use {
                        it.write(playlist.toByteArray(Charsets.UTF_8))
                    }
                    _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.m3u_success, count)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.m3u_error, e.localizedMessage.orEmpty())
            }
        }
    }

    // Sharing is explicit and never reports a completed save before the user selects a destination.
    private suspend fun shareStationExport(context: Context, format: SharedStationExport.Format, text: String) {
        val chooser = SharedStationExport.prepare(context.applicationContext, format, text)
        withContext(Dispatchers.Main) {
            context.startActivity(chooser)
            _syncStatusMessage.value = null
        }
    }

    fun reportSyncImportUnavailable() {
        _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<Application>())
            .appString(R.string.settings_operation_error)
    }

    fun clearSyncStatusMessage() {
        _syncStatusMessage.value = null
    }

    private fun generateHomeSuggestions(query: String) {
        suggestionJob?.cancel()
        _homeSuggestions.value = emptyList()
        if (query.isBlank()) {
            return
        }
        val filters = _homeFilters.value
        val catalog = stations.value
        suggestionJob = viewModelScope.launch {
            val suggestions = withContext(Dispatchers.Default) {
            val q = normalize(query.trim())
            val list = StationSearch.localResults(catalog, "", filters)
            val suggestions = mutableListOf<SearchSuggestion>()

            list.filter { normalize(it.name).contains(q, ignoreCase = true) }
                .take(3)
                .forEach {
                    val locInfo = listOf(it.province, it.region, it.country).filter { p -> p.isNotBlank() }.distinct().joinToString(", ")
                    val sub = if (locInfo.isNotBlank()) "${it.genre} • $locInfo" else it.genre
                    suggestions.add(SearchSuggestion(it.name, sub, it.name, SuggestionType.STATION, station = it))
                }

            StationSearch.locationChoices(query, list).take(4).forEach { location ->
                val label = listOf(location.city, location.region, location.country).filter { it.isNotBlank() }.joinToString(", ")
                suggestions.add(SearchSuggestion(label, AppLanguagePreferences.localizedContext(getApplication<Application>()).appString(R.string.province_locality), label, SuggestionType.LOCATION))
            }

            list.map { it.genre }
                .distinct()
                .filter { normalize(it).contains(q, ignoreCase = true) }
                .take(2)
                .forEach {
                    suggestions.add(SearchSuggestion(it, AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.music_genre), it, SuggestionType.GENRE))
                }

            StationSearch.corrections(query, list, filters).forEach { correction ->
                suggestions.add(SearchSuggestion(correction,
                    AppLanguagePreferences.localizedContext(getApplication<Application>()).appString(R.string.station_search_did_you_mean, correction),
                    correction, SuggestionType.KEYWORD))
            }
            suggestions
            }
            if (_searchQuery.value == query && _homeFilters.value == filters) _homeSuggestions.value = suggestions
        }
    }

    fun normalize(str: String): String {
        if (str.isEmpty()) return ""
        normalizeCache.get(str)?.let { return it }
        val normalized = Normalizer.normalize(str, Normalizer.Form.NFD)
            .replace(DIACRITICS_REGEX, "")
            .lowercase(Locale.getDefault())
        normalizeCache.put(str, normalized)
        return normalized
    }

    override fun onCleared() {
        visibilityJob?.cancel()
        cancelPlaybackSelection()
        localPlayer?.release()
        localPlayer = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        sleepTimerJob?.cancel()
        reconnectJob?.cancel()
        searchJob?.cancel()
        locationJob?.cancel()
        suggestionJob?.cancel()
        artworkFetchJob?.cancel()
        localStationNowPlayingJob?.cancel()
        serviceTrackJob?.cancel()
        super.onCleared()
    }
}

class RadioViewModelFactory(
    private val application: Application,
    private val repository: RadioRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return RadioViewModel(application, repository) as T
    }
}
