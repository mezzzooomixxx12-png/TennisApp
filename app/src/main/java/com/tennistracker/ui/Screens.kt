package com.tennistracker.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tennistracker.data.CourtSurface
import com.tennistracker.data.MatchRecord
import com.tennistracker.data.MatchType
import com.tennistracker.data.Skill
import com.tennistracker.data.currentWeekKey
import com.tennistracker.data.weekKeyFor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class AppTab(val title: String) {
    MENU("Menu"),
    LOG("Log"),
    HISTORY("History"),
    TEAM("Players"),
    FOCUS("Fokus"),
    SUMMARY("TL;DR")
}

// ============================================================
// Shared vintage components
// ============================================================

@Composable
internal fun VintageCard(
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit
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
private fun NameChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) Ink else Color.Transparent)
            .border(1.dp, if (selected) Ink else RuleLine, RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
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

private fun winStreak(matches: List<MatchRecord>): Int {
    var streak = 0
    for (m in matches.reversed()) {
        if (m.isTraining) continue
        if (m.wonMatch) streak++ else break
    }
    return streak
}

private fun hoursStreak(weeklyHours: Map<String, Float>): Int {
    var streak = 0
    val cal = Calendar.getInstance().apply {
        firstDayOfWeek = Calendar.MONDAY
        minimalDaysInFirstWeek = 4
    }
    while (true) {
        val key = weekKeyFor(cal.timeInMillis)
        val hours = weeklyHours[key] ?: 0f
        if (hours > 0f) {
            streak++
            cal.add(Calendar.WEEK_OF_YEAR, -1)
        } else break
    }
    return streak
}

private data class NameCount(val name: String, val count: Int)

private fun nameCounts(matches: List<MatchRecord>): List<NameCount> {
    val map = mutableMapOf<String, MutableSet<String>>()
    matches.forEach { m ->
        listOf(m.opponent, m.opponent2, m.partner).forEach { raw ->
            val n = raw.trim()
            if (n.isNotEmpty()) {
                map.getOrPut(n) { mutableSetOf() }.add(m.id)
            }
        }
    }
    return map.map { NameCount(it.key, it.value.size) }
        .sortedWith(compareByDescending<NameCount> { it.count }.thenBy { it.name })
}

private fun opponentNames(m: MatchRecord): List<String> {
    return if (m.matchType == MatchType.DOUBLES) {
        listOfNotNull(
            m.opponent.trim().takeIf { it.isNotBlank() },
            m.opponent2.trim().takeIf { it.isNotBlank() }
        ).distinct()
    } else {
        listOf(m.opponent.trim().ifBlank { "Opponent" })
    }
}

// ============================================================
// Scoreboard Block
// ============================================================

@Composable
fun ScoreboardBlock(
    match: MatchRecord,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val columns = buildList<Pair<String, Pair<Int, Int>>> {
        add("S1" to (match.set1You to match.set1Opp))
        if (match.set2Played) add("S2" to (match.set2You to match.set2Opp))
        if (match.set3Played) add("S3" to ((match.set3You ?: 0) to (match.set3Opp ?: 0)))
        val mtbY = match.mtbYou
        val mtbO = match.mtbOpp
        if (match.isSplitSets && mtbY != null && mtbO != null) {
            add("MTB" to (mtbY to mtbO))
        }
    }
    val youLabel = if (match.matchType == MatchType.DOUBLES && match.partner.isNotBlank())
        "You & ${match.partner}" else "You"
    val oppLabel = match.opponentsLine

    val scoreWidth = if (compact) 30.dp else 40.dp
    val nameStyle = if (compact) MaterialTheme.typography.bodySmall
    else MaterialTheme.typography.bodyMedium
    val scoreStyle = if (compact) MaterialTheme.typography.bodySmall
    else MaterialTheme.typography.titleMedium
    val headerStyle = MaterialTheme.typography.labelSmall

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            columns.forEach { (label, _) ->
                Text(
                    label,
                    style = headerStyle,
                    color = InkSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(scoreWidth)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                youLabel,
                style = nameStyle,
                color = Ink,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            columns.forEach { (_, pair) ->
                val (y, o) = pair
                val won = y > o
                Text(
                    "$y",
                    style = scoreStyle,
                    color = if (won) Forest else Ink,
                    fontWeight = if (won) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(scoreWidth)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                oppLabel,
                style = nameStyle,
                color = Ink,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            columns.forEach { (_, pair) ->
                val (y, o) = pair
                val won = o > y
                Text(
                    "$o",
                    style = scoreStyle,
                    color = if (won) Forest else Ink,
                    fontWeight = if (won) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(scoreWidth)
                )
            }
        }
    }
}

@Composable
private fun MatchScoreTableCard(
    match: MatchRecord,
    onClick: (() -> Unit)? = null
) {
    VintageCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(surfaceColor(match.surface))
                )
                Text(match.surface.label, style = MaterialTheme.typography.labelSmall, color = InkSoft)
                Text("·", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                Text(
                    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(match.timestamp)),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSoft
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    when {
                        match.isTraining -> "TRAINING"
                        match.wonMatch -> "WIN"
                        else -> "LOSS"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        match.isTraining -> Clay
                        match.wonMatch -> Forest
                        else -> Clay
                    },
                    fontWeight = FontWeight.Bold
                )
                Text("·", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                Text(
                    String.format(Locale.US, "Ø %.1f", match.overallRating),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSoft
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        ScoreboardBlock(match, modifier = Modifier.fillMaxWidth())
    }
}

// ============================================================
// Share helpers (Text)
// ============================================================

private fun shareViaSheet(context: Context, title: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, title))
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
    val wins = matches.count { !it.isTraining && it.wonMatch }
    val avg = if (total == 0) 0.0 else matches.map { it.overallRating }.average()
    val recent = matches.filter { !it.isTraining }.takeLast(5)
    val surfaceForCourt = matches.lastOrNull()?.surface ?: CourtSurface.CLAY

    val weekKey = remember { currentWeekKey() }
    val thisWeekHours = weeklyHours[weekKey] ?: 0f
    val loggedWeeks = weeklyHours.values.filter { it > 0f }
    val avgHours = if (loggedWeeks.isEmpty()) 0f else loggedWeeks.average().toFloat()

    val curWinStreak = remember(matches) { winStreak(matches) }
    val curHoursStreak = remember(weeklyHours) { hoursStreak(weeklyHours) }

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

        if (curWinStreak > 0 || curHoursStreak > 0) {
            VintageCard(title = "Streaks") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (curWinStreak > 0) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "$curWinStreak",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Forest
                            )
                            Text(
                                if (curWinStreak == 1) "win in a row" else "wins in a row",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSoft
                            )
                        }
                    }
                    if (curHoursStreak > 0) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "$curHoursStreak",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Clay
                            )
                            Text(
                                if (curHoursStreak == 1) "week on court" else "weeks on court",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSoft
                            )
                        }
                    }
                }
            }
        }

        VintageCard(title = "Court of Play") {
            CourtLoopAnimation(
                surface = surfaceForCourt,
                matches = matches,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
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
                Text("No singles or doubles matches recorded yet.", color = InkSoft)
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
            VintageButton("Players", Modifier.weight(1f), onGoTeam, secondary = true)
            VintageButton("TL;DR", Modifier.weight(1f), onGoSummary, secondary = true)
        }

        Spacer(Modifier.height(100.dp))
    }
}

