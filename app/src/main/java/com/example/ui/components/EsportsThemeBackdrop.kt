package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ThemeMode
import com.example.ui.theme.LocalClutchGridColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Full-screen saturated atmospheric backdrop wrapper shared across the entire LobbyX app.
 *
 * Layer 1: Rich 3-stop theme vertical gradient (Free Fire Booyah Blaze or BGMI Battleground Gold).
 * Layer 2: Vivid top-right ambient radial glow + bottom-left counter-glow.
 * Layer 3: Crisp tinted tactical geometric Canvas pattern scaled dynamically via DrawScope bounds.
 */
@Composable
fun EsportsThemeBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val ext = LocalClutchGridColors.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to ext.backdropTop,
                    0.50f to ext.backdropMid,
                    1.0f to ext.backdropBottom
                )
            )
    ) {
        if (ext.hasBackdropPattern) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxDim = max(size.width, size.height)

                // Vivid top-right ambient radial glow (28% Booyah Flame / 25% Tactical Gold)
                val topRightCenter = Offset(size.width * 0.86f, size.height * 0.08f)
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to ext.backdropGlow,
                            0.50f to ext.backdropGlow.copy(alpha = ext.backdropGlow.alpha * 0.42f),
                            1.0f to Color.Transparent
                        ),
                        center = topRightCenter,
                        radius = maxDim * 0.62f
                    )
                )

                // Rich bottom-left atmospheric counter-glow
                val bottomLeftCenter = Offset(size.width * 0.14f, size.height * 0.92f)
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to ext.backdropCounterGlow,
                            0.55f to ext.backdropCounterGlow.copy(alpha = ext.backdropCounterGlow.alpha * 0.35f),
                            1.0f to Color.Transparent
                        ),
                        center = bottomLeftCenter,
                        radius = maxDim * 0.56f
                    )
                )

                // Procedural theme-specific tinted tactical geometric pattern
                when (ext.themeMode) {
                    ThemeMode.FREE_FIRE -> drawFreeFireHexGrid(patternColor = ext.backdropPattern)
                    ThemeMode.BGMI -> drawBgmiTacticalGrid(patternColor = ext.backdropPattern)
                    else -> Unit
                }
            }
        }

        content()
    }
}

private fun DrawScope.drawFreeFireHexGrid(patternColor: Color) {
    val radius = 34.dp.toPx()
    val strokeWidth = 1.dp.toPx()
    val hexWidth = sqrt(3f) * radius
    val rowStep = 1.5f * radius
    val cols = (size.width / hexWidth).toInt() + 2
    val rows = (size.height / rowStep).toInt() + 2
    val path = Path()

    for (row in -1..rows) {
        val xOffset = if (row % 2 == 0) 0f else hexWidth * 0.5f
        val cy = row * rowStep
        for (col in -1..cols) {
            val cx = col * hexWidth + xOffset
            path.reset()
            for (i in 0 until 6) {
                val angleRad = ((60 * i) - 30) * (PI / 180.0)
                val px = cx + (radius * cos(angleRad)).toFloat()
                val py = cy + (radius * sin(angleRad)).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(
                path = path,
                color = patternColor,
                style = Stroke(width = strokeWidth)
            )
        }
    }
}

private fun DrawScope.drawBgmiTacticalGrid(patternColor: Color) {
    val spacing = 44.dp.toPx()
    val lineWidth = 0.85.dp.toPx()
    val tickHalf = 4.5.dp.toPx()
    val tickColor = patternColor.copy(alpha = (patternColor.alpha * 1.85f).coerceAtMost(0.16f))

    var x = 0f
    while (x <= size.width) {
        drawLine(
            color = patternColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = lineWidth
        )
        x += spacing
    }

    var y = 0f
    while (y <= size.height) {
        drawLine(
            color = patternColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = lineWidth
        )
        y += spacing
    }

    // Crisp tactical crosshair ticks at alternating grid intersections
    val cols = (size.width / spacing).toInt()
    val rows = (size.height / spacing).toInt()
    for (r in 1..rows) {
        for (c in 1..cols) {
            if ((r + c) % 2 == 0) {
                val ix = c * spacing
                val iy = r * spacing
                drawLine(
                    color = tickColor,
                    start = Offset(ix - tickHalf, iy),
                    end = Offset(ix + tickHalf, iy),
                    strokeWidth = 1.15.dp.toPx()
                )
                drawLine(
                    color = tickColor,
                    start = Offset(ix, iy - tickHalf),
                    end = Offset(ix, iy + tickHalf),
                    strokeWidth = 1.15.dp.toPx()
                )
            }
        }
    }
}
