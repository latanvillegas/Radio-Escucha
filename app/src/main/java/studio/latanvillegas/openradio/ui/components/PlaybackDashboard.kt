package studio.latanvillegas.openradio.ui.components

import studio.latanvillegas.openradio.ui.theme.scaledIconSize
import studio.latanvillegas.openradio.ui.theme.paperRaisedSurface
import studio.latanvillegas.openradio.ui.theme.LocalPaperTheme
import studio.latanvillegas.openradio.ui.stringResource

import studio.latanvillegas.openradio.R

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.sp
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.ui.PlaybackStatus
import studio.latanvillegas.openradio.ui.theme.glassCircle3D
import studio.latanvillegas.openradio.ui.theme.heroDashboard3D
import studio.latanvillegas.openradio.ui.theme.orbButton3D
import studio.latanvillegas.openradio.util.ConnectivityObserver

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee

private fun formatTimeLeft(seconds: Int?): String {
    if (seconds == null) return "00:00"
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", mins, secs)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaybackDashboard(
    currentStation: RadioStation?,
    currentTrackTitle: String? = null,
    currentTrackArtist: String? = null,
    currentTrackAlbum: String? = null,
    currentTrackArtworkUrl: String? = null,
    playbackStatus: PlaybackStatus,
    volume: Float,
    errorMessage: String? = null,
    sleepSecondsLeft: Int? = null,
    networkStatus: ConnectivityObserver.Status = ConnectivityObserver.Status.Available,
    isCompact: Boolean,
    onToggleCompact: () -> Unit,
    onTogglePlay: () -> Unit,
    onStopPlayback: () -> Unit,
    onPreviousStation: () -> Unit = {},
    onNextStation: () -> Unit = {},
    onRandomStation: () -> Unit = {},
    onVolumeChange: (Float) -> Unit,
    onCancelSleepTimer: () -> Unit = {},
    onShare: (RadioStation) -> Unit = {},
    onOpenFullScreen: () -> Unit = {}
) {
    val isPlaying = playbackStatus == PlaybackStatus.PLAYING
    val isBuffering = playbackStatus == PlaybackStatus.BUFFERING

    val animationsEnabled = LocalStationAnimationsEnabled.current
    val rotationAngle = if (isPlaying && animationsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "rotation")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "turntable_rotation"
        )
        angle
    } else {
        0f
    }

    val statusLabel = stringResource(when (playbackStatus) {
        PlaybackStatus.PLAYING -> R.string.settings_playing
        PlaybackStatus.BUFFERING -> R.string.settings_buffering
        PlaybackStatus.PAUSED -> R.string.settings_paused
        PlaybackStatus.ERROR -> R.string.settings_error
        PlaybackStatus.IDLE -> R.string.settings_idle
    })
    val playLabel = stringResource(if (isPlaying || isBuffering) R.string.ui_pausar else R.string.ui_reproducir)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing))
            .heroDashboard3D(shape = RoundedCornerShape(20.dp), elevation = 10.dp)
    ) {
        // The tablet side panel can be narrower than a phone. Keep 48 dp targets
        // and move actions below the text when five buttons plus padding won't fit.
        val narrow = maxWidth < 268.dp
        if (isCompact) {
            // Reserve real 48 dp touch targets before allocating the metadata column.
            val controlsWidth = (48 * if (currentStation != null) 5 else 4).dp
            val stacked = maxWidth < controlsWidth + 92.dp ||
                LocalDensity.current.fontScale > 1.25f ||
                MaterialTheme.typography.bodyMedium.fontSize.value > 18f
            val compactActions: @Composable () -> Unit = {
                if (currentStation != null) {
                    CopyTrackButton(currentTrackTitle, currentTrackArtist, currentTrackAlbum)
                }
                IconButton(
                    onClick = onPreviousStation,
                    modifier = Modifier.size(48.dp).paperRaisedSurface(CircleShape, elevation = 1.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = stringResource(R.string.ui_anterior),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.scaledIconSize(20.dp)
                    )
                }

                FilledIconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.size(48.dp).paperRaisedSurface(CircleShape, elevation = 3.dp,
                        base = MaterialTheme.colorScheme.primary).semantics { stateDescription = statusLabel },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (LocalPaperTheme.current != null) Color.Transparent else MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.scaledIconSize(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) stringResource(R.string.ui_pausar) else stringResource(R.string.ui_reproducir),
                            modifier = Modifier.scaledIconSize(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onNextStation,
                    modifier = Modifier.size(48.dp).paperRaisedSurface(CircleShape, elevation = 1.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = stringResource(R.string.ui_siguiente),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.scaledIconSize(20.dp)
                    )
                }

                IconButton(
                    onClick = onToggleCompact,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = stringResource(R.string.ui_expandir_reproductor),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.scaledIconSize(20.dp)
                    )
                }
            }
            val information: @Composable (Modifier) -> Unit = { modifier ->
                Row(
                    modifier = modifier
                        .clickable(enabled = currentStation != null, role = Role.Button) { onOpenFullScreen() }
                        .semantics { stateDescription = statusLabel }
                        .testTag("compact_player_information"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (stacked) 10.dp else 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (stacked) 46.dp else 36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (currentStation != null) {
                            StationLogo(
                                stationName = currentStation.name,
                                stationUrl = currentStation.url,
                                faviconUrl = currentStation.faviconUrl,
                                stationSource = currentStation.source,
                                stationSourceId = currentStation.sourceId,
                                trackArtworkUrl = currentTrackArtworkUrl,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .graphicsLayer {
                                        rotationZ = if (isPlaying) rotationAngle else 0f
                                    }
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Radio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.scaledIconSize(22.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (playbackStatus) {
                                            PlaybackStatus.PLAYING -> Color(0xFF4CAF50)
                                            PlaybackStatus.BUFFERING -> Color(0xFFFF9800)
                                            PlaybackStatus.ERROR -> MaterialTheme.colorScheme.error
                                            else -> Color.Gray
                                        }
                                    )
                            )
                            Text(
                                text = currentStation?.name ?: stringResource(R.string.ui_selecciona_una_emisora),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = if (stacked) 3 else 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                                    .then(if (stacked) Modifier else Modifier.stationMarquee())
                            )
                        }

                        val songText = currentTrackTitle?.takeIf { it.isNotBlank() } ?: stringResource(R.string.ui_transmision_en_directo)
                        val artistText = currentTrackArtist.orEmpty()
                        val albumText = currentTrackAlbum.orEmpty()
                        val subtitleLine = buildString {
                            append(songText)
                            if (artistText.isNotBlank()) append(" • $artistText")
                            if (albumText.isNotBlank() && !albumText.equals(artistText, ignoreCase = true)) {
                                append(" ($albumText)")
                            }
                        }

                        Text(
                            text = if (currentStation != null) subtitleLine else stringResource(R.string.ui_toca_una_emisora_de_la_lista),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = if (stacked) 3 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.then(if (stacked) Modifier else Modifier.stationMarquee())
                        )
                    }
                }
            }
            if (stacked) {
                Column(
                    Modifier.fillMaxWidth().testTag("compact_player_stacked")
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    information(Modifier.fillMaxWidth())
                    FlowRow(
                        horizontalArrangement = Arrangement.Center,
                        maxItemsInEachRow = if (narrow) 3 else 5
                    ) { compactActions() }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().testTag("compact_player_inline")
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    information(Modifier.weight(1f))
                    Row(
                        modifier = Modifier.width(controlsWidth),
                        verticalAlignment = Alignment.CenterVertically
                    ) { compactActions() }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val visualizer: @Composable () -> Unit = {
                    if (isPlaying) AudioVisualizer(isPlaying = true, modifier = Modifier.size(32.dp, 24.dp))
                }

                // Header / Network / Sleep timer banner
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    // Live status tag
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when (playbackStatus) {
                            PlaybackStatus.PLAYING -> Color(0xFF1B5E20).copy(alpha = 0.3f)
                            PlaybackStatus.BUFFERING -> Color(0xFFE65100).copy(alpha = 0.3f)
                            PlaybackStatus.ERROR -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (playbackStatus) {
                                            PlaybackStatus.PLAYING -> Color(0xFF4CAF50)
                                            PlaybackStatus.BUFFERING -> Color(0xFFFF9800)
                                            PlaybackStatus.ERROR -> MaterialTheme.colorScheme.error
                                            else -> Color.Gray
                                        }
                                    )
                            )
                            Text(
                                text = when (playbackStatus) {
                                    PlaybackStatus.PLAYING -> stringResource(R.string.ui_en_vivo)
                                    PlaybackStatus.BUFFERING -> stringResource(R.string.ui_conectando)
                                    PlaybackStatus.ERROR -> stringResource(R.string.ui_error)
                                    else -> stringResource(R.string.ready)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when (playbackStatus) {
                                    PlaybackStatus.PLAYING -> Color(0xFF81C784)
                                    PlaybackStatus.BUFFERING -> Color(0xFFFFB74D)
                                    PlaybackStatus.ERROR -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    if (narrow) visualizer()
                    FlowRow(
                        itemVerticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (sleepSecondsLeft != null && sleepSecondsLeft > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.clickable { onCancelSleepTimer() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Timer,
                                        contentDescription = stringResource(R.string.ui_temporizador),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.scaledIconSize(13.dp)
                                    )
                                    Text(
                                        text = formatTimeLeft(sleepSecondsLeft),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (currentStation != null) {
                            IconButton(
                                onClick = { onShare(currentStation) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = stringResource(R.string.ui_compartir),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.scaledIconSize(16.dp)
                                )
                            }
                            IconButton(
                                onClick = onOpenFullScreen,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInFull,
                                    contentDescription = stringResource(R.string.ui_pantalla_completa),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.scaledIconSize(16.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleCompact,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExpandLess,
                                contentDescription = stringResource(R.string.ui_compactar_reproductor),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.scaledIconSize(18.dp)
                            )
                        }
                    }
                }

                // Main Info: Circular Logo + Station + Song, Artist & Album
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = currentStation != null) { onOpenFullScreen() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (currentStation != null) {
                            StationLogo(
                                stationName = currentStation.name,
                                stationUrl = currentStation.url,
                                faviconUrl = currentStation.faviconUrl,
                                stationSource = currentStation.source,
                                stationSourceId = currentStation.sourceId,
                                trackArtworkUrl = currentTrackArtworkUrl,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .graphicsLayer {
                                        rotationZ = if (isPlaying) rotationAngle else 0f
                                    }
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Radio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.scaledIconSize(26.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = currentStation?.name ?: stringResource(R.string.ui_selecciona_una_emisora),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.stationMarquee()
                        )

                        if (currentStation != null) {
                            // Canción
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = stringResource(R.string.ui_cancion),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.scaledIconSize(13.dp)
                                )
                                Text(
                                    text = currentTrackTitle?.takeIf { it.isNotBlank() } ?: stringResource(R.string.ui_transmision_en_directo),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    modifier = Modifier.stationMarquee()
                                )
                            }

                            // Artista y Álbum en una línea con marquesina para ahorrar espacio vertical
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = stringResource(R.string.ui_artista_y_album),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.scaledIconSize(13.dp)
                                )
                                val artistLabel = currentTrackArtist?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.settings_unknown)
                                val albumLabel = currentTrackAlbum?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.settings_unknown)
                                Text(
                                    text = stringResource(R.string.artist_album_label, artistLabel, albumLabel),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.stationMarquee()
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.ui_toca_cualquier_estacion_para_sintonizar),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!narrow && currentStation != null) {
                        CopyTrackButton(currentTrackTitle, currentTrackArtist, currentTrackAlbum)
                    }
                    if (!narrow) visualizer()
                }

                // Error display if present
                if (!errorMessage.isNullOrBlank() && playbackStatus == PlaybackStatus.ERROR) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                val shuffle: @Composable () -> Unit = {
                    IconButton(
                        onClick = onRandomStation,
                        modifier = Modifier
                            .size(48.dp)
                            .glassCircle3D(elevation = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = stringResource(R.string.shuffle_station),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.scaledIconSize(18.dp)
                        )
                    }
                }

                // Keep previous, play and next together even in a narrow tablet pane.
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    maxItemsInEachRow = if (narrow) 3 else 5
                ) {
                    if (!narrow) shuffle()

                    IconButton(
                        onClick = onPreviousStation,
                        modifier = Modifier
                            .size(48.dp)
                            .glassCircle3D(elevation = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = stringResource(R.string.ui_anterior),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.scaledIconSize(22.dp)
                        )
                    }

                    // Main 3D Glowing Orb Play/Pause Button
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .orbButton3D(baseColor = MaterialTheme.colorScheme.primary, elevation = 10.dp)
                            .clickable(role = Role.Button, onClickLabel = playLabel, onClick = onTogglePlay)
                            .semantics { stateDescription = statusLabel },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.scaledIconSize(22.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) stringResource(R.string.ui_pausar) else stringResource(R.string.ui_reproducir),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.scaledIconSize(26.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onNextStation,
                        modifier = Modifier
                            .size(48.dp)
                            .glassCircle3D(elevation = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = stringResource(R.string.ui_siguiente),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.scaledIconSize(22.dp)
                        )
                    }

                    if (narrow) shuffle()
                    IconButton(
                        onClick = onStopPlayback,
                        modifier = Modifier
                            .size(48.dp)
                            .glassCircle3D(elevation = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = stringResource(R.string.ui_detener),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.scaledIconSize(18.dp)
                        )
                    }
                    if (narrow && currentStation != null) {
                        CopyTrackButton(currentTrackTitle, currentTrackArtist, currentTrackAlbum)
                    }
                }
            }
        }
    }
}
