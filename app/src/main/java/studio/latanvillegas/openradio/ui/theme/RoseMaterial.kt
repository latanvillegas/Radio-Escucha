package studio.latanvillegas.openradio.ui.theme

import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Static, layered nacre and satin lighting. No frame clock or full-screen bitmap. */
internal fun roseSurfaceStops(spec: PaperThemeSpec, base: Color, page: Boolean): List<Color> {
    val highlight = if (base.luminance() < 0.179f) {
        if (spec.dark) 0.065f else 0.075f
    } else 0.22f
    return listOf(
        lerp(base, Color.White, highlight),
        lerp(base, spec.layer, if (page) 0.16f else 0.07f),
        lerp(base, Color.White, highlight * 0.52f),
        lerp(base, spec.shadow, if (page) 0.12f else 0.16f),
        if (page) spec.lower else base
    )
}

/** Bounded lighting for the corner fabric; all folds are filled surfaces, not outlines.
 * Keep the contrast against page ink even in decorative regions.
 */
internal fun roseFoldColors(spec: PaperThemeSpec): List<Color> = listOf(
    lerp(spec.layer, Color.White, if (spec.dark) 0.025f else 0.35f),
    lerp(spec.layer, spec.accent, if (spec.dark) 0.20f else 0.15f),
    lerp(spec.layer, spec.shadow, if (spec.dark) 0.24f else 0.08f)
)

