package app.keyalarm.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/** Home, and the three pages behind it. There are no tabs: every visit starts on Home. */
enum class Screen { HOME, SETUP, MESSAGE, SETTINGS }

@Composable
fun KeyAlarmApp(state: AppState, actions: AppActions) {
    // The pages opened on top of Home, in order. Back closes the last one.
    var stack by rememberSaveable { mutableStateOf(listOf(Screen.HOME)) }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    val open: (Screen) -> Unit = { stack = stack + it }
    val back: () -> Unit = { if (stack.size > 1) stack = stack.dropLast(1) }
    val show: (Sheet) -> Unit = { sheet = it }

    BackHandler(enabled = stack.size > 1, onBack = back)

    val shift = with(LocalDensity.current) { 24.dp.roundToPx() }
    AnimatedContent(
        targetState = stack,
        modifier = Modifier.fillMaxSize().background(palette.bg),
        transitionSpec = {
            // A new page comes in from the right, going back from the left.
            val from = if (targetState.size > initialState.size) shift else -shift
            val slide = tween<IntOffset>(220, easing = FastOutSlowInEasing)
            (fadeIn(tween(180)) + slideInHorizontally(slide) { from }) togetherWith
                (fadeOut(tween(180)) + slideOutHorizontally(slide) { -from })
        },
        label = "page",
    ) { pages ->
        Box(Modifier.fillMaxSize()) {
            when (pages.last()) {
                Screen.HOME -> HomeScreen(state, actions, open, show)
                Screen.SETUP -> SetupScreen(state, actions, back, open)
                Screen.MESSAGE -> MessageScreen(state, actions, back)
                Screen.SETTINGS -> SettingsScreen(state, actions, back, open, show)
            }
        }
    }

    sheet?.let { which ->
        SheetFrame(onDismiss = { sheet = null }) { close ->
            when (which) {
                Sheet.PAUSE -> PauseSheet { minutes ->
                    actions.pause(minutes)
                    close()
                }
                Sheet.TEST -> TestSheet(
                    onRing = {
                        actions.testAlarm()
                        close()
                    },
                    onLockScreen = {
                        actions.testChain()
                        close()
                    },
                )
                Sheet.HOW -> HowSheet()
            }
        }
    }
}
