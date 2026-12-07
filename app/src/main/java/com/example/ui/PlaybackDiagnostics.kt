package com.example.ui

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi

data class AudioTrackOption(
    val groupId: String,
    val index: Int,
    val codec: String?,
    val bitrate: Int?,
    val language: String?,
    val selected: Boolean
)

data class PlaybackDiagnostics(
    val options: List<AudioTrackOption> = emptyList(),
    val manualTrack: AudioTrackOption? = null,
    val canSelect: Boolean = false,
    val lastErrorCode: String? = null
)

@OptIn(UnstableApi::class)
internal fun audioOptions(tracks: Tracks): List<AudioTrackOption> =
    tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }.flatMap { group ->
        (0 until group.length).filter { group.isTrackSupported(it) }.map { index ->
            val format = group.getTrackFormat(index)
            AudioTrackOption(
                group.mediaTrackGroup.id,
                index,
                format.codecs ?: format.sampleMimeType,
                format.bitrate.takeIf { it > 0 },
                format.language,
                group.isTrackSelected(index)
            )
        }
    }

@OptIn(UnstableApi::class)
internal fun readDiagnostics(player: Player, lastError: String? = null): PlaybackDiagnostics {
    if (!player.isCommandAvailable(Player.COMMAND_GET_TRACKS)) return PlaybackDiagnostics(lastErrorCode = lastError)
    val options = audioOptions(player.currentTracks)
    val manual = if (player.isCommandAvailable(Player.COMMAND_GET_TRACK_SELECTION_PARAMETERS)) {
        player.trackSelectionParameters.overrides.values.firstOrNull { it.mediaTrackGroup.type == C.TRACK_TYPE_AUDIO }?.let { override ->
            options.firstOrNull { it.groupId == override.mediaTrackGroup.id && it.index in override.trackIndices }
        }
    } else null
    return PlaybackDiagnostics(options, manual,
        options.size > 1 && player.isCommandAvailable(Player.COMMAND_SET_TRACK_SELECTION_PARAMETERS) &&
            player.isCommandAvailable(Player.COMMAND_GET_TRACK_SELECTION_PARAMETERS),
        lastError ?: player.playerError?.errorCodeName)
}

@OptIn(UnstableApi::class)
internal fun selectAudioTrack(player: Player, option: AudioTrackOption?): Boolean {
    if (!player.isCommandAvailable(Player.COMMAND_SET_TRACK_SELECTION_PARAMETERS) ||
        !player.isCommandAvailable(Player.COMMAND_GET_TRACK_SELECTION_PARAMETERS)) return false
    val builder = player.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_AUDIO)
    if (option != null) {
        if (!player.isCommandAvailable(Player.COMMAND_GET_TRACKS) || audioOptions(player.currentTracks).size < 2) return false
        val group = player.currentTracks.groups.firstOrNull {
            it.type == C.TRACK_TYPE_AUDIO && it.mediaTrackGroup.id == option.groupId &&
                option.index in 0 until it.length && it.isTrackSupported(option.index)
        } ?: return false
        builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.index))
    }
    player.trackSelectionParameters = builder.build()
    return true
}