// ============================================================
// LOG MATCH
// ============================================================

@Composable
fun LogMatchScreen(
    initialRecord: MatchRecord? = null,
    knownNames: List<String> = emptyList(),
    onSave: (MatchRecord) -> Unit,
    onCancel: () -> Unit
) {
    val isEdit = initialRecord != null

    var matchType by remember { mutableStateOf(initialRecord?.matchType ?: MatchType.SINGLES) }
    var surface by remember { mutableStateOf(initialRecord?.surface ?: CourtSurface.CLAY) }
    var opponent by remember { mutableStateOf(initialRecord?.opponent ?: "") }
    var partner by remember { mutableStateOf(initialRecord?.partner ?: "") }
    var opponent2 by remember { mutableStateOf(initialRecord?.opponent2 ?: "") }

    var set1You by remember { mutableStateOf(initialRecord?.set1You ?: 6) }
    var set1Opp by remember { mutableStateOf(initialRecord?.set1Opp ?: 4) }
    var set2You by remember { mutableStateOf(initialRecord?.set2You ?: 3) }
    var set2Opp by remember { mutableStateOf(initialRecord?.set2Opp ?: 6) }
    var set3You by remember { mutableStateOf(initialRecord?.set3You ?: 6) }
    var set3Opp by remember { mutableStateOf(initialRecord?.set3Opp ?: 4) }
    var showSet2 by remember {
        mutableStateOf(
            initialRecord == null ||
                initialRecord.matchType != MatchType.TRAINING ||
                initialRecord.set2You > 0 ||
                initialRecord.set2Opp > 0
        )
    }
    var showSet3 by remember {
        mutableStateOf(
            initialRecord?.let { rec ->
                val s3y = rec.set3You
                val s3o = rec.set3Opp
                s3y != null && s3o != null && (s3y > 0 || s3o > 0)
            } ?: false
        )
    }
    var mtbYou by remember { mutableStateOf(initialRecord?.mtbYou ?: 10) }
    var mtbOpp by remember { mutableStateOf(initialRecord?.mtbOpp ?: 8) }
    var note by remember { mutableStateOf(initialRecord?.note ?: "") }
    var energy by remember { mutableStateOf(initialRecord?.energy ?: 6) }
    var focus by remember { mutableStateOf(initialRecord?.focus ?: 6) }
    var timestamp by remember { mutableStateOf(initialRecord?.timestamp ?: System.currentTimeMillis()) }

    val ratings = remember {
        mutableStateMapOf<Skill, Int>().apply {
            Skill.entries.forEach { skill ->
                put(skill, initialRecord?.ratings?.get(skill) ?: 6)
            }
        }
    }

    val s1WonYou = set1You > set1Opp
    val s2WonYou = set2You > set2Opp
    val splitSets = s1WonYou != s2WonYou
    val showMtb = matchType != MatchType.TRAINING && splitSets

    val error = remember(
        matchType, set1You, set1Opp, set2You, set2Opp, set3You, set3Opp,
        showSet2, showSet3, splitSets, mtbYou, mtbOpp
    ) {
        if (matchType == MatchType.TRAINING) {
            MatchRecord.validateTrainingScore(
                set1You,
                set1Opp,
                if (showSet2) set2You else 0,
                if (showSet2) set2Opp else 0,
                if (showSet3) set3You else null,
                if (showSet3) set3Opp else null
            )
        } else {
            MatchRecord.validateSet(set1You, set1Opp)
                ?: MatchRecord.validateSet(set2You, set2Opp)
                ?: if (splitSets) MatchRecord.validateMatchTiebreak(mtbYou, mtbOpp) else null
        }
    }

    fun suggestionsFor(input: String): List<String> {
        val q = input.trim().lowercase()
        if (q.isEmpty()) return knownNames.take(5)
        return knownNames
            .filter { it.lowercase().contains(q) && it.lowercase() != q }
            .take(6)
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Ink)
            }
            Column {
                Text(
                    when {
                        isEdit -> "EDIT MATCH"
                        matchType == MatchType.TRAINING -> "RECORD TRAINING"
                        else -> "RECORD MATCH"
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = Ink
                )
            }
        }
        HorizontalDivider(color = RuleLine, thickness = 1.dp)

        VintageCard(title = "When") {
            DateTimeField(timestamp = timestamp, onChange = { timestamp = it })
        }

        VintageCard(title = "Match Type") {
            MatchTypeToggle(selected = matchType, onSelect = { selected ->
                if (selected == MatchType.TRAINING && matchType != MatchType.TRAINING && initialRecord == null) {
                    showSet2 = false
                    showSet3 = false
                }
                matchType = selected
            })
            if (matchType != MatchType.DOUBLES) {
                if (matchType == MatchType.TRAINING) {
                    Text(
                        "Training matches are always played against one opponent.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                }
                VintageField(
                    value = opponent,
                    onValueChange = { opponent = it },
                    label = "Opponent name",
                    modifier = Modifier.fillMaxWidth(),
                    suggestions = suggestionsFor(opponent)
                )
            } else {
                VintageField(
                    value = partner,
                    onValueChange = { partner = it },
                    label = "Your partner",
                    modifier = Modifier.fillMaxWidth(),
                    suggestions = suggestionsFor(partner)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VintageField(
                        value = opponent,
                        onValueChange = { opponent = it },
                        label = "Opponent 1",
                        modifier = Modifier.weight(1f),
                        suggestions = suggestionsFor(opponent)
                    )
                    VintageField(
                        value = opponent2,
                        onValueChange = { opponent2 = it },
                        label = "Opponent 2",
                        modifier = Modifier.weight(1f),
                        suggestions = suggestionsFor(opponent2)
                    )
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
            if (matchType == MatchType.TRAINING) {
                ScoreSetRow("Set 1", set1You, set1Opp, { set1You = it }, { set1Opp = it }, max = 99)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VintageChip(
                        label = "Set 2",
                        selected = showSet2,
                        onClick = {
                            val next = !showSet2
                            showSet2 = next
                            if (!next) showSet3 = false
                        }
                    )
                    VintageChip(
                        label = "Set 3",
                        selected = showSet3,
                        onClick = {
                            val next = !showSet3
                            showSet3 = next
                            if (next) showSet2 = true
                        }
                    )
                }
                if (showSet2) {
                    ScoreSetRow("Set 2", set2You, set2Opp, { set2You = it }, { set2Opp = it }, max = 99)
                }
                if (showSet3) {
                    ScoreSetRow("Set 3", set3You, set3Opp, { set3You = it }, { set3Opp = it }, max = 99)
                }
                Text(
                    "Training: any number of games per set (0–99), one to three sets. No 6/7-game set rule.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft
                )
            } else {
                ScoreSetRow("Set 1", set1You, set1Opp, { set1You = it }, { set1Opp = it })
                ScoreSetRow("Set 2", set2You, set2Opp, { set2You = it }, { set2Opp = it })

                AnimatedContent(
                    targetState = showMtb,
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

        VintageCard(title = "Skills (1–10)") {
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
                        colors = vintageSliderColors()
                    )
                }
            }
        }

        VintageCard(title = "Body & Mind (1–10)") {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Energy", style = MaterialTheme.typography.bodyMedium, color = Ink, fontWeight = FontWeight.SemiBold)
                    Text("$energy / 10", style = MaterialTheme.typography.bodyMedium, color = Forest, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = energy.toFloat(),
                    onValueChange = { energy = it.roundToInt().coerceIn(1, 10) },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = vintageSliderColors()
                )
            }
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Focus", style = MaterialTheme.typography.bodyMedium, color = Ink, fontWeight = FontWeight.SemiBold)
                    Text("$focus / 10", style = MaterialTheme.typography.bodyMedium, color = Forest, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = focus.toFloat(),
                    onValueChange = { focus = it.roundToInt().coerceIn(1, 10) },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = vintageSliderColors()
                )
            }
        }

        VintageCard(title = "Note") {
            VintageField(note, { note = it }, "Quick feeling note (optional)", Modifier.fillMaxWidth())
        }

        Button(
            onClick = {
                val training = matchType == MatchType.TRAINING
                val record = MatchRecord(
                    id = initialRecord?.id ?: java.util.UUID.randomUUID().toString(),
                    timestamp = timestamp,
                    matchType = matchType,
                    surface = surface,
                    opponent = opponent.ifBlank { if (matchType == MatchType.DOUBLES) "Opponent 1" else "Opponent" },
                    partner = if (matchType == MatchType.DOUBLES) partner.trim() else "",
                    opponent2 = if (matchType == MatchType.DOUBLES) opponent2.trim() else "",
                    set1You = set1You,
                    set1Opp = set1Opp,
                    set2You = if (training && !showSet2) 0 else set2You,
                    set2Opp = if (training && !showSet2) 0 else set2Opp,
                    set3You = if (training && showSet3) set3You else null,
                    set3Opp = if (training && showSet3) set3Opp else null,
                    mtbYou = if (showMtb) mtbYou else null,
                    mtbOpp = if (showMtb) mtbOpp else null,
                    ratings = ratings.toMap(),
                    note = note.trim(),
                    energy = energy,
                    focus = focus
                )
                onSave(record)
            },
            enabled = error == null,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = PaperCard)
        ) {
            Text(
                if (isEdit) "SAVE CHANGES" else "SUBMIT & VIEW SUMMARY",
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(Modifier.height(100.dp))
    }
}

