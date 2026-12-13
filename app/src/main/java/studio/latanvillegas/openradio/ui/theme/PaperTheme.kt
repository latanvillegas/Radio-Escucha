package studio.latanvillegas.openradio.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import studio.latanvillegas.openradio.data.AppTheme
import kotlin.math.roundToInt

/** Visual material only: no changes to layout, playback, preferences or network activity. */
@Immutable
internal data class PaperThemeSpec(
    val background: Color,
    val lower: Color,
    val sheet: Color,
    val layer: Color,
    val ink: Color,
    val mutedInk: Color,
    val accent: Color,
    val edge: Color,
    val shadow: Color,
    val grain: Float,
    val patina: Float,
    val modern: Boolean = false,
    val rose: Boolean = false,
    val dark: Boolean = false
) {
    fun scheme(): ColorScheme = lightColorScheme(
        primary = accent, onPrimary = Color.White,
        primaryContainer = layer, onPrimaryContainer = ink,
        secondary = mutedInk, onSecondary = Color.White,
        secondaryContainer = layer, onSecondaryContainer = ink,
        tertiary = accent, onTertiary = Color.White,
        tertiaryContainer = layer, onTertiaryContainer = ink,
        background = background, onBackground = ink,
        surface = sheet, onSurface = ink,
        surfaceVariant = layer, onSurfaceVariant = mutedInk,
        outline = edge, outlineVariant = lerp(edge, sheet, 0.45f),
        surfaceTint = Color.Transparent, surfaceBright = sheet, surfaceDim = lower,
        surfaceContainerLowest = sheet, surfaceContainerLow = sheet,
        surfaceContainer = sheet, surfaceContainerHigh = layer, surfaceContainerHighest = layer,
        inverseSurface = ink, inverseOnSurface = sheet, inversePrimary = layer
    )
}

private val softSepia = PaperThemeSpec(
    background = Color(0xFFF0DFC6), lower = Color(0xFFE2C49E),
    sheet = Color(0xFFF4E3C9), layer = Color(0xFFE8CFAB),
    ink = Color(0xFF382116), mutedInk = Color(0xFF63422D),
    accent = Color(0xFF754222), edge = Color(0xFF916B47), shadow = Color(0xFF81512F),
    grain = 0.85f, patina = 0.14f
)
private val amberSepia = PaperThemeSpec(
    background = Color(0xFFF4CB80), lower = Color(0xFFE1A44F),
    sheet = Color(0xFFF8D99D), layer = Color(0xFFECC078),
    ink = Color(0xFF40210D), mutedInk = Color(0xFF50300F),
    accent = Color(0xFF854016), edge = Color(0xFF95602B), shadow = Color(0xFF905320),
    grain = 1f, patina = 0.23f
)
private val modernPaper = PaperThemeSpec(
    background = Color(0xFFF7F3EC), lower = Color(0xFFEAE1D4),
    sheet = Color(0xFFFCF9F3), layer = Color(0xFFECE1D3),
    ink = Color(0xFF272019), mutedInk = Color(0xFF56483D),
    accent = Color(0xFF805033), edge = Color(0xFF9B8877), shadow = Color(0xFF756150),
    grain = 0.48f, patina = 0.045f, modern = true
)

internal fun paperSpecFor(theme: AppTheme, customPalette: Boolean = false): PaperThemeSpec? =
    if (customPalette) null else when (theme) {
        AppTheme.PAPER_SOFT_SEPIA -> softSepia
        AppTheme.PAPER_AMBER_SEPIA -> amberSepia
        AppTheme.PAPER_MODERN -> modernPaper
        else -> null
    }

internal val LocalPaperTheme = staticCompositionLocalOf<PaperThemeSpec?> { null }

private const val GRAIN_SIDE = 256

/** Deterministic, periodic multi-scale luminance noise plus short cellulose fibres.
 * Only a single 256x256 ARGB tile is retained (256 KiB before renderer overhead).
 */
internal fun paperGrainPixels(): IntArray {
    fun hash(x: Int, y: Int, salt: Int): Float {
        var n = x * 374761393 + y * 668265263 + salt * 1442695041
        n = (n xor (n ushr 13)) * 1274126177
        return ((n xor (n ushr 16)) and 255) / 127.5f - 1f
    }
    fun noise(x: Int, y: Int, step: Int, salt: Int): Float {
        val cells = GRAIN_SIDE / step
        val ix = x / step
        val iy = y / step
        fun smooth(v: Float) = v * v * (3f - 2f * v)
        val fx = smooth((x % step).toFloat() / step)
        val fy = smooth((y % step).toFloat() / step)
        val a = hash(ix, iy, salt)
        val b = hash((ix + 1) % cells, iy, salt)
        val c = hash(ix, (iy + 1) % cells, salt)
        val d = hash((ix + 1) % cells, (iy + 1) % cells, salt)
        val top = a + (b - a) * fx
        val bottom = c + (d - c) * fx
        return top + (bottom - top) * fy
    }
    val values = FloatArray(GRAIN_SIDE * GRAIN_SIDE) { index ->
        val x = index % GRAIN_SIDE
        val y = index / GRAIN_SIDE
        hash(x, y, 1) * 13f + noise(x, y, 4, 2) * 9f + noise(x, y, 32, 3) * 8f
    }
    val random = java.util.Random(0x5041504552L)
    repeat(850) {
        val x = random.nextInt(GRAIN_SIDE)
        val y = random.nextInt(GRAIN_SIDE)
        val length = 2 + random.nextInt(6)
        val direction = random.nextInt(4)
        val amount = if (random.nextBoolean()) 11f else -13f
        repeat(length) { i ->
            val xx = (x + if (direction == 0) 0 else i) % GRAIN_SIDE
            val yy = (y + when (direction) { 1 -> 0; 2 -> i / 2; 3 -> i; else -> i }) % GRAIN_SIDE
            values[yy * GRAIN_SIDE + xx] += amount
        }
    }
    return IntArray(values.size) { i ->
        val value = values[i]
        val alpha = kotlin.math.abs(value).roundToInt().coerceIn(0, 42)
        (alpha shl 24) or (if (value > 0f) 0x00FFFFFF else 0)
    }
}

