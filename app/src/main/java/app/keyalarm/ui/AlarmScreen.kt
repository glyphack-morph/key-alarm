package app.keyalarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AlarmTop = Color(0xFFFF7E6E)
private val AlarmBottom = Color(0xFFD5433B)

/** Full-screen alarm. Coral for the real thing, the app's mint and blue for a test. */
@Composable
fun AlarmScreen(isTest: Boolean, reason: String, onStop: () -> Unit, onStopAndPause: () -> Unit) {
    val bg = if (isTest) {
        Brush.verticalGradient(listOf(Palette.MintBright, Palette.BlueBright))
    } else {
        Brush.verticalGradient(listOf(AlarmTop, AlarmBottom))
    }
    val accent = if (isTest) Palette.Mint else AlarmBottom

    Box(Modifier.fillMaxSize().background(bg)) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            PulseEmblem(
                AppIcons.Key, accent,
                ringColor = Color.White,
                size = 200.dp,
                periodMs = if (isTest) 2000 else 1200,
            )
            Spacer(Modifier.height(32.dp))
            Text(
                if (isTest) "Test alarm" else "Your keys!",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (isTest) "This is how loud the alarm is." else "Your tracker says they were left behind.",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
            )
            if (reason.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onStop,
                modifier = Modifier.fillMaxWidth().height(72.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = accent),
            ) {
                Text("Got it", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            if (!isTest) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onStopAndPause) {
                    Text("Got it, and pause for 1 hour", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
