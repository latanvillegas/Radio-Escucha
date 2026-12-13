package studio.latanvillegas.openradio.service

import studio.latanvillegas.openradio.data.LanguagePacks
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged

import studio.latanvillegas.openradio.data.appString

import studio.latanvillegas.openradio.data.AdvancedSettings
import studio.latanvillegas.openradio.ui.selectAudioTrack
import studio.latanvillegas.openradio.util.NetworkConnectivityObserver
import studio.latanvillegas.openradio.util.ConnectionSnapshot
import kotlinx.coroutines.flow.collect
import androidx.media3.common.PlaybackException

import studio.latanvillegas.openradio.data.AdvancedPreferences
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.data.allowExternalLookup
import studio.latanvillegas.openradio.data.allowImages
import studio.latanvillegas.openradio.data.StationLogoIdentity
import studio.latanvillegas.openradio.data.StationLogoResolver
import studio.latanvillegas.openradio.data.StationNowPlaying

import studio.latanvillegas.openradio.data.AppLanguagePreferences

import studio.latanvillegas.openradio.R

import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import studio.latanvillegas.openradio.data.MultiSourceRadioClients
import studio.latanvillegas.openradio.data.MusicMetadata
import studio.latanvillegas.openradio.data.MusicMetadataState
import studio.latanvillegas.openradio.data.PlaybackTrackState
import studio.latanvillegas.openradio.data.StationLogoMatch
import studio.latanvillegas.openradio.data.RadioDatabase
import studio.latanvillegas.openradio.data.RadioRepository
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.data.StationIdentity
import studio.latanvillegas.openradio.util.LogoImageLoader
import studio.latanvillegas.openradio.util.RadioAudioDspEngine
import studio.latanvillegas.openradio.util.StreamFormatHelper
import studio.latanvillegas.openradio.util.PlaybackRequestGeneration
import studio.latanvillegas.openradio.util.PlaybackRequestPolicy
import kotlinx.coroutines.CancellationException
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.concurrent.CopyOnWriteArraySet

class PlaybackService : MediaLibraryService() {

    private val advancedPreferences by lazy { AdvancedPreferences(this) }
    private var exoPlayer: ExoPlayer? = null
    private var notificationPlayer: RadioNotificationPlayer? = null
    private var mediaLibrarySession: MediaLibrarySession? = null
    private lateinit var repository: RadioRepository
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var serviceSleepTimerJob: Job? = null
    private var metadataEnrichJob: Job? = null
    private var stationNowPlayingJob: Job? = null
    private var stationArtworkJob: Job? = null
    private var trackArtworkJob: Job? = null
    private val trackArtwork = NotificationTrackArtwork()
    private var reconnectJob: Job? = null
    private val selectionGeneration = PlaybackRequestGeneration()
    private var serviceSelectionJob: Job? = null
    private var catalogSelectionJob: Job? = null
    private var catalogSelectionFuture: SettableFuture<MutableList<MediaItem>>? = null
    private var retryAttempt = 0
    private var pendingNetworkRecovery = false
    private var connection = ConnectionSnapshot()
    private var settings = AdvancedSettings()

    private var currentStationName: String = "OpenRadio"
    private var currentStationGenre: String = ""
    private var currentStationCountry: String = ""
    private var currentStationFavicon: String = ""
    private var currentStationUrl: String = ""
    private var currentLogoIdentity = StationLogoIdentity("", "", null, null)

    private val music = MusicMetadataState()
    private var stationGeneration = 0L
    private var rawTitleReceived = false
    private var imagesAllowed = true
    private var lookupAllowed = true
    private var currentArtworkBytes: ByteArray? = null

    private val artworkCache = android.util.LruCache<String, ByteArray>(24)

    companion object {
        const val CUSTOM_COMMAND_PREVIOUS = "CUSTOM_COMMAND_PREVIOUS"
        const val CUSTOM_COMMAND_NEXT = "CUSTOM_COMMAND_NEXT"
        const val CUSTOM_COMMAND_FAVORITE = "CUSTOM_COMMAND_FAVORITE"
        const val CUSTOM_COMMAND_RANDOM = "CUSTOM_COMMAND_RANDOM"
        const val CUSTOM_COMMAND_STOP = "CUSTOM_COMMAND_STOP"
        const val CUSTOM_COMMAND_SLEEP_TIMER = "CUSTOM_COMMAND_SLEEP_TIMER"
        const val ARG_SLEEP_MINUTES = "ARG_SLEEP_MINUTES"

        const val EXTRA_PARSED_BY_SERVICE = "parsed_by_service"
        const val EXTRA_TRACK_TITLE = "track_title"
        const val EXTRA_TRACK_ARTIST = "track_artist"
        const val EXTRA_TRACK_ALBUM = "track_album"
        const val EXTRA_TRACK_ARTWORK_URL = "track_artwork_url"
        const val EXTRA_TRACK_MEDIA_ID = "track_media_id"

        private const val ROOT_ID = "root_stations"
        private const val FOLDER_FAVORITES = "folder_favorites"
        private const val FOLDER_RECENT = "folder_recent"
        private const val FOLDER_ALL = "folder_all"


        private val FALLBACK_PALETTES = listOf(
            intArrayOf(Color.parseColor("#6366F1"), Color.parseColor("#A855F7")),
            intArrayOf(Color.parseColor("#EC4899"), Color.parseColor("#F43F5E")),
            intArrayOf(Color.parseColor("#0EA5E9"), Color.parseColor("#2563EB")),
            intArrayOf(Color.parseColor("#10B981"), Color.parseColor("#059669")),
            intArrayOf(Color.parseColor("#F59E0B"), Color.parseColor("#EA580C"))
        )
    }

