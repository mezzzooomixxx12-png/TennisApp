package com.tennistracker.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class BackupData(
    val matches: List<MatchRecord>,
    val weeklyHours: Map<String, Float>
)

class MatchStore(private val context: Context) {
    private val file = File(context.filesDir, "tennis_matches.json")
    private val hoursFile = File(context.filesDir, "weekly_hours.json")

    fun load(): List<MatchRecord> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { i -> matchFromJson(arr.getJSONObject(i)) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(matches: List<MatchRecord>) {
        try {
            file.writeText(serializeMatches(matches).toString())
        } catch (_: Exception) {
        }
    }

    fun serializeMatches(matches: List<MatchRecord>): JSONArray {
        val arr = JSONArray()
        matches.forEach { arr.put(matchToJson(it)) }
        return arr
    }

    private fun matchToJson(m: MatchRecord): JSONObject {
        val o = JSONObject()
        o.put("id", m.id)
        o.put("timestamp", m.timestamp)
        o.put("matchType", m.matchType.name)
        o.put("surface", m.surface.name)
        o.put("opponent", m.opponent)
        o.put("partner", m.partner)
        o.put("opponent2", m.opponent2)
        o.put("set1You", m.set1You)
        o.put("set1Opp", m.set1Opp)
        o.put("set2You", m.set2You)
        o.put("set2Opp", m.set2Opp)
        if (m.set3You != null) o.put("set3You", m.set3You) else o.put("set3You", JSONObject.NULL)
        if (m.set3Opp != null) o.put("set3Opp", m.set3Opp) else o.put("set3Opp", JSONObject.NULL)
        if (m.mtbYou != null) o.put("mtbYou", m.mtbYou) else o.put("mtbYou", JSONObject.NULL)
        if (m.mtbOpp != null) o.put("mtbOpp", m.mtbOpp) else o.put("mtbOpp", JSONObject.NULL)
        val r = JSONObject()
        m.ratings.forEach { (k, v) -> r.put(k.name, v) }
        o.put("ratings", r)
        o.put("note", m.note)
        o.put("energy", m.energy)
        o.put("focus", m.focus)
        return o
    }

    private fun matchFromJson(o: JSONObject): MatchRecord {
        val ratingsObj = o.optJSONObject("ratings") ?: JSONObject()
        val ratings = Skill.entries.associateWith { s ->
            ratingsObj.optInt(s.name, 6).coerceIn(1, 10)
        }
        val typeName = o.optString("matchType", MatchType.SINGLES.name)
        val matchType = try { MatchType.valueOf(typeName) } catch (_: Exception) { MatchType.SINGLES }
        val surfaceName = o.optString("surface", CourtSurface.HARD.name)
        val courtSurface = try { CourtSurface.valueOf(surfaceName) } catch (_: Exception) { CourtSurface.HARD }
        return MatchRecord(
            id = o.optString("id"),
            timestamp = o.optLong("timestamp"),
            matchType = matchType,
            surface = courtSurface,
            opponent = o.optString("opponent", "Opponent"),
            partner = o.optString("partner", ""),
            opponent2 = o.optString("opponent2", ""),
            set1You = o.optInt("set1You"),
            set1Opp = o.optInt("set1Opp"),
            set2You = o.optInt("set2You"),
            set2Opp = o.optInt("set2Opp"),
            set3You = if (o.has("set3You") && !o.isNull("set3You")) o.optInt("set3You") else null,
            set3Opp = if (o.has("set3Opp") && !o.isNull("set3Opp")) o.optInt("set3Opp") else null,
            mtbYou = if (o.has("mtbYou") && !o.isNull("mtbYou")) o.optInt("mtbYou") else null,
            mtbOpp = if (o.has("mtbOpp") && !o.isNull("mtbOpp")) o.optInt("mtbOpp") else null,
            ratings = ratings,
            note = o.optString("note", ""),
            energy = o.optInt("energy", 6).coerceIn(1, 10),
            focus = o.optInt("focus", 6).coerceIn(1, 10)
        )
    }

    fun loadWeeklyHours(): Map<String, Float> {
        if (!hoursFile.exists()) return emptyMap()
        return try {
            val obj = JSONObject(hoursFile.readText())
            obj.keys().asSequence().associateWith { k -> obj.optDouble(k, 0.0).toFloat() }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveWeeklyHours(map: Map<String, Float>) {
        try {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v.toDouble()) }
            hoursFile.writeText(obj.toString())
        } catch (_: Exception) {
        }
    }

    fun serializeBackup(matches: List<MatchRecord>, weeklyHours: Map<String, Float>): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("matches", serializeMatches(matches))
        val hours = JSONObject()
        weeklyHours.forEach { (k, v) -> hours.put(k, v.toDouble()) }
        root.put("weeklyHours", hours)
        return root.toString()
    }

    fun parseBackup(json: String): BackupData? {
        return try {
            val root = JSONObject(json)
            val arr = root.optJSONArray("matches") ?: JSONArray()
            val matches = (0 until arr.length()).map { i -> matchFromJson(arr.getJSONObject(i)) }
            val hoursObj = root.optJSONObject("weeklyHours") ?: JSONObject()
            val hours = hoursObj.keys().asSequence().associateWith { k -> hoursObj.optDouble(k, 0.0).toFloat() }
            BackupData(matches, hours)
        } catch (_: Exception) {
            null
        }
    }
}
