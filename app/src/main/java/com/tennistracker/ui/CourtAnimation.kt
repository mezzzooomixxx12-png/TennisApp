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
import com.tennistracker.data.MatchType
import com.tennistracker.data.Skill
import kotlin.math.sin

// Ein Moment im Ballwechsel. Jede Zeile: "Ball  Spieler..." in Prozent des Platzes.
// Einzel: du, Gegner. Doppel: du, Partner, Gegner, Gegner 2. Du spielst unten.
private data class Frame(val ball: Offset, val players: List<Offset>)

private data class Rally(val title: String, val frames: List<Frame>)

private fun rally(title: String, vararg lines: String) = Rally(title, lines.map { line ->
    val points = line.split(" ").map { p ->
        val (x, y) = p.split(",")
        Offset(x.toInt() / 100f, y.toInt() / 100f)
    }
    Frame(points.first(), points.drop(1))
})

private fun singlesWin(skill: Skill): Rally = when (skill) {
    Skill.SERVE -> rally("Aufschlag nach außen + Winner",
        "58,96 58,98 26,5",
        "20,30 56,95 22,20",
        "12,24 55,93 14,20",
        "55,68 56,88 30,8",
        "84,14 56,88 40,8")
    Skill.RETURN -> rally("Druckvoller Return",
        "42,4 72,97 42,2",
        "66,70 70,92 46,6",
        "70,86 72,88 46,7",
        "22,12 62,89 24,9",
        "45,64 48,78 34,10",
        "84,16 48,78 40,10")
    Skill.FOREHAND -> rally("Inside-out-Vorhand",
        "72,92 68,94 35,7",
        "30,12 55,93 28,8",
        "34,82 22,87 45,8",
        "80,20 34,88 40,8",
        "90,4 40,88 58,8")
    Skill.BACKHAND -> rally("Rückhand longline",
        "28,90 28,93 70,8",
        "72,14 46,93 70,9",
        "30,82 30,90 56,8",
        "18,14 30,89 48,8",
        "12,3 36,89 32,8")
    Skill.VOLLEY -> rally("Serve and Volley",
        "58,96 58,98 26,5",
        "40,32 55,80 32,14",
        "36,24 52,72 34,12",
        "46,60 48,62 38,12",
        "80,30 50,59 42,12")
    Skill.SLICE -> rally("Slice-Angriff ans Netz",
        "30,88 30,91 62,8",
        "24,18 36,86 30,14",
        "24,12 40,82 24,8",
        "55,66 52,68 32,9",
        "18,30 42,58 46,9",
        "84,28 44,57 28,12")
    Skill.TACTIC -> rally("Stopp + Lob",
        "65,90 65,93 40,4",
        "28,42 55,86 34,25",
        "26,38 50,74 30,37",
        "45,57 46,62 34,40",
        "68,8 50,62 50,24",
        "74,2 50,62 60,12")
}

private fun singlesLoss(skill: Skill): Rally = when (skill) {
    Skill.SERVE -> rally("Doppelfehler",
        "58,96 58,98 30,6",
        "46,50 58,96 30,6",
        "58,96 58,98 30,6",
        "28,16 58,96 30,6",
        "24,6 58,96 30,6")
    Skill.RETURN -> rally("Return ins Netz",
        "42,4 72,97 42,2",
        "68,70 72,94 44,5",
        "74,84 74,87 46,6",
        "60,50 68,88 48,7",
        "60,52 68,88 48,7")
    Skill.FOREHAND -> rally("Druck auf deine Vorhand",
        "35,8 50,93 35,7",
        "80,82 74,89 44,7",
        "62,20 66,91 56,12",
        "86,84 80,90 52,10",
        "98,50 80,89 50,10")
    Skill.BACKHAND -> rally("Druck auf deine Rückhand",
        "65,8 50,93 65,7",
        "20,84 26,89 56,8",
        "60,16 32,91 58,10",
        "14,86 22,90 50,10",
        "34,50 26,89 50,10")
    Skill.VOLLEY -> rally("Passierschlag am Netz",
        "40,8 50,91 40,7",
        "52,70 52,74 42,7",
        "30,12 50,62 30,9",
        "84,78 58,60 34,9",
        "92,94 62,62 34,9")
    Skill.SLICE -> rally("Zu hoher Slice wird bestraft",
        "28,90 28,93 60,8",
        "46,32 40,90 45,24",
        "46,28 42,89 46,26",
        "84,78 55,88 46,28",
        "96,94 66,90 46,28")
    Skill.TACTIC -> rally("Ausgespielt per Stopp",
        "60,8 55,93 60,7",
        "78,86 74,93 50,8",
        "30,14 62,92 30,11",
        "24,56 50,82 34,18",
        "20,60 38,70 34,20")
}

