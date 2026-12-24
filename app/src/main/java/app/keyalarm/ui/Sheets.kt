package app.keyalarm.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The bottom sheets. Each is a title, one line of explanation and a few choices. */
enum class Sheet { PAUSE, TEST, HOW }

@Composable
fun PauseSheet(onPick: (minutes: Int) -> Unit) {
    val now = System.currentTimeMillis()
    SheetBody("Pause for how long?", "Key Alarm stays quiet while it is paused.") {
        for ((label, minutes) in listOf("1 hour" to 60, "8 hours" to 480)) {
            Tile(label, value = "until ${untilTime(now + minutes * 60_000L)}") { onPick(minutes) }
        }
        Tile("Until I turn it back on") { onPick(0) }
    }
}

/** Both tests behind one more tap, so a loud alarm never starts from a stray touch. */
@Composable
fun TestSheet(onRing: () -> Unit, onLockScreen: () -> Unit) {
    SheetBody("Test the alarm", "It is loud. It stops when you tap Stop, or by itself after 15 seconds.") {
        Tile("Ring now", "Hear how loud it is.", AppIcons.Volume, onClick = onRing)
        Tile(
            "Lock screen test", "Tap, then lock your phone. It rings after 5 seconds, like the real thing.",
            AppIcons.Play, onClick = onLockScreen,
        )
    }
}

@Composable
fun HowSheet() {
    SheetBody("How it works", null) {
        NumberedLine(
            1, "Your tracker app notices",
            "Chipolo or Find Hub sends a message when your keys are left behind. It is easy to miss.",
        )
        NumberedLine(2, "Key Alarm makes it loud", "It sees that message and rings like an alarm clock, even on silent.")
        NumberedLine(
            3, "Quiet the rest of the time",
            "No permanent notification. Leaving your keys on purpose? Pause it first.", gap = 0.dp,
        )
        Spacer(Modifier.height(18.dp))
        Note(
            "Key Alarm can't see the tracker itself. It relies on Chipolo or Find Hub sending that message.",
            Modifier.padding(bottom = 6.dp),
        )
    }
}
