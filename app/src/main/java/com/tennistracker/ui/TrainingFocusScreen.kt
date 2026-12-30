package com.tennistracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tennistracker.data.MatchRecord
import com.tennistracker.data.Skill
import java.util.Locale

private const val WINDOW = 5

private fun drillsFor(skill: Skill): List<String> = when (skill) {
    Skill.FOREHAND -> listOf("Cross-Rallys mit Ziel hinter der T-Linie", "Aus der Rückhandecke umlaufen und inside-out spielen")
    Skill.BACKHAND -> listOf("Rückhand cross, 20 Bälle ohne Fehler", "Wechsel cross und longline")
    Skill.SERVE -> listOf("Zielfelder außen, Körper und Mitte", "Zweiten Aufschlag mit Spin in Serien üben")
    Skill.VOLLEY -> listOf("Volley-Volley auf kurze Distanz", "Angriffsball, Split-Step, erster Volley")
    Skill.SLICE -> listOf("Flache Rückhand-Slices tief ins Feld", "Stoppball und Slice im Wechsel")
    Skill.RETURN -> listOf("Returns auf Aufschläge von der T-Linie", "Kurze Ausholbewegung, Ziel Mitte tief")
    Skill.TACTIC -> listOf("Punkte mit festem Spielplan für die ersten zwei Schläge", "Nach dem Training notieren, welches Muster funktioniert hat")
}

private fun average(list: List<MatchRecord>, skill: Skill): Double =
    list.map { it.ratings[skill] ?: 6 }.average()

private fun oneDecimal(v: Double) = String.format(Locale.GERMANY, "%.1f", v)

@Composable
fun TrainingFocusScreen(matches: List<MatchRecord>) {
    val sorted = remember(matches) { matches.sortedByDescending { it.timestamp } }
    val recent = sorted.take(WINDOW)
    val before = sorted.drop(WINDOW).take(WINDOW)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Parchment)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("TRAININGSFOKUS", style = MaterialTheme.typography.headlineLarge, color = Ink)
        HorizontalDivider(color = RuleLine, thickness = 1.dp)

        if (recent.isEmpty()) {
            Text("Trag dein erstes Match ein, dann erscheint hier dein Fokus.", color = InkSoft)
        } else {
            // Schwächster Schlag zuerst
            val ranking = Skill.entries
                .map { it to average(recent, it) }
                .sortedBy { it.second }
            val (focus, value) = ranking.first()

            VintageCard(title = "Dein Fokus") {
                Text(focus.label, style = MaterialTheme.typography.headlineLarge, color = Clay)
                val basis = if (recent.size == 1) "im letzten Match" else "in den letzten ${recent.size} Matches"
                Text("Ø ${oneDecimal(value)} / 10 $basis", color = Ink)
                if (before.isNotEmpty()) {
                    Text("Davor: Ø ${oneDecimal(average(before, focus))} / 10", color = InkSoft)
                }
            }

            VintageCard(title = "Übungen") {
                drillsFor(focus).forEach { Text("• $it", color = Ink) }
            }

            VintageCard(title = "Alle Schläge") {
                ranking.forEach { (skill, avg) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(skill.label, color = Ink)
                        Text(oneDecimal(avg), color = if (skill == focus) Clay else InkSoft)
                    }
                }
            }
        }

        Spacer(Modifier.height(90.dp))
    }
}
