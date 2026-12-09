package com.smartlte.optimizer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.smartlte.optimizer.ui.cells.CellsScreen
import com.smartlte.optimizer.ui.history.HistoryScreen
import com.smartlte.optimizer.ui.home.HomeScreen
import com.smartlte.optimizer.ui.speedtest.SpeedTestScreen
import com.smartlte.optimizer.ui.spot.SpotScreen
import com.smartlte.optimizer.ui.theme.SmartLteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SmartLteTheme {
                Surface(
                    modifier = Modifier.fillMaxSize().statusBarsPadding(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var tab by rememberSaveable { mutableIntStateOf(0) }
                    val tabs = listOf(
                        "📡" to "شبکه", "🗼" to "آنتن", "⚡" to "سرعت", "🏠" to "بهترین جا", "📈" to "تاریخچه"
                    )
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        bottomBar = {
                            NavigationBar {
                                tabs.forEachIndexed { i, (icon, label) ->
                                    NavigationBarItem(
                                        selected = tab == i,
                                        onClick = { tab = i },
                                        icon = { Text(icon) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    ) { padding ->
                        Box(Modifier.padding(padding)) {
                            when (tab) {
                                0 -> HomeScreen()
                                1 -> CellsScreen()
                                2 -> SpeedTestScreen()
                                3 -> SpotScreen()
                                else -> HistoryScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}
