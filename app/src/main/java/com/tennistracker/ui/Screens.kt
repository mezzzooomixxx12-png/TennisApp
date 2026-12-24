package com.tennistracker.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tennistracker.data.CourtSurface
import com.tennistracker.data.MatchRecord
import com.tennistracker.data.MatchType
import com.tennistracker.data.Skill
import com.tennistracker.data.currentWeekKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class AppTab(val title: String) {
    MENU("Menu"),
    LOG("Log"),
    HISTORY("History"),
    TEAM("Team"),
    SUMMARY("Summary")
}

// ============================================================
// Shared vintage components
// ============================================================

@Composable
private fun VintageCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(4.dp))
        .background(PaperCard)
        .border(1.dp, RuleLine, RoundedCornerShape(4.dp))
    val withClick = if (onClick != null) base.clickable { onClick() } else base
    Column(
        modifier = withClick.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (title != null) {
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = Clay
            )
            HorizontalDivider(color = RuleLine.copy(alpha = 0.7f), thickness = 1.dp)
        }
        content()
    }
}

@Composable
private fun VintageButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    secondary: Boolean = false
) {
    if (secondary) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(48.dp),
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, Ink),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink)
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        Button(
            onClick = onClick,
            modifier = modifier.height(48.dp),
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = PaperCard)
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun VintageChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) Ink else Color.Transparent)
            .border(1.dp, Ink, RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) PaperCard else Ink
        )
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier, accent: Color = Ink) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(PaperCard)
            .border(1.dp, RuleLine, RoundedCornerShape(4.dp))
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = accent)
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = InkSoft)
    }
}

@Composable
private fun LegendSwatch(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkSoft)
    }
}

private fun averageRatings(list: List<MatchRecord>): Map<Skill, Double> =
    Skill.entries.associateWith { skill ->
        if (list.isEmpty()) 0.0 else list.map { it.ratings[skill] ?: 6 }.average()
    }

// ============================================================
// MENU / HOME
// ============================================================

@Composable
fun MenuScreen(
    matches: List<MatchRecord>,
    weeklyHours: Map<String, Float>,
    onSetWeeklyHours: (String, Float) -> Unit,
    onGoLog: () -> Unit,
    onGoHistory: () -> Unit,
    onGoTeam: () -> Unit,
    onGoSummary: () -> Unit
) {
    val total = matches.size
    val wins = matches.count { it.wonMatch }
    val avg = if (total == 0) 0.0 else matches.map { it.overallRating }.average()
    val recent = matches.takeLast(5)
    val surfaceForCourt = matches.lastOrNull()?.surface ?: CourtSurface.CLAY

    val weekKey = remember { currentWeekKey() }
    val thisWeekHours = weeklyHours[weekKey] ?: 0f
    val loggedWeeks = weeklyHours.values.filter { it > 0f }
    val avgHours = if (loggedWeeks.isEmpty()) 0f else loggedWeeks.average().toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Parchment)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text("EST. 1877", style = MaterialTheme.typography.labelSmall, color = InkSoft)
            Text("TENNIS", style = MaterialTheme.typography.displayLarge, color = Ink)
            Text("· JOURNAL ·", style = MaterialTheme.typography.labelLarge, color = Clay)
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = RuleLine, thickness = 1.dp)
        }

        VintageCard(title = "Court of Play") {
            CourtLoopAnimation(
                surface = surfaceForCourt,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
            )
            Text(
                "Singles rally · ${surfaceForCourt.label}",
                style = MaterialTheme.typography.labelSmall,
                color = InkSoft,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        VintageCard(title = "Weekly Court Hours") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Week ${weekKey.substringAfter("-W")}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink
                    )
                    Text(
                        "This week on court",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSoft
                    )
                }
                HoursStepper(thisWeekHours) { newValue ->
                    onSetWeeklyHours(weekKey, newValue)
                }
            }
            if (loggedWeeks.isNotEmpty()) {
                Text(
                    String.format(
                        Locale.US,
                        "Ø %.1f h / week · %d weeks logged",
                        avgHours,
                        loggedWeeks.size
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft
                )
            }
        }

        VintageCard(title = "Recent Form") {
            if (recent.isEmpty()) {
                Text("No matches recorded yet.", color = InkSoft)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recent.forEach { m ->
                        val won = m.wonMatch
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (won) Forest else Clay),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (won) "W" else "L",
                                color = PaperCard,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "${recent.count { it.wonMatch }} of last ${recent.size} won",
                    color = InkSoft,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatBox("Matches", "$total", Modifier.weight(1f))
            StatBox("Wins", "$wins", Modifier.weight(1f), Forest)
            StatBox("Avg Feel", String.format(Locale.US, "%.1f", avg), Modifier.weight(1f), Clay)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VintageButton("Log Match", Modifier.weight(1f), onGoLog)
            VintageButton("History", Modifier.weight(1f), onGoHistory, secondary = true)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VintageButton("Teammates", Modifier.weight(1f), onGoTeam, secondary = true)
            VintageButton("Summary", Modifier.weight(1f), onGoSummary, secondary = true)
        }

        Spacer(Modifier.height(100.dp))
    }
}

