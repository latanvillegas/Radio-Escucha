package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.LanguagePack
import com.example.data.LanguagePackCodec
import com.example.data.LanguagePacks
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun LanguagePackManager(onDismiss: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val uriHandler = LocalUriHandler.current
    val state by LanguagePacks.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }
    var preview by remember { mutableStateOf<LanguagePack?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    var exportCode by rememberSaveable { mutableStateOf<String?>(null) }

    fun runOperation(error: Int = R.string.language_pack_io_error, operation: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                message = error
            } finally {
                busy = false
            }
        }
    }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runOperation(R.string.language_pack_invalid) {
            preview = withContext(Dispatchers.IO) { LanguagePacks.preview(context, uri) }
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val selected = exportCode
        exportCode = null
        if (uri != null) runOperation {
            withContext(Dispatchers.IO) {
                val bytes = if (selected == null) LanguagePacks.template(context)
                else LanguagePackCodec.encode(LanguagePacks.state.value.installed.first { it.code == selected })
                LanguagePacks.export(context, uri, bytes)
            }
            message = R.string.language_pack_saved
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.language_pack_manage)) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.language_pack_description))
                Text(stringResource(R.string.language_pack_limit), style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = {
                        runCatching { uriHandler.openUri("https://github.com/latanvillegas/Radio-Escucha/tree/dev/language-packs") }
                            .onFailure { message = R.string.settings_link_error }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("language_pack_download")
                ) {
                    Text(stringResource(R.string.language_pack_download))
                }
                Text(stringResource(R.string.language_pack_download_desc), style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                    enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("language_pack_import")) {
                    Text(stringResource(R.string.language_pack_import))
                }
                OutlinedButton(onClick = { exportCode = null; exporter.launch("openradio-language-template.json") },
                    enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("language_pack_template")) {
                    Text(stringResource(R.string.language_pack_template))
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                message?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
                HorizontalDivider()
                Text(stringResource(R.string.language_pack_installed), style = MaterialTheme.typography.titleSmall)
                if (state.installed.isEmpty()) Text(stringResource(R.string.language_pack_empty))
                state.installed.forEach { pack ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(pack.name + " (" + pack.code + ")", style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.language_pack_coverage, pack.translations.size, LanguagePacks.totalStrings),
                            style = MaterialTheme.typography.bodySmall)
                        if (pack.author.isNotBlank()) Text(pack.author, style = MaterialTheme.typography.bodySmall)
                        if (state.activeCode == pack.code) Text(stringResource(R.string.language_pack_active), color = MaterialTheme.colorScheme.primary)
                        else Button(onClick = {
                            runOperation { withContext(Dispatchers.IO) { LanguagePacks.activate(context, pack.code) } }
                        }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.language_pack_apply)) }
                        OutlinedButton(onClick = { exportCode = pack.code; exporter.launch("openradio-${pack.code}.json") },
                            enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.language_pack_export)) }
                        TextButton(onClick = { removing = pack.code }, enabled = !busy) { Text(stringResource(R.string.language_pack_remove)) }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.ui_cerrar)) } }
    )

    preview?.let { candidate ->
        AlertDialog(
            onDismissRequest = { if (!busy) preview = null },
            title = { Text(stringResource(R.string.language_pack_preview)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(candidate.name + " (" + candidate.code + ")", style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.language_pack_coverage, candidate.translations.size, LanguagePacks.totalStrings))
                    Text(stringResource(if (candidate.rtl) R.string.language_pack_rtl else R.string.language_pack_ltr))
                    if (candidate.author.isNotBlank()) Text(candidate.author)
                    Text(stringResource(R.string.language_pack_fallback))
                    if (state.installed.any { it.code == candidate.code }) Text(stringResource(R.string.language_pack_replace))
                    CompositionLocalProvider(LocalLayoutDirection provides if (candidate.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                        Column(Modifier.fillMaxWidth()) {
                            listOf("ui_ajustes", "ui_inicio", "ui_biblioteca").forEach { key ->
                                candidate.translations[key]?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            }
                        }
                    }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    message?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    runOperation {
                        withContext(Dispatchers.IO) {
                            LanguagePacks.install(context, candidate)
                            LanguagePacks.activate(context, candidate.code)
                        }
                        preview = null
                    }
                }, enabled = !busy, modifier = Modifier.testTag("language_pack_install")) {
                    Text(stringResource(R.string.language_pack_install))
                }
            },
            dismissButton = { TextButton(onClick = { preview = null }, enabled = !busy) { Text(stringResource(R.string.ui_cancelar)) } }
        )
    }

    removing?.let { code ->
        val pack = state.installed.firstOrNull { it.code == code }
        if (pack != null) AlertDialog(
            onDismissRequest = { if (!busy) removing = null },
            title = { Text(stringResource(R.string.language_pack_remove)) },
            text = { Text(stringResource(R.string.language_pack_remove_confirm, pack.name)) },
            confirmButton = {
                TextButton(onClick = {
                    runOperation {
                        withContext(Dispatchers.IO) { LanguagePacks.remove(context, code) }
                        removing = null
                    }
                }, enabled = !busy) { Text(stringResource(R.string.settings_confirm)) }
            },
            dismissButton = { TextButton(onClick = { removing = null }, enabled = !busy) { Text(stringResource(R.string.ui_cancelar)) } }
        )
    }
}
