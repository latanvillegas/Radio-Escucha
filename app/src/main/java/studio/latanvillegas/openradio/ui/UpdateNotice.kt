package studio.latanvillegas.openradio.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.latanvillegas.openradio.R
import studio.latanvillegas.openradio.data.AppUpdateCoordinator
import studio.latanvillegas.openradio.data.OPENRADIO_PROJECT
import studio.latanvillegas.openradio.data.UpdateStatus
import studio.latanvillegas.openradio.data.appString

internal val LocalAppUpdates = compositionLocalOf<AppUpdateCoordinator?> { null }

internal fun shareOpenRadio(context: Context) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "OpenRadio — $OPENRADIO_PROJECT/releases/latest")
    }
    runCatching { context.startActivity(Intent.createChooser(intent, context.appString(R.string.settings_share_app))) }
        .onFailure { Toast.makeText(context, context.appString(R.string.settings_link_error), Toast.LENGTH_SHORT).show() }
}

@Composable
internal fun UpdateNotice(showStatus: Boolean) {
    val coordinator = LocalAppUpdates.current ?: return
    val status by coordinator.status.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    val context = LocalContext.current
    fun open(url: String) {
        runCatching { uri.openUri(url) }.onFailure {
            Toast.makeText(context, context.appString(R.string.settings_link_error), Toast.LENGTH_SHORT).show()
        }
    }
    when (val current = status) {
        is UpdateStatus.Available -> Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.update_available, current.release.tag.removePrefix("v")),
                    style = MaterialTheme.typography.titleSmall)
                if (current.release.notes.isNotBlank()) Text(current.release.notes, style = MaterialTheme.typography.bodySmall, maxLines = 4)
                TextButton(onClick = { open(current.release.url) }) { Text(stringResource(R.string.update_open)) }
                TextButton(onClick = { coordinator.omit(current.release) }) { Text(stringResource(R.string.update_skip)) }
            }
        }
        UpdateStatus.Checking -> if (showStatus) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(stringResource(R.string.update_checking), Modifier.padding(12.dp))
        }
        UpdateStatus.Current -> if (showStatus) Text(stringResource(R.string.update_current), Modifier.padding(12.dp))
        UpdateStatus.Failed -> if (showStatus) Text(stringResource(R.string.update_failed), Modifier.padding(12.dp))
        UpdateStatus.TestBuild -> if (showStatus) Text(stringResource(R.string.update_test_build), Modifier.padding(12.dp))
        UpdateStatus.StoreManaged -> if (showStatus) {
            Text(stringResource(R.string.update_store_managed), Modifier.padding(12.dp))
            coordinator.storeUrl?.let { url -> TextButton(onClick = { open(url) }) { Text(stringResource(R.string.update_open_store)) } }
        }
        UpdateStatus.Idle -> Unit
    }
}
