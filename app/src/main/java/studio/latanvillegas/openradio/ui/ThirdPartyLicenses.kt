package studio.latanvillegas.openradio.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import studio.latanvillegas.openradio.R
import java.io.IOException

// Ordered, bundled documents: never fetch licenses from a network at runtime.
private val licenseFiles = listOf(
    "NOTICE.txt",
    "OpenRadio-MIT.txt",
    "runtime-inventory.tsv",
    "copyrights.txt",
    "Apache-2.0.txt",
    "BSD-3-Clause.txt",
    "Coil-2.7.0-LICENSE.txt",
    "Coroutines-1.11.0-LICENSE.txt",
    "AndroidSVG-1.4-LICENSE.txt",
    "Java-annotations-23.0.0-LICENSE.txt",
    "Kotlin-1.8.21-1.9.0-COPYRIGHT.txt",
    "Kotlin-2.4.21-COPYRIGHT.txt",
    "Protobuf-upstream-reference.txt"
)

internal fun readThirdPartyLicenseBlocks(context: Context): List<String> = buildList {
    for (file in licenseFiles) {
        add(file)
        context.assets.open("third_party/$file").bufferedReader(Charsets.UTF_8).use { reader ->
            reader.lineSequence().chunked(12).forEach { lines -> add(lines.joinToString("\n")) }
        }
    }
}

@Composable
internal fun ThirdPartyLicensesDialog(onDismiss: () -> Unit) {
    val app = LocalContext.current.applicationContext
    val loaded by produceState<Result<List<String>>?>(initialValue = null, key1 = app) {
        value = try {
            Result.success(withContext(Dispatchers.IO) { readThirdPartyLicenseBlocks(app) })
        } catch (error: IOException) {
            Result.failure(error)
        }
    }
    val result = loaded
    AlertDialog(
        modifier = Modifier.testTag("third_party_licenses"),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_licenses)) },
        text = {
            when {
                result == null -> CircularProgressIndicator()
                result.isFailure -> Text(stringResource(R.string.settings_error))
                else -> LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)
                        .testTag("third_party_license_text"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(result.getOrThrow()) { block ->
                        Text(block, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("third_party_licenses_close")) {
                Text(stringResource(R.string.ui_cerrar))
            }
        }
    )
}