@Composable
private fun vintageSliderColors() = SliderDefaults.colors(
    thumbColor = Clay,
    activeTrackColor = Clay,
    inactiveTrackColor = ParchmentDeep,
    activeTickColor = PaperCard,
    inactiveTickColor = RuleLine
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateTimeField(timestamp: Long, onChange: (Long) -> Unit) {
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .border(1.dp, RuleLine, RoundedCornerShape(4.dp))
                .clickable { showDate = true }
                .padding(12.dp)
        ) {
            Column {
                Text("DATE", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                Text(dateFormatter.format(Date(timestamp)), style = MaterialTheme.typography.bodyMedium, color = Ink)
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .border(1.dp, RuleLine, RoundedCornerShape(4.dp))
                .clickable { showTime = true }
                .padding(12.dp)
        ) {
            Column {
                Text("TIME", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                Text(timeFormatter.format(Date(timestamp)), style = MaterialTheme.typography.bodyMedium, color = Ink)
            }
        }
    }

    if (showDate) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { newDate ->
                        val newCal = Calendar.getInstance().apply {
                            timeInMillis = timestamp
                            val dateCal = Calendar.getInstance().apply { timeInMillis = newDate }
                            set(Calendar.YEAR, dateCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, dateCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, dateCal.get(Calendar.DAY_OF_MONTH))
                        }
                        onChange(newCal.timeInMillis)
                    }
                    showDate = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDate = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTime) {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    val newCal = Calendar.getInstance().apply {
                        timeInMillis = timestamp
                        set(Calendar.HOUR_OF_DAY, timeState.hour)
                        set(Calendar.MINUTE, timeState.minute)
                        set(Calendar.SECOND, 0)
                    }
                    onChange(newCal.timeInMillis)
                    showTime = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTime = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = timeState) }
        )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VintageField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    suggestions: List<String> = emptyList()
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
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
        if (suggestions.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestions.forEach { name ->
                    NameChip(label = name, selected = false, onClick = { onValueChange(name) })
                }
            }
        }
    }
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
    allMatches: List<MatchRecord>,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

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
            Column(modifier = Modifier.weight(1f)) {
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
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, "Edit", tint = Clay)
            }
            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(Icons.Default.Delete, "Delete", tint = Clay)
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
                            match.surface.label,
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
                        when {
                            match.isTraining -> "TRAINING"
                            match.wonMatch -> "WIN"
                            else -> "LOSS"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = when {
                            match.isTraining -> Clay
                            match.wonMatch -> Forest
                            else -> Clay
                        }
                    )
                    Text(
                        String.format(Locale.US, "%.1f / 10", match.overallRating),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink
                    )
                }
            }
        }

        VintageCard(title = "Score") {
            ScoreboardBlock(match)
        }

        VintageCard(title = "Body & Mind") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatBox("Energy", "${match.energy} / 10", Modifier.weight(1f), Forest)
                StatBox("Focus", "${match.focus} / 10", Modifier.weight(1f), Forest)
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

        SurfacePerformanceCard(allMatches = allMatches, highlight = match.surface)

        if (match.note.isNotBlank()) {
            VintageCard(title = "Feeling Note") {
                Text(match.note, style = MaterialTheme.typography.bodyMedium, color = Ink)
            }
        }

        Spacer(Modifier.height(60.dp))
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete match?") },
            text = { Text("This match will be permanently removed.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) { Text("Delete", color = Clay) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SurfacePerformanceCard(allMatches: List<MatchRecord>, highlight: CourtSurface?) {
    val grouped = remember(allMatches) { allMatches.groupBy { it.surface } }
    if (grouped.isEmpty()) return
    VintageCard(title = "Surface Performance") {
        CourtSurface.entries.forEach { surface ->
            val list = grouped[surface] ?: return@forEach
            if (list.isEmpty()) return@forEach
            val competitive = list.filter { it.matchType != MatchType.TRAINING }
            val wins = competitive.count { it.wonMatch }
            val winPct = if (competitive.isEmpty()) -1 else wins * 100 / competitive.size
            val avgFeel = list.map { it.overallRating }.average()
            val isHighlight = surface == highlight
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(surfaceColor(surface))
                    )
                    Text(
                        surface.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isHighlight) Clay else Ink,
                        fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Normal
                    )
                    if (isHighlight) Text("•", color = Clay, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${list.size}m", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                    Text(
                        if (winPct < 0) "–" else "$winPct%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = when {
                            winPct < 0 -> InkSoft
                            winPct >= 50 -> Forest
                            else -> Clay
                        },
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        String.format(Locale.US, "%.1f", avgFeel),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSoft
                    )
                }
            }
        }
    }
}