// ============================================================
// LOG MATCH
// ============================================================

@Composable
fun LogMatchScreen(onSave: (MatchRecord) -> Unit) {
    var matchType by remember { mutableStateOf(MatchType.SINGLES) }
    var surface by remember { mutableStateOf(CourtSurface.CLAY) }
    var opponent by remember { mutableStateOf("") }
    var partner by remember { mutableStateOf("") }
    var opponent2 by remember { mutableStateOf("") }

    var set1You by remember { mutableStateOf(6) }
    var set1Opp by remember { mutableStateOf(4) }
    var set2You by remember { mutableStateOf(3) }
    var set2Opp by remember { mutableStateOf(6) }
    var mtbYou by remember { mutableStateOf(10) }
    var mtbOpp by remember { mutableStateOf(8) }
    var note by remember { mutableStateOf("") }

    val ratings = remember {
        mutableStateMapOf<Skill, Int>().apply {
            Skill.entries.forEach { put(it, 6) }
        }
    }

    val s1WonYou = set1You > set1Opp
    val s2WonYou = set2You > set2Opp
    val splitSets = s1WonYou != s2WonYou

    val error = remember(set1You, set1Opp, set2You, set2Opp, splitSets, mtbYou, mtbOpp) {
        MatchRecord.validateSet(set1You, set1Opp)
            ?: MatchRecord.validateSet(set2You, set2Opp)
            ?: if (splitSets) MatchRecord.validateMatchTiebreak(mtbYou, mtbOpp) else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Parchment)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text("RECORD MATCH", style = MaterialTheme.typography.headlineLarge, color = Ink)
            Spacer(Modifier.height(4.dp))
            HorizontalDivider(color = RuleLine, thickness = 1.dp)
        }

        VintageCard(title = "Match Type") {
            MatchTypeToggle(selected = matchType, onSelect = { matchType = it })
            if (matchType == MatchType.SINGLES) {
                VintageField(opponent, { opponent = it }, "Opponent name", Modifier.fillMaxWidth())
            } else {
                VintageField(partner, { partner = it }, "Your partner", Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VintageField(opponent, { opponent = it }, "Opponent 1", Modifier.weight(1f))
                    VintageField(opponent2, { opponent2 = it }, "Opponent 2", Modifier.weight(1f))
                }
            }
        }

        VintageCard(title = "Surface") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CourtSurface.entries.take(2).forEach { s ->
                    SurfaceChip(s, surface == s, Modifier.weight(1f)) { surface = s }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CourtSurface.entries.drop(2).forEach { s ->
                    SurfaceChip(s, surface == s, Modifier.weight(1f)) { surface = s }
                }
            }
        }

        VintageCard(title = "Score") {
            ScoreSetRow("Set 1", set1You, set1Opp, { set1You = it }, { set1Opp = it })
            ScoreSetRow("Set 2", set2You, set2Opp, { set2You = it }, { set2Opp = it })

            AnimatedContent(
                targetState = splitSets,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "mtb"
            ) { isSplit ->
                if (isSplit) {
                    Column {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "1–1 in sets → Match Tiebreak to 10 (2-point lead)",
                            color = Clay,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        ScoreSetRow("Match TB", mtbYou, mtbOpp, { mtbYou = it }, { mtbOpp = it }, max = 20)
                    }
                }
            }

            if (error != null) {
                Text("⚠ $error", color = Clay, style = MaterialTheme.typography.labelSmall)
            }
        }

        VintageCard(title = "Feel Radar") {
            PlaystyleRadarChart(
                labels = Skill.entries.map { it.short },
                primaryValues = Skill.entries.map { (ratings[it] ?: 6).toFloat() },
                primaryLabelValues = Skill.entries.map { (ratings[it] ?: 6).toString() },
                modifier = Modifier.fillMaxWidth().height(300.dp)
            )
        }

        VintageCard(title = "How Did It Feel? (1–10)") {
            Skill.entries.forEach { skill ->
                val value = ratings[skill] ?: 6
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(skill.label, style = MaterialTheme.typography.bodyMedium, color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("$value / 10", style = MaterialTheme.typography.bodyMedium, color = Clay, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = value.toFloat(),
                        onValueChange = { ratings[skill] = it.roundToInt().coerceIn(1, 10) },
                        valueRange = 1f..10f,
                        steps = 8,
                        colors = SliderDefaults.colors(
                            thumbColor = Clay,
                            activeTrackColor = Clay,
                            inactiveTrackColor = ParchmentDeep,
                            activeTickColor = PaperCard,
                            inactiveTickColor = RuleLine
                        )
                    )
                }
            }
        }

        VintageCard(title = "Note") {
            VintageField(note, { note = it }, "Quick feeling note (optional)", Modifier.fillMaxWidth())
        }

        Button(
            onClick = {
                val record = MatchRecord(
                    matchType = matchType,
                    surface = surface,
                    opponent = opponent.ifBlank { if (matchType == MatchType.DOUBLES) "Opponent 1" else "Opponent" },
                    partner = if (matchType == MatchType.DOUBLES) partner.trim() else "",
                    opponent2 = if (matchType == MatchType.DOUBLES) opponent2.trim() else "",
                    set1You = set1You,
                    set1Opp = set1Opp,
                    set2You = set2You,
                    set2Opp = set2Opp,
                    mtbYou = if (splitSets) mtbYou else null,
                    mtbOpp = if (splitSets) mtbOpp else null,
                    ratings = ratings.toMap(),
                    note = note.trim()
                )
                onSave(record)
            },
            enabled = error == null,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = PaperCard)
        ) {
            Text("SUBMIT & VIEW SUMMARY", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(Modifier.height(100.dp))
    }
}

