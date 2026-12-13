package studio.latanvillegas.openradio.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import studio.latanvillegas.openradio.data.LanguagePack
import studio.latanvillegas.openradio.data.LanguagePacks

internal val LocalLanguagePack = staticCompositionLocalOf<LanguagePack?> { null }

@Composable
internal fun stringResource(@StringRes id: Int, vararg formatArgs: Any): String {
    // Observe native configuration changes as well as external pack changes.
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val pack = LocalLanguagePack.current
    return androidx.compose.runtime.remember(configuration, context, pack, id, *formatArgs) {
        LanguagePacks.text(context, pack, id, *formatArgs)
    }
}