// ============================================================
// HISTORY (with SAF export / import)
// ============================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    matches: List<MatchRecord>,
    onSelectMatch: (MatchRecord) -> Unit,
    exportBackup: () -> String,
    importBackup: (String) -> Int
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf<MatchType?>(null) }
    var query by remember { mutableStateOf("") }
    var showExport by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = exportBackup()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(
                    context,
                    "Backup gespeichert (${json.length} Zeichen)",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "Export fehlgeschlagen: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() }
                if (text.isNullOrBlank()) {
                    Toast.makeText(context, "Datei ist leer", Toast.LENGTH_SHORT).show()
                } else {
                    val added = importBackup(text)
                    if (added < 0) {
                        Toast.makeText(context, "Ungültiges Format", Toast.LENGTH_SHORT).show()
                    } else if (added == 0) {
                        Toast.makeText(context, "Alle Matches waren bereits vorhanden", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "$added Matches importiert", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "Import fehlgeschlagen: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val filtered = remember(matches, filter, query) {
        val q = query.trim().lowercase()
        matches.filter { m ->
            val matchesFilter = filter == null || m.matchType == filter
            val matchesQuery = q.isEmpty() ||
                m.opponentsLine.lowercase().contains(q) ||
                m.partner.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Parchment)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("HISTORY", style = MaterialTheme.typography.headlineLarge, color = Ink)
                Text("Match ledger", style = MaterialTheme.typography.labelSmall, color = InkSoft)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VintageChip(label = "Export", selected = false, onClick = { showExport = true })
                VintageChip(label = "Import", selected = false, onClick = { showImport = true })
            }
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = RuleLine, thickness = 1.dp)
        Spacer(Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf<MatchType?>(null, MatchType.SINGLES, MatchType.DOUBLES, MatchType.TRAINING).forEach { opt ->
                VintageChip(
                    label = opt?.label ?: "All",
                    selected = filter == opt,
                    onClick = { filter = opt }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search opponent or partner…", color = InkSoft) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = InkSoft) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(4.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Clay,
                unfocusedBorderColor = RuleLine,
                cursorColor = Clay,
                focusedTextColor = Ink,
                unfocusedTextColor = Ink
            )
        )
        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    when {
                        matches.isEmpty() -> "No matches yet.\nLog your first match in the 'Log' tab."
                        query.isNotBlank() -> "No matches for \"$query\"."
                        else -> "No ${filter?.label ?: ""} matches yet."
                    },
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
                    MatchScoreTableCard(match, onClick = { onSelectMatch(match) })
                }
                item { Spacer(Modifier.height(90.dp)) }
            }
        }
    }

    if (showExport) {
        AlertDialog(
            onDismissRequest = { showExport = false },
            title = { Text("Export History") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Speichere deine komplette Historie als JSON-Datei — z. B. in Downloads oder Google Drive.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                    OutlinedButton(
                        onClick = {
                            showExport = false
                            val fname = "tennis-backup-" +
                                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) +
                                ".json"
                            try {
                                exportLauncher.launch(fname)
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    "Datei-Picker nicht verfügbar: ${e.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp)
                    ) { Text("Als Datei speichern") }
                    OutlinedButton(
                        onClick = {
                            showExport = false
                            try {
                                val json = exportBackup()
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("tennis-backup", json))
                                Toast.makeText(
                                    context,
                                    "Kopiert (${json.length} Zeichen)",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Fehler: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp)
                    ) { Text("In Zwischenablage kopieren") }
                    OutlinedButton(
                        onClick = {
                            showExport = false
                            shareViaSheet(context, "Backup teilen", exportBackup())
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp)
                    ) { Text("Teilen") }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExport = false }) { Text("Schließen") }
            }
        )
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text("Import History") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Füge Matches aus einem früheren Backup hinzu. Bestehende Matches bleiben erhalten.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                    OutlinedButton(
                        onClick = {
                            showImport = false
                            try {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    "Datei-Picker nicht verfügbar: ${e.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp)
                    ) { Text("Datei auswählen") }
                    OutlinedButton(
                        onClick = {
                            showImport = false
                            try {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = cm.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                                if (clip.isBlank()) {
                                    Toast.makeText(context, "Zwischenablage ist leer", Toast.LENGTH_SHORT).show()
                                } else {
                                    val added = importBackup(clip)
                                    if (added < 0) {
                                        Toast.makeText(context, "Ungültiges Format", Toast.LENGTH_SHORT).show()
                                    } else if (added == 0) {
                                        Toast.makeText(context, "Alle Matches waren bereits vorhanden", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "$added Matches importiert", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Fehler: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp)
                    ) { Text("Aus Zwischenablage") }
                }
            },
            confirmButton = {
                TextButton(onClick = { showImport = false }) { Text("Abbrechen") }
            }
        )
    }
}

// ============================================================
// PLAYERS — Teammates | Rivals
// ============================================================

@Composable
fun PlayersScreen(
    matches: List<MatchRecord>,
    onSelectTeammate: (String) -> Unit,
    onSelectRival: (String) -> Unit,
    onOpenMerge: () -> Unit
) {
    var mode by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Parchment)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("PLAYERS", style = MaterialTheme.typography.headlineLarge, color = Ink)
                Text(
                    if (mode == 0) "Doubles partners & record together" else "Head-to-head against rivals",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSoft
                )
            }
            IconButton(onClick = onOpenMerge) {
                Icon(Icons.Default.CallMerge, "Namen zusammenführen", tint = Clay)
            }
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = RuleLine, thickness = 1.dp)
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VintageChip(
                label = "Teammates",
                selected = mode == 0,
                onClick = { mode = 0 },
                modifier = Modifier.weight(1f)
            )
            VintageChip(
                label = "Rivals",
                selected = mode == 1,
                onClick = { mode = 1 },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))

        if (mode == 0) {
            TeammatesList(
                matches = matches,
                onSelect = onSelectTeammate,
                modifier = Modifier.weight(1f)
            )
        } else {
            RivalsList(
                matches = matches,
                onSelect = onSelectRival,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private data class ChemistryEntry(
    val name: String,
    val chemistry: Float,
    val winPct: Int,
    val avgFeel: Double,
    val matches: Int
)

@Composable
private fun TopChemistryCard(grouped: List<Pair<String, List<MatchRecord>>>) {
    if (grouped.isEmpty()) return
    val top = remember(grouped) {
        grouped.map { (name, list) ->
            val wins = list.count { it.wonMatch }
            val winPct = if (list.isEmpty()) 0 else wins * 100 / list.size
            val avgFeel = if (list.isEmpty()) 0.0 else list.map { it.overallRating }.average()
            val chemistry = ((winPct + avgFeel * 10.0) / 2.0).coerceIn(0.0, 100.0)
            ChemistryEntry(name, chemistry.toFloat(), winPct, avgFeel, list.size)
        }.sortedByDescending { it.chemistry }.take(3)
    }
    VintageCard(title = "Top 3 Chemistry") {
        top.forEachIndexed { index, entry ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "${index + 1}.",
                        style = MaterialTheme.typography.labelMedium,
                        color = Clay,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        entry.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        String.format(Locale.US, "%.0f / 100", entry.chemistry),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Forest,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Win ${entry.winPct}% · Feel ${String.format(Locale.US, "%.1f", entry.avgFeel)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSoft
                    )
                }
            }
        }
    }
}