@Composable
private fun SurfaceChip(
    surface: CourtSurface,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) surfaceColor(surface) else Color.Transparent)
            .border(1.dp, if (selected) surfaceColor(surface) else Ink, RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) PaperCard else surfaceColor(surface))
        )
        Spacer(Modifier.width(6.dp))
        Text(
            surface.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) PaperCard else Ink
        )
    }
}

@Composable
private fun MatchTypeToggle(selected: MatchType, onSelect: (MatchType) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, Ink, RoundedCornerShape(4.dp))
    ) {
        MatchType.entries.forEach { type ->
            val active = selected == type
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (active) Ink else Color.Transparent)
                    .clickable { onSelect(type) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    type.label.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) PaperCard else Ink
                )
            }
        }
    }
}

@Composable
private fun VintageField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier,
        singleLine = true,
        shape = RoundedCornerShape(4.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Clay,
            unfocusedBorderColor = RuleLine,
            focusedLabelColor = Clay,
            unfocusedLabelColor = InkSoft,
            cursorColor = Clay,
            focusedTextColor = Ink,
            unfocusedTextColor = Ink
        )
    )
}

@Composable
private fun ScoreSetRow(
    label: String,
    you: Int,
    opp: Int,
    onYou: (Int) -> Unit,
    onOpp: (Int) -> Unit,
    max: Int = 7
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = InkSoft, modifier = Modifier.width(80.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberStepper(you, 0, max) { onYou(it) }
            Text("-", color = InkSoft, fontWeight = FontWeight.Bold)
            NumberStepper(opp, 0, max) { onOpp(it) }
        }
    }
}

