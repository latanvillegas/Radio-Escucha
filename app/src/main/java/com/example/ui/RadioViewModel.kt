package com.example.ui

import com.example.data.appString

import com.example.util.ConnectionSnapshot

import com.example.data.AdvancedPreferences
import com.example.data.AdvancedSettings
import com.example.data.SettingKey
import com.example.data.allowExternalLookup
import com.example.data.allowImages
import androidx.media3.common.Tracks

import com.example.data.AppLanguagePreferences

import com.example.R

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
import com.example.data.DiscoverCacheManager
import com.example.data.MultiSourceRadioClients
import com.example.data.PlaybackHistory
import com.example.data.RadioBrowserApiClient
import com.example.data.RadioRepository
import com.example.data.RadioStation
import com.example.service.PlaybackService
import com.example.util.ConnectivityObserver
import com.example.util.NetworkConnectivityObserver
import com.example.util.RadioAudioDspEngine
import com.example.util.StreamFormatHelper
import com.example.util.PlaybackRequestGeneration
import com.example.util.PlaybackRequestPolicy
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
        val type: SuggestionType
    )

    private val advancedPreferences = AdvancedPreferences(application)
    val advancedSettings = advancedPreferences.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AdvancedSettings())
    private val _diagnostics = MutableStateFlow(PlaybackDiagnostics())
    val diagnostics = _diagnostics.asStateFlow()
    private var resumeAfterNetworkLoss = false
    private var startupChecked = false
    private var userRequestedPlayback = false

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
            if (!settings.enabled(SettingKey.STARTUP) || userRequestedPlayback ||
                player.currentMediaItem != null || _currentStation.value != null) return@launch
            val last = repository.recentHistory.first().firstOrNull() ?: return@launch
            val station = repository.getStationById(last.stationId)?.takeIf { it.name == last.stationName } ?: return@launch
            if (!userRequestedPlayback && player.currentMediaItem == null && _currentStation.value == null) playStation(station)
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

    val filteredStations: StateFlow<List<RadioStation>> = combine(
        stations,
        _searchQuery,
        _selectedGenre
    ) { stationList, query, genre ->
        var list = stationList
        if (genre != "Todas" && genre.isNotBlank()) {
            list = list.filter { it.genre.contains(genre, ignoreCase = true) }
        }
        if (query.isNotBlank()) {
            val q = normalize(query.trim())
            list = list.filter {
                normalize(it.name).contains(q, ignoreCase = true) ||
                        normalize(it.genre).contains(q, ignoreCase = true) ||
                        normalize(it.country).contains(q, ignoreCase = true) ||
                        normalize(it.region).contains(q, ignoreCase = true) ||
                        normalize(it.province).contains(q, ignoreCase = true) ||
                        normalize(it.district).contains(q, ignoreCase = true)
            }
        }
        list
    }.flowOn(Dispatchers.Default)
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
    private val _selectedRadioProvider = MutableStateFlow("RadioBrowser")
    val selectedRadioProvider: StateFlow<String> = _selectedRadioProvider.asStateFlow()

    private val _homeSuggestions = MutableStateFlow<List<SearchSuggestion>>(emptyList())
    val homeSuggestions: StateFlow<List<SearchSuggestion>> = _homeSuggestions.asStateFlow()

    private val _onlineSuggestions = MutableStateFlow<List<SearchSuggestion>>(emptyList())
    val onlineSuggestions: StateFlow<List<SearchSuggestion>> = _onlineSuggestions.asStateFlow()

    private val _radioBrowserStations = MutableStateFlow<List<RadioStation>>(emptyList())
    val radioBrowserStations: StateFlow<List<RadioStation>> = _radioBrowserStations.asStateFlow()

    private val _radioBrowserLoading = MutableStateFlow(false)
    val radioBrowserLoading: StateFlow<Boolean> = _radioBrowserLoading.asStateFlow()

    private val _radioBrowserError = MutableStateFlow<String?>(null)
    val radioBrowserError: StateFlow<String?> = _radioBrowserError.asStateFlow()

    private val _radioBrowserSearchQuery = MutableStateFlow("")
    val radioBrowserSearchQuery: StateFlow<String> = _radioBrowserSearchQuery.asStateFlow()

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

    private val _visibleDiscoverCount = MutableStateFlow(25)
    val visibleDiscoverCount: StateFlow<Int> = _visibleDiscoverCount.asStateFlow()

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
    private var reconnectJob: Job? = null
    private var retryAttempt = 0

    private val normalizeCache = android.util.LruCache<String, String>(512)

    companion object {
        private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
        private val BRACKET_ALBUM_REGEX = Regex("^(.*?)\\s*\\[([^]]+)]$")
        private val NON_ALPHANUM_REGEX = Regex("[^\\p{L}\\p{N}\\s-]")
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
        initPlayer(application)
        viewModelScope.launch {
            advancedSettings.collect { settings ->
                if (!settings.enabled(SettingKey.RECONNECT)) {
                    reconnectJob?.cancel()
                    resumeAfterNetworkLoss = false
                }
                if (!settings.allowExternalLookup(application)) artworkFetchJob?.cancel()
            }
        }
        viewModelScope.launch {
            networkStatus.collect { status ->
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
        loadRadioBrowserTopVoted()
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
                    mediaController = controllerFuture?.get()
                    setupPlayerListener(mediaController)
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
        player?.addListener(object : Player.Listener {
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
                    Player.STATE_ENDED -> _playbackStatus.value = PlaybackStatus.IDLE
                    Player.STATE_IDLE -> {
                        if (_playbackStatus.value != PlaybackStatus.ERROR) {
                            _playbackStatus.value = PlaybackStatus.IDLE
                        }
                    }
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) {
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
                } else if (_playbackStatus.value != PlaybackStatus.BUFFERING && _playbackStatus.value != PlaybackStatus.ERROR) {
                    _playbackStatus.value = PlaybackStatus.PAUSED
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                _diagnostics.value = PlaybackDiagnostics()
                if (mediaItem == null) return
                if (mediaController == null) selectAudioTrack(player, null)
                _diagnostics.value = readDiagnostics(player)
                if (playbackSelectionJob?.isActive == true && mediaItem.mediaId != selectedMediaId) return
                if (mediaItem.mediaId == selectedMediaId && _currentStation.value != null) return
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
                        faviconUrl = extras?.getString("station_favicon") ?: mediaItem.mediaMetadata.artworkUri?.toString().orEmpty()
                    )
                }
                if (station != null) {
                    selectedMediaId = mediaItem.mediaId
                    artworkFetchJob?.cancel()
                    _currentStation.value = station
                    _currentTrackTitle.value = null
                    _currentTrackArtist.value = null
                    _currentTrackAlbum.value = null
                    _currentTrackArtworkUrl.value = station.faviconUrl
                    onPlaybackStateChanged(player.playbackState)
                }
            }

            override fun onMetadata(metadata: androidx.media3.common.Metadata) {
                if (selectedMediaId != null && player.currentMediaItem?.mediaId != selectedMediaId) return
                val builder = MediaMetadata.Builder()
                for (i in 0 until metadata.length()) {
                    metadata.get(i).populateMediaMetadata(builder)
                }
                val populated = builder.build()
                handleIncomingStreamMetadata(
                    rawTitle = populated.title?.toString(),
                    rawArtist = populated.artist?.toString(),
                    rawAlbum = populated.albumTitle?.toString(),
                    rawArtworkUri = populated.artworkUri?.toString()
                )
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                if (selectedMediaId != null && player.currentMediaItem?.mediaId != selectedMediaId) return
                val extras = mediaMetadata.extras
                if (extras?.getBoolean(PlaybackService.EXTRA_PARSED_BY_SERVICE) == true) {
                    val srvTitle = extras.getString(PlaybackService.EXTRA_TRACK_TITLE)
                    val srvArtist = extras.getString(PlaybackService.EXTRA_TRACK_ARTIST)
                    val srvAlbum = extras.getString(PlaybackService.EXTRA_TRACK_ALBUM)
                    val srvArt = extras.getString(PlaybackService.EXTRA_TRACK_ARTWORK_URL)
                    _currentTrackTitle.value = srvTitle
                    _currentTrackArtist.value = srvArtist
                    _currentTrackAlbum.value = srvAlbum
                    if (!srvArt.isNullOrBlank()) {
                        _currentTrackArtworkUrl.value = srvArt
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
        })
    }

    private fun handleIncomingStreamMetadata(
        rawTitle: String?,
        rawArtist: String?,
        rawAlbum: String?,
        rawArtworkUri: String?
    ) {
        val stationName = _currentStation.value?.name?.trim().orEmpty()
        val stationGenre = _currentStation.value?.genre?.trim().orEmpty()
        val cleanedRaw = rawTitle?.trim()
            ?.removePrefix("Now Playing:")
            ?.removePrefix("NOW PLAYING:")
            ?.trim()

        if (!cleanedRaw.isNullOrBlank() &&
            !cleanedRaw.equals(stationName, ignoreCase = true) &&
            !cleanedRaw.equals("unknown", ignoreCase = true) &&
            !cleanedRaw.equals("stream", ignoreCase = true)
        ) {
            var parsedArtist: String? = rawArtist?.trim()?.takeIf {
                it.isNotBlank() && !it.equals(stationGenre, ignoreCase = true) && !it.equals(stationName, ignoreCase = true)
            }
            var parsedTitle: String = cleanedRaw
            var parsedAlbum: String? = rawAlbum?.trim()?.takeIf { it.isNotBlank() }

            // Parse ICY combined format: "Artista - Canción" or "Artista - Canción - Álbum"
            val separators = listOf(" - ", " – ", " — ", " / ")
            val matchedSep = separators.firstOrNull { cleanedRaw.contains(it) }
            if (matchedSep != null) {
                val parts = cleanedRaw.split(matchedSep).map { it.trim() }.filter { it.isNotBlank() }
                if (parts.size >= 2) {
                    if (parsedArtist.isNullOrBlank()) {
                        parsedArtist = parts[0]
                    }
                    parsedTitle = parts[1]
                    if (parts.size >= 3 && parsedAlbum.isNullOrBlank()) {
                        parsedAlbum = parts[2]
                    }
                }
            }

            // Extract album in brackets/parentheses if formatted like "Song Title [Album Name]"
            val bracketRegex = BRACKET_ALBUM_REGEX.find(parsedTitle)
            if (bracketRegex != null && parsedAlbum.isNullOrBlank()) {
                parsedTitle = bracketRegex.groupValues[1].trim()
                parsedAlbum = bracketRegex.groupValues[2].trim()
            }

            _currentTrackTitle.value = parsedTitle
            _currentTrackArtist.value = parsedArtist
            if (!parsedAlbum.isNullOrBlank()) {
                _currentTrackAlbum.value = parsedAlbum
            }
            if (mediaController == null) fetchTrackMetadataFromItunes(parsedTitle, parsedArtist)
        }

        if (!rawArtworkUri.isNullOrBlank()) {
            _currentTrackArtworkUrl.value = rawArtworkUri
        }
    }

    private fun fetchTrackMetadataFromItunes(title: String, artist: String?) {
        artworkFetchJob?.cancel()
        artworkFetchJob = viewModelScope.launch(Dispatchers.IO) {
            if (!advancedPreferences.settings.first().allowExternalLookup(getApplication<Application>())) return@launch
            try {
                val searchTerm = listOfNotNull(artist, title)
                    .joinToString(" ")
                    .replace(NON_ALPHANUM_REGEX, " ")
                    .trim()
                if (searchTerm.length < 3) return@launch
                val match = MultiSourceRadioClients.lookupSongCached(searchTerm) ?: return@launch
                if (!advancedPreferences.settings.first().allowExternalLookup(getApplication<Application>()) || _currentTrackTitle.value != title) return@launch

                if (_currentTrackArtist.value.isNullOrBlank() && !match.artistName.isNullOrBlank()) {
                    _currentTrackArtist.value = match.artistName
                }
                if (!match.collectionName.isNullOrBlank()) {
                    _currentTrackAlbum.value = match.collectionName
                }
                val highResArtwork = match.artworkUrl100?.replace("100x100bb", "600x600bb")
                if (!highResArtwork.isNullOrBlank() && advancedPreferences.settings.first().allowImages(getApplication<Application>())) {
                    _currentTrackArtworkUrl.value = highResArtwork
                }
            } catch (_: Exception) {
                // Keep parsed ICY metadata and station logo if iTunes lookup fails
            }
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
        _currentStation.value = station
        _errorMessage.value = null
        _playbackStatus.value = PlaybackStatus.BUFFERING
        _currentTrackTitle.value = null
        _currentTrackArtist.value = null
        _currentTrackAlbum.value = null
        _currentTrackArtworkUrl.value = station.faviconUrl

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
                val extras = Bundle().apply {
                    putString("station_name", station.name)
                    putString("station_genre", station.genre)
                    putString("station_url", playableUrl)
                    putString("station_original_url", station.url)
                    putInt("station_original_id", station.id)
                    putString("station_country", station.country)
                    putString("station_region", station.region)
                    putString("station_favicon", station.faviconUrl)
                }
                val metadata = MediaMetadata.Builder()
                    .setStation(station.name)
                    .setSubtitle(station.genre)
                    .setGenre(station.genre)
                    .setArtworkUri(if (station.faviconUrl.isNotBlank()) Uri.parse(station.faviconUrl) else null)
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
                        // Unsaved remote stations have no safe Room ID yet; keep the history label
                        // without creating a false reference to a different local station.
                        repository.insertHistory(PlaybackRequestPolicy.localMatch(station, stations.value) ?: station.copy(id = 0))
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
        _currentTrackTitle.value = null
        _currentTrackArtist.value = null
        _currentTrackAlbum.value = null
    }

    fun playNextStation() {
        val list = filteredStations.value
        if (list.isEmpty()) return
        val current = _currentStation.value
        val currentIndex = list.indexOfFirst { it.id == current?.id }
        val nextIndex = if (currentIndex in 0 until list.size - 1) currentIndex + 1 else 0
        playStation(list[nextIndex])
    }

    fun playPreviousStation() {
        val list = filteredStations.value
        if (list.isEmpty()) return
        val current = _currentStation.value
        val currentIndex = list.indexOfFirst { it.id == current?.id }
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
        _searchQuery.value = query
        generateHomeSuggestions(query)
    }

    fun updateGenreFilter(genre: String) {
        _selectedGenre.value = genre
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
            repository.toggleFavorite(station.id)
            val updated = repository.getStationById(station.id.toLong())
            if (updated != null && _currentStation.value?.id == station.id) {
                _currentStation.value = updated
            }
        }
    }

    fun togglePinned(station: RadioStation) {
        viewModelScope.launch {
            repository.togglePinned(station.id)
            val updated = repository.getStationById(station.id.toLong())
            if (updated != null && _currentStation.value?.id == station.id) {
                _currentStation.value = updated
            }
        }
    }

    fun deleteStation(station: RadioStation) {
        viewModelScope.launch {
            repository.delete(station)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun setRadioProvider(provider: String) {
        _selectedRadioProvider.value = provider
        _visibleDiscoverCount.value = 25
        loadOnlineStationsForCurrentProvider()
    }

    fun loadOnlineStationsForCurrentProvider() {
        val provider = _selectedRadioProvider.value
        val query = _radioBrowserSearchQuery.value.trim()
        val cacheQueryKey = query.ifBlank { "top" }
        val appContext = getApplication<Application>()

        // 1. Instant 0ms RAM cache hit if available
        DiscoverCacheManager.getMemoryCachedStations(provider, cacheQueryKey)?.let { ramCached ->
            if (ramCached.isNotEmpty()) {
                _radioBrowserStations.value = ramCached
            }
        }

        // 2. Disk cache fallback + Network refresh by provider
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val cached = DiscoverCacheManager.getCachedStationsAsync(appContext, provider, cacheQueryKey)
            if (cached.isNotEmpty() && _radioBrowserStations.value.isEmpty()) {
                _radioBrowserStations.value = cached
            }
            _radioBrowserLoading.value = cached.isEmpty()
            _radioBrowserError.value = null
            try {
                val freshStations: List<RadioStation> = withContext(Dispatchers.IO) {
                    when (provider) {
                        "SomaFM" -> {
                            val channels = MultiSourceRadioClients.somaFmService.getChannels().channels.orEmpty()
                            val mapped = channels.map { it.toRadioStation() }
                            if (query.isNotBlank()) {
                                mapped.filter {
                                    it.name.contains(query, ignoreCase = true) ||
                                            it.genre.contains(query, ignoreCase = true)
                                }
                            } else mapped
                        }
                        "iHeartRadio" -> {
                            val response = MultiSourceRadioClients.iHeartService.getLiveStations(
                                keywords = query.ifBlank { "music" },
                                limit = 40
                            )
                            val list = (response.hits ?: response.items).orEmpty().map { it.toRadioStation() }
                            list.ifEmpty { MultiSourceRadioClients.fallbackFmStreamList }
                        }
                        "FMStream" -> {
                            val list = try {
                                MultiSourceRadioClients.fmStreamService.searchFmStream(query = query.ifBlank { "pop" })
                                    .map { it.toRadioStation() }
                            } catch (_: Exception) {
                                emptyList()
                            }
                            val fallback = MultiSourceRadioClients.fallbackFmStreamList
                            val base = list.ifEmpty { fallback }
                            if (query.isNotBlank()) {
                                base.filter {
                                    it.name.contains(query, ignoreCase = true) ||
                                            it.genre.contains(query, ignoreCase = true) ||
                                            it.country.contains(query, ignoreCase = true)
                                }.ifEmpty { base }
                            } else base
                        }
                        "Curadas" -> {
                            val defaultCurated = RadioRepository.getDefaultStations()
                                .mapIndexed { idx, s -> s.copy(id = 9500 + idx) }
                            val curated = defaultCurated + MultiSourceRadioClients.fallbackGitHubCuratedList + MultiSourceRadioClients.fallbackFmStreamList
                            if (query.isNotBlank()) {
                                curated.filter {
                                    it.name.contains(query, ignoreCase = true) ||
                                            it.genre.contains(query, ignoreCase = true) ||
                                            it.country.contains(query, ignoreCase = true) ||
                                            it.region.contains(query, ignoreCase = true) ||
                                            it.province.contains(query, ignoreCase = true) ||
                                            it.district.contains(query, ignoreCase = true)
                                }
                            } else curated
                        }
                        else -> {
                            if (query.isBlank()) {
                                RadioBrowserApiClient.service.getTopVoteStations(limit = 60).map { it.toRadioStation() }
                            } else {
                                RadioBrowserApiClient.service.searchStations(name = query, limit = 60).map { it.toRadioStation() }
                            }
                        }
                    }
                }
                if (freshStations.isNotEmpty()) {
                    _radioBrowserStations.value = freshStations
                    DiscoverCacheManager.saveCachedStationsAsync(appContext, provider, cacheQueryKey, freshStations)
                } else if (cached.isEmpty()) {
                    _radioBrowserStations.value = emptyList()
                }
            } catch (e: Exception) {
                if (_radioBrowserStations.value.isEmpty()) {
                    _radioBrowserError.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.online_error, e.localizedMessage ?: AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.network_error))
                }
            } finally {
                _radioBrowserLoading.value = false
            }
        }
    }

    fun searchRadioBrowser(query: String) {
        _radioBrowserSearchQuery.value = query
        _visibleDiscoverCount.value = 25
        searchJob?.cancel()
        if (query.isBlank()) {
            loadOnlineStationsForCurrentProvider()
            return
        }
        searchJob = viewModelScope.launch {
            delay(350) // Debounce 350ms to prevent race conditions while typing
            loadOnlineStationsForCurrentProvider()
        }
    }

    fun loadRadioBrowserTopVoted() {
        _selectedRadioProvider.value = "RadioBrowser"
        _radioBrowserSearchQuery.value = ""
        _visibleDiscoverCount.value = 25
        val appContext = getApplication<Application>()
        DiscoverCacheManager.getMemoryCachedStations("RadioBrowser", "top_voted")?.let {
            if (it.isNotEmpty()) _radioBrowserStations.value = it
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val cached = DiscoverCacheManager.getCachedStationsAsync(appContext, "RadioBrowser", "top_voted")
            if (cached.isNotEmpty()) {
                _radioBrowserStations.value = cached
            }
            _radioBrowserLoading.value = cached.isEmpty()
            _radioBrowserError.value = null
            try {
                val results = withContext(Dispatchers.IO) {
                    RadioBrowserApiClient.service.getTopVoteStations(limit = 60).map { it.toRadioStation() }
                }
                _radioBrowserStations.value = results
                DiscoverCacheManager.saveCachedStationsAsync(appContext, "RadioBrowser", "top_voted", results)
            } catch (e: Exception) {
                if (_radioBrowserStations.value.isEmpty()) {
                    _radioBrowserError.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.popular_error)
                }
            } finally {
                _radioBrowserLoading.value = false
            }
        }
    }

    fun loadRadioBrowserTopClicked() {
        _selectedRadioProvider.value = "RadioBrowser"
        _visibleDiscoverCount.value = 25
        val appContext = getApplication<Application>()
        DiscoverCacheManager.getMemoryCachedStations("RadioBrowser", "top_clicked")?.let {
            if (it.isNotEmpty()) _radioBrowserStations.value = it
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val cached = DiscoverCacheManager.getCachedStationsAsync(appContext, "RadioBrowser", "top_clicked")
            if (cached.isNotEmpty()) {
                _radioBrowserStations.value = cached
            }
            _radioBrowserLoading.value = cached.isEmpty()
            _radioBrowserError.value = null
            try {
                val results = withContext(Dispatchers.IO) {
                    RadioBrowserApiClient.service.getTopClickStations(limit = 60).map { it.toRadioStation() }
                }
                _radioBrowserStations.value = results
                DiscoverCacheManager.saveCachedStationsAsync(appContext, "RadioBrowser", "top_clicked", results)
            } catch (e: Exception) {
                if (_radioBrowserStations.value.isEmpty()) {
                    _radioBrowserError.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.trending_error)
                }
            } finally {
                _radioBrowserLoading.value = false
            }
        }
    }

    fun fetchRadioBrowserByTag(tag: String) {
        _selectedRadioProvider.value = "RadioBrowser"
        _visibleDiscoverCount.value = 25
        val appContext = getApplication<Application>()
        val cacheKey = "tag_${tag.trim().lowercase()}"
        DiscoverCacheManager.getMemoryCachedStations("RadioBrowser", cacheKey)?.let {
            if (it.isNotEmpty()) _radioBrowserStations.value = it
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val cached = DiscoverCacheManager.getCachedStationsAsync(appContext, "RadioBrowser", cacheKey)
            if (cached.isNotEmpty()) {
                _radioBrowserStations.value = cached
            }
            _radioBrowserLoading.value = cached.isEmpty()
            _radioBrowserError.value = null
            try {
                val results = withContext(Dispatchers.IO) {
                    RadioBrowserApiClient.service.searchStations(tag = tag.trim(), limit = 60).map { it.toRadioStation() }
                }
                _radioBrowserStations.value = results
                DiscoverCacheManager.saveCachedStationsAsync(appContext, "RadioBrowser", cacheKey, results)
            } catch (e: Exception) {
                if (_radioBrowserStations.value.isEmpty()) {
                    _radioBrowserError.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.genre_error)
                }
            } finally {
                _radioBrowserLoading.value = false
            }
        }
    }

    fun fetchRadioBrowserByCountry(country: String) {
        _selectedRadioProvider.value = "RadioBrowser"
        _visibleDiscoverCount.value = 25
        val appContext = getApplication<Application>()
        val cacheKey = "country_${country.trim().lowercase()}"
        DiscoverCacheManager.getMemoryCachedStations("RadioBrowser", cacheKey)?.let {
            if (it.isNotEmpty()) _radioBrowserStations.value = it
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val cached = DiscoverCacheManager.getCachedStationsAsync(appContext, "RadioBrowser", cacheKey)
            if (cached.isNotEmpty()) {
                _radioBrowserStations.value = cached
            }
            _radioBrowserLoading.value = cached.isEmpty()
            _radioBrowserError.value = null
            try {
                val results = withContext(Dispatchers.IO) {
                    RadioBrowserApiClient.service.searchStations(country = country.trim(), limit = 60).map { it.toRadioStation() }
                }
                _radioBrowserStations.value = results
                DiscoverCacheManager.saveCachedStationsAsync(appContext, "RadioBrowser", cacheKey, results)
            } catch (e: Exception) {
                if (_radioBrowserStations.value.isEmpty()) {
                    _radioBrowserError.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.country_error)
                }
            } finally {
                _radioBrowserLoading.value = false
            }
        }
    }

    fun fetchRadioBrowserByState(state: String) {
        viewModelScope.launch {
            _radioBrowserLoading.value = true
            _radioBrowserError.value = null
            try {
                val results = RadioBrowserApiClient.service.searchStations(state = state.trim(), limit = 60)
                _radioBrowserStations.value = results.map { it.toRadioStation() }
            } catch (e: Exception) {
                _radioBrowserError.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.region_error)
            } finally {
                _radioBrowserLoading.value = false
            }
        }
    }

    fun fetchRadioBrowserByLanguage(language: String) {
        viewModelScope.launch {
            _radioBrowserLoading.value = true
            _radioBrowserError.value = null
            try {
                val results = RadioBrowserApiClient.service.searchStations(language = language.trim(), limit = 60)
                _radioBrowserStations.value = results.map { it.toRadioStation() }
            } catch (e: Exception) {
                _radioBrowserError.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.language_error)
            } finally {
                _radioBrowserLoading.value = false
            }
        }
    }

    fun fetchRadioBrowserByDeviceLocation() {
        fetchRadioBrowserByCountry(_userLocationCountry.value)
    }

    fun fetchRadioBrowserByIpLocation(forceRefresh: Boolean = false) {
        detectAutoIpLocation(triggerFetch = true)
    }

    fun setUserManualLocation(countryName: String, countryCode: String, stateName: String, cityName: String) {
        _userLocationCountry.value = countryName
        _userLocationCountryCode.value = countryCode
        _userLocationCity.value = cityName
        _isManualLocation.value = true
        fetchRadioBrowserByCountry(countryName)
    }

    fun resetToAutoIpLocation() {
        _isManualLocation.value = false
        detectAutoIpLocation(triggerFetch = true)
    }

    private fun detectAutoIpLocation(triggerFetch: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val primary = try {
                    MultiSourceRadioClients.ipApiCoService.getGeoLocation()
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                val geo = primary?.takeIf { it.resolvedCountry().isNotBlank() }
                    ?: MultiSourceRadioClients.ipWhoIsService.getGeoLocation()
                val country = geo.resolvedCountry()
                val code = geo.resolvedCountryCode()
                val city = geo.resolvedCity()
                if (country.isNotBlank() && !_isManualLocation.value) {
                    _userLocationCountry.value = country
                    if (code.isNotBlank()) _userLocationCountryCode.value = code
                    if (city.isNotBlank()) _userLocationCity.value = city
                    if (triggerFetch) {
                        fetchRadioBrowserByCountry(country)
                    }
                    return@launch
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Offline or provider unavailable: keep locale or manual country.
            }
            if (triggerFetch) {
                fetchRadioBrowserByCountry(_userLocationCountry.value)
            }
        }
    }

    fun loadMoreStations() {
        _visibleDiscoverCount.value += 25
    }

    fun loadMoreDiscoverChunk() {
        _visibleDiscoverCount.value += 25
    }

    fun resetDiscoverChunk() {
        _visibleDiscoverCount.value = 25
    }

    fun toggleSaveRadioBrowserStation(station: RadioStation) {
        viewModelScope.launch {
            val existing = stations.value.find {
                it.url.equals(station.url, ignoreCase = true) ||
                        (it.name.equals(station.name, ignoreCase = true) && it.country.equals(station.country, ignoreCase = true))
            }
            if (existing != null) {
                if (existing.isCustom) {
                    repository.delete(existing)
                } else {
                    repository.toggleFavorite(existing.id)
                }
            } else {
                repository.insert(station.copy(id = 0, isCustom = true, isFavorite = true))
            }
        }
    }

    fun saveRadioBrowserStation(station: RadioStation) {
        toggleSaveRadioBrowserStation(station)
    }

    // Export / Import for SyncTab
    fun exportFavoritesToJsonUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val favs = stations.value.filter { it.isFavorite }
                val json = stationListAdapter.toJson(favs)
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(json.toByteArray(Charsets.UTF_8))
                }
                _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.export_success, favs.size)
            } catch (e: Exception) {
                _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.export_error, e.localizedMessage.orEmpty())
            }
        }
    }

    fun importFavoritesFromJsonUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!json.isNullOrBlank()) {
                    val imported = stationListAdapter.fromJson(json).orEmpty()
                    var addedCount = 0
                    val currentUrls = stations.value.map { it.url.lowercase() }.toSet()
                    imported.forEach { station ->
                        if (station.url.isNotBlank() && !currentUrls.contains(station.url.lowercase())) {
                            repository.insert(station.copy(id = 0, isFavorite = true, isCustom = true))
                            addedCount++
                        }
                    }
                    _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.import_success, addedCount)
                } else {
                    _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.empty_file)
                }
            } catch (e: Exception) {
                _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.invalid_file)
            }
        }
    }

    fun exportPlaylistToM3uUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val favs = stations.value.filter { it.isFavorite }.ifEmpty { stations.value }
                val sb = StringBuilder("#EXTM3U\n")
                favs.forEach { s ->
                    sb.append("#EXTINF:-1 tvg-logo=\"${s.faviconUrl}\" group-title=\"${s.genre}\",${s.name} (${s.country})\n")
                    sb.append("${s.url}\n")
                }
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(sb.toString().toByteArray(Charsets.UTF_8))
                }
                _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.m3u_success, favs.size)
            } catch (e: Exception) {
                _syncStatusMessage.value = AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.m3u_error, e.localizedMessage.orEmpty())
            }
        }
    }

    fun clearSyncStatusMessage() {
        _syncStatusMessage.value = null
    }

    private fun generateHomeSuggestions(query: String) {
        suggestionJob?.cancel()
        if (query.isBlank()) {
            _homeSuggestions.value = emptyList()
            return
        }
        suggestionJob = viewModelScope.launch(Dispatchers.Default) {
            val q = normalize(query.trim())
            val list = stations.value
            val suggestions = mutableListOf<SearchSuggestion>()

            list.filter { normalize(it.name).contains(q, ignoreCase = true) }
                .take(3)
                .forEach {
                    val locInfo = listOf(it.province, it.region, it.country).filter { p -> p.isNotBlank() }.distinct().joinToString(", ")
                    val sub = if (locInfo.isNotBlank()) "${it.genre} • $locInfo" else it.genre
                    suggestions.add(SearchSuggestion(it.name, sub, it.name, SuggestionType.STATION))
                }

            list.mapNotNull { it.province.takeIf { p -> p.isNotBlank() } }
                .distinct()
                .filter { normalize(it).contains(q, ignoreCase = true) }
                .take(2)
                .forEach {
                    suggestions.add(SearchSuggestion(it, AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.province_locality), it, SuggestionType.LOCATION))
                }

            list.map { it.genre }
                .distinct()
                .filter { normalize(it).contains(q, ignoreCase = true) }
                .take(2)
                .forEach {
                    suggestions.add(SearchSuggestion(it, AppLanguagePreferences.localizedContext(getApplication<android.app.Application>()).appString(R.string.music_genre), it, SuggestionType.GENRE))
                }

            _homeSuggestions.value = suggestions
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
        cancelPlaybackSelection()
        localPlayer?.release()
        localPlayer = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        sleepTimerJob?.cancel()
        reconnectJob?.cancel()
        searchJob?.cancel()
        suggestionJob?.cancel()
        artworkFetchJob?.cancel()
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
