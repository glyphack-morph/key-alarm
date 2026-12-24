package app.keyalarm.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Behind the gear: the three real settings, and the doors to everything else. */
@Composable
fun SettingsScreen(
    state: AppState,
    actions: AppActions,
    onBack: () -> Unit,
    open: (Screen) -> Unit,
    show: (Sheet) -> Unit,
) {
    val p = palette
    val soundName = remember(state.sound) { actions.soundName(state.sound) }
    Page("Settings", onBack) {
        Spacer(Modifier.height(14.dp))
        GroupLabel("Alarm")
        Card {
            LinkRow(AppIcons.Music, "Sound", soundName, onClick = actions::pickSound)
            Hairline()
            SwitchRow(AppIcons.Vibration, "Vibrate", null, state.vibrate, actions::setVibrate)
            Hairline()
            LinkRow(AppIcons.Volume, "Test the alarm") { show(Sheet.TEST) }
        }

        Spacer(Modifier.height(20.dp))
        GroupLabel("Keeping watch")
        Card {
            val left = state.stepsLeft
            val setup = when {
                !state.switchesDone -> if (state.armedOnce) "Not working" else "Not finished"
                left == 0 -> "All set"
                left == 1 -> "1 step left"
                else -> "$left steps left"
            }
            val setupColor = if (state.armedOnce && !state.switchesDone) p.coral else p.inkSoft
            LinkRow(AppIcons.Checklist, "Setup", value = setup, valueColor = setupColor) { open(Screen.SETUP) }
            Hairline()
            LinkRow(AppIcons.Bell, "Tracker message", value = if (state.rules.isEmpty()) "Not yet" else "Learned") {
                open(Screen.MESSAGE)
            }
            Hairline()
            SwitchRow(
                AppIcons.BellRing, "Warn me if it stops", "One notification if something it needs is switched off.",
                state.warnings, actions::setWarnings,
            )
        }

        Spacer(Modifier.height(20.dp))
        GroupLabel("About")
        Card {
            LinkRow(AppIcons.Info, "How it works") { show(Sheet.HOW) }
        }

        Spacer(Modifier.weight(1f))
        Text(
            "Key Alarm ${state.version}", style = Type.caption, color = p.inkSoft, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

/** A row that leads somewhere: icon, title, optional second line or value, chevron. */
@Composable
private fun LinkRow(
    icon: ImageVector,
    title: String,
    text: String? = null,
    value: String? = null,
    valueColor: Color = palette.inkSoft,
    onClick: () -> Unit,
) {
    SettingRow(icon, title, text, Modifier.clickable(onClick = onClick)) {
        if (value != null) {
            Text(value, style = Type.bodySmall, color = valueColor)
            Spacer(Modifier.width(4.dp))
        }
        Chevron()
    }
}

/** A row that is a switch. The whole row is the touch target. */
@Composable
private fun SwitchRow(icon: ImageVector, title: String, text: String?, on: Boolean, onChange: (Boolean) -> Unit) {
    val p = palette
    SettingRow(icon, title, text, Modifier.toggleable(on, role = Role.Switch, onValueChange = onChange)) {
        Switch(
            checked = on,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onMint,
                checkedTrackColor = p.mint,
                checkedBorderColor = p.mint,
                uncheckedThumbColor = p.lineStrong,
                uncheckedTrackColor = p.sunken,
                uncheckedBorderColor = p.lineStrong,
            ),
        )
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, text: String?, modifier: Modifier, trailing: @Composable () -> Unit) {
    val p = palette
    Row(
        modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = p.mint)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.row, color = p.ink)
            if (text != null) Text(text, style = Type.caption, color = p.inkSoft)
        }
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}
