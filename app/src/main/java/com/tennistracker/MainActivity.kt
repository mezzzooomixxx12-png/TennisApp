package com.tennistracker

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tennistracker.data.MatchRecord
import com.tennistracker.data.MatchStore
import com.tennistracker.data.Skill
import com.tennistracker.ui.*

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = MatchStore(app)

    var matches by mutableStateOf(store.load())
        private set

    var weeklyHours by mutableStateOf(store.loadWeeklyHours())
        private set

    fun addMatch(record: MatchRecord) {
        matches = matches + record
        store.save(matches)
    }

    fun updateMatch(record: MatchRecord) {
        matches = matches.map { if (it.id == record.id) record else it }
        store.save(matches)
    }

    fun deleteMatch(id: String) {
        matches = matches.filterNot { it.id == id }
        store.save(matches)
    }

    fun setWeeklyHours(key: String, hours: Float) {
        weeklyHours = weeklyHours + (key to hours.coerceIn(0f, 60f))
        store.saveWeeklyHours(weeklyHours)
    }

    fun historyAverage(excludeId: String? = null): Map<Skill, Double>? {
        val list = if (excludeId == null) matches else matches.filter { it.id != excludeId }
        if (list.isEmpty()) return null
        return Skill.entries.associateWith { skill ->
            list.map { it.ratings[skill] ?: 6 }.average()
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TennisTrackerTheme {
                val vm: MainViewModel = viewModel()
                var tab by remember { mutableStateOf(AppTab.MENU) }
                var detailMatch by remember { mutableStateOf<MatchRecord?>(null) }
                var teammateDetail by remember { mutableStateOf<String?>(null) }
                var rivalDetail by remember { mutableStateOf<String?>(null) }
                var editTarget by remember { mutableStateOf<MatchRecord?>(null) }

                Surface(modifier = Modifier.fillMaxSize().background(Parchment)) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val e = editTarget
                        val m = detailMatch
                        val t = teammateDetail
                        val r = rivalDetail

                        when {
                            e != null -> {
                                LogMatchScreen(
                                    initialRecord = e,
                                    onSave = { updated ->
                                        vm.updateMatch(updated)
                                        editTarget = null
                                        detailMatch = updated
                                    },
                                    onCancel = { editTarget = null }
                                )
                            }
                            m != null -> {
                                MatchSummaryScreen(
                                    match = m,
                                    historyAvg = vm.historyAverage(excludeId = m.id),
                                    allMatches = vm.matches,
                                    onEdit = {
                                        editTarget = m
                                        detailMatch = null
                                    },
                                    onDelete = {
                                        vm.deleteMatch(m.id)
                                        detailMatch = null
                                    },
                                    onBack = { detailMatch = null }
                                )
                            }
                            t != null -> {
                                TeammateDetailScreen(
                                    teammate = t,
                                    matches = vm.matches,
                                    allMatches = vm.matches,
                                    onBack = { teammateDetail = null },
                                    onSelectMatch = { detailMatch = it }
                                )
                            }
                            r != null -> {
                                RivalDetailScreen(
                                    rivalName = r,
                                    allMatches = vm.matches,
                                    onBack = { rivalDetail = null },
                                    onSelectMatch = { detailMatch = it }
                                )
                            }
                            else -> {
                                when (tab) {
                                    AppTab.MENU -> MenuScreen(
                                        matches = vm.matches,
                                        weeklyHours = vm.weeklyHours,
                                        onSetWeeklyHours = { k, h -> vm.setWeeklyHours(k, h) },
                                        onGoLog = { tab = AppTab.LOG },
                                        onGoHistory = { tab = AppTab.HISTORY },
                                        onGoTeam = { tab = AppTab.TEAM },
                                        onGoSummary = { tab = AppTab.SUMMARY }
                                    )
                                    AppTab.LOG -> LogMatchScreen(
                                        initialRecord = null,
                                        onSave = { record ->
                                            vm.addMatch(record)
                                            tab = AppTab.HISTORY
                                            detailMatch = record
                                        },
                                        onCancel = { tab = AppTab.MENU }
                                    )
                                    AppTab.HISTORY -> HistoryScreen(
                                        matches = vm.matches,
                                        onSelectMatch = { detailMatch = it }
                                    )
                                    AppTab.TEAM -> PlayersScreen(
                                        matches = vm.matches,
                                        onSelectTeammate = { teammateDetail = it },
                                        onSelectRival = { rivalDetail = it }
                                    )
                                    AppTab.SUMMARY -> AllTimeSummaryScreen(
                                        matches = vm.matches,
                                        weeklyHours = vm.weeklyHours
                                    )
                                }

                                Column(modifier = Modifier.align(Alignment.BottomCenter)) {
                                    HorizontalDivider(color = RuleLine, thickness = 1.dp)
                                    NavigationBar(
                                        containerColor = PaperCard,
                                        tonalElevation = 0.dp
                                    ) {
                                        val itemColors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = Clay,
                                            selectedTextColor = Clay,
                                            indicatorColor = Color.Transparent,
                                            unselectedIconColor = InkSoft,
                                            unselectedTextColor = InkSoft
                                        )
                                        NavigationBarItem(
                                            selected = tab == AppTab.MENU,
                                            onClick = { tab = AppTab.MENU },
                                            icon = { Icon(Icons.Default.Home, null) },
                                            label = { Text("Menu", style = MaterialTheme.typography.labelSmall) },
                                            colors = itemColors
                                        )
                                        NavigationBarItem(
                                            selected = tab == AppTab.LOG,
                                            onClick = { tab = AppTab.LOG },
                                            icon = { Icon(Icons.Default.Add, null) },
                                            label = { Text("Log", style = MaterialTheme.typography.labelSmall) },
                                            colors = itemColors
                                        )
                                        NavigationBarItem(
                                            selected = tab == AppTab.HISTORY,
                                            onClick = { tab = AppTab.HISTORY },
                                            icon = { Icon(Icons.Default.History, null) },
                                            label = { Text("History", style = MaterialTheme.typography.labelSmall) },
                                            colors = itemColors
                                        )
                                        NavigationBarItem(
                                            selected = tab == AppTab.TEAM,
                                            onClick = { tab = AppTab.TEAM },
                                            icon = { Icon(Icons.Default.People, null) },
                                            label = { Text("Team", style = MaterialTheme.typography.labelSmall) },
                                            colors = itemColors
                                        )
                                        NavigationBarItem(
                                            selected = tab == AppTab.SUMMARY,
                                            onClick = { tab = AppTab.SUMMARY },
                                            icon = { Icon(Icons.Default.BarChart, null) },
                                            label = { Text("Summary", style = MaterialTheme.typography.labelSmall) },
                                            colors = itemColors
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
