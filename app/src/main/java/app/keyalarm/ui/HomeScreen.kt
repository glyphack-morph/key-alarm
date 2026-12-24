package app.keyalarm.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.keyalarm.Health
import app.keyalarm.Prefs
import app.keyalarm.ui.AppState.Status

/**
 * Home is the state: one colour, one ring, one headline and one button, which sits in the
 * same place whatever the state is.
 */
@Composable
fun HomeScreen(state: AppState, actions: AppActions, open: (Screen) -> Unit, show: (Sheet) -> Unit) {
    val p = palette
    val status = state.status
    val wash by animateColorAsState(
        when (status) {
            Status.PROTECTED -> p.mintWash
            Status.PAUSED -> p.blueWash
            Status.PROBLEM -> p.coralWash
            Status.SETUP -> p.bg
        },
        tween(400), label = "wash",
    )
    ScreenColumn(
        Modifier.drawBehind { drawRect(Brush.verticalGradient(listOf(wash, p.bg), endY = 470.dp.toPx())) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopIcon(AppIcons.Settings, "Settings", p.inkSoft, end = true) { open(Screen.SETTINGS) }
        Spacer(Modifier.height(24.dp))
        AnimatedContent(
            targetState = status,
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) },
            contentAlignment = Alignment.TopCenter,
            label = "status",
        ) { shown -> StatusBlock(shown, state) }
        Spacer(Modifier.height(24.dp))
        Spacer(Modifier.weight(1f))

        if (state.switchesDone && state.stepsLeft > 0) {
            Nudge(state.stepsLeft) { open(Screen.SETUP) }
            Spacer(Modifier.height(14.dp))
        }
        val firstOff = state.missingRequired.firstOrNull()
        when (status) {
            Status.PROTECTED -> BigButton("Pause", Tone.WHITE, AppIcons.Pause) { show(Sheet.PAUSE) }
            Status.PAUSED -> BigButton("Turn back on", Tone.SOLID, AppIcons.PlayArrow, actions::resume)
            Status.PROBLEM -> if (firstOff != null) {
                BigButton(firstOff.action, Tone.DANGER, switchIcon(firstOff)) { actions.fix(firstOff) }
            }
            Status.SETUP -> BigButton(
                // Notification access is the one switch nobody has on before they have been in Setup.
                if (Health.Check.NOTIFICATION_ACCESS in state.missingRequired) "Start setup" else "Continue setup",
                Tone.SOLID,
            ) { open(Screen.SETUP) }
        }
        // The slot under the button is always there, so the button never moves.
        Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
            when (status) {
                Status.PROTECTED -> QuietButton("Test the alarm") { show(Sheet.TEST) }
                Status.PROBLEM -> QuietButton("Open setup") { open(Screen.SETUP) }
                Status.SETUP -> Text(
                    if (state.switchesOn == 0) {
                        "Four switches, then a short test."
                    } else {
                        "${state.switchesOn} of ${state.switches.size} switches are already on."
                    },
                    style = Type.caption, color = p.inkSoft, textAlign = TextAlign.Center,
                )
                Status.PAUSED -> {}
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

/** Ring, headline and the sentence under it. */
@Composable
private fun StatusBlock(status: Status, state: AppState) {
    val p = palette
    val off = state.missingRequired
    val timed = state.pausedUntil != Prefs.INDEFINITE
    val headline = when (status) {
        Status.PROTECTED -> "Key Alarm is on"
        Status.PAUSED -> "Paused"
        Status.PROBLEM -> "Not working"
        Status.SETUP -> "Set up Key Alarm"
    }
    val sentence = when (status) {
        Status.PROTECTED -> "Leave your keys behind and your phone rings loudly, even on silent."
        Status.PAUSED -> if (timed) {
            "Until then your phone will not ring for your keys."
        } else {
            "Your phone will not ring for your keys until you turn it back on."
        }
        Status.PROBLEM -> off.firstOrNull()?.problem ?: ""
        Status.SETUP ->
            "Your tracker app notices when your keys are left behind. Key Alarm turns its quiet message into a loud alarm."
    }
    val progress by animateFloatAsState(
        state.switchesOn / state.switches.size.toFloat(), tween(400, easing = FastOutSlowInEasing), label = "switches",
    )
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        StatusRing(status, progress)
        Spacer(Modifier.height(12.dp))
        Text(headline, style = Type.h1, color = p.ink, textAlign = TextAlign.Center)
        if (status == Status.PAUSED && timed) {
            Spacer(Modifier.height(6.dp))
            Text("Back on ${atTime(state.pausedUntil)}", style = Type.lead, color = p.ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
        } else {
            Spacer(Modifier.height(8.dp))
        }
        Text(
            sentence, style = Type.body, color = p.inkSoft, textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 296.dp),
        )
        if (status == Status.PROBLEM && off.size > 1) {
            Spacer(Modifier.height(8.dp))
            val more = off.size - 1
            Text(
                if (more == 1) "Then 1 more thing to fix." else "Then $more more things to fix.",
                style = Type.caption, color = p.inkSoft,
            )
        }
        val last = state.lastEvent
        if (last != null && (status == Status.PROTECTED || status == Status.PAUSED)) {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.History, contentDescription = null, tint = p.inkSoft, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                val time = atTime(last.time, sayToday = true)
                Text(
                    if (last.rang) "Last rang $time" else "Last message $time, while paused",
                    style = Type.caption, color = p.inkSoft,
                )
            }
        }
    }
}

