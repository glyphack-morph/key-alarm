package app.keyalarm.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

enum class Tab(val label: String) { HOME("Home"), ALERTS("Alerts"), SETTINGS("Settings") }

@Composable
fun KeyAlarmApp(state: AppState, actions: AppActions) {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var setup by rememberSaveable { mutableStateOf(false) }
    var about by remember { mutableStateOf(false) }

    BackHandler(enabled = setup) { setup = false }
    BackHandler(enabled = !setup && tab != Tab.HOME) { tab = Tab.HOME }

    Box(Modifier.fillMaxSize().background(Palette.Background)) {
        AnimatedContent(
            targetState = setup,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "page",
        ) { inSetup ->
            if (inSetup) {
                SetupScreen(state, actions, onBack = { setup = false })
            } else {
                Scaffold(
                    containerColor = Palette.Background,
                    bottomBar = { BottomBar(tab, settingsBadge = state.missingRequired.isNotEmpty()) { tab = it } },
                ) { padding ->
                    Crossfade(targetState = tab, label = "tab") { t ->
                        when (t) {
                            Tab.HOME -> HomeScreen(
                                state, actions, padding,
                                openSetup = { setup = true },
                                openAlerts = { tab = Tab.ALERTS },
                                openAbout = { about = true },
                            )
                            Tab.ALERTS -> AlertsScreen(state, actions, padding)
                            Tab.SETTINGS -> SettingsScreen(
                                state, actions, padding,
                                openSetup = { setup = true },
                                openAbout = { about = true },
                            )
                        }
                    }
                }
            }
        }
    }

    if (about) AboutDialog { about = false }
}

@Composable
private fun BottomBar(tab: Tab, settingsBadge: Boolean, onSelect: (Tab) -> Unit) {
    Column {
        HorizontalDivider(color = Palette.Line)
        NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
            for (t in Tab.entries) {
                NavigationBarItem(
                    selected = t == tab,
                    onClick = { onSelect(t) },
                    icon = {
                        if (t == Tab.SETTINGS && settingsBadge) {
                            BadgedBox(badge = { Badge(containerColor = Palette.Coral) }) {
                                Icon(tabIcon(t), contentDescription = null)
                            }
                        } else {
                            Icon(tabIcon(t), contentDescription = null)
                        }
                    },
                    label = { Text(t.label) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Palette.MintDeep,
                        selectedTextColor = Palette.MintDeep,
                        indicatorColor = Palette.MintSoft,
                        unselectedIconColor = Palette.InkSoft,
                        unselectedTextColor = Palette.InkSoft,
                    ),
                )
            }
        }
    }
}

private fun tabIcon(t: Tab): ImageVector = when (t) {
    Tab.HOME -> AppIcons.Home
    Tab.ALERTS -> AppIcons.Bell
    Tab.SETTINGS -> AppIcons.Settings
}

@Composable
private fun AboutDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color.White,
        icon = { Icon(AppIcons.Key, contentDescription = null, tint = Palette.Mint) },
        title = { Text("How Key Alarm works") },
        text = {
            Text(
                "Your Chipolo app or Google Find Hub notices when your keys are left behind, but its " +
                    "notification is easy to miss. Key Alarm turns it into a loud alarm that rings even " +
                    "on silent.\n\n" +
                    "It stays out of your way. There is no permanent notification: you only hear from it " +
                    "when your keys are left behind, or once if something it needs (Bluetooth, Location, " +
                    "notification access) is switched off.\n\n" +
                    "Leaving your keys behind on purpose? Pause it from the Home screen."
            )
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Got it") } },
    )
}
