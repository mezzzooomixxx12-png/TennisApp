package com.tennistracker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PlaystyleRadarChart(
    labels: List<String>,
    primaryValues: List<Float>,           // 0f..10f — your match
    primaryLabelValues: List<String>,     // numbers shown under each axis
    secondaryValues: List<Float>? = null, // 0f..10f — history comparison
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val n = labels.size
            if (n < 3) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            // Slightly tighter radius for 7 axes so outer labels have breathing room
            val radiusFactor = if (n >= 7) 0.49f else 0.55f
            val maxRadius = (size.minDimension / 2f) * radiusFactor
            val stepAngle = (2.0 * PI / n).toFloat()

            fun pointAt(index: Int, fraction: Float): Offset {
                val angle = -PI.toFloat() / 2f + index * stepAngle
                val r = maxRadius * fraction.coerceAtLeast(0f)
                return Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
            }

            // 1. Polygon rings
            listOf(0.2f, 0.4f, 0.6f, 0.8f, 1.0f).forEach { frac ->
                val path = Path()
                for (i in 0 until n) {
                    val p = pointAt(i, frac)
                    if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
                path.close()
                drawPath(
                    path = path,
                    color = GridLine.copy(alpha = if (frac == 1f) 0.55f else 0.25f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // 2. Spokes
            for (i in 0 until n) {
                drawLine(
                    color = GridLine.copy(alpha = 0.35f),
                    start = center,
                    end = pointAt(i, 1f),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // 3. Dashed reference circle
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = maxRadius * 0.42f,
                center = center,
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
            )

            // 4. Secondary polygon (teal — history)
            if (secondaryValues != null && secondaryValues.size == n) {
                val path = Path()
                for (i in 0 until n) {
                    val p = pointAt(i, secondaryValues[i] / 10f)
                    if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
                path.close()
                drawPath(
                    path = path,
                    brush = Brush.radialGradient(
                        colors = listOf(AccentTeal.copy(alpha = 0.30f), AccentTealDark.copy(alpha = 0.12f)),
                        center = center,
                        radius = maxRadius
                    )
                )
                drawPath(
                    path = path,
                    color = AccentTeal,
                    style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
                )
            }

            // 5. Primary polygon (red — this match)
            val primaryPath = Path()
            for (i in 0 until n) {
                val p = pointAt(i, primaryValues.getOrElse(i) { 0f } / 10f)
                if (i == 0) primaryPath.moveTo(p.x, p.y) else primaryPath.lineTo(p.x, p.y)
            }
            primaryPath.close()
            drawPath(
                path = primaryPath,
                brush = Brush.radialGradient(
                    colors = listOf(AccentRed.copy(alpha = 0.55f), AccentCoral.copy(alpha = 0.22f)),
                    center = center,
                    radius = maxRadius
                )
            )
            drawPath(
                path = primaryPath,
                color = AccentRed,
                style = Stroke(width = 2.8.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
            )

            // 6. Vertex dots
            for (i in 0 until n) {
                val p = pointAt(i, primaryValues.getOrElse(i) { 0f } / 10f)
                drawCircle(color = AccentRed, radius = 4.5.dp.toPx(), center = p)
                drawCircle(color = Color.White, radius = 2.dp.toPx(), center = p)
            }

            // 7. Axis labels + values
            val gap = 1.5.dp.toPx()
            val labelAnchor = if (n >= 7) 1.23f else 1.27f
            val labelFont = if (n >= 7) 8.5.sp else 10.sp

            for (i in 0 until n) {
                val anchor = pointAt(i, labelAnchor)
                val labelLayout = textMeasurer.measure(
                    text = labels.getOrElse(i) { "" },
                    style = TextStyle(
                        color = TextMuted,
                        fontSize = labelFont,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.3.sp,
                        textAlign = TextAlign.Center
                    )
                )
                val valueLayout = textMeasurer.measure(
                    text = primaryLabelValues.getOrElse(i) { "" },
                    style = TextStyle(
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                )
                val totalH = labelLayout.size.height + gap + valueLayout.size.height
                val topY = anchor.y - totalH / 2f
                drawText(
                    textLayoutResult = labelLayout,
                    topLeft = Offset(anchor.x - labelLayout.size.width / 2f, topY)
                )
                drawText(
                    textLayoutResult = valueLayout,
                    topLeft = Offset(anchor.x - valueLayout.size.width / 2f, topY + labelLayout.size.height + gap)
                )
            }
        }
    }
}
