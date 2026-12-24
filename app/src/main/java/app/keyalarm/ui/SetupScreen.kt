package app.keyalarm.ui

import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.keyalarm.Health

/**
 * Setup is four steps in the order you do them, one open at a time. A finished step folds to
 * one line with a tick. Coral only shows when a switch that worked is off again.
 */
@Composable
fun SetupScreen(state: AppState, actions: AppActions, onBack: () -> Unit, open: (Screen) -> Unit) {
    val done = state.steps
    // null: the first step that is not done. 0: all closed. Otherwise the step that was tapped.
    var choice by rememberSaveable { mutableStateOf<Int?>(null) }
    val openStep = choice ?: (done.indexOf(false) + 1)
    // A step opened by hand makes way for the next one as soon as it is done.
    LaunchedEffect(done) {
        val tapped = choice
        if (tapped != null && tapped != 0 && done[tapped - 1]) choice = null
    }
    val broken = state.armedOnce && !state.switchesDone

    @Composable
    fun step(number: Int, title: String, right: String?, content: @Composable ColumnScope.() -> Unit) {
        Step(
            number, title, done[number - 1], openStep == number, right,
            broken = broken && number == 1,
            onToggle = { choice = if (openStep == number) 0 else number },
            content = content,
        )
        Spacer(Modifier.height(8.dp))
    }

    Page("Setup", onBack) {
        Spacer(Modifier.height(10.dp))
        SetupSummary(state, broken)
        Spacer(Modifier.height(14.dp))

        step(1, "Turn these on", if (done[0]) "All 4 on" else "${state.switchesOn} of ${state.switches.size}") {
            SwitchRows(state.switches, broken, actions)
        }
        step(2, "Set up your tracker app", null) {
            Aside { Pill("Chipolo", blue = true) }
            Aside("Open your Chipolo and turn on Out of Range Alerts.", top = 6)
            Hairline()
            Aside { Pill("Find Hub", blue = true) }
            Aside("Open your tracker, tap the gear and turn on Notify when left behind.", top = 6)
            Aside("Use the app you have. Key Alarm can't check this step. The real test in step 4 proves it.", sunken = true)
        }
        val extrasOn = state.extras.count { it.second }
        step(3, "Keep it awake", if (done[2]) "Both on" else "$extrasOn of ${state.extras.size}") {
            SwitchRows(state.extras, broken = false, actions)
            Aside(
                "Also set Chipolo and Find Hub to Unrestricted (phone Settings, Apps, Battery), and keep all " +
                    "three out of Sleeping apps.",
                sunken = true,
            )
        }
        val learned = state.rules.isNotEmpty()
        step(4, "Try it", if (learned) "Message learned" else if (done[3]) "It rang" else null) {
            Trial("Lock screen test", "Tap, then lock your phone. It rings after 5 seconds.", "Start test", Tone.TONAL) {
                actions.testChain()
            }
            Hairline()
            val toMessage = { open(Screen.MESSAGE) }
            when {
                learned -> Trial("Real test", "Done. Key Alarm knows the message.", "Show it", Tone.TONAL, toMessage)
                done[3] -> Trial(
                    "Real test",
                    "Done. Your phone rang for a real message. You can still show Key Alarm which one it was.",
                    "Pick the message", Tone.TONAL, toMessage,
                )
                else -> Trial(
                    "Real test",
                    "Leave your keys and walk away until your phone rings. Then show Key Alarm which message it was.",
                    "Do the real test", Tone.SOLID, toMessage,
                )
            }
        }
    }
}

@Composable
private fun SetupSummary(state: AppState, broken: Boolean) {
    val p = palette
    val left = state.stepsLeft
    when {
        broken -> Summary("Not working", Health.describe(state.missingRequired) + ".") {
            Box(Modifier.size(48.dp).background(p.coralContainer, CircleShape), contentAlignment = Alignment.Center) {
                Icon(AppIcons.Warning, contentDescription = null, tint = p.coral, modifier = Modifier.offset(y = (-1).dp))
            }
        }
        !state.switchesDone -> {
            val total = state.switches.size
            val progress by animateFloatAsState(state.switchesOn / total.toFloat(), tween(400), label = "switches")
            Summary("${state.switchesOn} of $total switches on", "Key Alarm starts working when all four are on.") {
                ArcRing(progress, 48.dp, 20.dp, 5.dp, p.ring)
            }
        }
        left > 0 -> Summary(
            "Key Alarm works",
            if (left == 1) "1 more step makes it reliable." else "$left more steps make it reliable.",
        ) { DoneDisc() }
        else -> Summary("All set", "Nothing left to do.") { DoneDisc() }
    }
}

