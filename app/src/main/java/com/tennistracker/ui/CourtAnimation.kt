package com.tennistracker.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import com.tennistracker.data.MatchRecord
import com.tennistracker.data.Skill
import kotlin.math.sin

// Ein Moment im Ballwechsel: Ball, du (unten), Gegner (oben), in Court-Anteilen 0..1
private data class Frame(
    val bx: Float, val by: Float,
    val yx: Float, val yy: Float,
    val ox: Float, val oy: Float
)

private data class Rally(val title: String, val frames: List<Frame>)

private fun f(bx: Float, by: Float, yx: Float, yy: Float, ox: Float, oy: Float) =
    Frame(bx, by, yx, yy, ox, oy)

// Du schließt den Punkt mit diesem Schlag ab (Rechtshänder)
private fun winningRally(skill: Skill): Rally = when (skill) {
    Skill.SERVE -> Rally("Aufschlag nach außen + Winner", listOf(
        f(.58f, .96f, .58f, .97f, .30f, .04f),
        f(.20f, .29f, .55f, .94f, .22f, .12f),
        f(.55f, .70f, .55f, .76f, .30f, .08f),
        f(.82f, .10f, .55f, .76f, .42f, .08f)))
    Skill.RETURN -> Rally("Druckvoller Return", listOf(
        f(.42f, .04f, .70f, .92f, .42f, .03f),
        f(.70f, .72f, .74f, .84f, .45f, .07f),
        f(.22f, .08f, .60f, .86f, .25f, .08f),
        f(.45f, .62f, .48f, .76f, .35f, .10f),
        f(.82f, .12f, .48f, .76f, .40f, .10f)))
    Skill.FOREHAND -> Rally("Inside-out-Vorhand", listOf(
        f(.72f, .93f, .70f, .93f, .35f, .08f),
        f(.28f, .10f, .55f, .91f, .28f, .08f),
        f(.35f, .83f, .22f, .88f, .45f, .08f),
        f(.82f, .16f, .30f, .84f, .42f, .08f)))
    Skill.BACKHAND -> Rally("Rückhand longline", listOf(
        f(.28f, .92f, .28f, .93f, .60f, .08f),
        f(.75f, .12f, .45f, .92f, .73f, .09f),
        f(.24f, .85f, .26f, .89f, .60f, .08f),
        f(.18f, .08f, .30f, .88f, .50f, .08f)))
    Skill.VOLLEY -> Rally("Serve and Volley", listOf(
        f(.58f, .96f, .58f, .97f, .30f, .04f),
        f(.34f, .28f, .55f, .80f, .30f, .08f),
        f(.46f, .60f, .48f, .61f, .34f, .08f),
        f(.80f, .24f, .52f, .58f, .40f, .08f)))
    Skill.SLICE -> Rally("Slice + Angriff ans Netz", listOf(
        f(.30f, .90f, .30f, .91f, .60f, .08f),
        f(.24f, .20f, .40f, .86f, .26f, .16f),
        f(.50f, .68f, .48f, .71f, .34f, .10f),
        f(.20f, .22f, .42f, .60f, .45f, .08f),
        f(.80f, .34f, .46f, .56f, .30f, .12f)))
    Skill.TACTIC -> Rally("Stopp + Lob", listOf(
        f(.65f, .92f, .65f, .93f, .40f, .06f),
        f(.28f, .42f, .55f, .84f, .34f, .39f),
        f(.45f, .57f, .46f, .62f, .34f, .40f),
        f(.70f, .06f, .50f, .62f, .58f, .20f)))
}

