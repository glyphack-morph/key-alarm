@file:OptIn(ExperimentalLayoutApi::class)

package app.keyalarm.ui

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.keyalarm.Captured

/**
 * Where Key Alarm is shown which message of the tracker app means "left behind". It asks one
 * question, and the answer is one button on that message. A learned kind of message rings
 * whatever its wording is.
 */
@Composable
fun MessageScreen(state: AppState, actions: AppActions, onBack: () -> Unit) {
    var confirm by remember { mutableStateOf<String?>(null) }
    val kinds = state.kinds
    Page("Tracker message", onBack) {
        when {
            state.rules.isNotEmpty() -> Learned(state, kinds, actions) { confirm = it }
            kinds.isEmpty() -> Waiting()
            else -> Choose(kinds, actions)
        }
    }

    confirm?.let { rule ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            containerColor = palette.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Stop ringing for this?", style = Type.h3, color = palette.ink) },
            text = {
                Text(
                    "Messages like this one will then only ring when they say \"left behind\" or \"out of range\".",
                    style = Type.body, color = palette.inkSoft,
                )
            },
            confirmButton = {
                QuietButton("Stop ringing", color = palette.coral) {
                    actions.removeTrigger(rule)
                    confirm = null
                }
            },
            dismissButton = { QuietButton("Keep") { confirm = null } },
        )
    }
}

/** Nothing seen yet: what to do, and where the message will land. */
@Composable
private fun ColumnScope.Waiting() {
    val p = palette
    Spacer(Modifier.height(8.dp))
    Text(
        "Show Key Alarm what your tracker app says when your keys are left behind. You do this once.",
        style = Type.body, color = p.inkSoft,
    )
    Spacer(Modifier.height(20.dp))
    NumberedLine(
        1, "Leave your keys and walk away",
        "Keep going until Chipolo or Find Hub tells you they were left behind.", joined = true, gap = 18.dp,
    )
    NumberedLine(2, "Open this page again", "The message from your tracker app is listed here.", joined = true, gap = 18.dp)
    NumberedLine(3, "Tap \"Ring for this\"", "From then on that kind of message always rings, whatever it says.", gap = 0.dp)
    Spacer(Modifier.height(18.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .drawBehind {
                val dash = 4.dp.toPx()
                drawRoundRect(
                    p.lineStrong, cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
                )
            }
            .padding(start = 14.dp, end = 18.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WaitingDot()
        Spacer(Modifier.width(10.dp))
        Text(
            "Nothing yet. Messages from Chipolo and Find Hub will appear here.",
            style = Type.bodySmall, color = p.inkSoft,
        )
    }
    Spacer(Modifier.height(14.dp))
    Text(
        "Until then you are still covered: Key Alarm rings for any tracker message that says \"left behind\" " +
            "or \"out of range\".",
        style = Type.caption, color = p.inkSoft, modifier = Modifier.padding(horizontal = 4.dp),
    )
}

/** A dot with a slow halo: Key Alarm is listening. */
@Composable
private fun WaitingDot() {
    val p = palette
    val grow by rememberInfiniteTransition(label = "waiting").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearOutSlowInEasing), RepeatMode.Restart),
        label = "grow",
    )
    Canvas(Modifier.size(24.dp)) {
        drawCircle(p.mint.copy(alpha = 0.35f * (1f - grow)), (5f + 6f * grow).dp.toPx())
        drawCircle(p.mint, 4.dp.toPx())
    }
}

/** Messages were seen, none is learned: pick the one. */
@Composable
private fun ColumnScope.Choose(kinds: List<Captured>, actions: AppActions) {
    val p = palette
    Spacer(Modifier.height(12.dp))
    Text("Which message said your keys were left behind?", style = Type.h3, color = p.ink)
    Spacer(Modifier.height(6.dp))
    Text("Tap \"Ring for this\" on it.", style = Type.body, color = p.inkSoft)
    Spacer(Modifier.height(16.dp))
    for (item in kinds) {
        val likely = item.saysLeftBehind
        MessageCard(item, if (likely) Look.CHOSEN else Look.PLAIN) {
            if (likely) {
                Pill("Looks like the one", AppIcons.Done, Modifier.align(Alignment.CenterVertically))
            } else {
                Spacer(Modifier.width(0.dp))
            }
            SmallButton("Ring for this", if (likely) Tone.SOLID else Tone.TONAL) { actions.useAsTrigger(item.ruleKey) }
        }
        Spacer(Modifier.height(8.dp))
    }
    ClearList(actions)
}

/** A message is learned: say so first, then show what rings. */
@Composable
private fun ColumnScope.Learned(state: AppState, kinds: List<Captured>, actions: AppActions, onRemove: (String) -> Unit) {
    val p = palette
    val rules = state.rules.sorted()
    Spacer(Modifier.height(12.dp))
    Summary(
        if (rules.size == 1) "Message learned" else "Messages learned",
        if (rules.size == 1) "Messages like the one below always ring." else "Messages like the ones below always ring.",
    ) { DoneDisc() }
    Spacer(Modifier.height(16.dp))
    GroupLabel("Rings the alarm")
    for (rule in rules) {
        // A learned kind stays learned when the list was cleared: then only the app is known.
        val item = kinds.firstOrNull { it.ruleKey == rule }
            ?: Captured(0, rule.substringBefore("|"), "", "", "No recent message to show.")
        MessageCard(item, Look.LEARNED) {
            Spacer(Modifier.width(0.dp))
            QuietButton("Stop ringing for this", color = p.inkSoft) { onRemove(rule) }
        }
        Spacer(Modifier.height(8.dp))
    }
    val others = kinds.filter { it.ruleKey !in state.rules }
    if (others.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        GroupLabel("Other messages")
        for (item in others) {
            MessageCard(item, Look.PLAIN) {
                Spacer(Modifier.width(0.dp))
                SmallButton("Ring for this too", Tone.TONAL) { actions.useAsTrigger(item.ruleKey) }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    if (state.captured.isNotEmpty()) ClearList(actions)
}

@Composable
private fun ColumnScope.ClearList(actions: AppActions) {
    QuietButton("Clear this list", Modifier.align(Alignment.CenterHorizontally), palette.inkSoft, actions::clearSeen)
}

private enum class Look { PLAIN, CHOSEN, LEARNED }

/** A message of a tracker app, looking like the notification it was, with its action below. */
@Composable
private fun MessageCard(item: Captured, look: Look, action: @Composable FlowRowScope.() -> Unit) {
    val p = palette
    val learned = look == Look.LEARNED
    Card(color = if (learned) p.mintWash else p.surface, border = if (look == Look.PLAIN) p.line else p.mint) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(if (learned) p.mint else p.blue, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(appName(item.pkg), style = Type.label, color = p.ink, modifier = Modifier.weight(1f))
                if (item.time > 0) Text(stampTime(item.time), style = Type.caption, color = p.inkSoft)
            }
            Spacer(Modifier.height(8.dp))
            if (item.title.isNotBlank()) Text(item.title, style = Type.rowStrong, color = p.ink)
            if (item.text.isNotBlank()) {
                Text(
                    item.text, style = Type.bodySmall, color = p.inkSoft,
                    maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            // A remark at the left, the button at the right. With large text the button moves to a line of its own.
            FlowRow(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                content = action,
            )
        }
    }
}
