package studio.latanvillegas.openradio.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import java.io.File

/** Activity-result launch failures must not escape a UI click handler. */
internal fun tryDocumentLaunch(launch: () -> Unit): Boolean = try {
    launch()
    true
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: RuntimeException) {
    // No paths, stream URLs, or exception messages in the log.
    Log.w("OpenRadioExport", "Document picker unavailable: " + failure.javaClass.simpleName)
    false
}

/** Explicit user-initiated fallback when the Storage Access Framework cannot launch. */
// A concrete FileProvider subclass avoids platform-specific base-provider issues.
class ExportFileProvider : FileProvider()

internal object SharedStationExport {
    enum class Format(val suffix: String, val mime: String) {
        JSON(".json", "application/json"),
        M3U(".m3u", "audio/x-mpegurl")
    }

    // Run on IO. The manifest exposes only this cache subdirectory, never the database.
    fun prepare(context: Context, format: Format, text: String): Intent {
        val app = context.applicationContext
        val folder = File(app.cacheDir, "shared_exports").canonicalFile
        check(folder.isDirectory || folder.mkdirs())
        val cutoff = System.currentTimeMillis() - 24L * 60 * 60 * 1000
        folder.listFiles()?.filter { it.isFile && it.name.startsWith("station-export-") &&
            it.lastModified() < cutoff }?.forEach { it.delete() }
        val file = File.createTempFile("station-export-", format.suffix, folder)
        try {
            file.writeText(text, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(app, app.packageName + ".fileprovider", file.canonicalFile)
            val share = Intent(Intent.ACTION_SEND).apply {
                type = format.mime
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri("OpenRadio", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            // User must choose a destination. Do not grant write permission.
            return Intent.createChooser(share, "OpenRadio").apply {
                clipData = share.clipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }
}