    /**
     * ForwardingPlayer that:
     * 1. Exposes rich MediaMetadata (Song Title, Artist, Album, Station Name, and embedded Artwork bytes)
     *    to Android's System Media Notification, Lockscreen, Bluetooth AVRCP, and Android Auto without
     *    restarting or interrupting the live ExoPlayer stream.
     * 2. Enables native Previous / Next transport actions in Android 13/14/15 media notifications
     *    and Bluetooth / steering-wheel controls.
     */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private inner class RadioNotificationPlayer(delegate: Player) : ForwardingPlayer(delegate) {
        private val registeredListeners = CopyOnWriteArraySet<Player.Listener>()
        private var customMetadata: MediaMetadata = MediaMetadata.EMPTY

        override fun addListener(listener: Player.Listener) {
            registeredListeners.add(listener)
            super.addListener(listener)
        }

        override fun removeListener(listener: Player.Listener) {
            registeredListeners.remove(listener)
            super.removeListener(listener)
        }

        fun updateNotificationMetadata(newMetadata: MediaMetadata) {
            customMetadata = newMetadata
            for (listener in registeredListeners) {
                listener.onMediaMetadataChanged(newMetadata)
            }
        }

        override fun getMediaMetadata(): MediaMetadata {
            return if (customMetadata != MediaMetadata.EMPTY) customMetadata else super.getMediaMetadata()
        }

        override fun getAvailableCommands(): Player.Commands {
            return super.getAvailableCommands()
                .buildUpon()
                .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                .add(Player.COMMAND_SEEK_TO_NEXT)
                .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                .build()
        }

        override fun isCommandAvailable(command: Int): Boolean {
            return when (command) {
                Player.COMMAND_SEEK_TO_PREVIOUS,
                Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_NEXT,
                Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> true
                else -> super.isCommandAvailable(command)
            }
        }

        override fun seekToPrevious() {
            playPreviousStationInService()
        }

        override fun seekToPreviousMediaItem() {
            playPreviousStationInService()
        }

        override fun hasPreviousMediaItem(): Boolean = true

        override fun seekToNext() {
            playNextStationInService()
        }

        override fun seekToNextMediaItem() {
            playNextStationInService()
        }

        override fun hasNextMediaItem(): Boolean = true
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        RadioAudioDspEngine.init(this)
        val database = RadioDatabase.getDatabase(this)
        repository = RadioRepository(database.radioDao(), database.playbackHistoryDao())

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(4000, 30000, 2000, 4000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val mediaSourceFactory = StreamFormatHelper.createMediaSourceFactory(this)
        val renderersFactory = StreamFormatHelper.createAudioOnlyRenderersFactory(this)

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        StreamFormatHelper.applyAudioOnlyRadioMode(player)
        RadioAudioDspEngine.bindAudioSession(player.audioSessionId)
        exoPlayer = player

        val wrappedPlayer = RadioNotificationPlayer(player)
        notificationPlayer = wrappedPlayer
        serviceScope.launch {
            advancedPreferences.settings.collect { updated ->
                settings = updated
                if (!updated.enabled(SettingKey.RECONNECT)) {
                    reconnectJob?.cancel()
                    pendingNetworkRecovery = false
                }
                refreshMetadataPolicy()
            }
        }
        serviceScope.launch {
            NetworkConnectivityObserver(this@PlaybackService).observeDetails().collect { updated ->
                connection = updated
                refreshMetadataPolicy()
                if (updated.online && pendingNetworkRecovery && settings.enabled(SettingKey.RECONNECT) &&
                    player.playWhenReady && player.currentMediaItem != null) {
                    pendingNetworkRecovery = false
                    retryAttempt = 0
                    player.prepare()
                    player.play()
                }
            }
        }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                RadioAudioDspEngine.bindAudioSession(audioSessionId)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                    metadataEnrichJob?.cancel()
                    stopStationNowPlaying()
                    music.reset()
                    rawTitleReceived = false
                    rebuildAndPublishNotificationMetadata()
                }
                if (playbackState == Player.STATE_READY) {
                    retryAttempt = 0
                    reconnectJob?.cancel()
                    pendingNetworkRecovery = false
                    RadioAudioDspEngine.bindAudioSession(player.audioSessionId)
                }
                refreshStationNowPlaying()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                refreshStationNowPlaying()
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) {
                    stopStationNowPlaying()
                    reconnectJob?.cancel()
                    pendingNetworkRecovery = false
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                stopStationNowPlaying()
                if (!settings.enabled(SettingKey.RECONNECT) || !player.playWhenReady || player.currentMediaItem == null) return
                reconnectJob?.cancel()
                if (!connection.online) {
                    pendingNetworkRecovery = true
                    return
                }
                if (retryAttempt >= 3) return
                retryAttempt++
                val item = player.currentMediaItem
                reconnectJob = serviceScope.launch {
                    delay(retryAttempt * 2500L)
                    if (!settings.enabled(SettingKey.RECONNECT) || !player.playWhenReady || player.currentMediaItem != item) return@launch
                    if (!connection.online) { pendingNetworkRecovery = true; return@launch }
                    player.prepare()
                    player.play()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                reconnectJob?.cancel()
                pendingNetworkRecovery = false
                retryAttempt = 0
                selectAudioTrack(player, null)
                stationGeneration++
                metadataEnrichJob?.cancel()
                stationNowPlayingJob?.cancel()
                stationNowPlayingJob = null
                stationArtworkJob?.cancel()
                music.reset()
                rawTitleReceived = false
                if (mediaItem == null) {
                    currentStationName = "OpenRadio"
                    currentStationGenre = ""
                    currentStationCountry = ""
                    currentStationFavicon = ""
                    currentStationUrl = ""
                    currentLogoIdentity = StationLogoIdentity("", "", null, null)
                    currentArtworkBytes = null
                    rebuildAndPublishNotificationMetadata()
                    return
                }
                val extras = mediaItem.mediaMetadata.extras
                currentStationName = extras?.getString("station_name")
                    ?: mediaItem.mediaMetadata.station?.toString()
                    ?: mediaItem.mediaMetadata.title?.toString()
                    ?: "OpenRadio"
                currentStationGenre = extras?.getString("station_genre")
                    ?: mediaItem.mediaMetadata.subtitle?.toString()
                    ?: AppLanguagePreferences.localizedContext(this@PlaybackService).appString(R.string.ui_radio_en_vivo)
                currentStationCountry = extras?.getString("station_country").orEmpty()
                currentStationFavicon = extras?.getString("station_favicon")
                    ?: mediaItem.mediaMetadata.artworkUri?.toString().orEmpty()
                currentStationUrl = extras?.getString("station_url")
                    ?: mediaItem.localConfiguration?.uri?.toString().orEmpty()
                currentLogoIdentity = StationLogoIdentity(currentStationName,
                    extras?.getString("station_original_url") ?: currentStationUrl,
                    extras?.getString("station_source"), extras?.getString("station_source_id"))

                // Station artwork remains independent of the current music track.
                imagesAllowed = settings.allowImages(this@PlaybackService)
                lookupAllowed = settings.allowExternalLookup(this@PlaybackService)
                currentArtworkBytes = generateFallbackStationLogoBytes(currentStationName)
                rebuildAndPublishNotificationMetadata()
                loadStationFaviconAsync()
                refreshStationNowPlaying()
            }

            override fun onMetadata(metadata: Metadata) {
                val builder = MediaMetadata.Builder()
                for (i in 0 until metadata.length()) {
                    metadata.get(i).populateMediaMetadata(builder)
                }
                val populated = builder.build()
                if (populated.title != null) rawTitleReceived = true
                processRawStreamMetadata(
                    rawTitle = populated.title?.toString(),
                    rawArtist = populated.artist?.toString(),
                    rawAlbum = populated.albumTitle?.toString(),
                    rawArtwork = populated.artworkUri?.toString()
                )
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                if (mediaMetadata.extras?.getBoolean(EXTRA_PARSED_BY_SERVICE) == true) return
                if (rawTitleReceived) {
                    val event = MusicMetadata.parse(mediaMetadata.title?.toString(),
                        mediaMetadata.artist?.toString(), mediaMetadata.albumTitle?.toString(), null,
                        currentStationName, currentStationGenre, currentStationFavicon)
                    if (music.acceptSupplementalMetadata(event)) {
                        metadataEnrichJob?.cancel()
                        rebuildAndPublishNotificationMetadata()
                        enrichSongFromItunesInService()
                    }
                    return
                }
                processRawStreamMetadata(
                    rawTitle = mediaMetadata.title?.toString(),
                    rawArtist = mediaMetadata.artist?.toString(),
                    rawAlbum = mediaMetadata.albumTitle?.toString(),
                    rawArtwork = mediaMetadata.artworkUri?.toString()
                )
            }
        })

        val sessionIntent = packageManager.getLaunchIntentForPackage(packageName)
        val sessionActivityPendingIntent = sessionIntent?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }

        val prevCommand = SessionCommand(CUSTOM_COMMAND_PREVIOUS, Bundle.EMPTY)
        val nextCommand = SessionCommand(CUSTOM_COMMAND_NEXT, Bundle.EMPTY)

        val favoriteCommand = SessionCommand(CUSTOM_COMMAND_FAVORITE, Bundle.EMPTY)
        fun favoriteButton() = CommandButton.Builder()
            .setSessionCommand(favoriteCommand)
            .setDisplayName(AppLanguagePreferences.localizedContext(this@PlaybackService).appString(R.string.ui_favorito))
            .setIconResId(android.R.drawable.btn_star_big_on)
            .build()

        val randomCommand = SessionCommand(CUSTOM_COMMAND_RANDOM, Bundle.EMPTY)
        fun randomButton() = CommandButton.Builder()
            .setSessionCommand(randomCommand)
            .setDisplayName(AppLanguagePreferences.localizedContext(this@PlaybackService).appString(R.string.ui_aleatorio))
            .setIconResId(android.R.drawable.ic_menu_rotate)
            .build()

        val stopCommand = SessionCommand(CUSTOM_COMMAND_STOP, Bundle.EMPTY)
        fun stopButton() = CommandButton.Builder()
            .setSessionCommand(stopCommand)
            .setDisplayName(AppLanguagePreferences.localizedContext(this@PlaybackService).appString(R.string.ui_detener))
            .setIconResId(android.R.drawable.ic_menu_close_clear_cancel)
            .build()

        val sleepTimerCommand = SessionCommand(CUSTOM_COMMAND_SLEEP_TIMER, Bundle.EMPTY)

        val sessionCallback = object : MediaLibrarySession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val own = controller.uid == applicationInfo.uid
                val notification = session.isMediaNotificationController(controller)
                if (!PlaybackRequestPolicy.canConnect(own, controller.isTrusted, notification)) {
                    return MediaSession.ConnectionResult.reject()
                }
                val browse = PlaybackRequestPolicy.canBrowse(own, controller.isTrusted, notification)
                val sessionCommands = (if (browse) MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                    else MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS).buildUpon()
                if (own || notification) {
                    sessionCommands.add(prevCommand).add(nextCommand).add(favoriteCommand).add(randomCommand).add(stopCommand)
                }
                if (own) sessionCommands.add(sleepTimerCommand)
                val playerCommands = if (own) MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS else
                    Player.Commands.Builder().addAll(
                        Player.COMMAND_PLAY_PAUSE, Player.COMMAND_PREPARE, Player.COMMAND_STOP,
                        Player.COMMAND_GET_CURRENT_MEDIA_ITEM, Player.COMMAND_GET_TIMELINE, Player.COMMAND_GET_METADATA,
                        Player.COMMAND_GET_AUDIO_ATTRIBUTES, Player.COMMAND_GET_VOLUME, Player.COMMAND_GET_DEVICE_VOLUME,
                        Player.COMMAND_GET_TRACKS,
                        Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                        Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                        Player.COMMAND_SEEK_TO_DEFAULT_POSITION
                    ).apply {
                        if (browse) addAll(Player.COMMAND_SET_MEDIA_ITEM, Player.COMMAND_CHANGE_MEDIA_ITEMS)
                    }.build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(sessionCommands.build())
                    .setAvailablePlayerCommands(playerCommands)
                    .setCustomLayout(if (own || notification) ImmutableList.of(favoriteButton(), randomButton(), stopButton())
                        else ImmutableList.of())
                    .build()
            }

            @Suppress("DEPRECATION")
            override fun onPlayerCommandRequest(session: MediaSession, controller: MediaSession.ControllerInfo, playerCommand: Int): Int {
                val own = controller.uid == applicationInfo.uid
                val notification = session.isMediaNotificationController(controller)
                if (!PlaybackRequestPolicy.canConnect(own, controller.isTrusted, notification)) {
                    return SessionResult.RESULT_ERROR_PERMISSION_DENIED
                }
                if (!PlaybackRequestPolicy.canSelectCatalog(own, controller.isTrusted, notification) &&
                    playerCommand in setOf(Player.COMMAND_SET_MEDIA_ITEM, Player.COMMAND_CHANGE_MEDIA_ITEMS)) {
                    return SessionResult.RESULT_ERROR_PERMISSION_DENIED
                }
                if (playerCommand == Player.COMMAND_STOP) {
                    cancelServiceSelection()
                } else if (playerCommand == Player.COMMAND_PLAY_PAUSE && serviceSelectionJob?.isActive == true) {
                    cancelServiceSelection()
                }
                return SessionResult.RESULT_SUCCESS
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle
            ): ListenableFuture<SessionResult> {
                val own = controller.uid == applicationInfo.uid
                val notification = session.isMediaNotificationController(controller)
                val notificationAction = customCommand.customAction in setOf(
                    CUSTOM_COMMAND_PREVIOUS, CUSTOM_COMMAND_NEXT, CUSTOM_COMMAND_FAVORITE,
                    CUSTOM_COMMAND_RANDOM, CUSTOM_COMMAND_STOP
                )
                if (!PlaybackRequestPolicy.allowsCustomCommand(own, notification, notificationAction)) {
                    return Futures.immediateFuture(SessionResult(SessionError.ERROR_PERMISSION_DENIED))
                }
                when (customCommand.customAction) {
                    CUSTOM_COMMAND_PREVIOUS -> playPreviousStationInService()
                    CUSTOM_COMMAND_NEXT -> playNextStationInService()
                    CUSTOM_COMMAND_FAVORITE -> toggleFavorite()
                    CUSTOM_COMMAND_RANDOM -> playRandomStationInService()
                    CUSTOM_COMMAND_STOP -> stopPlaybackInService()
                    CUSTOM_COMMAND_SLEEP_TIMER -> {
                        val minutes = args.getInt(ARG_SLEEP_MINUTES, 0)
                        if (minutes !in 0..1440) return Futures.immediateFuture(SessionResult(SessionError.ERROR_BAD_VALUE))
                        scheduleServiceSleepTimer(minutes)
                    }
                    else -> return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            override fun onGetLibraryRoot(
                session: MediaLibrarySession,
                controller: MediaSession.ControllerInfo,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<MediaItem>> {
                if (!PlaybackRequestPolicy.canBrowse(controller.uid == applicationInfo.uid,
                        controller.isTrusted, session.isMediaNotificationController(controller))) {
                    return Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_PERMISSION_DENIED))
                }
                val rootItem = MediaItem.Builder()
                    .setMediaId(ROOT_ID)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setIsBrowsable(true)
                            .setIsPlayable(false)
                            .setTitle("OpenRadio")
                            .build()
                    )
                    .build()
                return Futures.immediateFuture(LibraryResult.ofItem(rootItem, params))
            }

            override fun onGetChildren(
                session: MediaLibrarySession,
                controller: MediaSession.ControllerInfo,
                parentId: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
                if (!PlaybackRequestPolicy.canBrowse(controller.uid == applicationInfo.uid,
                        controller.isTrusted, session.isMediaNotificationController(controller))) {
                    return Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_PERMISSION_DENIED))
                }
                if (page < 0 || pageSize <= 0) {
                    return Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
                }
                val future = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
                serviceScope.launch(Dispatchers.IO) {
                    when (parentId) {
                        ROOT_ID -> {
                            val folders = listOf(
                                buildFolderItem(FOLDER_FAVORITES, AppLanguagePreferences.localizedContext(this@PlaybackService).appString(R.string.ui_favoritas), AppLanguagePreferences.localizedContext(this@PlaybackService).appString(R.string.ui_tus_emisoras_guardadas)),
                                buildFolderItem(FOLDER_RECENT, AppLanguagePreferences.localizedContext(this@PlaybackService).appString(R.string.ui_recientes), AppLanguagePreferences.localizedContext(this@PlaybackService).appString(R.string.ui_ultimas_emisoras_escuchadas)),
                                buildFolderItem(FOLDER_ALL, AppLanguagePreferences.localizedContext(this@PlaybackService).appString(R.string.ui_todas_las_emisoras), AppLanguagePreferences.localizedContext(this@PlaybackService).appString(R.string.ui_catalogo_completo))
                            )
                            future.set(LibraryResult.ofItemList(ImmutableList.copyOf(PlaybackRequestPolicy.page(folders, page, pageSize)), params))
                        }
                        FOLDER_FAVORITES -> {
                            val all = repository.allStations.first()
                            val favs = all.filter { it.isFavorite }
                            val items = PlaybackRequestPolicy.page(favs, page, pageSize).map { browseStation(it) }
                            future.set(LibraryResult.ofItemList(ImmutableList.copyOf(items), params))
                        }
                        FOLDER_RECENT -> {
                            val all = repository.allStations.first()
                            val recent = repository.recentHistory.first()
                            val matched = recent.mapNotNull { h ->
                                StationIdentity.historyStation(h, all, allowSnapshot = false)
                            }.distinctBy { it.id }
                            val items = PlaybackRequestPolicy.page(matched, page, pageSize).map { browseStation(it) }
                            future.set(LibraryResult.ofItemList(ImmutableList.copyOf(items), params))
                        }
                        FOLDER_ALL -> {
                            val stations = repository.allStations.first()
                            val mediaItems = PlaybackRequestPolicy.page(stations, page, pageSize).map { browseStation(it) }
                            future.set(LibraryResult.ofItemList(ImmutableList.copyOf(mediaItems), params))
                        }
                        else -> future.set(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
                    }
                }
                return future
            }

            override fun onGetItem(
                session: MediaLibrarySession,
                controller: MediaSession.ControllerInfo,
                mediaId: String
            ): ListenableFuture<LibraryResult<MediaItem>> {
                if (!PlaybackRequestPolicy.canBrowse(controller.uid == applicationInfo.uid,
                        controller.isTrusted, session.isMediaNotificationController(controller))) {
                    return Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_PERMISSION_DENIED))
                }
                val future = SettableFuture.create<LibraryResult<MediaItem>>()
                serviceScope.launch(Dispatchers.IO) {
                    val id = mediaId.toLongOrNull()
                    val station = if (id != null) repository.getStationById(id) else null
                    if (station != null) {
                        future.set(LibraryResult.ofItem(browseStation(station), null))
                    } else {
                        future.set(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
                    }
                }
                return future
            }

            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>
            ): ListenableFuture<MutableList<MediaItem>> {
                val own = controller.uid == applicationInfo.uid
                if (!PlaybackRequestPolicy.canSelectCatalog(own, controller.isTrusted, mediaSession.isMediaNotificationController(controller))) {
                    return Futures.immediateFailedFuture(SecurityException("Controller cannot select catalog media"))
                }
                if (!PlaybackRequestPolicy.validSelectionSize(mediaItems.size)) {
                    return Futures.immediateFailedFuture(IllegalArgumentException("Invalid selection size"))
                }
                cancelServiceSelection()
                // In-app selections carry their already resolved URL and metadata.
                // Completing synchronously avoids racing a later in-app selection.
                fun explicitUrl(item: MediaItem): String? = item.localConfiguration?.uri?.toString()
                    ?: item.mediaMetadata.extras?.getString("station_url")
                if (own && mediaItems.all { !explicitUrl(it).isNullOrBlank() }) {
                    return try {
                        Futures.immediateFuture(mediaItems.map { item ->
                            val url = checkNotNull(explicitUrl(item))
                            require(PlaybackRequestPolicy.validStreamUrl(url))
                            StreamFormatHelper.buildMediaItem(item.mediaId, url, item.mediaMetadata)
                        }.toMutableList())
                    } catch (error: Exception) {
                        Futures.immediateFailedFuture(error)
                    }
                }
                val request = selectionGeneration.next()
                val future = SettableFuture.create<MutableList<MediaItem>>()
                catalogSelectionFuture = future
                catalogSelectionJob = serviceScope.launch {
                    try {
                        val resolved = withContext(Dispatchers.IO) {
                            val all = repository.allStations.first()
                            mediaItems.map { item ->
                                // External controllers may select catalog IDs, not inject URLs.
                                val station = PlaybackRequestPolicy.catalogStation(item.mediaId, all)
                                    ?: throw IllegalArgumentException("Unknown station ID")
                                val url = StreamFormatHelper.normalizeStreamUrl(station.url)
                                require(PlaybackRequestPolicy.validStreamUrl(url))
                                val playable = StreamFormatHelper.resolvePlayableStreamUrl(url)
                                require(PlaybackRequestPolicy.validStreamUrl(playable))
                                mapStationToMediaItem(station, playable)
                            }.toMutableList()
                        }
                        if (selectionGeneration.isCurrent(request)) future.set(resolved) else future.cancel(false)
                    } catch (cancelled: CancellationException) {
                        future.cancel(false)
                        throw cancelled
                    } catch (error: Exception) {
                        future.setException(error)
                    } finally {
                        if (catalogSelectionFuture === future) {
                            catalogSelectionFuture = null
                            catalogSelectionJob = null
                        }
                    }
                }
                return future
            }
        }

        val builder = MediaLibrarySession.Builder(this, wrappedPlayer, sessionCallback)
        if (sessionActivityPendingIntent != null) {
            builder.setSessionActivity(sessionActivityPendingIntent)
        }
        mediaLibrarySession = builder.build()
        serviceScope.launch {
            withContext(Dispatchers.IO) { LanguagePacks.initialize(this@PlaybackService) }
            LanguagePacks.state.map { it.active }.distinctUntilChanged().collect {
                mediaLibrarySession?.setCustomLayout(ImmutableList.of(favoriteButton(), randomButton(), stopButton()))
            }
        }
    }

    private fun processRawStreamMetadata(rawTitle: String?, rawArtist: String?, rawAlbum: String?, rawArtwork: String?) {
        if (exoPlayer?.currentMediaItem == null || exoPlayer?.playbackState == Player.STATE_IDLE) return
        val safeArtwork = rawArtwork?.takeIf { LogoImageLoader.buildCandidateUrls(it).isNotEmpty() }
        val event = MusicMetadata.parse(rawTitle, rawArtist, rawAlbum, safeArtwork,
            currentStationName, currentStationGenre, currentStationFavicon)
        if (!music.accept(event)) return
        metadataEnrichJob?.cancel()
        refreshStationNowPlaying()
        rebuildAndPublishNotificationMetadata()
        enrichSongFromItunesInService()
    }

    private fun stopStationNowPlaying() {
        stationNowPlayingJob?.cancel()
        stationNowPlayingJob = null
        if (music.applyStationSnapshot(music.generation, null, false)) {
            rebuildAndPublishNotificationMetadata()
        }
    }

    private fun refreshStationNowPlaying() {
        val identity = currentLogoIdentity
        val player = exoPlayer
        if (player?.isPlaying != true || !player.playWhenReady || !lookupAllowed ||
            !settings.allowExternalLookup(this) || music.original != null ||
            studio.latanvillegas.openradio.data.StationNowPlayingPolicy.endpoint(identity) == null) {
            stopStationNowPlaying()
            return
        }
        if (stationNowPlayingJob?.isActive == true) return
        val station = stationGeneration
        val generation = music.generation
        val allowArtwork = imagesAllowed
        fun current(): Boolean = stationGeneration == station && music.generation == generation &&
            music.original == null && currentLogoIdentity == identity && exoPlayer === player &&
            player.isPlaying && player.playWhenReady && lookupAllowed && settings.allowExternalLookup(this)
        stationNowPlayingJob = serviceScope.launch {
            StationNowPlaying.followWithoutStreamTitle(identity, allowArtwork,
                permitted = { current() && advancedPreferences.settings.first().allowExternalLookup(this@PlaybackService) },
                publish = { track ->
                    if (current() && music.applyStationSnapshot(generation, track,
                            settings.allowImages(this@PlaybackService))) {
                        rebuildAndPublishNotificationMetadata()
                    }
                })
        }
    }

    private fun enrichSongFromItunesInService() {
        metadataEnrichJob?.cancel()
        val track = music.original ?: return
        if (!lookupAllowed ||
            (track.artist != null && track.album != null && (track.artwork != null || !imagesAllowed))) return
        val expected = music.generation
        val station = stationGeneration
        val identity = currentLogoIdentity
        val allowArtwork = imagesAllowed
        metadataEnrichJob = serviceScope.launch {
            try {
                if (!advancedPreferences.settings.first().allowExternalLookup(this@PlaybackService)) return@launch
                val resolved = withContext(Dispatchers.IO) {
                    StationNowPlaying.enrich(identity, track, allowArtwork) {
                        advancedPreferences.settings.first().allowExternalLookup(this@PlaybackService)
                    }
                }
                if (station != stationGeneration || expected != music.generation ||
                    !advancedPreferences.settings.first().allowExternalLookup(this@PlaybackService)) return@launch
                if (music.applyResolved(expected, resolved, settings.allowImages(this@PlaybackService))) {
                    rebuildAndPublishNotificationMetadata()
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* Keep the station's own metadata. */ }
        }
    }

    private fun refreshMetadataPolicy() {
        val canLookup = settings.allowExternalLookup(this)
        val canImages = settings.allowImages(this)
        val lookupChanged = canLookup != lookupAllowed
        val imageChanged = canImages != imagesAllowed
        lookupAllowed = canLookup
        imagesAllowed = canImages
        if (lookupChanged || imageChanged) {
            metadataEnrichJob?.cancel()
            stopStationNowPlaying()
            music.discardEnrichment()
            if (lookupAllowed) enrichSongFromItunesInService()
            refreshStationNowPlaying()
        }
        if (imageChanged || lookupChanged) {
            stationArtworkJob?.cancel()
            currentArtworkBytes = generateFallbackStationLogoBytes(currentStationName)
            if (imagesAllowed) loadStationFaviconAsync()
        }
        if (lookupChanged || imageChanged) rebuildAndPublishNotificationMetadata()
    }

    private fun loadStationFaviconAsync() {
        stationArtworkJob?.cancel()
        val logo = currentStationFavicon
        val station = stationGeneration
        if (!imagesAllowed) return
        val identity = currentLogoIdentity
        stationArtworkJob = serviceScope.launch {
            try {
                if (!advancedPreferences.settings.first().allowImages(this@PlaybackService)) return@launch
                val bytes = withContext(Dispatchers.IO) {
                    val publicFallbacks = advancedPreferences.settings.first().allowExternalLookup(this@PlaybackService) &&
                        StationLogoMatch.publicCatalog(identity)
                    val original = LogoImageLoader.notificationLogo(this@PlaybackService, logo, publicFallbacks)
                    if (original != null) original
                    else if (advancedPreferences.settings.first().allowExternalLookup(this@PlaybackService) &&
                        advancedPreferences.settings.first().allowImages(this@PlaybackService)) {
                        val recovered = StationLogoResolver.resolve(identity)
                        if (recovered != null && advancedPreferences.settings.first().allowImages(this@PlaybackService) &&
                            advancedPreferences.settings.first().allowExternalLookup(this@PlaybackService))
                            LogoImageLoader.notificationLogo(this@PlaybackService, recovered, true)
                        else null
                    } else null
                }
                if (bytes != null && station == stationGeneration && settings.allowImages(this@PlaybackService)) {
                    currentArtworkBytes = bytes
                    rebuildAndPublishNotificationMetadata()
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* Keep the generic station badge. */ }
        }
    }

    private fun syncTrackArtwork(url: String?) {
        val wanted = url?.takeIf { imagesAllowed && settings.allowImages(this) }
        if (!trackArtwork.select(stationGeneration, wanted)) return
        trackArtworkJob?.cancel()
        trackArtworkJob = null
        val request = trackArtwork.request ?: return
        trackArtworkJob = serviceScope.launch {
            try {
                if (!advancedPreferences.settings.first().allowImages(this@PlaybackService)) return@launch
                val bytes = withContext(Dispatchers.IO) {
                    LogoImageLoader.notificationTrackArtwork(this@PlaybackService, request.url)
                }
                if (bytes != null && request.station == stationGeneration &&
                    settings.allowImages(this@PlaybackService) &&
                    music.visible?.artwork == request.url && trackArtwork.complete(request, bytes)) {
                    rebuildAndPublishNotificationMetadata()
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* Station artwork remains available. */ }
        }
    }

    private fun rebuildAndPublishNotificationMetadata() {
        val track = music.visible
        syncTrackArtwork(track?.artwork)
        PlaybackTrackState.publish(exoPlayer?.currentMediaItem?.mediaId, track)
        val song = track?.title
        val artist = track?.artist
        val album = track?.album

        // Line 1 of Android Media Notification: Song Title (or Station Name if no song yet)
        val notificationTitle = song ?: currentStationName

        // Line 2 of Android Media Notification: "Artista • Álbum • Emisora" so all 3 are clearly visible
        val notificationArtistLine = when {
            artist != null && album != null -> "$artist • $album ($currentStationName)"
            artist != null -> "$artist • $currentStationName"
            album != null -> "$album • $currentStationName"
            currentStationCountry.isNotBlank() -> "$currentStationGenre • $currentStationCountry"
            else -> listOfNotNull(currentStationName, currentStationGenre.takeIf { it.isNotBlank() }).distinct().joinToString(" • ")
        }

        val extras = Bundle(exoPlayer?.currentMediaItem?.mediaMetadata?.extras ?: Bundle.EMPTY).apply {
            putBoolean(EXTRA_PARSED_BY_SERVICE, true)
            putString("station_name", currentStationName)
            putString("station_genre", currentStationGenre)
            putString("station_country", currentStationCountry)
            putString("station_url", currentStationUrl)
            putString("station_favicon", currentStationFavicon)
            putString(EXTRA_TRACK_TITLE, song)
            putString(EXTRA_TRACK_ARTIST, artist)
            putString(EXTRA_TRACK_ALBUM, album)
            putString(EXTRA_TRACK_ARTWORK_URL, track?.artwork?.takeIf { imagesAllowed })
            putString(EXTRA_TRACK_MEDIA_ID, exoPlayer?.currentMediaItem?.mediaId)
        }

        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(notificationTitle)
            .setDisplayTitle(notificationTitle)
            .setArtist(notificationArtistLine)
            .setAlbumTitle(album)
            .setAlbumArtist(artist)
            .setStation(currentStationName)
            .setSubtitle(notificationArtistLine)
            .setGenre(currentStationGenre)
            .setExtras(extras)
            .setIsBrowsable(false)
            .setIsPlayable(true)

        // Embed the current album cover if loaded. A later station logo download cannot
        // overwrite it; when the song changes, syncTrackArtwork clears the previous cover.
        val cover = trackArtwork.bytes
        if (cover != null) metadataBuilder.setArtworkData(cover, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        else currentArtworkBytes?.let { metadataBuilder.setArtworkData(it, MediaMetadata.PICTURE_TYPE_OTHER) }

        notificationPlayer?.updateNotificationMetadata(metadataBuilder.build())
    }

    private fun generateFallbackStationLogoBytes(stationName: String): ByteArray? {
        val cacheKey = "fallback_${stationName.lowercase().trim()}"
        artworkCache.get(cacheKey)?.let { return it }
        return try {
            val size = 256
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val palette = FALLBACK_PALETTES[(stationName.hashCode() and Int.MAX_VALUE) % FALLBACK_PALETTES.size]

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, size.toFloat(), size.toFloat(),
                    palette[0], palette[1],
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

            val initials = stationName
                .split(" ", "-", ".")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "FM" }

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 96f
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
            }
            val textBounds = Rect()
            textPaint.getTextBounds(initials, 0, initials.length, textBounds)
            val yPos = (size / 2f) - textBounds.exactCenterY()
            canvas.drawText(initials, size / 2f, yPos, textPaint)

            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            bitmap.recycle()
            val bytes = out.toByteArray()
            artworkCache.put(cacheKey, bytes)
            bytes
        } catch (_: Exception) {
            null
        }
    }

    private fun buildFolderItem(id: String, title: String, subtitle: String): MediaItem {
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS)
                    .build()
            )
            .build()
    }

    private fun scheduleServiceSleepTimer(minutes: Int) {
        serviceSleepTimerJob?.cancel()
        if (minutes <= 0) return
        serviceSleepTimerJob = serviceScope.launch {
            delay(minutes * 60_000L)
            stopPlaybackInService()
        }
    }

    /** Browser clients receive a playable catalog ID, not a stream URI or private extras. */
    private fun browseStation(station: RadioStation): MediaItem = MediaItem.Builder()
        .setMediaId(station.id.toString())
        .setMediaMetadata(MediaMetadata.Builder()
            .setTitle(station.name).setStation(station.name).setGenre(station.genre)
            .setIsBrowsable(false).setIsPlayable(true)
            .setArtworkUri(if (settings.allowImages(this))
                LogoImageLoader.buildCandidateUrls(station.faviconUrl).firstOrNull()
                    ?.takeIf { it.startsWith("https://", ignoreCase = true) && !it.contains('?') }?.let(Uri::parse) else null)
            .build())
        .build()

    private fun mapStationToMediaItem(station: RadioStation, resolvedUrl: String = station.url): MediaItem {
        val extras = Bundle().apply {
            putString("station_name", station.name)
            putString("station_genre", station.genre)
            putString("station_url", resolvedUrl)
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
            .setArtworkUri(if (settings.allowImages(this))
                LogoImageLoader.buildCandidateUrls(station.faviconUrl).firstOrNull()
                    ?.takeIf { it.startsWith("https://", ignoreCase = true) }?.let(Uri::parse) else null)
            .setExtras(extras)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build()

        return StreamFormatHelper.buildMediaItem(
            mediaId = station.id.toString(),
            streamUrl = resolvedUrl,
            mediaMetadata = metadata
        )
    }

    private fun toggleFavorite() {
        val item = exoPlayer?.currentMediaItem ?: return
        serviceScope.launch {
            val numericId = item.mediaId.toLongOrNull()
            if (numericId != null) {
                repository.getStationById(numericId)?.let { repository.toggleFavorite(it.id) }
            } else {
                val extras = item.mediaMetadata.extras ?: return@launch
                val identity = StationIdentity.origin(extras.getString("station_source"),
                    extras.getString("station_source_id")) ?: return@launch
                val url = extras.getString("station_original_url").orEmpty()
                if (!PlaybackRequestPolicy.validStreamUrl(url)) return@launch
                val station = RadioStation(name = extras.getString("station_name").orEmpty(), url = url,
                    genre = extras.getString("station_genre").orEmpty(), faviconUrl = extras.getString("station_favicon").orEmpty(),
                    country = extras.getString("station_country").orEmpty(), region = extras.getString("station_region").orEmpty(),
                    province = extras.getString("station_province").orEmpty(), district = extras.getString("station_district").orEmpty(),
                    isCustom = true, source = identity.source, sourceId = identity.originalId)
                repository.saveFavorite(station)
            }
        }
    }

    private fun cancelServiceSelection() {
        selectionGeneration.next()
        serviceSelectionJob?.cancel()
        serviceSelectionJob = null
        catalogSelectionJob?.cancel()
        catalogSelectionJob = null
        catalogSelectionFuture?.cancel(false)
        catalogSelectionFuture = null
    }

    private fun playNextStationInService() = selectStationInService { stations, currentId ->
        val index = stations.indexOfFirst { it.id == currentId }
        stations.getOrNull(if (index in 0 until stations.lastIndex) index + 1 else 0)
    }

    private fun playPreviousStationInService() = selectStationInService { stations, currentId ->
        val index = stations.indexOfFirst { it.id == currentId }
        stations.getOrNull(if (index > 0) index - 1 else stations.lastIndex)
    }

    private fun playRandomStationInService() = selectStationInService { stations, _ -> stations.randomOrNull() }

    private fun selectStationInService(select: (List<RadioStation>, Int?) -> RadioStation?) {
        cancelServiceSelection()
        val request = selectionGeneration.next()
        val currentId = exoPlayer?.currentMediaItem?.mediaId?.toIntOrNull()
        serviceSelectionJob = serviceScope.launch {
            try {
                val station = withContext(Dispatchers.IO) { select(repository.allStations.first(), currentId) }
                    ?: return@launch
                val normalized = StreamFormatHelper.normalizeStreamUrl(station.url)
                require(PlaybackRequestPolicy.validStreamUrl(normalized))
                val playable = StreamFormatHelper.resolvePlayableStreamUrl(normalized)
                require(PlaybackRequestPolicy.validStreamUrl(playable))
                if (!selectionGeneration.isCurrent(request)) return@launch
                val player = exoPlayer ?: return@launch
                player.setMediaItem(mapStationToMediaItem(station, playable))
                player.prepare()
                player.play()
                withContext(Dispatchers.IO) {
                    if (advancedPreferences.settings.first().enabled(SettingKey.HISTORY)) repository.insertHistory(station)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Failed resolution leaves the current station unchanged; never choose a substitute.
            }
        }
    }

    private fun stopPlaybackInService() {
        cancelServiceSelection()
        reconnectJob?.cancel()
        pendingNetworkRecovery = false
        exoPlayer?.let { it.pause(); it.stop() }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onDestroy() {
        cancelServiceSelection()
        serviceSleepTimerJob?.cancel()
        metadataEnrichJob?.cancel()
        stationNowPlayingJob?.cancel()
        stationArtworkJob?.cancel()
        trackArtworkJob?.cancel()
        trackArtwork.select(stationGeneration, null)
        reconnectJob?.cancel()
        RadioAudioDspEngine.release()
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        notificationPlayer = null
        PlaybackTrackState.clear()
        exoPlayer = null
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (exoPlayer?.playWhenReady == false || exoPlayer?.mediaItemCount == 0) {
            stopSelf()
        }
    }
}
