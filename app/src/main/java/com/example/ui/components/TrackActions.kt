package com.example.ui.components

import com.example.data.appString

import com.example.data.SettingKey
import com.example.ui.theme.LocalAdvancedSettings

import androidx.compose.material3.MaterialTheme

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.ui.stringResource
import com.example.R

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.stationMarquee(): Modifier =
    if (LocalStationAnimationsEnabled.current) basicMarquee() else this

internal fun trackClipboardText(title: String?, artist: String?, album: String?): String =
    listOfNotNull(title, artist, album)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .joinToString(" • ")

@Composable
internal fun CopyTrackButton(title: String?, artist: String?, album: String?, modifier: Modifier = Modifier) {
    val text = when (LocalAdvancedSettings.current[SettingKey.COPY_FORMAT]) {
        "title" -> trackClipboardText(title, null, null)
        "title_artist" -> trackClipboardText(title, artist, null)
        else -> trackClipboardText(title, artist, album)
    }

    val context = LocalContext.current
    val label = stringResource(R.string.copy_track)
    IconButton(
        onClick = {
            if (text.isBlank()) {
                Toast.makeText(context, context.appString(R.string.track_metadata_unavailable), Toast.LENGTH_SHORT).show()
                return@IconButton
            }
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            if (Build.VERSION.SDK_INT < 33) {
                Toast.makeText(context, context.appString(R.string.track_copied), Toast.LENGTH_SHORT).show()
            }
        },
        modifier = modifier.size(48.dp).testTag("copy_track")
    ) {
        Icon(Icons.Default.ContentCopy, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
    }
}