/** One numbered step: a header that opens and closes, and its content. */
@Composable
private fun Step(
    number: Int,
    title: String,
    done: Boolean,
    open: Boolean,
    right: String?,
    broken: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = palette
    val turn by animateFloatAsState(if (open) 270f else 90f, tween(220, easing = FastOutSlowInEasing), label = "chevron")
    Card(Modifier.animateContentSize(tween(220, easing = FastOutSlowInEasing))) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = if (open) "Close" else "Open", onClick = onToggle)
                .heightIn(min = 56.dp)
                .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val badge = when {
                done -> p.mintContainer
                open -> if (broken) p.coral else p.mint
                else -> p.sunken
            }
            Box(Modifier.size(28.dp).background(badge, CircleShape), contentAlignment = Alignment.Center) {
                if (done) {
                    Icon(AppIcons.Done, contentDescription = "Done", tint = p.onMintContainer, modifier = Modifier.size(18.dp))
                } else {
                    Text("$number", style = Type.label, color = if (open) (if (broken) p.onCoral else p.onMint) else p.inkSoft)
                }
            }
            Spacer(Modifier.width(12.dp))
            val strong = open || done
            Text(
                title, style = if (strong) Type.rowStrong else Type.row, color = if (strong) p.ink else p.inkSoft,
                modifier = Modifier.weight(1f),
            )
            if (right != null && !open) {
                Text(right, style = Type.caption, color = p.inkSoft, modifier = Modifier.padding(horizontal = 6.dp))
            }
            Chevron(Modifier.rotate(turn))
        }
        if (open) {
            Hairline()
            content()
        }
    }
}

/**
 * The switches of a step. One that is on is a line with a tick. Of those that are off, one is
 * open with the reason and the button: the first, or the one that was tapped.
 */
@Composable
private fun SwitchRows(items: List<Pair<Health.Check, Boolean>>, broken: Boolean, actions: AppActions) {
    val p = palette
    var tapped by rememberSaveable { mutableStateOf<Health.Check?>(null) }
    val off = items.filter { !it.second }.map { it.first }
    val openCheck = tapped?.takeIf { it in off } ?: off.firstOrNull()

    items.forEachIndexed { i, (check, on) ->
        if (i > 0) Hairline()
        if (check != openCheck) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(if (on) Modifier else Modifier.clickable { tapped = check })
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (on) Icon(AppIcons.CheckCircle, contentDescription = "On", tint = p.mint) else EmptyMark(p.lineStrong)
                Spacer(Modifier.width(14.dp))
                Text(
                    check.title,
                    style = if (on) Type.row.copy(fontWeight = FontWeight.Normal) else Type.row,
                    color = if (on) p.inkSoft else p.ink,
                )
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(if (broken) p.coralWash else p.mintWash)
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
            ) {
                if (broken) Icon(AppIcons.Warning, contentDescription = "Off", tint = p.coral) else EmptyMark(p.mint)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(check.title, style = Type.rowStrong, color = p.ink)
                    Spacer(Modifier.height(2.dp))
                    Text(check.why, style = Type.bodySmall, color = p.inkSoft)
                    Spacer(Modifier.height(12.dp))
                    SmallButton(check.action, if (broken) Tone.DANGER else Tone.SOLID) { actions.fix(check) }
                    // Android 13 and newer keep this switch grey for an app that did not come from a store.
                    if (check == Health.Check.NOTIFICATION_ACCESS && Build.VERSION.SDK_INT >= 33) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Switch greyed out? Open Key Alarm's app settings, tap the three dots at the top " +
                                "and choose \"Allow restricted settings\".",
                            style = Type.caption, color = p.inkSoft,
                        )
                        QuietButton("Open app settings", Modifier.offset(x = (-16).dp), onClick = actions::openAppSettings)
                    }
                }
            }
        }
    }
}

/** The mark of a switch that is off: an empty circle, as large as the tick it will become. */
@Composable
private fun EmptyMark(color: Color) {
    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(18.dp).border(2.dp, color, CircleShape))
    }
}

/** A line of a step that has no mark and no button, in line with the step titles. */
@Composable
private fun Aside(text: String? = null, top: Int = 14, sunken: Boolean = false, pill: @Composable (() -> Unit)? = null) {
    val p = palette
    Box(
        Modifier
            .fillMaxWidth()
            .then(if (sunken) Modifier.background(p.sunken) else Modifier)
            .padding(start = 54.dp, end = 16.dp, top = top.dp, bottom = if (text == null) 0.dp else 14.dp)
    ) {
        if (text != null) Text(text, style = Type.bodySmall, color = if (sunken) p.inkSoft else p.ink) else pill?.invoke()
    }
}

/** One of the two tests in the last step. */
@Composable
private fun Trial(title: String, text: String, button: String, tone: Tone, onClick: () -> Unit) {
    val p = palette
    Column(Modifier.fillMaxWidth().padding(start = 54.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)) {
        Text(title, style = Type.row, color = p.ink)
        Text(text, style = Type.bodySmall, color = p.inkSoft)
        Spacer(Modifier.height(10.dp))
        SmallButton(button, tone, onClick = onClick)
    }
}
