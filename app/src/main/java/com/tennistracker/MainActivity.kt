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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

    fun addMatch(record: MatchRecord) {
        matches = matches + record
        store.save(matches)
    }

    fun historyAverage(excludeId: String? = null): Map<Skill, Double>? {
        val list = if (excludeId == null) matches else matches.filter { it.id != excludeId }
        if (list.isEmpty()) return null
        return Skill.entries.associateWith { skill ->
            list.map { it.ratings[skill] ?: 5 }.average()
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
                var tab by remember { mutableStateOf(AppTab.LOG) }
                var detailMatch by remember { mutableStateOf<MatchRecord?>(null) }

                Surface(modifier = Modifier.fillMaxSize().background(BgDark)) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val m = detailMatch
                        if (m != null) {
                            MatchSummaryScreen(
                                match = m,
                                historyAvg = vm.historyAverage(excludeId = m.id),
                                onBack = { detailMatch = null }
                            )
                        } else {
                            when (tab) {
                                AppTab.LOG -> LogMatchScreen(
                                    onSave = { record ->
                                        vm.addMatch(record)
                                        tab = AppTab.HISTORY
                                        detailMatch = record
                                    }
                                )
                                AppTab.HISTORY -> HistoryScreen(
                                    matches = vm.matches,
                                    onSelectMatch = { detailMatch = it }
                                )
                                AppTab.SUMMARY -> AllTimeSummaryScreen(matches = vm.matches)
                            }

                            NavigationBar(
                                modifier = Modifier.align(Alignment.BottomCenter),
                                containerColor = BgPanel
                            ) {
                                NavigationBarItem(
                                    selected = tab == AppTab.LOG,
                                    onClick = { tab = AppTab.LOG },
                                    icon = { Icon(Icons.Default.Add, null) },
                                    label = { Text("Log") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AccentRed,
                                        selectedTextColor = AccentRed,
                                        indicatorColor = AccentRed.copy(alpha = 0.15f),
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    )
                                )
                                NavigationBarItem(
                                    selected = tab == AppTab.HISTORY,
                                    onClick = { tab = AppTab.HISTORY },
                                    icon = { Icon(Icons.Default.History, null) },
                                    label = { Text("History") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AccentRed,
                                        selectedTextColor = AccentRed,
                                        indicatorColor = AccentRed.copy(alpha = 0.15f),
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    )
                                )
                                NavigationBarItem(
                                    selected = tab == AppTab.SUMMARY,
                                    onClick = { tab = AppTab.SUMMARY },
                                    icon = { Icon(Icons.Default.BarChart, null) },
                                    label = { Text("Summary") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AccentRed,
                                        selectedTextColor = AccentRed,
                                        indicatorColor = AccentRed.copy(alpha = 0.15f),
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
