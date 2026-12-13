package studio.latanvillegas.openradio

import android.content.Context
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