@Composable
private fun TeammatesList(
    matches: List<MatchRecord>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val doubles = matches.filter { it.matchType == MatchType.DOUBLES && it.partner.isNotBlank() }
    val grouped = doubles.groupBy { it.partner.trim() }.toList()
        .sortedWith(compareByDescending<Pair<String, List<MatchRecord>>> { it.second.size }.thenBy { it.first })

    if (grouped.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text("No doubles matches yet.", color = InkSoft, textAlign = TextAlign.Center)
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { TopChemistryCard(grouped) }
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

@Composable
private fun RivalsList(
    matches: List<MatchRecord>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val grouped = remember(matches) {
        val map = mutableMapOf<String, MutableList<MatchRecord>>()
        matches.forEach { m ->
            opponentNames(m).forEach { name ->
                map.getOrPut(name) { mutableListOf() }.add(m)
            }
        }
        map.toList()
            .sortedWith(
                compareByDescending<Pair<String, List<MatchRecord>>> { it.second.size }
                    .thenBy { it.first }
            )
    }

    if (grouped.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text("No matches yet.", color = InkSoft, textAlign = TextAlign.Center)
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(grouped) { (name, list) ->
            val competitive = list.filter { !it.isTraining }
            val trainingCount = list.size - competitive.size
            val wins = competitive.count { it.wonMatch }
            val losses = competitive.size - wins
            val winPct = if (competitive.isEmpty()) -1 else wins * 100 / competitive.size
            VintageCard(onClick = { onSelect(name) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleLarge, color = Ink)
                        Text(
                            "${competitive.size} matches · ${wins}W ${losses}L" +
                                if (trainingCount > 0) " · $trainingCount Training" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSoft
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            if (winPct < 0) "–" else "$winPct%",
                            style = MaterialTheme.typography.headlineSmall,
                            color = when {
                                winPct < 0 -> InkSoft
                                wins >= losses -> Forest
                                else -> Clay
                            }
                        )
                        Text("win rate", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(90.dp)) }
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
    var showShare by remember { mutableStateOf(false) }
    val teamMatches = remember(matches, teammate) {
        matches.filter { it.matchType == MatchType.DOUBLES && it.partner.trim() == teammate.trim() }
    }
    val teamAvg = remember(teamMatches) { averageRatings(teamMatches) }
    val allAvg = remember(allMatches) { averageRatings(allMatches) }

    val wins = teamMatches.count { it.wonMatch }
    val losses = teamMatches.size - wins
    val winPct = if (teamMatches.isEmpty()) 0 else wins * 100 / teamMatches.size
    val avgFeel = if (teamMatches.isEmpty()) 0.0 else teamMatches.map { it.overallRating }.average()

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
            Column(modifier = Modifier.weight(1f)) {
                Text("TEAMMATE", style = MaterialTheme.typography.labelMedium, color = Clay)
                Text(teammate, style = MaterialTheme.typography.headlineMedium, color = Ink)
            }
            IconButton(onClick = { showShare = true }) {
                Icon(Icons.Default.Share, "Share", tint = Ink)
            }
        }

        if (teamMatches.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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

            item { Text("MATCHES TOGETHER", style = MaterialTheme.typography.labelMedium, color = Clay) }

            items(teamMatches.reversed()) { m ->
                MatchScoreTableCard(m, onClick = { onSelectMatch(m) })
            }

            item { Spacer(Modifier.height(90.dp)) }
        }

        if (showShare) {
            SharePreviewDialog(
                payload = SharePayload(
                    title = "Mit $teammate",
                    subtitle = "Teammate-Bilanz",
                    stats = listOf(
                        "Matches" to "${teamMatches.size}",
                        "Wins" to "$wins",
                        "Win %" to "$winPct%",
                        "Avg Feel" to String.format(Locale.US, "%.1f", avgFeel)
                    ),
                    radarLabels = Skill.entries.map { it.short },
                    primaryValues = Skill.entries.map { (teamAvg[it] ?: 0.0).toFloat() },
                    primaryLabelValues = Skill.entries.map { String.format(Locale.US, "%.1f", teamAvg[it] ?: 0.0) },
                    secondaryValues = Skill.entries.map { (allAvg[it] ?: 0.0).toFloat() },
                    legendPrimary = "Mit $teammate",
                    legendSecondary = "All-Time Avg",
                    matches = teamMatches.reversed()
                ),
                onDismiss = { showShare = false }
            )
        }
    }
}

@Composable
fun RivalDetailScreen(
    rivalName: String,
    allMatches: List<MatchRecord>,
    onBack: () -> Unit,
    onSelectMatch: (MatchRecord) -> Unit
) {
    var showShare by remember { mutableStateOf(false) }
    val rivalMatches = remember(allMatches, rivalName) {
        allMatches.filter { m -> opponentNames(m).any { it == rivalName } }
    }
    val rivalAvg = remember(rivalMatches) { averageRatings(rivalMatches) }
    val allAvg = remember(allMatches) { averageRatings(allMatches) }

    val competitive = rivalMatches.filter { !it.isTraining }
    val trainingCount = rivalMatches.size - competitive.size
    val wins = competitive.count { it.wonMatch }
    val losses = competitive.size - wins
    val winPct = if (competitive.isEmpty()) -1 else wins * 100 / competitive.size
    val winPctLabel = if (winPct < 0) "–" else "$winPct%"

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
            Column(modifier = Modifier.weight(1f)) {
                Text("HEAD-TO-HEAD", style = MaterialTheme.typography.labelMedium, color = Clay)
                Text(rivalName, style = MaterialTheme.typography.headlineMedium, color = Ink)
            }
            IconButton(onClick = { showShare = true }) {
                Icon(Icons.Default.Share, "Share", tint = Ink)
            }
        }

        if (rivalMatches.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No matches found against $rivalName.", color = InkSoft)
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
                    StatBox("Matches", "${competitive.size}", Modifier.weight(1f))
                    StatBox("Wins", "$wins", Modifier.weight(1f), Forest)
                    StatBox(
                        "Win %",
                        winPctLabel,
                        Modifier.weight(1f),
                        when {
                            winPct < 0 -> InkSoft
                            wins >= losses -> Forest
                            else -> Clay
                        }
                    )
                    StatBox("Training", "$trainingCount", Modifier.weight(1f), Ink)
                }
            }

            item {
                VintageCard(title = "Performance Radar") {
                    PlaystyleRadarChart(
                        labels = Skill.entries.map { it.short },
                        primaryValues = Skill.entries.map { (rivalAvg[it] ?: 0.0).toFloat() },
                        primaryLabelValues = Skill.entries.map { String.format(Locale.US, "%.1f", rivalAvg[it] ?: 0.0) },
                        secondaryValues = Skill.entries.map { (allAvg[it] ?: 0.0).toFloat() },
                        modifier = Modifier.fillMaxWidth().height(320.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendSwatch("vs $rivalName", Clay)
                        Spacer(Modifier.width(16.dp))
                        LegendSwatch("All-Time Avg", Forest)
                    }
                }
            }

            item { Text("MATCHES AGAINST", style = MaterialTheme.typography.labelMedium, color = Clay) }

            items(rivalMatches.reversed()) { m ->
                MatchScoreTableCard(m, onClick = { onSelectMatch(m) })
            }

            item { Spacer(Modifier.height(90.dp)) }
        }

        if (showShare) {
            SharePreviewDialog(
                payload = SharePayload(
                    title = "Gegen $rivalName",
                    subtitle = "Head-to-Head",
                    stats = listOf(
                        "Matches" to "${competitive.size}",
                        "Wins" to "$wins",
                        "Win %" to winPctLabel,
                        "Training" to "$trainingCount"
                    ),
                    radarLabels = Skill.entries.map { it.short },
                    primaryValues = Skill.entries.map { (rivalAvg[it] ?: 0.0).toFloat() },
                    primaryLabelValues = Skill.entries.map { String.format(Locale.US, "%.1f", rivalAvg[it] ?: 0.0) },
                    secondaryValues = Skill.entries.map { (allAvg[it] ?: 0.0).toFloat() },
                    legendPrimary = "vs $rivalName",
                    legendSecondary = "All-Time Avg",
                    matches = rivalMatches.reversed()
                ),
                onDismiss = { showShare = false }
            )
        }
    }
}

