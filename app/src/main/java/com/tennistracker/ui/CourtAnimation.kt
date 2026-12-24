package com.tennistracker.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.tennistracker.data.CourtSurface
import kotlin.math.sin

private val SinglesWaypoints = listOf(
    0.30f to 0.85f,
    0.70f to 0.15f,
    0.70f to 0.85f,
    0.30f to 0.15f
)

@Composable
fun CourtLoopAnimation(
    surface: CourtSurface = CourtSurface.CLAY,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "court")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ball"
    )

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 10.dp.toPx()
            val availW = size.width - pad * 2
            val availH = size.height - pad * 2
            if (availW <= 0 || availH <= 0) return@Canvas

            val ratio = 10.97f / 23.77f
            var ch = availH
            var cw = ch * ratio
            if (cw > availW) {
                cw = availW
                ch = cw / ratio
            }
            val left = (size.width - cw) / 2f
            val top = (size.height - ch) / 2f

            // Court in surface color
            drawRoundRect(
                color = surfaceColor(surface),
                topLeft = Offset(left, top),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(6.dp.toPx())
            )

            val line = PaperCard.copy(alpha = 0.92f)
            val lineW = 1.6.dp.toPx()
            val thickW = 2.4.dp.toPx()

            drawRect(
                color = line,
                topLeft = Offset(left, top),
                size = Size(cw, ch),
                style = Stroke(width = thickW)
            )

            val alley = cw * 0.125f
            drawLine(line, Offset(left + alley, top), Offset(left + alley, top + ch), lineW)
            drawLine(line, Offset(left + cw - alley, top), Offset(left + cw - alley, top + ch), lineW)

            val svcTop = top + ch * 0.231f
            val svcBottom = top + ch * 0.769f
            drawLine(line, Offset(left + alley, svcTop), Offset(left + cw - alley, svcTop), lineW)
            drawLine(line, Offset(left + alley, svcBottom), Offset(left + cw - alley, svcBottom), lineW)

            val midX = left + cw / 2f
            drawLine(line, Offset(midX, svcTop), Offset(midX, svcBottom), lineW)
            drawLine(line, Offset(midX, top), Offset(midX, top + ch * 0.02f), lineW)
            drawLine(line, Offset(midX, top + ch), Offset(midX, top + ch - ch * 0.02f), lineW)

            // Net
            val netY = top + ch / 2f
            drawLine(
                color = NetColor,
                start = Offset(left - 6.dp.toPx(), netY),
                end = Offset(left + cw + 6.dp.toPx(), netY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            val hatchCount = 24
            for (i in 0..hatchCount) {
                val x = left + cw * i / hatchCount
                drawLine(
                    color = NetColor.copy(alpha = 0.35f),
                    start = Offset(x, netY - 4.dp.toPx()),
                    end = Offset(x, netY + 4.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Ball interpolation
            val segCount = SinglesWaypoints.size
            val p = progress % 1f
            val segFloat = p * segCount.toFloat()
            val segIdx = segFloat.toInt().coerceIn(0, segCount - 1)
            val localT = segFloat - segIdx.toFloat()
            val a = SinglesWaypoints[segIdx]
            val b = SinglesWaypoints[(segIdx + 1) % segCount]
            val bx = a.first + (b.first - a.first) * localT
            val by = a.second + (b.second - a.second) * localT
            val ballPos = Offset(left + cw * bx, top + ch * by)

            // Singles players as dots with ring border
            val centerX = left + cw / 2f
            val youBase = Offset(centerX, top + ch * 0.90f)
            val oppBase = Offset(centerX, top + ch * 0.10f)

            fun swayed(base: Offset, factor: Float): Offset {
                val target = base.x + (ballPos.x - base.x) * factor
                val clamped = target.coerceIn(left + cw * 0.20f, left + cw * 0.80f)
                return Offset(clamped, base.y)
            }

            val playerRadius = cw * 0.062f
            drawPlayerDot(swayed(youBase, 0.45f), fill = Forest, ring = PaperCard, radius = playerRadius)
            drawPlayerDot(swayed(oppBase, 0.35f), fill = Ink, ring = PaperCard, radius = playerRadius)

            // Ball
            val arc = sin(Math.PI * localT.toDouble()).toFloat()
            val ballRadius = cw * 0.032f * (1f + 0.35f * arc)
            drawCircle(color = PaperCard.copy(alpha = 0.35f), radius = ballRadius * 1.5f, center = ballPos)
            drawCircle(color = PaperCard, radius = ballRadius, center = ballPos)
            drawCircle(color = Gold, radius = ballRadius * 0.5f, center = ballPos)
        }
    }
}

private fun DrawScope.drawPlayerDot(pos: Offset, fill: Color, ring: Color, radius: Float) {
    // subtle drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.18f),
        radius = radius * 1.05f,
        center = Offset(pos.x, pos.y + radius * 0.18f)
    )
    // outer ring border
    drawCircle(
        color = ring,
        radius = radius,
        center = pos,
        style = Stroke(width = radius * 0.30f)
    )
    // inner dot
    drawCircle(color = fill, radius = radius * 0.62f, center = pos)
}