private val grainImage by lazy {
    Bitmap.createBitmap(paperGrainPixels(), GRAIN_SIDE, GRAIN_SIDE, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** Cached drawing objects; only draws behind content, never over ink or station logos. */
private fun Modifier.paperMaterial(spec: PaperThemeSpec, base: Color, page: Boolean = false): Modifier =
    drawWithCache {
        val shaded = if (page) spec.lower else lerp(base, spec.shadow, 0.06f)
        val highlight = if (spec.rose && spec.dark) 0.035f else 0.12f
        val gradient = Brush.verticalGradient(listOf(lerp(base, Color.White, highlight), base, shaded))
        val radius = size.maxDimension.coerceAtLeast(1f)
        val patina = Brush.radialGradient(
            listOf(Color.Transparent, spec.shadow.copy(alpha = spec.patina)),
            center = Offset(size.width * 0.52f, size.height * 0.42f), radius = radius * 0.78f
        )
        val grain = ShaderBrush(ImageShader(grainImage, TileMode.Repeated, TileMode.Repeated))
        // Sparse folded layers near page corners; never affect measurement or hit targets.
        val fold = Path().apply {
            moveTo(size.width * 0.69f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height * 0.15f)
            quadraticTo(size.width * 0.86f, size.height * 0.045f, size.width * 0.69f, 0f)
            close()
        }
        val lowerFold = Path().apply {
            moveTo(0f, size.height * 0.91f)
            quadraticTo(size.width * 0.35f, size.height, size.width * 0.7f, size.height * 0.975f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        val foldBrush = Brush.linearGradient(
            listOf(spec.sheet.copy(alpha = 0.7f), spec.layer.copy(alpha = 0.32f)),
            start = Offset.Zero, end = Offset(size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
        )
        val roseWave = if (spec.rose && page) Path().apply {
            moveTo(size.width * 0.34f, 0f)
            cubicTo(size.width * 0.70f, size.height * 0.04f, size.width * 0.61f, size.height * 0.13f, size.width, size.height * 0.095f)
            lineTo(size.width, 0f)
            close()
        }
        else null
        val roseRibbon = if (spec.rose && page) Path().apply {
            moveTo(0f, size.height * 0.97f)
            cubicTo(size.width * 0.48f, size.height * 1.015f, size.width * 0.66f, size.height * 0.91f, size.width, size.height * 0.955f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        else null
        val roseRibbonBrush = if (spec.rose && page) Brush.linearGradient(
            listOf(spec.layer, spec.accent, spec.layer),
            start = Offset.Zero, end = Offset(size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
        )
        else null
        onDrawBehind {
            drawRect(gradient)
            if (page) {
                drawRect(patina)
                if (roseWave != null && roseRibbon != null && roseRibbonBrush != null) {
                    drawPath(roseWave, roseRibbonBrush, alpha = 0.18f)
                    drawPath(roseRibbon, roseRibbonBrush, alpha = 0.18f)
                    drawPath(roseWave, spec.edge.copy(alpha = 0.50f), style = Stroke(0.8.dp.toPx()))
                    drawPath(roseRibbon, spec.edge.copy(alpha = 0.50f), style = Stroke(0.8.dp.toPx()))
                } else {
                    drawPath(fold, foldBrush, alpha = if (spec.modern) 1f else 0.42f)
                    drawPath(lowerFold, foldBrush, alpha = if (spec.modern) 0.8f else 0.30f)
                }
            }
            drawRect(grain, alpha = spec.grain)
        }
    }

@Composable
internal fun Modifier.paperScreenBackground(): Modifier {
    val paper = LocalPaperTheme.current
    return if (paper == null) background(Surface3D.ambientScreenBrush())
    else paperMaterial(paper, paper.background, page = true)
}

@Composable
internal fun Modifier.paperRaisedSurface(
    shape: Shape = RoundedCornerShape(16.dp),
    selected: Boolean = false,
    elevation: Dp = 3.dp,
    base: Color? = null
): Modifier {
    val paper = LocalPaperTheme.current ?: return this
    val color = base ?: if (selected) paper.layer else paper.sheet
    val edge = if (selected) MaterialTheme.colorScheme.primary else paper.edge
    val rim = if (paper.rose) Brush.verticalGradient(listOf(paper.edge.copy(alpha = 0.85f), edge.copy(alpha = 0.42f)))
        else Brush.verticalGradient(listOf(lerp(color, Color.White, 0.8f), edge.copy(alpha = 0.65f)))
    return shadow(elevation, shape, ambientColor = paper.shadow, spotColor = paper.shadow)
        .clip(shape)
        .paperMaterial(paper, color)
        .border(if (selected) 1.2.dp else 0.8.dp, rim, shape)
}

@Composable
internal fun Modifier.paperNavigationSurface(): Modifier =
    paperRaisedSurface(shape = RectangleShape, elevation = 2.dp)

@Composable
internal fun Modifier.paperInputSurface(shape: Shape): Modifier {
    val paper = LocalPaperTheme.current ?: return this
    return clip(shape).paperMaterial(paper, paper.sheet)
}

@Composable
internal fun paperHeading(style: TextStyle): TextStyle =
    if (LocalPaperTheme.current?.rose == false) style.copy(fontFamily = FontFamily.Serif) else style
