package app.keyalarm.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.keyalarm.Health

@Composable
fun SetupScreen(state: AppState, actions: AppActions, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(PagePadding)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(AppIcons.Back, contentDescription = "Back", tint = Palette.Ink) }
            Text("Setup", style = MaterialTheme.typography.titleLarge, color = Palette.Ink)
        }

        val total = state.checks.size
        Panel(modifier = Modifier.padding(top = 8.dp), color = Palette.MintPale, border = null) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    if (state.doneCount == total) "All done. You're set." else "${state.doneCount} of $total done",
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.MintDeep,
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { state.doneCount.toFloat() / total },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = Palette.Mint,
                    trackColor = androidx.compose.ui.graphics.Color.White,
                    drawStopIndicator = {},
                )
            }
        }

        SectionTitle("Required")
        CheckList(state.checks.filter { it.first.required }, required = true, actions)

        SectionTitle("Recommended")
        CheckList(state.checks.filter { !it.first.required }, required = false, actions)

        SectionTitle("In your tracker apps")
        Panel {
            Column(Modifier.padding(vertical = 4.dp)) {
                Step(AppIcons.Key, "Chipolo", "Turn on Out of Range Alerts for your tag.")
                RowDivider()
                Step(AppIcons.Location, "Find Hub", "Open your tag, tap the gear, turn on Notify when left behind.")
                RowDivider()
                Step(
                    AppIcons.Battery, "Phone battery settings",
                    "Set Chipolo and Find Hub to Unrestricted too, and keep all three apps out of Sleeping apps.",
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = actions::testChain,
            modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Palette.Mint),
        ) {
            Icon(AppIcons.Play, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Test the whole chain")
        }
    }
}

@Composable
private fun CheckList(items: List<Pair<Health.Check, Boolean>>, required: Boolean, actions: AppActions) {
    Panel {
        items.forEachIndexed { i, (check, ok) ->
            if (i > 0) RowDivider()
            val tint = when {
                ok -> Palette.Mint
                required -> Palette.Coral
                else -> Palette.Amber
            }
            val badge = when {
                ok -> Palette.MintPale
                required -> Palette.CoralPale
                else -> Palette.AmberPale
            }
            ListRow(iconFor(check), check.title, check.detail, tint = tint, badge = badge) {
                if (ok) {
                    Icon(AppIcons.CheckCircle, contentDescription = "Done", tint = Palette.Mint)
                } else {
                    FilledTonalButton(
                        onClick = { actions.fix(check) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (required) Palette.Coral else Palette.MintPale,
                            contentColor = if (required) androidx.compose.ui.graphics.Color.White else Palette.MintDeep,
                        ),
                    ) { Text("Fix") }
                }
            }
        }
    }
}

@Composable
private fun Step(icon: ImageVector, title: String, text: String) {
    ListRow(icon, title, text, tint = Palette.Blue, badge = Palette.BluePale)
}

fun iconFor(check: Health.Check): ImageVector = when (check) {
    Health.Check.NOTIFICATION_ACCESS -> AppIcons.Bell
    Health.Check.BLUETOOTH -> AppIcons.Bluetooth
    Health.Check.LOCATION -> AppIcons.Location
    Health.Check.NOTIFICATIONS_ALLOWED -> AppIcons.BellRing
    Health.Check.NEARBY_PERMISSION -> AppIcons.BluetoothSearch
    Health.Check.BATTERY_UNRESTRICTED -> AppIcons.Battery
}
