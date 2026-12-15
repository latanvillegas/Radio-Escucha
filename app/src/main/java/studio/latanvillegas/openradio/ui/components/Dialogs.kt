package studio.latanvillegas.openradio.ui.components

import studio.latanvillegas.openradio.ui.stringResource

import studio.latanvillegas.openradio.R

import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.ui.PlaybackStatus
import studio.latanvillegas.openradio.ui.theme.scaledIconSize
import studio.latanvillegas.openradio.ui.theme.paperScreenBackground
import studio.latanvillegas.openradio.ui.theme.card3D
import studio.latanvillegas.openradio.ui.theme.glassCircle3D
import studio.latanvillegas.openradio.ui.theme.orbButton3D
import studio.latanvillegas.openradio.util.ConnectivityObserver
import kotlin.math.roundToInt

private fun formatTimeLeft(seconds: Int?): String {
    if (seconds == null) return "00:00"
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", mins, secs)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullPlayerScreen(
    currentStation: RadioStation,
    currentTrackTitle: String?,
    currentTrackArtist: String?,
    currentTrackAlbum: String? = null,
    currentTrackArtworkUrl: String?,
    playbackStatus: PlaybackStatus,
    volume: Float,
    sleepSecondsLeft: Int?,
    networkStatus: ConnectivityObserver.Status,
    isFavorite: Boolean,
    equalizerEnabled: Boolean = false,
    onToggleFavorite: (RadioStation) -> Unit,
    onTogglePlay: () -> Unit,
    onStopPlayback: () -> Unit,
    onPreviousStation: () -> Unit,
    onNextStation: () -> Unit,
    onRandomStation: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onShare: (RadioStation) -> Unit,
    onDismiss: () -> Unit
) {
    val isPlaying = playbackStatus == PlaybackStatus.PLAYING
    val isBuffering = playbackStatus == PlaybackStatus.BUFFERING
    var stationActions by remember { mutableStateOf(false) }
    var feedbackKind by remember(currentStation.source, currentStation.sourceId, currentStation.id) {
        mutableStateOf<studio.latanvillegas.openradio.data.FeedbackKind?>(null)
    }
    feedbackKind?.let { kind ->
        studio.latanvillegas.openradio.ui.StationFeedbackDialog(studio.latanvillegas.openradio.data.StationFeedback.forStation(kind, currentStation),
            onDismiss = { feedbackKind = null })
    }

    val animationsEnabled = LocalStationAnimationsEnabled.current
    val rotationAngle = if (isPlaying && animationsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "rotation")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vinyl_rotation"
        )
        angle
    } else {
        0f
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .paperScreenBackground()
            .testTag("full_player_viewport")
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 16.dp)
    ) {
        // Measure the actual usable viewport after system insets and padding.
        // Large text controls wrapping, not whether the content is packed at the top.
        val accessibleLayout = maxHeight < 760.dp || LocalDensity.current.fontScale > 1.25f ||
            MaterialTheme.typography.bodyMedium.fontSize.value > 18f
        val horizontalPadding = if (maxWidth < 360.dp) 12.dp else 24.dp
        val artworkSize = minOf(maxWidth - horizontalPadding * 2, if (maxHeight < 600.dp) 208.dp else 284.dp)
            .coerceAtLeast(96.dp)
        val playLabel = stringResource(if (isPlaying || isBuffering) R.string.ui_pausar else R.string.ui_reproducir)
        val favoriteState = stringResource(if (isFavorite) R.string.a11y_favorite_on else R.string.a11y_favorite_off)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = horizontalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar with 3D Glass Orbs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .glassCircle3D(elevation = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.ui_cerrar),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.scaledIconSize(26.dp)
                    )
                }

                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.ui_reproduciendo_en_3d),
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 2.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = currentStation.genre.ifBlank { currentStation.country ?: "Radio" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onOpenEqualizer,
                        modifier = Modifier
                            .size(48.dp)
                            .glassCircle3D(elevation = if (equalizerEnabled) 6.dp else 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = stringResource(R.string.ui_ecualizador),
                            tint = if (equalizerEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.scaledIconSize(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { onToggleFavorite(currentStation) },
                        modifier = Modifier.semantics { stateDescription = favoriteState }
                            .size(48.dp)
                            .glassCircle3D(elevation = 3.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(if (isFavorite) R.string.ui_quitar_de_favoritos else R.string.ui_agregar_a_favoritos),
                            tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.scaledIconSize(20.dp)
                        )
                    }
                    Box {
                        IconButton(onClick = { stationActions = true },
                            modifier = Modifier.size(48.dp).glassCircle3D(elevation = 3.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.feedback_station_actions),
                                tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.scaledIconSize(20.dp))
                        }
                        DropdownMenu(expanded = stationActions, onDismissRequest = { stationActions = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.ui_compartir)) },
                                onClick = { stationActions = false; onShare(currentStation) })
                            DropdownMenuItem(text = { Text(stringResource(R.string.feedback_report)) },
                                onClick = { stationActions = false; feedbackKind = studio.latanvillegas.openradio.data.FeedbackKind.REPORT })
                            DropdownMenuItem(text = { Text(stringResource(R.string.feedback_correct)) },
                                onClick = { stationActions = false; feedbackKind = studio.latanvillegas.openradio.data.FeedbackKind.CORRECT })
                        }
                    }
                }
            }

            // Central 3D Glowing Circular Artwork
            Box(
                modifier = Modifier
                    .size(artworkSize)
                    .orbButton3D(baseColor = MaterialTheme.colorScheme.surfaceVariant, elevation = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                StationLogo(
                    stationName = currentStation.name,
                    stationUrl = currentStation.url,
                    faviconUrl = currentStation.faviconUrl,
                    stationSource = currentStation.source,
                    stationSourceId = currentStation.sourceId,
                    trackArtworkUrl = currentTrackArtworkUrl,
                    modifier = Modifier
                        .size(artworkSize - 16.dp)
                        .clip(CircleShape)
                        .graphicsLayer {
                            rotationZ = if (isPlaying) rotationAngle else 0f
                        }
                )
            }

            // Track metadata: Centered Station + 3D Card for Song, Artist, Album
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = currentStation.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = if (accessibleLayout) 4 else 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (accessibleLayout) Modifier else Modifier.stationMarquee())
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .card3D(shape = RoundedCornerShape(18.dp), isSelectedOrPlaying = isPlaying, elevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Nombre de la Canción (Centrado)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = stringResource(R.string.ui_cancion),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.scaledIconSize(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = currentTrackTitle?.takeIf { it.isNotBlank() } ?: stringResource(R.string.ui_transmision_en_directo),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = if (accessibleLayout) 4 else 1,
                                modifier = Modifier.weight(1f).then(if (accessibleLayout) Modifier else Modifier.stationMarquee())
                            )
                            CopyTrackButton(currentTrackTitle, currentTrackArtist, currentTrackAlbum)
                        }

                        // Artista (Centrado)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = stringResource(R.string.ui_artista),
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.scaledIconSize(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val artistLabel = currentTrackArtist?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.settings_unknown)
                            Text(
                                text = stringResource(R.string.artist_label, artistLabel),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = if (accessibleLayout) 4 else 1,
                                modifier = Modifier.then(if (accessibleLayout) Modifier else Modifier.stationMarquee())
                            )
                        }

                        // Álbum (Centrado)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Album,
                                contentDescription = stringResource(R.string.ui_album),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.scaledIconSize(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val albumLabel = currentTrackAlbum?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.settings_unknown)
                            Text(
                                text = stringResource(R.string.album_label, albumLabel),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = if (accessibleLayout) 4 else 1,
                                modifier = Modifier.then(if (accessibleLayout) Modifier else Modifier.stationMarquee())
                            )
                        }
                    }
                }

                if (sleepSecondsLeft != null && sleepSecondsLeft > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.scaledIconSize(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.stops_in, formatTimeLeft(sleepSecondsLeft)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 3D Transport Controls
            Column(
                modifier = Modifier.fillMaxWidth().testTag("full_player_transport"),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onRandomStation,
                        modifier = Modifier
                            .size(48.dp)
                            .glassCircle3D(elevation = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = stringResource(R.string.ui_aleatorio),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.scaledIconSize(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onPreviousStation,
                        modifier = Modifier
                            .size(50.dp)
                            .glassCircle3D(elevation = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = stringResource(R.string.ui_anterior),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.scaledIconSize(30.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .orbButton3D(baseColor = MaterialTheme.colorScheme.primary, elevation = 14.dp)
                            .clickable(role = Role.Button, onClickLabel = playLabel, onClick = onTogglePlay)
                            .semantics { stateDescription = playLabel },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.scaledIconSize(32.dp),
                                strokeWidth = 3.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) stringResource(R.string.ui_pausar) else stringResource(R.string.ui_reproducir),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.scaledIconSize(38.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onNextStation,
                        modifier = Modifier
                            .size(50.dp)
                            .glassCircle3D(elevation = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = stringResource(R.string.ui_siguiente),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.scaledIconSize(30.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenSleepTimer,
                        modifier = Modifier
                            .size(48.dp)
                            .glassCircle3D(elevation = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = stringResource(R.string.sleep_timer),
                            tint = if (sleepSecondsLeft != null && sleepSecondsLeft > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.scaledIconSize(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EqualizerDialog(
    enabled: Boolean,
    presets: List<String>,
    selectedPreset: String,
    bassBoostStrength: Float,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val bandGains by studio.latanvillegas.openradio.util.RadioAudioDspEngine.bandGainsDb.collectAsStateWithLifecycle()
    val loudnessBoost by studio.latanvillegas.openradio.util.RadioAudioDspEngine.loudnessBoost.collectAsStateWithLifecycle()
    val bandLabels = studio.latanvillegas.openradio.util.RadioAudioDspEngine.bandLabels

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.scaledIconSize())
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(stringResource(R.string.ui_ecualizador_y_audio_dsp), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (enabled) stringResource(R.string.active_profile, localizedPresetName(selectedPreset)) else stringResource(R.string.ui_desactivado_audio_plano),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.ui_perfil_acustico),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                presets.chunked(2).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val isSelected = preset == selectedPreset && enabled
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectPreset(preset) },
                                label = {
                                    Text(
                                        text = localizedPresetName(preset),
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 5-Band Biquad EQ Sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.ui_bandas_de_frecuencia_5_bandas_dsp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (selectedPreset == "Personalizado") {
                        Text(
                            text = localizedPresetName("Personalizado"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    bandLabels.forEachIndexed { index, freqLabel ->
                        val gain = bandGains.getOrElse(index) { 0f }
                        val formattedGain = if (gain > 0f) "+${String.format(java.util.Locale.US, "%.1f", gain)} dB"
                        else "${String.format(java.util.Locale.US, "%.1f", gain)} dB"

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(46.dp)
                            )
                            Slider(
                                value = gain,
                                onValueChange = { studio.latanvillegas.openradio.util.RadioAudioDspEngine.setBandGainDb(index, it) },
                                valueRange = -10f..10f,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                            )
                            Text(
                                text = formattedGain,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (gain != 0f && enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(52.dp)
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Bass Boost
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ui_refuerzo_de_graves_sub_bass),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${(bassBoostStrength * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = bassBoostStrength,
                        onValueChange = onBassBoostChange,
                        valueRange = 0f..1f,
                        modifier = Modifier.height(32.dp)
                    )
                }

                // Loudness & Vocal Clarity Boost
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ui_claridad_y_potencia_hd_preamp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${(loudnessBoost * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = loudnessBoost,
                        onValueChange = { studio.latanvillegas.openradio.util.RadioAudioDspEngine.setLoudnessBoost(it) },
                        valueRange = 0f..1f,
                        modifier = Modifier.height(32.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.done))
            }
        }
    )
}

@Composable
fun AddStationOptionsDialog(
    onDismiss: () -> Unit,
    onAddLocal: () -> Unit,
    onOpenRadioBrowserAdd: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ui_anadir_nueva_emisora), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.ui_elige_como_deseas_anadir_la_emisora_de_radio),
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = {
                        onDismiss()
                        onAddLocal()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.scaledIconSize())
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ui_anadir_emisora_personalizada))
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenRadioBrowserAdd()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.scaledIconSize())
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ui_registrar_en_radio_browser))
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
fun AddStationDialog(
    onDismiss: () -> Unit,
    onAddStation: (
        name: String,
        url: String,
        faviconUrl: String,
        genre: String,
        country: String,
        region: String,
        province: String,
        district: String
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var faviconUrl by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var province by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ui_anadir_emisora_personalizada), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.ui_nombre_de_la_emisora)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.ui_url_del_stream_radio_o_tv_en_modo_radio)) },
                    placeholder = { Text("https://... (.m3u8, .mp3, .aac, .pls, .m3u, .mpd)") },
                    supportingText = {
                        Text(
                            stringResource(R.string.ui_soporta_icecast_shoutcast_mp3_aac_ogg_hls_m3u8_dash_mpd_listas_pls_m3u_y_canales_de_tv_en_modo_solo_audio),
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StationLogo(
                        stationName = name.ifBlank { "RD" },
                        stationUrl = url,
                        faviconUrl = faviconUrl,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    OutlinedTextField(
                        value = faviconUrl,
                        onValueChange = { faviconUrl = it },
                        label = { Text(stringResource(R.string.ui_url_del_logotipo_o_web_png_webp_svg_jpg_gif_ico)) },
                        placeholder = { Text(stringResource(R.string.logo_url_example)) },
                        supportingText = {
                            Text(
                                stringResource(R.string.ui_acepta_png_jpg_webp_svg_gif_ico_base64_o_el_dominio_web_de_la_emisora),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text(stringResource(R.string.ui_genero_categoria)) },
                    placeholder = { Text(stringResource(R.string.ui_pop_noticias_rock_salsa)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text(stringResource(R.string.ui_pais)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = region,
                    onValueChange = { region = it },
                    label = { Text(stringResource(R.string.ui_region_estado)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = province,
                    onValueChange = { province = it },
                    label = { Text(stringResource(R.string.ui_provincia_ciudad)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text(stringResource(R.string.ui_distrito)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && url.isNotBlank()) {
                        val cleanedLogo = studio.latanvillegas.openradio.util.LogoImageLoader.sanitizeLogoUrl(faviconUrl)
                        onAddStation(name.trim(), url.trim(), cleanedLogo, genre.trim(), country.trim(), region.trim(), province.trim(), district.trim())
                    }
                },
                enabled = name.isNotBlank() && url.isNotBlank()
            ) {
                Text(stringResource(R.string.ui_guardar))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.ui_cancelar))
            }
        }
    )
}

@Composable
fun SleepTimerDialog(
    currentSecondsLeft: Int?,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit
) {
    val presets = listOf(5, 10, 15, 30, 45, 60, 90, 120)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.scaledIconSize())
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.sleep_timer_title), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (currentSecondsLeft != null && currentSecondsLeft > 0) {
                    Text(
                        text = stringResource(R.string.time_remaining, formatTimeLeft(currentSecondsLeft)),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(
                        onClick = { onSelectMinutes(0) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.ui_cancelar_temporizador))
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Text(stringResource(R.string.ui_selecciona_cuando_detener_la_reproduccion), style = MaterialTheme.typography.bodySmall)

                presets.chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { minutes ->
                            FilledTonalButton(
                                onClick = { onSelectMinutes(minutes) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Text("${minutes}m")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.ui_cerrar))
            }
        }
    )
}

@Composable
private fun localizedPresetName(preset: String): String = when (preset) {
    "Normal" -> stringResource(R.string.preset_normal)
    "Cumbia / Tropical" -> stringResource(R.string.preset_cumbia)
    "Voz / Noticias" -> stringResource(R.string.preset_voice)
    "Clásica" -> stringResource(R.string.preset_classical)
    "Jazz / Acústico" -> stringResource(R.string.preset_jazz)
    "Extra Graves" -> stringResource(R.string.preset_bass)
    "Personalizado" -> stringResource(R.string.preset_custom)
    else -> preset
}