@Composable
private fun NumberStepper(value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, RuleLine, RoundedCornerShape(4.dp))
            .background(PaperCard)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepButton("−") { if (value > min) onChange(value - 1) }
        Text(
            "$value",
            modifier = Modifier.width(30.dp),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            color = Ink,
            fontSize = 18.sp
        )
        StepButton("+") { if (value < max) onChange(value + 1) }
    }
}

@Composable
private fun StepButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(3.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, style = MaterialTheme.typography.headlineSmall, color = Clay)
    }
}

@Composable
private fun HoursStepper(value: Float, onChange: (Float) -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, RuleLine, RoundedCornerShape(4.dp))
            .background(PaperCard)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepButton("−") {
            val nv = (value - 0.5f).coerceAtLeast(0f)
            if (nv != value) onChange(nv)
        }
        Text(
            String.format(Locale.US, "%.1f h", value),
            modifier = Modifier.width(64.dp),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            color = Ink,
            fontSize = 16.sp
        )
        StepButton("+") {
            val nv = (value + 0.5f).coerceAtMost(60f)
            if (nv != value) onChange(nv)
        }
    }
}

// ============================================================
// MATCH SUMMARY
// ============================================================

@Composable
fun MatchSummaryScreen(
    match: MatchRecord,
    historyAvg: Map<Skill, Double>?,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Parchment)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Ink)
            }
            Column {
                Text(
                    "PLAYSTYLE · ${match.matchType.label.uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft
                )
                Text(
                    match.archetype,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Clay
                )
            }
        }

        VintageCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        match.matchupLine,
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(surfaceColor(match.surface))
                        )
                        Text(
                            "${match.surface.label} · ${match.scoreSummary}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSoft
                        )
                    }
                    Text(
                        SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(match.timestamp)),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSoft
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (match.wonMatch) "WIN" else "LOSS",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (match.wonMatch) Forest else Clay
                    )
                    Text(
                        String.format(Locale.US, "%.1f / 10", match.overallRating),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink
                    )
                }
            }
        }

        VintageCard(title = if (historyAvg != null) "Match Feel vs All-Time Avg" else "Match Feel Radar") {
            val labels = Skill.entries.map { it.short }
            val primary = Skill.entries.map { (match.ratings[it] ?: 5).toFloat() }
            val primaryDisplay = Skill.entries.map { (match.ratings[it] ?: 5).toString() }
            val secondary = historyAvg?.let { avg ->
                Skill.entries.map { (avg[it] ?: 0.0).toFloat() }
            }

            PlaystyleRadarChart(
                labels = labels,
                primaryValues = primary,
                primaryLabelValues = primaryDisplay,
                secondaryValues = secondary,
                modifier = Modifier.fillMaxWidth().height(320.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendSwatch("This Match", Clay)
                if (secondary != null) {
                    Spacer(Modifier.width(16.dp))
                    LegendSwatch("All-Time Avg", Forest)
                }
            }
        }

        VintageCard(title = "Skill Breakdown") {
            Skill.entries.forEach { skill ->
                val cur = (match.ratings[skill] ?: 5).toDouble()
                val avg = historyAvg?.get(skill) ?: cur
                val delta = cur - avg
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(skill.label, style = MaterialTheme.typography.bodyMedium, color = Ink, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${cur.toInt()}/10", style = MaterialTheme.typography.bodyMedium, color = Ink, fontWeight = FontWeight.Bold)
                            if (historyAvg != null) {
                                Text(
                                    String.format(Locale.US, "%+.1f", delta),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (delta >= 0) Forest else Clay
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(ParchmentDeep)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((cur.toFloat() / 10f).coerceIn(0f, 1f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Clay)
                        )
                    }
                }
            }
        }

        if (match.note.isNotBlank()) {
            VintageCard(title = "Feeling Note") {
                Text(match.note, style = MaterialTheme.typography.bodyMedium, color = Ink)
            }
        }

        Spacer(Modifier.height(60.dp))
    }
}

