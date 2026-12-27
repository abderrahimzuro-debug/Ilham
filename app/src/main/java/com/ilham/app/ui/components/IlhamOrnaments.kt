package com.ilham.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ilham.app.ui.theme.IlhamColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Procedural Islamic ornaments drawn with Canvas (no image assets):
 * the eight-pointed khatam lattice, a 16-petal rosette medallion, and the
 * segmented octagram star — the shared visual language of leading Islamic
 * apps (Muslim Pro, Qurba, AlUmmah widgets). Keep alphas low: ornament must
 * sit quietly behind content, never compete with text.
 */

/** Closed Rub el Hizb outline (two overlapping squares) centered at [center]. */
private fun khatamPath(center: Offset, radius: Float): Path {
    val h = radius * 0.70710678f
    return Path().apply {
        // Axis-aligned square
        moveTo(center.x - h, center.y - h)
        lineTo(center.x + h, center.y - h)
        lineTo(center.x + h, center.y + h)
        lineTo(center.x - h, center.y + h)
        close()
        // Diamond square (rotated 45 degrees)
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
}

/** Filled eight-point star polygon ({8/3} octagram). */
private fun octagramPath(center: Offset, radius: Float, innerRatio: Float = 0.42f): Path {
    val path = Path()
    for (i in 0 until 16) {
        val angle = PI / 8.0 * i - PI / 2.0
        val r = if (i % 2 == 0) radius else radius * innerRatio
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * Tiling eight-point-star lattice filling the available space.
 * Alternate rows are offset by half a cell so neighboring stars interlace.
 */
@Composable
fun IlhamStarLattice(
    modifier: Modifier = Modifier,
    color: Color,
    starRadius: Dp = 26.dp,
    strokeWidth: Dp = 1.dp
) {
    Canvas(modifier = modifier) {
        val r = starRadius.toPx()
        if (r <= 0f || size.width <= 0f || size.height <= 0f) return@Canvas
        val spacingX = r * 2f
        val spacingY = r * 2f
        val path = Path()
        var row = 0
        var y = -r
        while (y < size.height + r) {
            val xOffset = if (row % 2 == 0) 0f else r
            var x = -r + xOffset
            while (x < size.width + r) {
                path.addPath(khatamPath(Offset(x, y), r))
                x += spacingX
            }
            y += spacingY
            row++
        }
        drawPath(path = path, color = color, style = Stroke(width = strokeWidth.toPx()))
    }
}

/**
 * Sixteen-petal rosette medallion with an outer progress ring.
 * [ringProgress] 0..1 sweeps the outer ring (used by the splash entrance).
 */
@Composable
fun IlhamRosette(
    modifier: Modifier = Modifier,
    color: Color,
    ringProgress: Float = 1f,
    petals: Int = 16
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        if (radius <= 0f) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val strokeW = 1.6.dp.toPx()
        val half = radius * 0.94f

        // Outer ring (optionally drawn-in via ringProgress)
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * ringProgress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(center.x - half, center.y - half),
            size = Size(half * 2f, half * 2f),
            style = Stroke(width = strokeW)
        )
        // Inner hairline
        drawCircle(
            color = color.copy(alpha = 0.45f),
            radius = radius * 0.80f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        // Petals
        val tipY = center.y - radius * 0.80f
        val baseY = center.y - radius * 0.30f
        val ctrlX = radius * 0.16f
        val ctrlY = center.y - radius * 0.58f
        for (i in 0 until petals) {
            rotate(degrees = i * 360f / petals, pivot = center) {
                val petal = Path().apply {
                    moveTo(center.x, baseY)
                    quadraticBezierTo(center.x - ctrlX, ctrlY, center.x, tipY)
                    quadraticBezierTo(center.x + ctrlX, ctrlY, center.x, baseY)
                    close()
                }
                drawPath(path = petal, color = color, style = Stroke(width = strokeW))
            }
        }
        // Center: small filled octagram
        drawPath(path = octagramPath(center, radius * 0.20f), color = color)
    }
}

/** Small eight-pointed star used as a bullet, divider center, or chip icon. */
@Composable
fun IlhamKhatamStar(
    modifier: Modifier = Modifier,
    color: Color,
    filled: Boolean = true
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        if (radius <= 0f) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        if (filled) {
            drawPath(path = octagramPath(center, radius), color = color)
        } else {
            drawPath(
                path = khatamPath(center, radius),
                color = color,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

/**
 * Circular day-progress ring (PrayBetter-style "today's prayer progress"):
 * the gold arc shows how far through the current prayer interval we are.
 */
@Composable
fun IlhamDayProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = Color.White.copy(alpha = 0.18f),
    progressColor: Color = IlhamColors.GoldLight
) {
    Box(modifier = modifier.size(58.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            val r = (size.minDimension - stroke) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = trackColor, radius = r, center = center, style = Stroke(width = stroke))
            val sweep = 360f * progress.coerceIn(0f, 1f)
            if (sweep > 0.5f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
            }
        }
        IlhamKhatamStar(modifier = Modifier.size(18.dp), color = progressColor)
    }
}
