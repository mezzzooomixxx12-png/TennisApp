package com.tennistracker.data

import java.util.Calendar
import java.util.Locale
import java.util.UUID

enum class MatchType(val label: String) {
    SINGLES("Singles"),
    DOUBLES("Doubles"),
    TRAINING("Training")
}

enum class CourtSurface(val label: String) {
    CLAY("Sand"),
    HARD("Hard"),
    GRASS("Grass"),
    CARPET("Teppich")
}

enum class Skill(val label: String, val short: String) {
    FOREHAND("Forehand", "FOREHAND"),
    BACKHAND("Backhand", "BACKHAND"),
    SERVE("Serve", "SERVE"),
    VOLLEY("Volley", "VOLLEY"),
    SLICE("Slice", "SLICE"),
    RETURN("Return", "RETURN"),
    TACTIC("Tactic", "TACTIC")
}

fun weekKeyFor(millis: Long): String {
    val cal = Calendar.getInstance().apply {
        firstDayOfWeek = Calendar.MONDAY
        minimalDaysInFirstWeek = 4
        timeInMillis = millis
    }
    val year = cal.getWeekYear()
    val week = cal.get(Calendar.WEEK_OF_YEAR)
    return String.format(Locale.US, "%d-W%02d", year, week)
}

fun currentWeekKey(): String = weekKeyFor(System.currentTimeMillis())

data class MatchRecord(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val matchType: MatchType = MatchType.SINGLES,
    val surface: CourtSurface = CourtSurface.HARD,
    val opponent: String,
    val partner: String = "",
    val opponent2: String = "",
    val set1You: Int,
    val set1Opp: Int,
    val set2You: Int,
    val set2Opp: Int,
    val mtbYou: Int?,
    val mtbOpp: Int?,
    val ratings: Map<Skill, Int>,
    val note: String = "",
    val energy: Int = 6,
    val focus: Int = 6
) {
    val setsWonYou: Int get() = listOf(set1You > set1Opp, set2You > set2Opp).count { it }
    val setsWonOpp: Int get() = listOf(set1Opp > set1You, set2Opp > set2You).count { it }
    val isSplitSets: Boolean get() = setsWonYou == 1 && setsWonOpp == 1

    val wonMatch: Boolean
        get() = if (isSplitSets) (mtbYou ?: 0) > (mtbOpp ?: 0) else setsWonYou > setsWonOpp

    val scoreSummary: String
        get() {
            val sb = StringBuilder("$set1You-$set1Opp  $set2You-$set2Opp")
            if (isSplitSets && mtbYou != null && mtbOpp != null) sb.append("  [$mtbYou-$mtbOpp]")
            return sb.toString()
        }

    val opponentsLine: String
        get() = if (matchType == MatchType.DOUBLES) {
            val o1 = opponent.trim()
            val o2 = opponent2.trim()
            when {
                o1.isBlank() && o2.isBlank() -> "Opponents"
                o2.isBlank() -> o1
                o1.isBlank() -> o2
                else -> "$o1 & $o2"
            }
        } else opponent.trim().ifBlank { "Opponent" }

    val teamLine: String
        get() = if (matchType == MatchType.DOUBLES) {
            val p = partner.trim()
            if (p.isBlank()) "You" else "You & $p"
        } else "You"

    val matchupLine: String
        get() = if (matchType == MatchType.DOUBLES) "$teamLine vs $opponentsLine"
        else "vs $opponentsLine"

    val overallRating: Double
        get() = ratings.values.average().let { if (it.isNaN()) 0.0 else it }

    val archetype: String
        get() {
            if (ratings.isEmpty()) return "TENNIS PLAYER"
            val avg = ratings.values.average()
            val min = ratings.values.minOrNull() ?: 0
            val max = ratings.values.maxOrNull() ?: 0
            if (avg >= 7.5 && (max - min) <= 2) return "ALL-COURT ACE"
            val top = ratings.maxByOrNull { it.value }?.key
            return when (top) {
                Skill.FOREHAND -> "FORCEFUL BASELINER"
                Skill.BACKHAND -> "BACKHAND SNIPER"
                Skill.SERVE -> "BIG SERVER"
                Skill.VOLLEY -> "NET DOMINATOR"
                Skill.SLICE -> "CRAFTY SLICER"
                Skill.RETURN -> "RETURN SPECIALIST"
                Skill.TACTIC -> "MASTER TACTICIAN"
                null -> "TENNIS PLAYER"
            }
        }

    companion object {
        fun validateSet(you: Int, opp: Int): String? {
            val hi = maxOf(you, opp)
            val lo = minOf(you, opp)
            val valid = (hi == 6 && lo <= 4) || (hi == 7 && lo == 5) || (hi == 7 && lo == 6)
            return if (valid) null else "Set must be 6-0…4, 7-5 or 7-6"
        }

        fun validateMatchTiebreak(you: Int, opp: Int): String? {
            val hi = maxOf(you, opp)
            val diff = kotlin.math.abs(you - opp)
            return if (hi >= 10 && diff >= 2) null else "Match TB: 10+ points with 2-point lead"
        }
    }
}