/**
 * The emblem of Home. Closed and lit when on, dashed when paused, broken and coral when not
 * working, filling up during setup.
 */
@Composable
private fun StatusRing(status: Status, progress: Float) {
    val p = palette
    val breath = if (status == Status.PROTECTED) breath() else null
    Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = 74.dp.toPx()
            val width = 9.dp.toPx()
            when (status) {
                Status.PROTECTED -> {
                    val halo = 98.dp.toPx()
                    drawCircle(p.mint.copy(alpha = 0.05f), halo)
                    drawCircle(p.mint.copy(alpha = 0.06f), 88.dp.toPx())
                    val b = breath?.value ?: 1f
                    drawCircle(p.mint.copy(alpha = 0.14f * (1f - b)), halo * (0.8f + 0.2f * b))
                    drawCircle(p.ring, r, style = Stroke(width))
                }
                Status.PAUSED -> drawCircle(
                    p.blueRing, r,
                    // 14 dashes around the ring.
                    style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(21.dp.toPx(), 12.2.dp.toPx()))),
                )
                Status.PROBLEM -> drawArc(
                    p.coralRing, startAngle = -38f, sweepAngle = 288f, useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r), size = Size(2 * r, 2 * r),
                    style = Stroke(width, cap = StrokeCap.Round),
                )
                Status.SETUP -> {}
            }
        }
        if (status == Status.SETUP) ArcRing(progress, 200.dp, 74.dp, 9.dp, p.ring)

        val lit = status == Status.PROTECTED
        val disc = Modifier.size(108.dp).let {
            when {
                p.dark || status == Status.PROBLEM -> it
                lit -> it.shadow(10.dp, CircleShape, ambientColor = p.mint, spotColor = p.mint)
                else -> it.shadow(6.dp, CircleShape)
            }
        }.let {
            when {
                lit -> it.background(p.disc, CircleShape)
                status == Status.PROBLEM -> it.background(p.coralContainer, CircleShape)
                else -> it.background(p.surface, CircleShape)
            }
        }
        Box(disc, contentAlignment = Alignment.Center) {
            when (status) {
                Status.PROTECTED -> Icon(AppIcons.ShieldCheck, null, Modifier.size(54.dp), tint = p.onDisc)
                Status.PAUSED -> Icon(AppIcons.Pause, null, Modifier.size(56.dp), tint = p.blue)
                Status.PROBLEM -> Icon(AppIcons.Warning, null, Modifier.size(54.dp).offset(y = (-3).dp), tint = p.coral)
                Status.SETUP -> Icon(AppIcons.Key, null, Modifier.size(56.dp), tint = p.mint)
            }
        }
    }
}

/** 0 to 1, over and over: the slow breathing of the halo while Key Alarm is on. */
@Composable
private fun breath(): State<Float> = rememberInfiniteTransition(label = "halo").animateFloat(
    initialValue = 0f, targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(3200, easing = LinearOutSlowInEasing), RepeatMode.Restart),
    label = "breath",
)

/** The one quiet reminder on Home: Key Alarm works, but Setup has steps left. */
@Composable
private fun Nudge(stepsLeft: Int, onClick: () -> Unit) {
    val p = palette
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = p.surface,
        border = BorderStroke(1.dp, p.line),
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArcRing((4 - stepsLeft) / 4f, 36.dp, 14.dp, 4.dp, SolidColor(p.mint))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (stepsLeft == 1) "1 setup step left" else "$stepsLeft setup steps left",
                    style = Type.buttonSmall, color = p.ink,
                )
                Text(
                    if (stepsLeft == 1) "It makes Key Alarm more reliable." else "They make Key Alarm more reliable.",
                    style = Type.caption, color = p.inkSoft,
                )
            }
            Chevron()
        }
    }
}

/** Icon of one of the four required switches. */
private fun switchIcon(check: Health.Check): ImageVector = when (check) {
    Health.Check.BLUETOOTH -> AppIcons.Bluetooth
    Health.Check.LOCATION -> AppIcons.Location
    Health.Check.NOTIFICATIONS_ALLOWED -> AppIcons.BellRing
    else -> AppIcons.Bell
}
