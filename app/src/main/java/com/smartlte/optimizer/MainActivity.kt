package com.smartlte.optimizer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.smartlte.optimizer.ui.history.HistoryScreen
import com.smartlte.optimizer.ui.home.HomeScreen
import com.smartlte.optimizer.ui.speedtest.SpeedTestScreen
import com.smartlte.optimizer.ui.theme.SmartLteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SmartLteTheme {
                Surface(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    var tab by rememberSaveable { mutableIntStateOf(0) }
                    Scaffold(
                        bottomBar = {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = tab == 0, onClick = { tab = 0 },
                                    icon = { Text("📡") }, label = { Text("شبکه") }
                                )
                                NavigationBarItem(
                                    selected = tab == 1, onClick = { tab = 1 },
                                    icon = { Text("⚡") }, label = { Text("تست سرعت") }
                                )
                                NavigationBarItem(
                                    selected = tab == 2, onClick = { tab = 2 },
                                    icon = { Text("📈") }, label = { Text("تاریخچه") }
                                )
                            }
                        }
                    ) { padding ->
                        Box(Modifier.padding(padding)) {
                            when (tab) {
                                0 -> HomeScreen()
                                1 -> SpeedTestScreen()
                                else -> HistoryScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}