// ============================================================
// MERGE NAMES
// ============================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MergeNamesScreen(
    matches: List<MatchRecord>,
    onMerge: (String, String) -> Int,
    onBack: () -> Unit
) {
    val counts = remember(matches) { nameCounts(matches) }
    var from by remember { mutableStateOf<String?>(null) }
    var to by remember { mutableStateOf<String?>(null) }
    var customTarget by remember { mutableStateOf("") }
    var resultMessage by remember { mutableStateOf<String?>(null) }

    val effectiveTarget = customTarget.trim().ifBlank { to ?: "" }
    val canMerge = !from.isNullOrBlank() && effectiveTarget.isNotBlank() &&
        !from.equals(effectiveTarget, ignoreCase = true)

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
                Text("NAMEN ZUSAMMENFÜHREN", style = MaterialTheme.typography.labelMedium, color = Clay)
                Text("Duplikate bereinigen", style = MaterialTheme.typography.headlineMedium, color = Ink)
            }
        }
        HorizontalDivider(color = RuleLine, thickness = 1.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (counts.isEmpty()) {
                Text("Keine Namen vorhanden.", color = InkSoft)
                return@Column
            }

            Text("1. ALTER NAME (WIRD ERSETZT)", style = MaterialTheme.typography.labelMedium, color = Clay)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                counts.forEach { nc ->
                    NameChip(
                        label = "${nc.name} · ${nc.count}",
                        selected = from == nc.name,
                        onClick = { from = nc.name }
                    )
                }
            }

            Text("2. NEUER NAME (BEHALTEN)", style = MaterialTheme.typography.labelMedium, color = Clay)
            OutlinedTextField(
                value = customTarget,
                onValueChange = {
                    customTarget = it
                    if (it.isNotBlank()) to = null
                },
                label = { Text("Neuen Namen eingeben") },
                modifier = Modifier.fillMaxWidth(),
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
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                counts.filter { it.name != from }.forEach { nc ->
                    NameChip(
                        label = "${nc.name} · ${nc.count}",
                        selected = to == nc.name && customTarget.isBlank(),
                        onClick = {
                            to = nc.name
                            customTarget = ""
                        }
                    )
                }
            }

            Button(
                onClick = {
                    val affected = onMerge(from!!, effectiveTarget)
                    resultMessage = "Erledigt: $affected Matches aktualisiert"
                    from = null
                    to = null
                    customTarget = ""
                },
                enabled = canMerge,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = PaperCard)
            ) {
                Text("ZUSAMMENFÜHREN", style = MaterialTheme.typography.labelLarge)
            }

            resultMessage?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Forest,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(60.dp))
        }
    }
}

