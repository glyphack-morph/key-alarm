package app.keyalarm.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    state: AppState,
    actions: AppActions,
    padding: PaddingValues,
    openSetup: () -> Unit,
    openAbout: () -> Unit,
) {
    val soundName = remember(state.sound) { actions.soundName(state.sound) }
    val toFix = state.missingRequired.size + state.missingRecommended.size
    Column(
        Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(PagePadding)
    ) {
        ScreenHeader("Settings")

        SectionTitle("Protection")
        Panel {
            ListRow(
                AppIcons.Checklist,
                "Setup checklist",
                if (toFix == 0) "Everything is set" else "Bluetooth, Location, permissions",
                onClick = openSetup,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (toFix == 0) {
                        StatusChip("All set", Palette.Mint, Palette.MintPale, AppIcons.Done)
                    } else {
                        StatusChip("$toFix to fix", Palette.Coral, Palette.CoralPale)
                    }
                    Spacer(Modifier.width(4.dp))
                    Chevron()
                }
            }
            RowDivider()
            ListRow(
                AppIcons.BellRing,
                "Warn me if protection stops",
                "One notification if Bluetooth, Location or access is turned off",
                onClick = { actions.setWarnings(!state.warnings) },
            ) { MintSwitch(state.warnings) { actions.setWarnings(it) } }
        }

        SectionTitle("Alarm")
        Panel {
            ListRow(AppIcons.Music, "Alarm sound", soundName, onClick = actions::pickSound) { Chevron() }
            RowDivider()
            ListRow(
                AppIcons.Vibration,
                "Vibrate",
                "Vibrate while the alarm rings",
                onClick = { actions.setVibrate(!state.vibrate) },
            ) { MintSwitch(state.vibrate) { actions.setVibrate(it) } }
        }

        SectionTitle("Test")
        Panel {
            ListRow(
                AppIcons.Volume, "Test alarm sound", "Rings for 15 seconds",
                tint = Palette.Blue, badge = Palette.BluePale, onClick = actions::testAlarm,
            ) { Chevron() }
            RowDivider()
            ListRow(
                AppIcons.Play, "Test the whole chain", "Lock your phone; it rings 5 seconds later",
                tint = Palette.Blue, badge = Palette.BluePale, onClick = actions::testChain,
            ) { Chevron() }
        }

        SectionTitle("About")
        Panel {
            ListRow(AppIcons.Info, "How it works", onClick = openAbout) { Chevron() }
            RowDivider()
            ListRow(AppIcons.Key, "Version", state.version)
        }
    }
}

@Composable
fun MintSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Palette.Mint,
            checkedBorderColor = Palette.Mint,
            uncheckedThumbColor = Palette.InkSoft,
            uncheckedTrackColor = Palette.MintPale,
            uncheckedBorderColor = Palette.InkSoft,
        ),
    )
}
