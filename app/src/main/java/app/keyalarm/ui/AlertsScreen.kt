package app.keyalarm.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.keyalarm.Captured

@Composable
fun AlertsScreen(state: AppState, actions: AppActions, padding: PaddingValues) {
    var confirmRemove by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(PagePadding)
    ) {
        ScreenHeader(
            "Alerts",
            "What Key Alarm listens for",
            menu = if (state.captured.isEmpty()) emptyList() else listOf(
                MenuItem("Clear recent list", AppIcons.ClearAll) { actions.clearSeen() }
            ),
        )

        Panel(color = Palette.BluePale, border = null) {
            Row(Modifier.padding(16.dp)) {
                IconBadge(AppIcons.Bulb, Palette.Blue, Color.White)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("How it learns", style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Key Alarm already reacts to alerts that say \"left behind\" or \"out of range\". " +
                            "To be sure, walk away from your keys once and tap Use as trigger on the alert " +
                            "that shows up below. That kind of alert then always rings, whatever its wording.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.InkSoft,
                    )
                }
            }
        }

        SectionTitle("Your triggers")
        Panel {
            if (state.rules.isEmpty()) {
                ListRow(
                    AppIcons.Key, "No triggers yet",
                    "Until you pick one, Key Alarm goes by the wording of the alert.",
                    tint = Palette.InkSoft, badge = Palette.MintPale,
                )
            }
            state.rules.sorted().forEachIndexed { i, rule ->
                if (i > 0) RowDivider()
                val pkg = rule.substringBefore("|")
                val channel = rule.substringAfter("|")
                ListRow(AppIcons.Key, appName(pkg), "Alert type: ${channel.ifBlank { "default" }}") {
                    IconButton(onClick = { confirmRemove = rule }) {
                        Icon(AppIcons.Delete, contentDescription = "Remove trigger", tint = Palette.InkSoft)
                    }
                }
            }
        }

        SectionTitle("Recent from your tracker apps")
        if (state.captured.isEmpty()) {
            EmptyRecent()
        }
        for (item in state.captured) {
            CapturedCard(item, item.ruleKey in state.rules) { actions.useAsTrigger(item.ruleKey) }
            Spacer(Modifier.height(10.dp))
        }
    }

    confirmRemove?.let { rule ->
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            containerColor = Color.White,
            icon = { Icon(AppIcons.Delete, contentDescription = null, tint = Palette.Coral) },
            title = { Text("Remove this trigger?") },
            text = { Text("Alerts of this type will then only ring if their wording matches.") },
            confirmButton = {
                TextButton(onClick = {
                    actions.removeTrigger(rule)
                    confirmRemove = null
                }) { Text("Remove", color = Palette.Coral) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CapturedCard(item: Captured, isTrigger: Boolean, onUse: () -> Unit) {
    Panel {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(appName(item.pkg), style = MaterialTheme.typography.labelMedium, color = Palette.Mint)
                Spacer(Modifier.weight(1f))
                Text(friendlyTime(item.time), style = MaterialTheme.typography.labelSmall, color = Palette.InkSoft)
            }
            if (item.title.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(item.title, style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
            }
            if (item.text.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    item.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.InkSoft,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (isTrigger) {
                    StatusChip("Trigger", Palette.Mint, Palette.MintPale, AppIcons.Done)
                } else {
                    FilledTonalButton(
                        onClick = onUse,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Palette.MintPale,
                            contentColor = Palette.MintDeep,
                        ),
                    ) {
                        Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Use as trigger")
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyRecent() {
    Panel {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PulseEmblem(AppIcons.Bell, Palette.Blue, Palette.BlueSoft, Palette.BluePale, size = 88.dp, pulse = false)
            Spacer(Modifier.height(10.dp))
            Text("Nothing yet", style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
            Spacer(Modifier.height(2.dp))
            Text(
                "Notifications from Chipolo and Find Hub will show up here.",
                style = MaterialTheme.typography.bodySmall,
                color = Palette.InkSoft,
                textAlign = TextAlign.Center,
            )
        }
    }
}
