package app.keyalarm.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The app palette: mint green and light blue, with coral kept for real danger only. */
object Palette {
    val Mint = Color(0xFF13806B)
    val MintDeep = Color(0xFF0B5A4B)
    val MintBright = Color(0xFF3CC9A3)
    val MintSoft = Color(0xFFBDF2E0)
    val MintPale = Color(0xFFE4F7F0)

    val Blue = Color(0xFF2B6FAE)
    val BlueBright = Color(0xFF5AAFEA)
    val BlueSoft = Color(0xFFC9E5FB)
    val BluePale = Color(0xFFE7F2FC)

    val Background = Color(0xFFF3FAF8)
    val Card = Color.White
    val Line = Color(0xFFDCEBE6)
    val Ink = Color(0xFF15302B)
    val InkSoft = Color(0xFF56706B)

    val Coral = Color(0xFFD9534A)
    val CoralSoft = Color(0xFFFFE0DB)
    val CoralPale = Color(0xFFFFF1EE)
    val Amber = Color(0xFFB7791F)
    val AmberPale = Color(0xFFFFF4E0)
}

private val colors = lightColorScheme(
    primary = Palette.Mint,
    onPrimary = Color.White,
    primaryContainer = Palette.MintSoft,
    onPrimaryContainer = Palette.MintDeep,
    secondary = Palette.Blue,
    onSecondary = Color.White,
    secondaryContainer = Palette.BlueSoft,
    onSecondaryContainer = Color(0xFF0D2F4F),
    tertiary = Palette.BlueBright,
    background = Palette.Background,
    onBackground = Palette.Ink,
    surface = Palette.Card,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.MintPale,
    onSurfaceVariant = Palette.InkSoft,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Palette.MintPale,
    outline = Color(0xFF9CB8B1),
    outlineVariant = Palette.Line,
    error = Palette.Coral,
    onError = Color.White,
    errorContainer = Palette.CoralSoft,
    onErrorContainer = Color(0xFF5C1510),
)

private val base = Typography()

private val typography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge,
    bodyMedium = base.bodyMedium.copy(lineHeight = 20.sp),
    bodySmall = base.bodySmall,
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    labelSmall = base.labelSmall,
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Small all-caps section label. */
val SectionLabel = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)

val HeroGradient = Brush.linearGradient(listOf(Color(0xFFC4F4E3), Color(0xFFCDE7FD)))
val PausedGradient = Brush.linearGradient(listOf(Color(0xFFDCEBFA), Color(0xFFEEF3F6)))
val ProblemGradient = Brush.linearGradient(listOf(Color(0xFFFFE1DB), Color(0xFFFFF0E3)))
val SetupGradient = Brush.linearGradient(listOf(Color(0xFFD7F5EA), Color(0xFFE6F1FC)))

@Composable
fun KeyAlarmTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, shapes = shapes, content = content)
}