private fun doublesWin(skill: Skill): Rally = when (skill) {
    Skill.SERVE -> rally("Kick-Aufschlag, Partner poacht",
        "66,97 66,98 30,60 22,4 68,26",
        "24,32 62,88 32,60 20,18 68,27",
        "18,22 60,84 34,59 16,18 68,28",
        "46,56 56,80 46,57 24,16 66,30",
        "78,34 56,78 50,57 28,16 66,30")
    Skill.RETURN -> rally("Return cross vor die Füße",
        "34,3 76,97 32,72 34,2 70,42",
        "68,70 74,93 34,70 36,8 68,42",
        "76,84 76,88 34,70 36,10 68,42",
        "18,34 68,82 40,62 28,22 64,42",
        "40,64 60,70 40,60 30,26 62,40",
        "70,20 58,66 42,58 30,26 62,38")
    Skill.FOREHAND -> rally("Vorhand longline durch die Gasse",
        "74,86 74,92 40,62 24,10 40,40",
        "28,14 70,94 40,62 26,10 38,40",
        "70,80 76,88 42,60 28,12 36,40",
        "92,12 74,90 42,60 32,12 46,38",
        "96,2 72,90 42,60 60,8 56,36")
    Skill.BACKHAND -> rally("Rückhand-Lob über den Netzspieler",
        "22,84 24,90 68,62 74,10 30,42",
        "66,8 30,92 66,62 68,8 30,42",
        "68,4 32,86 62,60 66,6 34,30",
        "34,66 40,70 60,58 56,12 36,28",
        "70,30 40,68 60,56 56,12 36,28")
    Skill.VOLLEY -> rally("Beide ans Netz",
        "66,97 66,98 30,60 22,4 68,26",
        "34,34 60,80 32,59 30,16 68,28",
        "40,66 56,68 32,58 34,16 66,30",
        "30,24 56,62 34,57 30,18 62,28",
        "48,56 52,60 40,56 34,18 58,30",
        "62,32 52,58 44,55 36,20 58,30")
    Skill.SLICE -> rally("Flacher Slice-Return + Volley",
        "34,3 76,97 32,72 34,2 70,42",
        "68,70 74,93 34,70 40,14 66,44",
        "74,84 74,88 34,68 44,22 62,44",
        "42,40 66,74 38,60 40,34 56,44",
        "40,34 62,68 40,58 40,34 54,42",
        "80,44 58,64 46,56 40,30 56,42")
    Skill.TACTIC -> rally("I-Formation mit Poach",
        "56,97 56,98 50,58 24,4 68,26",
        "34,30 54,90 50,58 28,18 68,28",
        "38,22 46,88 64,58 32,18 68,28",
        "64,54 40,86 62,54 34,18 66,30",
        "50,66 38,84 62,55 34,18 62,30")
}