// Der Gegner holt den Punkt über deine Schwachstelle
private fun losingRally(skill: Skill): Rally = when (skill) {
    Skill.SERVE -> Rally("Zweiter Aufschlag attackiert", listOf(
        f(.58f, .96f, .58f, .97f, .32f, .12f),
        f(.34f, .27f, .55f, .93f, .32f, .18f),
        f(.82f, .84f, .66f, .90f, .36f, .20f)))
    Skill.RETURN -> Rally("Return ins Netz", listOf(
        f(.42f, .04f, .72f, .92f, .42f, .03f),
        f(.80f, .71f, .78f, .84f, .45f, .07f),
        f(.62f, .51f, .72f, .86f, .48f, .08f)))
    Skill.FOREHAND -> Rally("Druck auf deine Vorhand", listOf(
        f(.35f, .08f, .50f, .91f, .35f, .07f),
        f(.82f, .84f, .76f, .89f, .45f, .08f),
        f(.45f, .24f, .74f, .90f, .46f, .12f),
        f(.18f, .80f, .50f, .89f, .48f, .12f)))
    Skill.BACKHAND -> Rally("Druck auf deine Rückhand", listOf(
        f(.65f, .08f, .50f, .91f, .65f, .07f),
        f(.20f, .84f, .24f, .89f, .55f, .08f),
        f(.60f, .14f, .28f, .90f, .58f, .10f),
        f(.16f, .86f, .26f, .90f, .52f, .10f),
        f(.34f, .51f, .28f, .89f, .50f, .10f)))
    Skill.VOLLEY -> Rally("Passierschlag am Netz", listOf(
        f(.40f, .08f, .50f, .88f, .40f, .07f),
        f(.52f, .66f, .52f, .72f, .42f, .07f),
        f(.28f, .10f, .50f, .60f, .28f, .09f),
        f(.82f, .82f, .44f, .60f, .34f, .09f)))
    Skill.SLICE -> Rally("Zu hoher Slice wird bestraft", listOf(
        f(.28f, .92f, .28f, .93f, .60f, .08f),
        f(.45f, .30f, .40f, .88f, .45f, .24f),
        f(.83f, .78f, .55f, .88f, .46f, .26f)))
    Skill.TACTIC -> Rally("Ausgespielt per Stopp", listOf(
        f(.60f, .08f, .55f, .93f, .60f, .07f),
        f(.75f, .90f, .72f, .93f, .50f, .08f),
        f(.30f, .12f, .60f, .92f, .30f, .10f),
        f(.24f, .57f, .42f, .73f, .36f, .14f)))
}

// Letzte 3 Matches, neuestes zuerst. Sieg: dein bester Schlag, Niederlage: dein schwächster.
private fun ralliesFor(matches: List<MatchRecord>): List<Rally> {
    val rallies = matches.sortedByDescending { it.timestamp }.take(3).map { m ->
        val rated = Skill.entries.map { it to (m.ratings[it] ?: 6) }
        val rally =
            if (m.wonMatch) winningRally(rated.maxByOrNull { it.second }!!.first)
            else losingRally(rated.minByOrNull { it.second }!!.first)
        val result = if (m.wonMatch) "Sieg" else "Niederlage"
        rally.copy(title = "${rally.title} · $result ${m.matchupLine}")
    }
    return rallies.ifEmpty { listOf(winningRally(Skill.FOREHAND)) }
}

@Composable
fun CourtLoopAnimation(
    surface: CourtSurface = CourtSurface.CLAY,
    matches: List<MatchRecord> = emptyList(),
    modifier: Modifier = Modifier
) {
    val rallies = remember(matches) { ralliesFor(matches) }
    // Pro Schlag eine Einheit, plus eine Pause am Ende jedes Ballwechsels
    val total = rallies.sumOf { it.frames.size }

    val transition = rememberInfiniteTransition(label = "court")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = total.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = total * 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ball"
    )

    fun locate(value: Float): Pair<Rally, Float> {
        var rest = value.coerceIn(0f, total - 0.001f)
        for (r in rallies) {
            if (rest < r.frames.size) return r to rest
            rest -= r.frames.size
        }
        return rallies.last() to 0f
    }

    val title by remember(rallies) { derivedStateOf { locate(progress.value).first.title } }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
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

            // Aktuellen Schlag bestimmen
            val (rally, pos) = locate(progress.value)
            val last = rally.frames.lastIndex
            val idx = pos.toInt().coerceIn(0, last)
            val from = rally.frames[idx]
            val to = rally.frames[minOf(idx + 1, last)]
            val localT = if (idx < last) pos - idx else 0f
            val move = localT * localT * (3f - 2f * localT) // weiches Anlaufen

            fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
            fun spot(x: Float, y: Float) = Offset(left + cw * x, top + ch * y)

            val ballPos = spot(mix(from.bx, to.bx, localT), mix(from.by, to.by, localT))
            val youPos = spot(mix(from.yx, to.yx, move), mix(from.yy, to.yy, move))
            val oppPos = spot(mix(from.ox, to.ox, move), mix(from.oy, to.oy, move))

            val playerRadius = cw * 0.062f
            drawPlayerDot(youPos, fill = Forest, ring = PaperCard, radius = playerRadius)
            drawPlayerDot(oppPos, fill = Ink, ring = PaperCard, radius = playerRadius)

            // Ball
            val arc = sin(Math.PI * localT.toDouble()).toFloat()
            val ballRadius = cw * 0.032f * (1f + 0.35f * arc)
            drawCircle(color = PaperCard.copy(alpha = 0.35f), radius = ballRadius * 1.5f, center = ballPos)
            drawCircle(color = PaperCard, radius = ballRadius, center = ballPos)
            drawCircle(color = Gold, radius = ballRadius * 0.5f, center = ballPos)
        }
        Text(
            "$title · ${surface.label}",
            style = MaterialTheme.typography.labelSmall,
            color = InkSoft,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 2
        )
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