// ============================================================
// Consistency helpers + chart (Body & Mind, by Year)
// ============================================================

private data class YearConsistency(
    val year: Int,
    val score: Float,
    val count: Int
)

private fun computeYearlyConsistency(matches: List<MatchRecord>): List<YearConsistency> {
    if (matches.isEmpty()) return emptyList()
    val fmt = SimpleDateFormat("yyyy", Locale.US)
    val grouped = matches.groupBy { fmt.format(Date(it.timestamp)) }
    return grouped.entries
        .mapNotNull { (yearStr, list) ->
            if (list.size < 2) return@mapNotNull null
            val bodyMind = list.map { (it.energy + it.focus) / 2.0 }
            val mean = bodyMind.average()
            val variance = bodyMind.map { (it - mean) * (it - mean) }.average()
            val std = kotlin.math.sqrt(variance)
            val consistency = (10.0 - std).coerceIn(0.0, 10.0).toFloat()
            YearConsistency(yearStr.toIntOrNull() ?: 0, consistency, list.size)
        }
        .sortedBy { it.year }
}

private fun overallBodyMindConsistency(matches: List<MatchRecord>): Float? {
    if (matches.size < 2) return null
    val bodyMind = matches.map { (it.energy + it.focus) / 2.0 }
    val mean = bodyMind.average()
    val variance = bodyMind.map { (it - mean) * (it - mean) }.average()
    val std = kotlin.math.sqrt(variance)
    return (10.0 - std).coerceIn(0.0, 10.0).toFloat()
}