// ============================================================
// HISTORY
// ============================================================

@Composable
fun HistoryScreen(
    matches: List<MatchRecord>,
    onSelectMatch: (MatchRecord) -> Unit
) {
    var filter by remember { mutableStateOf<MatchType?>(null) }

    val filtered = remember(matches, filter) {
        if (filter == null) matches else matches.filter { it.matchType == filter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Parchment)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Text("HISTORY", style = MaterialTheme.typography.headlineLarge, color = Ink)
        Text("Match ledger", style = MaterialTheme.typography.labelSmall, color = InkSoft)
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = RuleLine, thickness = 1.dp)
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf<MatchType?>(null, MatchType.SINGLES, MatchType.DOUBLES).forEach { opt ->
                VintageChip(
                    label = opt?.label ?: "All",
                    selected = filter == opt,
                    onClick = { filter = opt }
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (matches.isEmpty()) "No matches yet.\nLog your first match in the 'Log' tab."
                    else "No ${filter?.label ?: ""} matches yet.",
                    color = InkSoft,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered.reversed()) { match ->
                    VintageCard(onClick = { onSelectMatch(match) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    "vs ${match.opponentsLine}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Ink
                                )
                                if (match.matchType == MatchType.DOUBLES) {
                                    val partnerText = if (match.partner.isBlank()) "Doubles" else "with ${match.partner}"
                                    Text(partnerText, style = MaterialTheme.typography.labelSmall, color = Forest)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(surfaceColor(match.surface))
                                    )
                                    Text(
                                        match.surface.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSoft
                                    )
                                    Text("·", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                                    Text(
                                        match.scoreSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSoft
                                    )
                                }
                                Text(match.archetype, style = MaterialTheme.typography.labelSmall, color = Clay)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    if (match.wonMatch) "WIN" else "LOSS",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (match.wonMatch) Forest else Clay
                                )
                                Text(
                                    String.format(Locale.US, "%.1f/10", match.overallRating),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSoft
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(90.dp)) }
            }
        }
    }
}

// ============================================================
// TEAMMATES
// ============================================================

@Composable
fun TeammatesScreen(
    matches: List<MatchRecord>,
    onSelect: (String) -> Unit
) {
    val doubles = matches.filter { it.matchType == MatchType.DOUBLES && it.partner.isNotBlank() }
    val grouped = doubles.groupBy { it.partner.trim() }.toList()
        .sortedWith(compareByDescending<Pair<String, List<MatchRecord>>> { it.second.size }.thenBy { it.first })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Parchment)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Text("TEAMMATES", style = MaterialTheme.typography.headlineLarge, color = Ink)
        Text("Doubles partners & record together", style = MaterialTheme.typography.labelSmall, color = InkSoft)
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = RuleLine, thickness = 1.dp)
        Spacer(Modifier.height(12.dp))

        if (grouped.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No doubles matches yet.\nLog a Doubles match to see teammates here.",
                    color = InkSoft,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(grouped) { (name, list) ->
                    val wins = list.count { it.wonMatch }
                    val losses = list.size - wins
                    val winPct = if (list.isEmpty()) 0 else wins * 100 / list.size
                    VintageCard(onClick = { onSelect(name) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.titleLarge, color = Ink)
                                Text(
                                    "${list.size} matches · ${wins}W ${losses}L",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSoft
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "$winPct%",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = if (wins >= losses) Forest else Clay
                                )
                                Text("win rate", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(90.dp)) }
            }
        }
    }
}

