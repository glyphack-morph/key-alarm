package app.keyalarm.ui

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * The full-screen alarm, the only loud screen. One word to read and one slab to hit: "Stop"
 * fills almost a third of the screen, where the thumb rests. Deep coral for the real thing,
 * the app's mint and blue for a test. The same in light and dark mode.
 */
@Composable
fun AlarmScreen(isTest: Boolean, reason: String, onStop: () -> Unit, onStopAndPause: () -> Unit) {
    val top = if (isTest) Color(0xFF0B6654) else Color(0xFFC2362D)
    val bottom = if (isTest) Color(0xFF1B5E90) else Color(0xFFA1241D)
    // "Stop" and the key take the darkest colour of the screen they are on.
    val ink = if (isTest) top else bottom
    val white = Color.White

    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, bottom)))) {
        val slab = (maxHeight * 0.3f).coerceIn(160.dp, 280.dp)
        Column(Modifier.fillMaxSize().systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            // What is going on. This part gives way (and scrolls) when fonts are huge; Stop never moves.
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(10.dp))
                Emblem(ink, scale = if (this@BoxWithConstraints.maxHeight < 700.dp) 0.7f else 1f, periodMs = if (isTest) 2000 else 1200)
                Spacer(Modifier.height(8.dp))
                Text(if (isTest) "Only a test" else "Your keys!", style = Type.display, color = white, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (isTest) "This is how loud it rings when your keys are left behind." else "They were left behind.",
                    style = Type.h3.copy(fontWeight = FontWeight.Medium), color = white, textAlign = TextAlign.Center,
                )
                if (reason.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        reason, style = Type.bodySmall, color = white, textAlign = TextAlign.Center,
                        maxLines = 3, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 304.dp)
                            .background(Color.Black.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            if (!isTest) {
                // Thin and well above Stop: found by someone who looks for it, not hit by someone who does not.
                OutlinedButton(
                    onClick = onStopAndPause,
                    modifier = Modifier.padding(horizontal = 40.dp).fillMaxWidth().heightIn(min = 52.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, white.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = white),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text("Stop and pause for 1 hour", style = Type.button, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(28.dp))
            }
            Surface(
                onClick = onStop,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .height(slab)
                    .shadow(16.dp, RoundedCornerShape(44.dp)),
                shape = RoundedCornerShape(44.dp),
                color = white,
            ) {
                Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Stop", style = Type.stop, color = ink)
                    if (isTest) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Stops by itself after 15 seconds",
                            style = Type.body.copy(fontWeight = FontWeight.Medium), color = Color(0xFF3E6860),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/** A white disc with the key, and two rings that keep growing out of it. */
@Composable
private fun Emblem(ink: Color, scale: Float, periodMs: Int) {
    val beat by rememberInfiniteTransition(label = "alarm").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearOutSlowInEasing), RepeatMode.Restart),
        label = "beat",
    )
    Box(Modifier.size(168.dp * scale), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            // The second ring runs half a period behind the first.
            for (shift in listOf(0f, 0.5f)) {
                val grown = (beat + shift) % 1f
                drawCircle(Color.White.copy(alpha = 0.30f * (1f - grown)), (46f + 36f * grown).dp.toPx() * scale)
            }
        }
        Box(Modifier.size(92.dp * scale).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
            Icon(AppIcons.Key, contentDescription = null, tint = ink, modifier = Modifier.size(52.dp * scale))
        }
    }
}
