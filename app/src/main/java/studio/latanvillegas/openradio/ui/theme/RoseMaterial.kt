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
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Static satin lighting. No frame clock, blur, full-screen bitmap or animation. */
internal fun roseSurfaceStops(spec: PaperThemeSpec, base: Color, page: Boolean): List<Color> {
    val highlight = if (base.luminance() < 0.179f) {
        if (spec.dark) 0.045f else 0.075f
    } else 0.20f
    return listOf(
        lerp(base, Color.White, highlight),
        lerp(base, spec.layer, if (page) 0.16f else 0.09f),
        lerp(base, Color.White, highlight * 0.4f),
        lerp(base, spec.shadow, if (page) 0.12f else 0.11f),
        if (page) spec.lower else base
    )
}

internal fun Modifier.roseMaterial(spec: PaperThemeSpec, base: Color, page: Boolean = false): Modifier =
    drawWithCache {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        val stops = roseSurfaceStops(spec, base, page)
        val satin = Brush.linearGradient(
            0f to stops[0], 0.24f to stops[1], 0.48f to stops[2],
            0.82f to stops[3], 1f to stops[4],
            start = Offset.Zero, end = Offset(w * 0.45f, h)
        )
        val reflection = Brush.radialGradient(
            listOf(Color.White.copy(alpha = if (spec.dark) 0.035f else 0.18f), Color.Transparent),
            center = Offset(w * 0.18f, h * 0.06f), radius = maxOf(w, h) * 0.68f
        )
        val grain = ShaderBrush(ImageShader(grainImage, TileMode.Repeated, TileMode.Repeated))
        val crest = if (page) Path().apply {
            moveTo(w * 0.26f, 0f)
            cubicTo(w * 0.58f, h * 0.018f, w * 0.66f, h * 0.12f, w, h * 0.068f)
        } else null
        val hem = if (page) Path().apply {
            moveTo(0f, h * 0.975f)
            cubicTo(w * 0.34f, h * 1.015f, w * 0.65f, h * 0.875f, w, h * 0.94f)
        } else null
        val upperBand = if (page) Path().apply {
            addPath(requireNotNull(crest))
            lineTo(w, 0f)
            close()
        } else null
        val lowerBand = if (page) Path().apply {
            addPath(requireNotNull(hem))
            lineTo(w, h)
            lineTo(0f, h)
            close()
        } else null
        val ribbon = Brush.linearGradient(
            listOf(spec.layer, lerp(spec.layer, spec.accent, if (spec.dark) 0.26f else 0.56f), spec.layer),
            start = Offset.Zero, end = Offset(w, h)
        )
        val metal = Brush.linearGradient(
            listOf(spec.edge, Color(0xFFFFDFB5), spec.edge, Color(0xFFFFE9C8), spec.edge),
            start = Offset.Zero, end = Offset(w, h)
        )
        // Small botanical engraving in the bottom margin, behind the existing UI.
        val botanical = if (page) Path().apply {
            val x = w * 0.027f
            val y = h * 0.94f
            val unit = minOf(w, h) * 0.042f
            moveTo(x, y)
            quadraticTo(x + unit * 0.1f, y - unit * 1.5f, x + unit * 1.2f, y - unit * 2.9f)
            for (i in 0..2) {
                val bx = x + unit * (0.12f + 0.28f * i)
                val by = y - unit * (0.55f + 0.65f * i)
                val side = if (i % 2 == 0) 1f else -1f
                moveTo(bx, by)
                quadraticTo(bx + side * unit * 0.9f, by - unit * 0.1f, bx + side * unit * 1.05f, by - unit)
                quadraticTo(bx + side * unit * 0.08f, by - unit * 0.7f, bx, by)
            }
        } else null
        onDrawBehind {
            drawRect(satin)
            drawRect(reflection)
            if (page && upperBand != null && lowerBand != null && crest != null && hem != null) {
                drawPath(upperBand, ribbon, alpha = 0.58f)
                drawPath(lowerBand, ribbon, alpha = 0.66f)
                drawPath(crest, spec.shadow.copy(alpha = 0.36f), style = Stroke(3.dp.toPx()))
                drawPath(hem, spec.shadow.copy(alpha = 0.36f), style = Stroke(3.dp.toPx()))
                drawPath(crest, metal, style = Stroke(1.25.dp.toPx()))
                drawPath(hem, metal, style = Stroke(1.25.dp.toPx()))
                if (botanical != null) drawPath(botanical, metal, alpha = 0.55f, style = Stroke(0.85.dp.toPx()))
            }
            drawRect(grain, alpha = spec.grain)
        }
    }

@Composable
internal fun Modifier.roseRaisedSurface(
    spec: PaperThemeSpec, shape: Shape, base: Color, selected: Boolean, elevation: Dp
): Modifier {
    val rim = Brush.verticalGradient(
        0f to Color(0xFFFFEAD1), 0.28f to spec.edge,
        0.60f to Color(0xFFE9B98D), 1f to spec.shadow
    )
    val lift = (elevation + if (selected) 2.dp else 1.dp).coerceIn(2.dp, 7.dp)
    return shadow(lift, shape, ambientColor = spec.shadow, spotColor = spec.shadow)
        .clip(shape)
        .roseMaterial(spec, base)
        .border(if (selected) 1.4.dp else 1.dp, rim, shape)
}
