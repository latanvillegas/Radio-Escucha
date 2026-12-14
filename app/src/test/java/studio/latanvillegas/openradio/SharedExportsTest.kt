package studio.latanvillegas.openradio

import android.content.Context
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import org.junit.Before
import org.robolectric.Robolectric
import studio.latanvillegas.openradio.ui.ExportFileProvider
import android.net.Uri
import studio.latanvillegas.openradio.ui.SharedStationExport
import studio.latanvillegas.openradio.ui.tryDocumentLaunch
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SharedExportsTest {
    @Before fun initializeActualProviderForEachSandbox() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val authority = context.packageName + ".fileprovider"
        val info = requireNotNull(context.packageManager.resolveContentProvider(authority, PackageManager.GET_META_DATA))
        assertFalse(info.exported)
        assertTrue(info.grantUriPermissions)
        // Fresh provider lifecycle clears AndroidX path cache across Robolectric sandboxes.
        Robolectric.buildContentProvider(ExportFileProvider::class.java).create(info)
    }

    @Test fun pickerLaunchFailureIsContainedAndReported() {
        assertTrue(tryDocumentLaunch {})
        assertFalse(tryDocumentLaunch { throw ActivityNotFoundException("No picker") })
        assertFalse(tryDocumentLaunch { throw SecurityException("Denied") })
        assertFalse(tryDocumentLaunch { throw IllegalStateException("Not registered") })
    }

    @Suppress("DEPRECATION")
    @Test fun bothFormatsUseReadOnlyContentUrisAndPreserveExportBytes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for ((format, payload) in listOf(
            SharedStationExport.Format.JSON to "[]",
            SharedStationExport.Format.M3U to "#EXTM3U\nhttps://example.org/live\n"
        )) {
            val chooser = SharedStationExport.prepare(context, format, payload)
            assertEquals(Intent.ACTION_CHOOSER, chooser.action)
            val share = requireNotNull(chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT))
            assertEquals(Intent.ACTION_SEND, share.action)
            assertEquals(format.mime, share.type)
            val uri = requireNotNull(share.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
            assertEquals("content", uri.scheme)
            assertEquals(context.packageName + ".fileprovider", uri.authority)
            assertTrue(uri.lastPathSegment.orEmpty().endsWith(format.suffix))
            assertEquals(uri, share.clipData?.getItemAt(0)?.uri)
            assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION,
                share.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
            assertEquals(0, share.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            assertEquals(payload, requireNotNull(context.contentResolver.openInputStream(uri))
                .bufferedReader(Charsets.UTF_8).use { it.readText() })
        }
    }

    @Test fun onlyDedicatedExportFolderCanReceiveAContentUri() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val folder = File(context.cacheDir, "shared_exports").apply { mkdirs() }
        val shared = File.createTempFile("favorites-", ".json", folder)
        val privateFile = File.createTempFile("private-", ".json", context.cacheDir)
        try {
            val authority = context.packageName + ".fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, shared)
            assertEquals("content", uri.scheme)
            assertEquals(authority, uri.authority)
            assertTrue(runCatching { FileProvider.getUriForFile(context, authority, privateFile) }.isFailure)
        } finally {
            shared.delete()
            privateFile.delete()
        }
    }
}