private fun doublesLoss(skill: Skill): Rally = when (skill) {
    Skill.SERVE -> rally("Doppelfehler",
        "66,97 66,98 30,60 22,4 68,26",
        "48,50 66,98 30,60 22,4 68,26",
        "66,97 66,98 30,60 22,4 68,26",
        "18,16 66,98 30,60 22,4 68,26",
        "14,6 66,98 30,60 22,4 68,26")
    Skill.RETURN -> rally("Netzspieler fängt den Return ab",
        "34,3 76,97 32,72 34,2 70,42",
        "68,70 74,93 34,70 36,6 68,42",
        "74,84 74,88 34,70 38,8 64,44",
        "60,43 72,86 40,68 38,8 58,44",
        "30,62 70,84 40,68 38,10 56,44",
        "14,80 66,84 36,70 38,10 56,42")
    Skill.FOREHAND -> rally("Poach gegen deine Vorhand",
        "28,12 74,92 34,62 26,8 68,42",
        "78,84 76,89 34,62 28,10 66,42",
        "46,45 72,90 36,62 30,12 52,44",
        "18,70 70,88 30,66 32,12 50,42",
        "10,90 60,88 24,74 32,12 50,42")
    Skill.BACKHAND -> rally("Druck auf deine Rückhand",
        "72,10 30,90 66,62 70,8 32,40",
        "22,82 26,90 62,62 66,10 34,40",
        "60,42 30,90 62,62 62,12 56,44",
        "80,70 34,88 66,66 60,12 56,42",
        "92,90 46,88 74,76 60,12 56,42")
    Skill.VOLLEY -> rally("Passierschlag durch die Mitte",
        "34,3 76,97 32,72 34,2 70,42",
        "68,70 70,80 34,62 36,8 68,40",
        "50,45 62,62 38,58 40,10 60,36",
        "50,80 58,64 42,60 40,10 60,36",
        "50,96 54,72 46,68 40,10 60,36")
    Skill.SLICE -> rally("Slice zu hoch, Smash",
        "22,82 24,90 66,62 74,10 30,42",
        "62,30 28,90 62,62 70,12 58,30",
        "62,28 30,90 62,64 70,12 60,28",
        "30,72 34,88 56,70 68,14 56,34",
        "8,96 30,90 46,74 68,14 56,36")
    Skill.TACTIC -> rally("Lob über euren Netzspieler",
        "28,12 74,92 34,62 26,8 68,42",
        "74,82 76,89 34,62 28,10 68,40",
        "28,14 66,90 36,60 30,10 66,40",
        "24,6 40,90 66,66 32,14 56,34",
        "16,2 32,70 66,66 36,18 52,32")
}

// Letzte 3 Matches, neuestes zuerst: je Match zwei Punkte.
// Sieg: deine zwei besten Schläge. Niederlage: ein Punkt mit dem besten, einer über die Schwachstelle.
private fun ralliesFor(matches: List<MatchRecord>): List<Rally> {
    val rallies = matches.sortedByDescending { it.timestamp }.take(3).flatMap { m ->
        val doubles = m.matchType == MatchType.DOUBLES
        val ranked = Skill.entries.sortedByDescending { m.ratings[it] ?: 6 }
        val win: (Skill) -> Rally = { if (doubles) doublesWin(it) else singlesWin(it) }
        val loss: (Skill) -> Rally = { if (doubles) doublesLoss(it) else singlesLoss(it) }
        val points =
            if (m.wonMatch) listOf(win(ranked[0]), win(ranked[1]))
            else listOf(win(ranked[0]), loss(ranked.last()))
        val type = when (m.matchType) {
            MatchType.DOUBLES -> "Doppel"
            MatchType.TRAINING -> "Training"
            MatchType.SINGLES -> "Einzel"
        }
        val result = if (m.isTraining) "Training" else if (m.wonMatch) "Sieg" else "Niederlage"
        points.map { it.copy(title = "$type: ${it.title} · $result ${m.matchupLine}") }
    }
    return rallies.ifEmpty { listOf(singlesWin(Skill.FOREHAND), singlesWin(Skill.SERVE)) }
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
            animation = tween(durationMillis = total * 750, easing = LinearEasing),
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

            fun spot(a: Offset, b: Offset, t: Float) = Offset(
                left + cw * (a.x + (b.x - a.x) * t),
                top + ch * (a.y + (b.y - a.y) * t)
            )

            val ballPos = spot(from.ball, to.ball, localT)

            val playerRadius = cw * 0.062f
            val perSide = from.players.size / 2
            from.players.indices.forEach { i ->
                drawPlayerDot(
                    spot(from.players[i], to.players[i], move),
                    fill = if (i < perSide) Forest else Ink,
                    ring = PaperCard,
                    radius = playerRadius
                )
            }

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
            minLines = 3,
            maxLines = 3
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