@Composable
private fun ConsistencyTrendChart(
    entries: List<YearConsistency>,
    modifier: Modifier = Modifier
) {
    if (entries.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                "Need at least 2 matches per year.",
                style = MaterialTheme.typography.bodySmall,
                color = InkSoft
            )
        }
        return
    }

    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        val padH = 24.dp.toPx()
        val padTop = 24.dp.toPx()
        val padBottom = 28.dp.toPx()
        val w = size.width - padH * 2
        val h = size.height - padTop - padBottom
        val n = entries.size

        // Horizontal grid lines at 2, 4, 6, 8, 10
        for (i in 1..5) {
            val y = padTop + h - (h * i / 5f)
            drawLine(
                color = RuleLine.copy(alpha = 0.35f),
                start = Offset(padH, y),
                end = Offset(size.width - padH, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val stepX = if (n > 1) w / (n - 1) else 0f
        val points = entries.mapIndexed { i, e ->
            val x = if (n == 1) padH + w / 2f else padH + stepX * i
            val y = padTop + h - (h * e.score / 10f)
            Offset(x, y)
        }

        // Connecting line
        for (i in 0 until points.size - 1) {
            drawLine(
                color = Clay,
                start = points[i],
                end = points[i + 1],
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Dots + labels
        points.forEachIndexed { i, p ->
            val score = entries[i].score
            val dotColor = when {
                score >= 7f -> Forest
                score >= 4f -> Gold
                else -> Clay
            }
            drawCircle(color = dotColor, radius = 5.dp.toPx(), center = p)
            drawCircle(color = PaperCard, radius = 2.dp.toPx(), center = p)

            // Score above dot
            val valueLayout = textMeasurer.measure(
                text = String.format(Locale.US, "%.1f", score),
                style = TextStyle(
                    color = Ink,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            )
            drawText(
                textLayoutResult = valueLayout,
                topLeft = Offset(p.x - valueLayout.size.width / 2f, p.y - 20.dp.toPx())
            )

            // Year below dot
            val yearLayout = textMeasurer.measure(
                text = entries[i].year.toString(),
                style = TextStyle(
                    color = InkSoft,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            )
            drawText(
                textLayoutResult = yearLayout,
                topLeft = Offset(p.x - yearLayout.size.width / 2f, padTop + h + 8.dp.toPx())
            )
        }
    }
}

// ============================================================
// ALL-TIME SUMMARY
// ============================================================

@OptIn(ExperimentalLayoutApi::class)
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
    val competitive = filtered.filter { it.matchType != MatchType.TRAINING }
    val trainingCount = filtered.count { it.matchType == MatchType.TRAINING }
    val wins = competitive.count { it.wonMatch }
    val losses = competitive.size - wins
    val winRateLabel = if (competitive.isEmpty()) "–" else "${wins * 100 / competitive.size}%"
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

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf<MatchType?>(null, MatchType.SINGLES, MatchType.DOUBLES, MatchType.TRAINING).forEach { opt ->
                VintageChip(
                    label = opt?.label ?: "All",
                    selected = filter == opt,
                    onClick = { filter = opt }
                )
            }
        }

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

        VintageCard(title = "Activity — Last 12 Weeks") {
            ActivityHeatmap(
                matches = filtered,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Less", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                Spacer(Modifier.width(6.dp))
                HeatLegendCell(ParchmentDeep)
                HeatLegendCell(Clay.copy(alpha = 0.4f))
                HeatLegendCell(Clay.copy(alpha = 0.7f))
                HeatLegendCell(Clay)
                Spacer(Modifier.width(6.dp))
                Text("More", style = MaterialTheme.typography.labelSmall, color = InkSoft)
            }
        }

        if (filtered.isNotEmpty()) {
            VintageCard(title = "Form Trend — Last 10 Matches") {
                FormTrendChart(
                    matches = filtered,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                )
                Text(
                    "Overall feel per match (1–10)",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSoft
                )
            }
        }

        if (filtered.isNotEmpty()) {
            VintageCard(title = "Consistency by Year — Body & Mind") {
                val yearly = remember(filtered) { computeYearlyConsistency(filtered) }
                val overall = remember(filtered) { overallBodyMindConsistency(filtered) }
                if (overall != null) {
                    Text(
                        String.format(Locale.US, "Overall consistency: %.1f / 10", overall),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        "Need at least 2 matches for consistency score.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                }
                Text(
                    "Body & Mind = (Energy + Focus) / 2 · dots colored by consistency",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSoft
                )
                ConsistencyTrendChart(
                    entries = yearly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
                if (yearly.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendSwatch("≥ 7", Forest)
                        Spacer(Modifier.width(12.dp))
                        LegendSwatch("4–7", Gold)
                        Spacer(Modifier.width(12.dp))
                        LegendSwatch("< 4", Clay)
                    }
                }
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
                StatBox("Win Rate", winRateLabel, Modifier.weight(1f), if (competitive.isEmpty()) InkSoft else Forest)
                StatBox("Avg Feel", String.format(Locale.US, "%.1f", avgOverall), Modifier.weight(1f), Clay)
            }

            VintageCard(
                title = when (filter) {
                    null -> "All-Time Match-Feel Graph"
                    MatchType.SINGLES -> "Singles Match-Feel Graph"
                    MatchType.DOUBLES -> "Doubles Match-Feel Graph"
                    MatchType.TRAINING -> "Training Match-Feel Graph"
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

            SurfacePerformanceCard(allMatches = filtered, highlight = null)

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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$trainingCount", style = MaterialTheme.typography.headlineLarge, color = Ink)
                        Text("Training", style = MaterialTheme.typography.labelSmall, color = InkSoft)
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
private fun HeatLegendCell(color: Color) {
    Box(
        modifier = Modifier
            .padding(horizontal = 1.dp)
            .size(10.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(color)
    )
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

@Composable
private fun FormTrendChart(matches: List<MatchRecord>, modifier: Modifier = Modifier) {
    val recent = remember(matches) { matches.takeLast(10) }
    if (recent.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("Not enough matches.", color = InkSoft)
        }
        return
    }
    Canvas(modifier = modifier) {
        val padH = 12.dp.toPx()
        val padV = 16.dp.toPx()
        val w = size.width - padH * 2
        val h = size.height - padV * 2
        val n = recent.size

        for (i in 1..5) {
            val y = padV + h - (h * i / 5f)
            drawLine(
                color = RuleLine.copy(alpha = 0.35f),
                start = Offset(padH, y),
                end = Offset(size.width - padH, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val stepX = if (n > 1) w / (n - 1) else 0f
        val points = recent.mapIndexed { i, m ->
            val x = padH + stepX * i
            val rating = m.overallRating.toFloat().coerceIn(0f, 10f)
            val y = padV + h - (h * rating / 10f)
            Offset(x, y)
        }

        for (i in 0 until points.size - 1) {
            drawLine(
                color = Clay,
                start = points[i],
                end = points[i + 1],
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        points.forEachIndexed { i, p ->
            val m = recent[i]
            val dotColor = when {
                m.isTraining -> Gold
                m.wonMatch -> Forest
                else -> Clay
            }
            drawCircle(
                color = dotColor,
                radius = 5.dp.toPx(),
                center = p
            )
            drawCircle(
                color = PaperCard,
                radius = 2.dp.toPx(),
                center = p
            )
        }
    }
}

@Composable
private fun ActivityHeatmap(matches: List<MatchRecord>, modifier: Modifier = Modifier) {
    val dayCounts = remember(matches) {
        val map = mutableMapOf<String, Int>()
        matches.forEach { m ->
            val cal = Calendar.getInstance().apply { timeInMillis = m.timestamp }
            val key = String.format(
                Locale.US, "%d-%02d-%02d",
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH)
            )
            map[key] = (map[key] ?: 0) + 1
        }
        map
    }

    val weeks = 12
    val startMonday = remember {
        Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val dow = get(Calendar.DAY_OF_WEEK)
            val daysSinceMonday = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
            add(Calendar.DAY_OF_MONTH, -daysSinceMonday)
            add(Calendar.WEEK_OF_YEAR, -(weeks - 1))
        }
    }

    Canvas(modifier = modifier) {
        val cellSize = minOf(size.width / weeks, size.height / 7f)
        if (cellSize <= 0f) return@Canvas
        val gap = cellSize * 0.14f
        val inner = cellSize - gap
        val gridW = cellSize * weeks
        val gridH = cellSize * 7
        val offsetX = (size.width - gridW) / 2f
        val offsetY = (size.height - gridH) / 2f

        for (week in 0 until weeks) {
            for (day in 0 until 7) {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = startMonday.timeInMillis
                    add(Calendar.DAY_OF_MONTH, week * 7 + day)
                }
                val key = String.format(
                    Locale.US, "%d-%02d-%02d",
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH)
                )
                val count = dayCounts[key] ?: 0
                val color = when {
                    count == 0 -> ParchmentDeep
                    count == 1 -> Clay.copy(alpha = 0.4f)
                    count == 2 -> Clay.copy(alpha = 0.7f)
                    else -> Clay
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(
                        offsetX + week * cellSize + gap / 2f,
                        offsetY + day * cellSize + gap / 2f
                    ),
                    size = Size(inner, inner),
                    cornerRadius = CornerRadius(inner * 0.22f)
                )
            }
        }
    }
}