internal fun Modifier.roseMaterial(spec: PaperThemeSpec, base: Color, page: Boolean = false): Modifier =
    drawWithCache {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        val stops = roseSurfaceStops(spec, base, page)
        val satin = Brush.linearGradient(
            0f to stops[0], 0.26f to stops[1], 0.49f to stops[2],
            0.84f to stops[3], 1f to stops[4],
            start = Offset.Zero, end = Offset(w * 0.30f, h)
        )
        val reflection = Brush.radialGradient(
            listOf(Color.White.copy(alpha = if (spec.dark) 0.025f else 0.12f), Color.Transparent),
            center = Offset(w * 0.22f, h * 0.08f), radius = maxOf(w, h) * 0.72f
        )
        val grain = ShaderBrush(ImageShader(grainImage, TileMode.Repeated, TileMode.Repeated))

        // The reference has flowing folds in the corners, not a line across the header.
        // Limit their depth for tall portrait panes and wide landscape layouts.
        val depth = minOf(w * 0.20f, h * 0.145f).coerceAtLeast(1f)
        fun corner(top: Boolean, offset: Float): Path = Path().apply {
            if (top) {
                moveTo(w * 0.31f, 0f)
                cubicTo(w * 0.57f, depth * (0.98f + offset),
                    w * 0.73f, depth * (0.10f + offset), w, depth * (0.30f + offset))
                lineTo(w, 0f)
            } else {
                moveTo(0f, h - depth * (0.12f + offset))
                cubicTo(w * 0.40f, h - depth * (-0.08f + offset),
                    w * 0.71f, h - depth * (0.92f + offset), w, h - depth * (0.72f + offset))
                lineTo(w, h)
                lineTo(0f, h)
            }
            close()
        }

        // Cached nested shapes create the highlights and contact shadows of folded satin.
        // Neither path geometry nor paint is recreated in onDrawBehind.
        val topLayers = if (page) listOf(0.22f, 0.15f, 0.06f, 0f).map { corner(true, it) } else emptyList()
        val bottomLayers = if (page) listOf(0.22f, 0.15f, 0.06f, 0f).map { corner(false, it) } else emptyList()
        val colors = roseFoldColors(spec)
        fun foldBrush(top: Boolean, variant: Int): Brush {
            val start = if (top) 0f else h - depth * 1.25f
            val end = if (top) depth * 1.25f else h
            val c = if (variant == 0) listOf(colors[2], colors[0], colors[1], colors[2])
                else listOf(colors[1], colors[2], colors[0], colors[1])
            return Brush.verticalGradient(c, startY = start, endY = end)
        }
        val topOuter = if (page) foldBrush(true, 0) else null
        val topInner = if (page) foldBrush(true, 1) else null
        val bottomOuter = if (page) foldBrush(false, 0) else null
        val bottomInner = if (page) foldBrush(false, 1) else null
        val topShade = if (page) Brush.verticalGradient(
            listOf(spec.shadow.copy(alpha = 0.28f), Color.Transparent),
            startY = 0f, endY = depth * 1.25f
        ) else null
        val bottomShade = if (page) Brush.verticalGradient(
            listOf(Color.Transparent, spec.shadow.copy(alpha = 0.27f)),
            startY = h - depth * 1.25f, endY = h
        ) else null
        // Restrained warm highlights, blended into the fabric instead of bright gold strokes.
        val rimLight = lerp(spec.edge, colors[0], 0.68f).copy(alpha = if (spec.dark) 0.37f else 0.49f)

        // Fine botanical engraving stays near the lower corner.
        val botanical = if (page) Path().apply {
            val x = w * 0.025f
            val y = h * 0.94f
            val unit = minOf(w, h) * 0.027f
            moveTo(x, y)
            quadraticTo(x + unit * 0.12f, y - unit * 1.65f, x + unit * 1.1f, y - unit * 3.0f)
            for (i in 0..2) {
                val bx = x + unit * (0.12f + 0.23f * i)
                val by = y - unit * (0.55f + 0.65f * i)
                val side = if (i % 2 == 0) 1f else -1f
                moveTo(bx, by)
                quadraticTo(bx + side * unit * 0.70f, by - unit * 0.12f, bx + side * unit * 0.94f, by - unit)
                quadraticTo(bx + side * unit * 0.10f, by - unit * 0.68f, bx, by)
            }
        } else null

        onDrawBehind {
            drawRect(satin)
            drawRect(reflection)
            if (page && topOuter != null && topInner != null && bottomOuter != null &&
                bottomInner != null && topShade != null && bottomShade != null) {
                drawPath(topLayers[0], topShade)
                drawPath(bottomLayers[0], bottomShade)
                drawPath(topLayers[1], topOuter, alpha = 0.78f)
                drawPath(bottomLayers[1], bottomOuter, alpha = 0.86f)
                drawPath(topLayers[2], rimLight)
                drawPath(bottomLayers[2], rimLight)
                drawPath(topLayers[3], topInner, alpha = 0.94f)
                drawPath(bottomLayers[3], bottomInner, alpha = 0.94f)
                if (botanical != null) drawPath(botanical, spec.edge.copy(alpha = 0.31f),
                    style = Stroke(0.65.dp.toPx()))
            }
            drawRect(grain, alpha = spec.grain)
        }
    }

@Composable
internal fun Modifier.roseRaisedSurface(
    spec: PaperThemeSpec, shape: Shape, base: Color, selected: Boolean, elevation: Dp
): Modifier {
    val lift = (elevation + if (selected) 1.dp else 0.dp).coerceIn(1.dp, 6.dp)
    val surface = shadow(lift, shape, ambientColor = spec.shadow, spotColor = spec.shadow)
        .clip(shape)
        .roseMaterial(spec, base)
    // Rectangular navigation and low-elevation filter chips already have their own
    // visual boundaries; avoid the bright frame and overlapping double borders.
    if (shape == RectangleShape || elevation <= 1.dp) return surface
    val rim = Brush.verticalGradient(
        0f to lerp(base, Color.White, 0.55f).copy(alpha = if (spec.dark) 0.38f else 0.85f),
        0.33f to lerp(base, spec.edge, 0.32f).copy(alpha = 0.46f),
        0.72f to lerp(base, spec.edge, 0.20f).copy(alpha = 0.35f),
        1f to spec.shadow.copy(alpha = if (selected) 0.48f else 0.26f)
    )
    return surface.border(if (selected) 0.9.dp else 0.65.dp, rim, shape)
}
