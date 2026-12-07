package com.example.ui

import com.example.data.AppLanguage
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

import androidx.compose.ui.res.stringResource
import com.example.R

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppFontSize
import com.example.data.AppIconSize
import com.example.data.AppTheme
import com.example.ui.theme.Surface3D
import com.example.ui.theme.card3D
import com.example.ui.theme.glassCircle3D

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    currentLanguage: AppLanguage = AppLanguage.SYSTEM,
    onLanguageChange: (AppLanguage) -> Unit = {}
) {
    val currentTheme by viewModel.appTheme.collectAsStateWithLifecycle()
    val currentFontSize by viewModel.appFontSize.collectAsStateWithLifecycle()
    val currentIconSize by viewModel.appIconSize.collectAsStateWithLifecycle()
    val stationAnimationsEnabled by viewModel.stationAnimationsEnabled.collectAsStateWithLifecycle()

    val animationsLabel = stringResource(R.string.station_animations)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ui_ajustes_3d), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(36.dp)
                            .glassCircle3D(elevation = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.ui_atras)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = Color.Transparent,
        modifier = Modifier.background(Surface3D.ambientScreenBrush())
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SettingsSection(title = stringResource(R.string.settings_language)) {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { language ->
                        SelectionOption(
                            title = stringResource(when (language) {
                                AppLanguage.SYSTEM -> R.string.language_system
                                AppLanguage.SPANISH -> R.string.language_spanish
                                AppLanguage.ENGLISH -> R.string.language_english
                            }),
                            isSelected = currentLanguage == language,
                            onClick = { onLanguageChange(language) }
                        )
                    }
                }
            }

            // Theme section
            SettingsSection(title = stringResource(R.string.ui_tema_visual_y_colores_3d)) {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTheme.entries.forEach { theme ->
                        SelectionOption(
                            title = stringResource(when (theme) {
                                AppTheme.COSMICO -> R.string.theme_cosmico
                                AppTheme.AMOLED -> R.string.theme_amoled
                                AppTheme.MEDIANOCHE_AZUL -> R.string.theme_medianoche_azul
                                AppTheme.AMBAR_CALIDO -> R.string.theme_ambar_calido
                                AppTheme.ESMERALDA_3D -> R.string.theme_esmeralda_3d
                                AppTheme.CYBER_NEON_3D -> R.string.theme_cyber_neon_3d
                                AppTheme.AMOLED_PURE -> R.string.theme_amoled_pure
                                AppTheme.ELECTRIC_BLUE -> R.string.theme_electric_blue
                                AppTheme.VIVID_FUCHSIA -> R.string.theme_vivid_fuchsia
                                AppTheme.VIVID_LIME -> R.string.theme_vivid_lime
                                AppTheme.VIVID_SUNSET -> R.string.theme_vivid_sunset
                                AppTheme.VIVID_VIOLET -> R.string.theme_vivid_violet
                            }),
                            isSelected = theme == currentTheme,
                            onClick = { viewModel.setTheme(theme) }
                        )
                    }
                }
            }

            // Font Size section
            SettingsSection(title = stringResource(R.string.ui_tamano_de_fuente)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppFontSize.entries.forEach { size ->
                        CompactSelectionOption(
                            title = stringResource(when (size) {
                                AppFontSize.PEQUENO -> R.string.size_small
                                AppFontSize.NORMAL -> R.string.size_normal
                                AppFontSize.GRANDE -> R.string.size_large
                                AppFontSize.MUY_GRANDE -> R.string.size_extra_large
                            }),
                            isSelected = size == currentFontSize,
                            onClick = { viewModel.setFontSize(size) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Icon Size section
            SettingsSection(title = stringResource(R.string.ui_tamano_de_iconos)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppIconSize.entries.forEach { size ->
                        CompactSelectionOption(
                            title = stringResource(when (size) {
                                AppIconSize.PEQUENO -> R.string.size_small
                                AppIconSize.NORMAL -> R.string.size_normal
                                AppIconSize.GRANDE -> R.string.size_large_icon
                            }),
                            isSelected = size == currentIconSize,
                            onClick = { viewModel.setIconSize(size) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.station_animations)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(stringResource(R.string.station_animations_description), modifier = Modifier.weight(1f))
                    Switch(
                        checked = stationAnimationsEnabled,
                        onCheckedChange = viewModel::setStationAnimationsEnabled,
                        modifier = Modifier.semantics { contentDescription = animationsLabel }
                    )
                }
            }

            // About section
            SettingsSection(title = stringResource(R.string.ui_acerca_de)) {
                SettingsInfoItem(
                    icon = Icons.Default.Info,
                    title = "OpenRadio 3D",
                    value = stringResource(R.string.ui_version_1_3_0)
                )
            }
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        content()
    }
}

@Composable
fun SelectionOption(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .card3D(
                shape = RoundedCornerShape(14.dp),
                isSelectedOrPlaying = isSelected,
                elevation = if (isSelected) 8.dp else 3.dp
            )
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun CompactSelectionOption(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .card3D(
                shape = RoundedCornerShape(12.dp),
                isSelectedOrPlaying = isSelected,
                elevation = if (isSelected) 7.dp else 3.dp
            )
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SettingsInfoItem(
    icon: ImageVector,
    title: String,
    value: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .card3D(shape = RoundedCornerShape(14.dp), isSelectedOrPlaying = false, elevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