@Composable
fun TeammateDetailScreen(
    teammate: String,
    matches: List<MatchRecord>,
    allMatches: List<MatchRecord>,
    onBack: () -> Unit,
    onSelectMatch: (MatchRecord) -> Unit
) {
    val teamMatches = remember(matches, teammate) {
        matches.filter { it.matchType == MatchType.DOUBLES && it.partner.trim() == teammate.trim() }
    }
    val teamAvg = remember(teamMatches) { averageRatings(teamMatches) }
    val allAvg = remember(allMatches) { averageRatings(allMatches) }

    val wins = teamMatches.count { it.wonMatch }
    val losses = teamMatches.size - wins
    val winPct = if (teamMatches.isEmpty()) 0 else wins * 100 / teamMatches.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Parchment)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Ink)
            }
            Column {
                Text("TEAMMATE", style = MaterialTheme.typography.labelMedium, color = Clay)
                Text(teammate, style = MaterialTheme.typography.headlineMedium, color = Ink)
            }
        }

        if (teamMatches.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("No matches found with $teammate.", color = InkSoft)
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatBox("Matches", "${teamMatches.size}", Modifier.weight(1f))
                    StatBox("Wins", "$wins", Modifier.weight(1f), Forest)
                    StatBox("Win %", "$winPct%", Modifier.weight(1f), if (wins >= losses) Forest else Clay)
                }
            }

            item {
                VintageCard(title = "Performance Radar") {
                    PlaystyleRadarChart(
                        labels = Skill.entries.map { it.short },
                        primaryValues = Skill.entries.map { (teamAvg[it] ?: 0.0).toFloat() },
                        primaryLabelValues = Skill.entries.map { String.format(Locale.US, "%.1f", teamAvg[it] ?: 0.0) },
                        secondaryValues = Skill.entries.map { (allAvg[it] ?: 0.0).toFloat() },
                        modifier = Modifier.fillMaxWidth().height(320.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendSwatch("With $teammate", Clay)
                        Spacer(Modifier.width(16.dp))
                        LegendSwatch("All-Time Avg", Forest)
                    }
                }
            }

            item {
                Text("MATCHES TOGETHER", style = MaterialTheme.typography.labelMedium, color = Clay)
            }

            items(teamMatches.reversed()) { m ->
                VintageCard(onClick = { onSelectMatch(m) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("vs ${m.opponentsLine}", style = MaterialTheme.typography.titleMedium, color = Ink)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(surfaceColor(m.surface))
                                )
                                Text(
                                    "${m.surface.label} · ${m.scoreSummary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSoft
                                )
                            }
                            Text(
                                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(m.timestamp)),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSoft
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                if (m.wonMatch) "WIN" else "LOSS",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (m.wonMatch) Forest else Clay
                            )
                            Text(
                                String.format(Locale.US, "%.1f/10", m.overallRating),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSoft
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(90.dp)) }
        }
    }
}

// ============================================================
// ALL-TIME SUMMARY
// ============================================================

