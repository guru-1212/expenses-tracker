package com.paisatrack.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paisatrack.util.Dates

enum class Tab { HOME, HISTORY, SETTINGS }

/** Screens opened on top of the tabs. */
sealed interface Route {
    data class Month(val key: String) : Route
    data class Detail(val id: Long) : Route
    data object AddCash : Route
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val setupDone by vm.setupDone.collectAsStateWithLifecycle()
    if (!setupDone) {
        OnboardingFlow(vm)
    } else {
        MainApp(vm)
    }
}

@Composable
private fun MainApp(vm: AppViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var month by rememberSaveable { mutableStateOf(Dates.monthKey(System.currentTimeMillis())) }
    val stack = remember { mutableStateListOf<Route>() }
    fun push(r: Route) {
        stack.add(r)
    }
    fun pop() {
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
    }

    BackHandler(enabled = stack.isNotEmpty()) { pop() }
    BackHandler(enabled = stack.isEmpty() && tab != Tab.HOME) { tab = Tab.HOME }

    when (val top = stack.lastOrNull()) {
        is Route.Month -> MonthScreen(vm, top.key, onBack = { pop() }, openTxn = { push(Route.Detail(it)) })
        is Route.Detail -> DetailScreen(vm, top.id, onBack = { pop() })
        Route.AddCash -> AddCashScreen(vm, onDone = { pop() })
        null -> Tabs(
            vm = vm,
            tab = tab,
            onTab = { tab = it },
            month = month,
            onMonth = { month = it },
            push = { push(it) },
        )
    }
}

@Composable
private fun Tabs(
    vm: AppViewModel,
    tab: Tab,
    onTab: (Tab) -> Unit,
    month: String,
    onMonth: (String) -> Unit,
    push: (Route) -> Unit,
) {
    val items: List<Triple<Tab, String, ImageVector>> = listOf(
        Triple(Tab.HOME, "Home", Icons.Filled.Home),
        Triple(Tab.HISTORY, "History", Icons.AutoMirrored.Filled.List),
        Triple(Tab.SETTINGS, "Settings", Icons.Filled.Settings),
    )
    Scaffold(
        bottomBar = {
            NavigationBar {
                items.forEach { (t, label, icon) ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { onTab(t) },
                        icon = { Icon(icon, contentDescription = null) },
                        label = { Text(label) },
                    )
                }
            }
        },
        floatingActionButton = {
            if (tab != Tab.SETTINGS) {
                FloatingActionButton(
                    onClick = { push(Route.AddCash) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) { Icon(Icons.Filled.Add, contentDescription = "Add cash expense") }
            }
        },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            when (tab) {
                Tab.HOME -> HomeScreen(
                    vm = vm,
                    month = month,
                    onMonth = onMonth,
                    openMonth = { push(Route.Month(it)) },
                    openTxn = { push(Route.Detail(it)) },
                    openSettings = { onTab(Tab.SETTINGS) },
                )
                Tab.HISTORY -> HistoryScreen(vm, openMonth = { push(Route.Month(it)) })
                Tab.SETTINGS -> SettingsScreen(vm)
            }
        }
    }
}
