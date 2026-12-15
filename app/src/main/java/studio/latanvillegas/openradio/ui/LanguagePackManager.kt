package studio.latanvillegas.openradio.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.latanvillegas.openradio.ui.theme.scaledIconSize
import studio.latanvillegas.openradio.R
import studio.latanvillegas.openradio.data.LanguagePack
import studio.latanvillegas.openradio.data.LanguagePackCodec
import studio.latanvillegas.openradio.data.LanguagePacks
import studio.latanvillegas.openradio.data.RemoteLanguageCatalog
import studio.latanvillegas.openradio.data.RemoteLanguageEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LanguagePackManager(onDismiss: () -> Unit) {
    val activityContext = LocalContext.current
    val context = activityContext.applicationContext
    val uriHandler = LocalUriHandler.current
    val state by LanguagePacks.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }
    var preview by remember { mutableStateOf<LanguagePack?>(null) }
    var verifiedHash by remember { mutableStateOf<String?>(null) }
    var remoteCatalog by remember { mutableStateOf<RemoteLanguageCatalog.CatalogSnapshot?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("all") }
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
            verifiedHash = null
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
                Button(onClick = {
                    runOperation(R.string.language_pack_remote_error) {
                        remoteCatalog = withContext(Dispatchers.IO) { RemoteLanguageCatalog.fetchWithCache(context) }
                    }
                }, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("language_pack_remote_catalog")) {
                    Text(stringResource(R.string.language_pack_remote_catalog))
                }
                Text(stringResource(R.string.language_pack_remote_desc), style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = {
                    runCatching { uriHandler.openUri(RemoteLanguageCatalog.PUBLIC_URL) }
                        .onFailure { message = R.string.settings_link_error }
                }, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("language_pack_download")) {
                    Text(stringResource(R.string.language_pack_remote_public))
                }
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

    remoteCatalog?.let { snapshot ->
        val installed = remember(state.installed) { state.installed.associateBy { it.code } }
        val currentHashes = rememberCatalogHashes(snapshot.entries, installed, state.receiptRevision) { pack, sha ->
            LanguagePacks.matchesRemote(context, pack, sha)
        }
        val visible = snapshot.entries.filter { entry ->
            val localName = java.util.Locale.forLanguageTag(entry.code).getDisplayLanguage()
            settingsMatches(query, entry.name, entry.code, localName) && when (filter) {
                "installed" -> entry.code in installed
                "updates" -> entry.code in installed && currentHashes[entry.code] == false
                else -> true
            }
        }
        AlertDialog(
            onDismissRequest = { if (!busy) remoteCatalog = null },
            title = { Text(stringResource(R.string.language_pack_remote_catalog)) },
            text = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (snapshot.offline) Text(stringResource(R.string.settings_catalog_offline),
                        style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(query, { query = it }, singleLine = true,
                        label = { Text(stringResource(R.string.settings_language_search)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.scaledIconSize()) },
                        trailingIcon = {
                            if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.ui_borrar_busqueda), modifier = Modifier.scaledIconSize())
                            }
                        }, modifier = Modifier.fillMaxWidth().testTag("language_catalog_search"))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("all" to R.string.all_genres, "installed" to R.string.settings_language_installed_filter,
                            "updates" to R.string.settings_language_updates_filter).forEach { (id, label) ->
                            FilterChip(selected = filter == id, onClick = { filter = id },
                                label = { Text(stringResource(label), maxLines = 2) }, modifier = Modifier.weight(1f))
                        }
                    }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    message?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
                    LazyColumn(Modifier.heightIn(max = 300.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (visible.isEmpty()) item { Text(stringResource(R.string.language_pack_remote_empty)) }
                        items(visible, key = { it.code }) { entry ->
                            val isInstalled = entry.code in installed
                            val upToDate = currentHashes[entry.code] == true
                            val checking = isInstalled && entry.code !in currentHashes
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(entry.name + " (" + entry.code + ")", style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f))
                                    IconButton(onClick = {
                                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(android.content.Intent.EXTRA_TEXT, RemoteLanguageCatalog.publicPackUrl(entry))
                                        }
                                        runCatching {
                                            activityContext.startActivity(android.content.Intent.createChooser(intent, null))
                                        }.onFailure { message = R.string.settings_link_error }
                                    }, enabled = !busy) {
                                        Icon(Icons.Default.Share, contentDescription = stringResource(R.string.ui_compartir), modifier = Modifier.scaledIconSize())
                                    }
                                }
                                Text(stringResource(R.string.language_pack_coverage, entry.strings, LanguagePacks.totalStrings) +
                                    " · " + String.format(LocalLocale.current.platformLocale, "%.1f KiB", entry.bytes / 1024.0),
                                    style = MaterialTheme.typography.bodySmall)
                                if (isInstalled) Text(stringResource(if (upToDate) R.string.settings_language_current
                                    else R.string.language_pack_remote_installed), style = MaterialTheme.typography.bodySmall)
                                Button(onClick = {
                                    runOperation(R.string.language_pack_remote_error) {
                                        val candidate = withContext(Dispatchers.IO) { RemoteLanguageCatalog.download(entry) }
                                        verifiedHash = entry.sha256
                                        remoteCatalog = null
                                        preview = candidate
                                    }
                                }, enabled = !busy && !upToDate && !checking, modifier = Modifier.fillMaxWidth().testTag("remote_pack_" + entry.code)) {
                                    Text(stringResource(if (upToDate) R.string.settings_language_current else if (isInstalled)
                                        R.string.language_pack_remote_update else R.string.language_pack_remote_download))
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { remoteCatalog = null }, enabled = !busy) { Text(stringResource(R.string.ui_cerrar)) } }
        )
    }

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
                    if (verifiedHash != null) Text(stringResource(R.string.language_pack_remote_verified), color = MaterialTheme.colorScheme.primary)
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
                            LanguagePacks.install(context, candidate, verifiedHash)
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


/** Invalidate old receipts immediately when the catalog or installed packs change.
 * The keyed effect cancels obsolete work, and only the current result is published.
 */
@Composable
internal fun rememberCatalogHashes(
    entries: List<RemoteLanguageEntry>,
    installed: Map<String, LanguagePack>,
    receiptRevision: Long = 0L,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    matches: (LanguagePack, String) -> Boolean
): Map<String, Boolean> {
    // Keep the state object tied to this exact verification generation.
    val hashes = remember(entries, installed, receiptRevision, dispatcher) {
        mutableStateOf<Map<String, Boolean>>(emptyMap())
    }
    val verify by rememberUpdatedState(matches)
    LaunchedEffect(entries, installed, receiptRevision, dispatcher) {
        val checker = verify
        val verified = withContext(dispatcher) {
            entries.associate { entry ->
                entry.code to (installed[entry.code]?.let { checker(it, entry.sha256) } == true)
            }
        }
        hashes.value = verified
    }
    return hashes.value
}
