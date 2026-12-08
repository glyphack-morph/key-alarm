@file:OptIn(ExperimentalMaterial3Api::class)

package app.keyalarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.keyalarm.Health
import app.keyalarm.Prefs

@Composable
fun HomeScreen(
    state: AppState,
    actions: AppActions,
    padding: PaddingValues,
    openSetup: () -> Unit,
    openAlerts: () -> Unit,
    openAbout: () -> Unit,
) {
    var pauseSheet by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(PagePadding)
    ) {
        ScreenHeader(
            "Key Alarm",
            menu = listOf(
                MenuItem("Test alarm", AppIcons.Volume) { actions.testAlarm() },
                MenuItem("Setup checklist", AppIcons.Checklist, openSetup),
                MenuItem("How it works", AppIcons.Info, openAbout),
            ),
        )
        Hero(state, onPause = { pauseSheet = true }, onResume = actions::resume, onFix = openSetup)

        val status = state.status
        if (status == AppState.Status.PROTECTED && state.missingRecommended.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            val n = state.missingRecommended.size
            TipPanel(
                AppIcons.Info, Palette.Blue, Palette.BluePale,
                if (n == 1) "1 recommended setting" else "$n recommended settings",
                "Makes Key Alarm more reliable. Takes a minute.",
                openSetup,
            )
        }
        if (state.rules.isEmpty() && status != AppState.Status.SETUP) {
            Spacer(Modifier.height(12.dp))
            TipPanel(
                AppIcons.Bulb, Palette.Mint, Palette.MintPale,
                "Teach Key Alarm your alert",
                "Walk away from your keys once, then pick the alert in Alerts.",
                openAlerts,
            )
        }
        Spacer(Modifier.height(12.dp))
        LastAlarm(state)
    }
    if (pauseSheet) {
        PauseSheet(
            onPick = {
                pauseSheet = false
                actions.pause(it)
            },
            onDismiss = { pauseSheet = false },
        )
    }
}

@Composable
private fun Hero(state: AppState, onPause: () -> Unit, onResume: () -> Unit, onFix: () -> Unit) {
    val status = state.status
    val gradient: Brush
    val icon: ImageVector
    val tint: Color
    val title: String
    val text: String
    when (status) {
        AppState.Status.PROTECTED -> {
            gradient = HeroGradient; icon = AppIcons.ShieldCheck; tint = Palette.Mint
            title = "You're protected"
            text = "If your tracker says your keys were left behind, your phone rings loudly, even on silent."
        }
        AppState.Status.PAUSED -> {
            gradient = PausedGradient; icon = AppIcons.Pause; tint = Palette.Blue
            title = "Paused"
            text = if (state.pausedUntil == Prefs.INDEFINITE) {
                "Until you resume. Left-behind alerts are ignored."
            } else {
                "Until ${untilTime(state.pausedUntil)}. Left-behind alerts are ignored until then."
            }
        }
        AppState.Status.PROBLEM -> {
            gradient = ProblemGradient; icon = AppIcons.Warning; tint = Palette.Coral
            title = "Not protected"
            val blockers = state.missingRequired.filter { it != Health.Check.NOTIFICATIONS_ALLOWED }
            text = if (blockers.isEmpty()) {
                "Notifications for Key Alarm are blocked, so the alarm screen can't appear."
            } else {
                Health.describe(blockers) + ". Key Alarm can't hear your tracker right now."
            }
        }
        AppState.Status.SETUP -> {
            gradient = SetupGradient; icon = AppIcons.Key; tint = Palette.Mint
            title = "Let's get you set up"
            text = "A few switches so Key Alarm can hear your tracker. ${state.doneCount} of ${state.checks.size} done."
        }
    }

    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(gradient)
            .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            PulseEmblem(icon, tint, ringColor = Color.White, pulse = status == AppState.Status.PROTECTED)
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Palette.Ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.InkSoft,
                textAlign = TextAlign.Center,
            )
            if (status == AppState.Status.SETUP) {
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { state.doneCount.toFloat() / state.checks.size },
                    modifier = Modifier.fillMaxWidth(0.7f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = Palette.Mint,
                    trackColor = Color.White,
                    drawStopIndicator = {},
                )
            }
            Spacer(Modifier.height(20.dp))
            when (status) {
                AppState.Status.PROTECTED -> HeroButton("Pause", AppIcons.Pause, Color.White, Palette.Mint, onPause)
                AppState.Status.PAUSED -> HeroButton("Resume now", AppIcons.PlayArrow, Palette.Mint, Color.White, onResume)
                AppState.Status.PROBLEM -> HeroButton("Fix it", AppIcons.Settings, Palette.Coral, Color.White, onFix)
                AppState.Status.SETUP -> HeroButton("Continue setup", AppIcons.Checklist, Palette.Mint, Color.White, onFix)
            }
        }
    }
}

@Composable
private fun HeroButton(label: String, icon: ImageVector, container: Color, content: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun TipPanel(icon: ImageVector, tint: Color, badge: Color, title: String, text: String, onClick: () -> Unit) {
    Panel(onClick = onClick) {
        ListRow(icon, title, text, tint = tint, badge = badge) { Chevron() }
    }
}

@Composable
private fun LastAlarm(state: AppState) {
    val e = state.lastEvent
    val text = when {
        e == null -> "No alarms yet"
        e.text.isBlank() -> "${friendlyTime(e.time)} · ${e.title}"
        else -> "${friendlyTime(e.time)} · ${e.title}\n${e.text.take(140)}"
    }
    Panel {
        ListRow(AppIcons.History, "Last alarm", text, tint = Palette.Blue, badge = Palette.BluePale)
    }
}

@Composable
private fun PauseSheet(onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(Modifier.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Pause Key Alarm", style = MaterialTheme.typography.titleLarge, color = Palette.Ink)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "For when you leave your keys behind on purpose.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.InkSoft,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            ListRow(AppIcons.Timer, "For 1 hour", onClick = { onPick(60) }) { Chevron() }
            ListRow(AppIcons.Clock, "For 8 hours", onClick = { onPick(480) }) { Chevron() }
            ListRow(
                AppIcons.Infinity, "Until I resume", "Remember to turn it back on",
                onClick = { onPick(0) },
            ) { Chevron() }
        }
    }
}
