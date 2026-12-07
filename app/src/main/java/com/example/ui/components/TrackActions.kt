package com.example.ui.components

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
import androidx.compose.ui.res.stringResource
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
internal fun CopyTrackButton(title: String?, artist: String?, album: String?) {
    val text = trackClipboardText(title, artist, album)
    if (text.isBlank()) return
    val context = LocalContext.current
    val label = stringResource(R.string.copy_track)
    IconButton(
        onClick = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            if (Build.VERSION.SDK_INT < 33) {
                Toast.makeText(context, R.string.track_copied, Toast.LENGTH_SHORT).show()
            }
        },
        modifier = Modifier.testTag("copy_track")
    ) {
        Icon(Icons.Default.ContentCopy, contentDescription = label, modifier = Modifier.size(18.dp))
    }
}