@Composable
fun AllTimeSummaryScreen(
    matches: List<MatchRecord>,
    weeklyHours: Map<String, Float>
) {
    var filter by remember { mutableStateOf<MatchType?>(null) }

    val filtered = remember(matches, filter) {
        if (filter == null) matches else matches.filter { it.matchType == filter }
    }

    val allAvg = remember(filtered) { averageRatings(filtered) }
    val recentAvg = remember(filtered) {
        val recent = filtered.takeLast(5)
        averageRatings(recent)
    }
    val wins = filtered.count { it.wonMatch }
    val losses = filtered.size - wins
    val avgOverall = if (filtered.isEmpty()) 0.0 else filtered.map { it.overallRating }.average()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Parchment)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("ALL-TIME SUMMARY", style = MaterialTheme.typography.headlineLarge, color = Ink)
        HorizontalDivider(color = RuleLine, thickness = 1.dp)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf<MatchType?>(null, MatchType.SINGLES, MatchType.DOUBLES).forEach { opt ->
                VintageChip(
                    label = opt?.label ?: "All",
                    selected = filter == opt,
                    onClick = { filter = opt }
                )
            }
        }

        // Weekly hours graph (always visible, independent of match filter)
        VintageCard(title = "Weekly Court Hours") {
            val sorted = weeklyHours.toList()
                .filter { it.second >= 0f }
                .sortedBy { it.first }
                .takeLast(8)
            if (sorted.isEmpty()) {
                Text(
                    "Enter weekly hours on the Menu tab to see the trend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft
                )
            } else {
                WeeklyHoursBarChart(
                    entries = sorted,
                    modifier = Modifier.fillMaxWidth()
                )
                val vals = sorted.map { it.second }
                val avgH = vals.average().toFloat()
                val totalH = vals.sum()
                val curKey = remember { currentWeekKey() }
                val thisWeek = weeklyHours[curKey] ?: 0f
                Text(
                    String.format(
                        Locale.US,
                        "Ø %.1f h / week  ·  %.1f h total  ·  %d weeks",
                        avgH, totalH, sorted.size
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    String.format(Locale.US, "This week: %.1f h", thisWeek),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSoft
                )
            }
        }

        if (filtered.isEmpty()) {
            Text(
                if (matches.isEmpty()) "Complete matches to populate your all-time feel profile."
                else "No ${filter?.label ?: ""} matches yet.",
                color = InkSoft
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatBox("Matches", "${filtered.size}", Modifier.weight(1f))
                StatBox("Win Rate", "${wins * 100 / filtered.size}%", Modifier.weight(1f), Forest)
                StatBox("Avg Feel", String.format(Locale.US, "%.1f", avgOverall), Modifier.weight(1f), Clay)
            }

            VintageCard(
                title = when (filter) {
                    null -> "All-Time Match-Feel Graph"
                    MatchType.SINGLES -> "Singles Match-Feel Graph"
                    MatchType.DOUBLES -> "Doubles Match-Feel Graph"
                }
            ) {
                PlaystyleRadarChart(
                    labels = Skill.entries.map { it.short },
                    primaryValues = Skill.entries.map { (allAvg[it] ?: 0.0).toFloat() },
                    primaryLabelValues = Skill.entries.map { String.format(Locale.US, "%.1f", allAvg[it] ?: 0.0) },
                    secondaryValues = Skill.entries.map { (recentAvg[it] ?: 0.0).toFloat() },
                    modifier = Modifier.fillMaxWidth().height(320.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendSwatch("All-Time Avg", Clay)
                    Spacer(Modifier.width(16.dp))
                    LegendSwatch("Last 5 Matches", Forest)
                }
            }

            VintageCard(title = "Match Record") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$wins", style = MaterialTheme.typography.headlineLarge, color = Forest)
                        Text("Wins", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$losses", style = MaterialTheme.typography.headlineLarge, color = Clay)
                        Text("Losses", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                    }
                }
            }

            VintageCard(title = "All-Time Skill Averages") {
                Skill.entries.forEach { skill ->
                    val v = allAvg[skill] ?: 0.0
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(skill.label, style = MaterialTheme.typography.bodyMedium, color = Ink, fontWeight = FontWeight.SemiBold)
                            Text(
                                String.format(Locale.US, "%.1f / 10", v),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Clay,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(ParchmentDeep)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((v / 10.0).toFloat().coerceIn(0f, 1f))
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Forest)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(90.dp))
    }
}

@Composable
private fun WeeklyHoursBarChart(
    entries: List<Pair<String, Float>>,
    modifier: Modifier = Modifier
) {
    val maxVal = (entries.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(4f)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        entries.forEach { (key, value) ->
            val frac = (value / maxVal).coerceIn(0f, 1f)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    if (value > 0f) String.format(Locale.US, "%.1f", value) else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSoft
                )
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((110f * frac).coerceAtLeast(3f).dp)
                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                        .background(Clay)
                )
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = RuleLine.copy(alpha = 0.6f), thickness = 1.dp)
                Spacer(Modifier.height(2.dp))
                Text(
                    "W${key.substringAfter("-W")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSoft
                )
            }
        }
    }
}
