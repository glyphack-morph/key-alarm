package app.keyalarm.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Every colour of the app, once for light and once for dark mode. Mint means on, blue means
 * paused, coral is kept for things that are really wrong. The alarm screen has its own colours.
 */
class Palette(
    val dark: Boolean,
    /** Page background. */
    val bg: Color,
    /** Cards, sheets, the white button. */
    val surface: Color,
    /** Tiles in sheets, notes, switched-off tracks. */
    val sunken: Color,
    /** Hairlines and card borders. */
    val line: Color,
    /** Shapes that have to be seen: empty circles, chevrons. Never text. */
    val lineStrong: Color,
    val ink: Color,
    val inkSoft: Color,
    val mint: Color,
    val onMint: Color,
    val mintContainer: Color,
    val onMintContainer: Color,
    val mintWash: Color,
    val blue: Color,
    val blueContainer: Color,
    val onBlueContainer: Color,
    val blueWash: Color,
    val blueRing: Color,
    val coral: Color,
    val onCoral: Color,
    val coralContainer: Color,
    val coralWash: Color,
    val coralRing: Color,
    private val discFrom: Color,
    private val discTo: Color,
    /** Icon on the lit disc. */
    val onDisc: Color,
    val scrim: Color,
) {
    /** The ring around the status: mint into light blue, the same in both modes. */
    val ring: Brush get() = Brush.linearGradient(listOf(Color(0xFF34C6A0), Color(0xFF5AAFEA)))

    /** The lit disc inside the ring and behind "done" ticks. */
    val disc: Brush get() = Brush.verticalGradient(listOf(discFrom, discTo))
}

private val Light = Palette(
    dark = false,
    bg = Color(0xFFF3F9F7),
    surface = Color(0xFFFFFFFF),
    sunken = Color(0xFFE8F2EF),
    line = Color(0xFFD5E6E1),
    lineStrong = Color(0xFF6B9188),
    ink = Color(0xFF10302A),
    inkSoft = Color(0xFF4A6660),
    mint = Color(0xFF0B7461),
    onMint = Color(0xFFFFFFFF),
    mintContainer = Color(0xFFCFF1E6),
    onMintContainer = Color(0xFF0A5547),
    mintWash = Color(0xFFDDF5EC),
    blue = Color(0xFF2567A4),
    blueContainer = Color(0xFFD6E9FA),
    onBlueContainer = Color(0xFF153E63),
    blueWash = Color(0xFFE3F0FB),
    blueRing = Color(0xFFA9CDEE),
    coral = Color(0xFFBE352B),
    onCoral = Color(0xFFFFFFFF),
    coralContainer = Color(0xFFFFDAD4),
    coralWash = Color(0xFFFFEDE9),
    coralRing = Color(0xFFE8776B),
    discFrom = Color(0xFF17987E),
    discTo = Color(0xFF0B7461),
    onDisc = Color(0xFFFFFFFF),
    scrim = Color(0xFF10302A).copy(alpha = 0.46f),
)

private val Dark = Palette(
    dark = true,
    bg = Color(0xFF0D1614),
    surface = Color(0xFF15211E),
    sunken = Color(0xFF1B2A27),
    line = Color(0xFF283A36),
    lineStrong = Color(0xFF5C7972),
    ink = Color(0xFFE4F1ED),
    inkSoft = Color(0xFFA0B8B2),
    mint = Color(0xFF63D8B6),
    onMint = Color(0xFF04372D),
    mintContainer = Color(0xFF164136),
    onMintContainer = Color(0xFFA9EDD7),
    mintWash = Color(0xFF12332B),
    blue = Color(0xFF8EC5F3),
    blueContainer = Color(0xFF1A3A56),
    onBlueContainer = Color(0xFFCFE6FA),
    blueWash = Color(0xFF142B3E),
    blueRing = Color(0xFF2F5C84),
    coral = Color(0xFFFF8E81),
    onCoral = Color(0xFF4A0D08),
    coralContainer = Color(0xFF5A1F1A),
    coralWash = Color(0xFF33191A),
    coralRing = Color(0xFFC4574C),
    discFrom = Color(0xFF7BE3C4),
    discTo = Color(0xFF55CDAA),
    onDisc = Color(0xFF04372D),
    scrim = Color.Black.copy(alpha = 0.60f),
)

private val LocalPalette = staticCompositionLocalOf { Light }

/** The colours of the mode the phone is in. */
val palette: Palette
    @Composable @ReadOnlyComposable get() = LocalPalette.current

/** The type scale. System font, sizes follow the phone's font size setting. */
object Type {
    private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Double = 0.0) =
        TextStyle(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = tracking.sp)

    /** "Stop" on the alarm. */
    val stop = style(52, 56, FontWeight.Bold, -1.0)
    val display = style(44, 48, FontWeight.Bold, -0.8)
    val h1 = style(30, 36, FontWeight.SemiBold, -0.4)
    val title = style(28, 34, FontWeight.SemiBold, -0.3)
    val h2 = style(22, 28, FontWeight.SemiBold, -0.2)
    val h3 = style(20, 26, FontWeight.SemiBold, -0.2)
    val subtitle = style(18, 24, FontWeight.SemiBold)
    val lead = style(17, 24, FontWeight.Medium)
    val row = style(16, 22, FontWeight.Medium)
    val rowStrong = style(16, 22, FontWeight.SemiBold)
    val button = style(16, 20, FontWeight.SemiBold)
    val buttonSmall = style(15, 20, FontWeight.SemiBold)
    val body = style(15, 22)
    val bodySmall = style(14, 20)
    val caption = style(13, 18)
    val label = style(13, 18, FontWeight.SemiBold, 0.2)
    val pill = style(12, 16, FontWeight.SemiBold)
}

@Composable
fun KeyAlarmTheme(content: @Composable () -> Unit) {
    val p = if (isSystemInDarkTheme()) Dark else Light
    // Material's own parts (switch, sheet, dialog, ripples) take their colours from here.
    val scheme = (if (p.dark) darkColorScheme() else lightColorScheme()).copy(
        primary = p.mint,
        onPrimary = p.onMint,
        primaryContainer = p.mintContainer,
        onPrimaryContainer = p.onMintContainer,
        secondary = p.blue,
        secondaryContainer = p.blueContainer,
        onSecondaryContainer = p.onBlueContainer,
        background = p.bg,
        onBackground = p.ink,
        surface = p.surface,
        onSurface = p.ink,
        surfaceVariant = p.sunken,
        onSurfaceVariant = p.inkSoft,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = p.surface,
        surfaceContainerLow = p.surface,
        surfaceContainer = p.surface,
        surfaceContainerHigh = p.surface,
        surfaceContainerHighest = p.sunken,
        outline = p.lineStrong,
        outlineVariant = p.line,
        error = p.coral,
        onError = p.onCoral,
        errorContainer = p.coralContainer,
        scrim = p.scrim,
    )
    val typography = Typography(
        headlineSmall = Type.h3,
        titleLarge = Type.h2,
        bodyLarge = Type.body,
        bodyMedium = Type.body,
        labelLarge = Type.buttonSmall,
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
