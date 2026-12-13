package studio.latanvillegas.openradio.ui.components

import studio.latanvillegas.openradio.ui.theme.LocalImageDownloadsAllowed
import studio.latanvillegas.openradio.ui.theme.LocalAdvancedSettings
import studio.latanvillegas.openradio.data.StationLogoIdentity
import studio.latanvillegas.openradio.data.StationLogoResolver
import studio.latanvillegas.openradio.data.StationLogoMatch
import studio.latanvillegas.openradio.data.allowExternalLookup
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf

import studio.latanvillegas.openradio.ui.theme.LocalFlatTheme
import androidx.compose.ui.graphics.SolidColor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import studio.latanvillegas.openradio.util.LogoImageLoader
import kotlin.math.abs

private val Fallback3DGradients = listOf(
    listOf(Color(0xFF93C5FD), Color(0xFF6366F1), Color(0xFF4C1D95)),
    listOf(Color(0xFFF9A8D4), Color(0xFFEC4899), Color(0xFF881337)),
    listOf(Color(0xFF7DD3FC), Color(0xFF0EA5E9), Color(0xFF1E3A8A)),
    listOf(Color(0xFF6EE7B7), Color(0xFF10B981), Color(0xFF064E3B)),
    listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFF7C2D12)),
    listOf(Color(0xFFD8B4FE), Color(0xFFA855F7), Color(0xFF3B0764))
)

private val LogoRim3DBrush = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.55f),
        Color.White.copy(alpha = 0.14f),
        Color.Black.copy(alpha = 0.55f)
    ),
    start = Offset(0f, 0f),
    end = Offset(160f, 160f)
)

@Composable
fun StationLogo(
    stationName: String,
    stationUrl: String,
    faviconUrl: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    trackArtworkUrl: String? = null,
    stationSource: String? = null,
    stationSourceId: String? = null,
    discoverLogo: Boolean = false
) {
    val context = LocalContext.current
    val allowImages = LocalImageDownloadsAllowed.current
    val flat = LocalFlatTheme.current
    val identity = remember(stationName, stationUrl, stationSource, stationSourceId) {
        StationLogoIdentity(stationName, stationUrl, stationSource, stationSourceId)
    }
    // Discovery logos are images, not song metadata. Respect the image settings,
    // but never require the independent music information switch for public logos.
    val allowLookup = allowImages && (discoverLogo || LocalAdvancedSettings.current.allowExternalLookup(context))
    val publicFallbacks = allowLookup && StationLogoMatch.publicCatalog(identity)
    val candidateUrls = remember(faviconUrl, stationUrl, allowImages, trackArtworkUrl, publicFallbacks,
        discoverLogo, stationSource, allowLookup) {
        if (allowImages) {
            val logos = if (discoverLogo)
                LogoImageLoader.buildDiscoverCandidateUrls(faviconUrl, stationSource, allowLookup)
            else LogoImageLoader.buildCandidateUrls(faviconUrl, stationUrl, publicFallbacks, allowStationWebsite = true)
            (LogoImageLoader.buildTrackArtworkCandidates(trackArtworkUrl.orEmpty()) + logos).distinct()
        } else emptyList()
    }
    var candidateIndex by remember(candidateUrls, identity) { mutableIntStateOf(0) }
    var recoveredUrl by remember(candidateUrls, identity, allowLookup) { mutableStateOf<String?>(null) }
    LaunchedEffect(identity, candidateUrls, candidateIndex, allowLookup) {
        if (allowLookup && candidateIndex == candidateUrls.size) {
            recoveredUrl = StationLogoResolver.resolve(identity)?.takeUnless { it in candidateUrls }
        }
    }
    val recoveredCandidates = remember(recoveredUrl, publicFallbacks, candidateUrls, discoverLogo,
        stationSource, allowLookup) {
        recoveredUrl?.let {
            if (discoverLogo) LogoImageLoader.buildDiscoverCandidateUrls(it, stationSource, allowLookup)
            else LogoImageLoader.buildCandidateUrls(it, allowPublicFallbacks = publicFallbacks)
        }.orEmpty().filterNot { it in candidateUrls }
    }
    val activeUrl = candidateUrls.getOrNull(candidateIndex)
        ?: recoveredCandidates.getOrNull(candidateIndex - candidateUrls.size)?.takeIf { allowLookup }

    val gradientColors = remember(stationName) {
        Fallback3DGradients[(stationName.hashCode() and Int.MAX_VALUE) % Fallback3DGradients.size]
    }
    val initials = remember(stationName) {
        stationName
            .split(" ", "-", ".")
            .filter { it.isNotBlank() && it[0].isLetterOrDigit() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { stationName.trim().take(2).uppercase() }
    }

    val customImageLoader = remember(context) { LogoImageLoader.get(context) }

    val imageRequest = remember(activeUrl, context) {
        activeUrl?.let { LogoImageLoader.request(context, it) }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (flat) SolidColor(MaterialTheme.colorScheme.primaryContainer) else Brush.linearGradient(
                    colors = gradientColors,
                    start = Offset(0f, 0f),
                    end = Offset(160f, 160f)
                )
            )
            .border(BorderStroke(1.dp, if (flat) SolidColor(MaterialTheme.colorScheme.outline) else LogoRim3DBrush), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (imageRequest != null) {
            val requestedIndex = candidateIndex
            AsyncImage(
                model = imageRequest,
                imageLoader = customImageLoader,
                contentDescription = contentDescription,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentScale = ContentScale.Crop,
                onError = {
                    if (candidateIndex == requestedIndex) candidateIndex += 1
                }
            )
        } else {
            if (initials.isNotEmpty()) {
                Text(
                    text = initials,
                    modifier = if (contentDescription == null) Modifier.clearAndSetSemantics {} else Modifier,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (flat) MaterialTheme.colorScheme.onPrimaryContainer else Color.White
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Radio,
                    contentDescription = contentDescription,
                    tint = if (flat) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
