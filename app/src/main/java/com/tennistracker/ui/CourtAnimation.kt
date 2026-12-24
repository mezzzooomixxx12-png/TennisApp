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
import kotlin.math.sin

private val Waypoints = listOf(
    0.28f to 0.87f,
    0.74f to 0.14f,
    0.26f to 0.13f,
    0.72f to 0.87f
)

@Composable
fun CourtLoopAnimation(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "court")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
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

            // Clay court
            drawRoundRect(
                color = Clay,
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

            // Player home positions (2v2)
            val homeYou = Offset(left + cw * 0.30f, top + ch * 0.93f)
            val homePartner = Offset(left + cw * 0.70f, top + ch * 0.93f)
            val homeOpp1 = Offset(left + cw * 0.30f, top + ch * 0.07f)
            val homeOpp2 = Offset(left + cw * 0.70f, top + ch * 0.07f)

            // Ball interpolation
            val segCount = Waypoints.size
            val p = progress % 1f
            val segFloat = p * segCount.toFloat()
            val segIdx = segFloat.toInt().coerceIn(0, segCount - 1)
            val localT = segFloat - segIdx.toFloat()
            val a = Waypoints[segIdx]
            val b = Waypoints[(segIdx + 1) % segCount]
            val bx = a.first + (b.first - a.first) * localT
            val by = a.second + (b.second - a.second) * localT
            val ballPos = Offset(left + cw * bx, top + ch * by)

            fun shift(home: Offset): Offset {
                val dx = (ballPos.x - home.x) * 0.10f
                val dy = (ballPos.y - home.y) * 0.05f
                return Offset(
                    home.x + dx.coerceIn(-cw * 0.06f, cw * 0.06f),
                    home.y + dy.coerceIn(-ch * 0.02f, ch * 0.02f)
                )
            }

            drawPlayer(shift(homeYou), Forest, cw)
            drawPlayer(shift(homePartner), Forest, cw)
            drawPlayer(shift(homeOpp1), Ink, cw)
            drawPlayer(shift(homeOpp2), Ink, cw)

            val arc = sin(Math.PI * localT.toDouble()).toFloat()
            val ballRadius = cw * 0.035f * (1f + 0.35f * arc)
            drawCircle(color = PaperCard.copy(alpha = 0.35f), radius = ballRadius * 1.5f, center = ballPos)
            drawCircle(color = PaperCard, radius = ballRadius, center = ballPos)
            drawCircle(color = Gold, radius = ballRadius * 0.5f, center = ballPos)
        }
    }
}

private fun DrawScope.drawPlayer(pos: Offset, color: Color, courtWidth: Float) {
    val headR = courtWidth * 0.028f
    val bodyW = courtWidth * 0.05f
    val bodyH = courtWidth * 0.075f
    drawRoundRect(
        color = color,
        topLeft = Offset(pos.x - bodyW / 2f, pos.y - bodyH * 0.1f),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(bodyW / 2f)
    )
    drawCircle(
        color = color,
        radius = headR,
        center = Offset(pos.x, pos.y - bodyH * 0.4f)
    )
    drawLine(
        color = color.copy(alpha = 0.8f),
        start = Offset(pos.x + bodyW * 0.5f, pos.y - bodyH * 0.1f),
        end = Offset(pos.x + bodyW * 0.9f, pos.y - bodyH * 0.5f),
        strokeWidth = courtWidth * 0.01f,
        cap = StrokeCap.Round
    )
}
