@file:OptIn(ExperimentalMaterial3Api::class)

package app.keyalarm.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Space between the screen edge and the content. */
val Margin = 20.dp
val CardShape = RoundedCornerShape(20.dp)

// ---- pages ----

/**
 * A full-screen column that scrolls when it has to (small phones, large fonts). When the
 * content is shorter than the screen, a `Spacer(Modifier.weight(1f))` pushes what follows
 * to the bottom.
 */
@Composable
fun ScreenColumn(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .systemBarsPadding()
                .padding(horizontal = Margin),
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }
}

/** The top row of every screen: one icon button, 6 dp from the screen edge. */
@Composable
fun TopIcon(icon: ImageVector, label: String, tint: Color, end: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(56.dp).offset(x = if (end) 14.dp else (-14).dp),
        contentAlignment = if (end) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        IconButton(onClick = onClick) { Icon(icon, contentDescription = label, tint = tint) }
    }
}

/** A page behind Home: back arrow, big title, content. */
@Composable
fun Page(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ScreenColumn {
        TopIcon(AppIcons.Back, "Back", palette.ink, onClick = onBack)
        Text(title, style = Type.title, color = palette.ink)
        content()
        Spacer(Modifier.height(24.dp))
    }
}

// ---- cards and rows ----

@Composable
fun Card(
    modifier: Modifier = Modifier,
    color: Color = palette.surface,
    border: Color = palette.line,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier.fillMaxWidth(), shape = CardShape, color = color, border = BorderStroke(1.dp, border)) {
        Column(content = content)
    }
}

@Composable
fun Hairline() {
    HorizontalDivider(color = palette.line)
}

@Composable
fun Chevron(modifier: Modifier = Modifier) {
    Icon(AppIcons.Chevron, contentDescription = null, tint = palette.lineStrong, modifier = modifier)
}

/** Small heading above a group of cards. */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = Type.label, color = palette.inkSoft, modifier = modifier.padding(start = 4.dp, bottom = 8.dp))
}

/** Quiet aside on a sunken background. */
@Composable
fun Note(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = Type.caption,
        color = palette.inkSoft,
        modifier = modifier
            .fillMaxWidth()
            .background(palette.sunken, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    )
}

/** A two-line summary with a 48 dp mark in front: the head of Setup and of Tracker message. */
@Composable
fun Summary(title: String, text: String, modifier: Modifier = Modifier, mark: @Composable () -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        mark()
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = Type.subtitle, color = palette.ink)
            Text(text, style = Type.bodySmall, color = palette.inkSoft)
        }
    }
}

/** The mark of something finished: a lit disc with a tick. */
@Composable
fun DoneDisc() {
    Box(Modifier.size(48.dp).background(palette.disc, CircleShape), contentAlignment = Alignment.Center) {
        Icon(AppIcons.Done, contentDescription = null, tint = palette.onDisc, modifier = Modifier.size(24.dp))
    }
}

/** A ring that fills clockwise from the top: how far along something is. */
@Composable
fun ArcRing(progress: Float, box: Dp, radius: Dp, stroke: Dp, brush: Brush, modifier: Modifier = Modifier) {
    val track = palette.line
    Canvas(modifier.size(box)) {
        val r = radius.toPx()
        val topLeft = Offset(center.x - r, center.y - r)
        drawCircle(track, r, style = Stroke(stroke.toPx()))
        if (progress > 0f) {
            drawArc(
                brush, startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                topLeft = topLeft, size = Size(2 * r, 2 * r),
                style = Stroke(stroke.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

/** A numbered line of an explanation. [joined] draws a thin line down to the next number. */
@Composable
fun NumberedLine(number: Int, title: String, text: String, joined: Boolean = false, gap: Dp = 20.dp) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(28.dp).background(palette.mintContainer, CircleShape), contentAlignment = Alignment.Center) {
                Text("$number", style = Type.label, color = palette.onMintContainer)
            }
            if (joined) Box(Modifier.width(2.dp).fillMaxHeight().background(palette.line))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.padding(top = 3.dp, bottom = gap)) {
            Text(title, style = Type.row, color = palette.ink)
            Text(text, style = Type.bodySmall, color = palette.inkSoft)
        }
    }
}

/** Small rounded label. Mint for a remark about a message, blue for the name of an app. */
@Composable
fun Pill(text: String, icon: ImageVector? = null, modifier: Modifier = Modifier, blue: Boolean = false) {
    val p = palette
    val content = if (blue) p.onBlueContainer else p.onMintContainer
    Row(
        modifier
            .background(if (blue) p.blueContainer else p.mintContainer, CircleShape)
            .padding(start = if (icon != null) 8.dp else 10.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = Type.pill, color = content)
    }
}

// ---- buttons ----

/** Solid mint is kept for actions that turn Key Alarm on. Pause is white on purpose. */
enum class Tone { SOLID, TONAL, DANGER, WHITE }

@Composable
private fun Tone.container(): Color = when (this) {
    Tone.SOLID -> palette.mint
    Tone.TONAL -> palette.mintContainer
    Tone.DANGER -> palette.coral
    Tone.WHITE -> palette.surface
}

@Composable
private fun Tone.content(): Color = when (this) {
    Tone.SOLID -> palette.onMint
    Tone.TONAL -> palette.onMintContainer
    Tone.DANGER -> palette.onCoral
    Tone.WHITE -> palette.ink
}

/** A soft shadow in the button's own colour. Light mode only: on dark it would be mud. */
@Composable
private fun Modifier.glow(tone: Tone): Modifier {
    if (palette.dark || tone == Tone.TONAL) return this
    val color = if (tone == Tone.WHITE) palette.ink else tone.container()
    return shadow(if (tone == Tone.WHITE) 6.dp else 10.dp, CircleShape, clip = false, ambientColor = color, spotColor = color)
}

/** The one main button of a screen, 56 dp high and as wide as the screen allows. */
@Composable
fun BigButton(label: String, tone: Tone, icon: ImageVector? = null, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).glow(tone),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = tone.container(), contentColor = tone.content()),
        border = if (tone == Tone.WHITE) BorderStroke(1.dp, palette.line) else null,
        elevation = null,
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
    ) {
        if (icon != null) {
            Icon(
                icon, contentDescription = null, modifier = Modifier.size(24.dp),
                tint = if (tone == Tone.WHITE) palette.mint else tone.content(),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = Type.button, textAlign = TextAlign.Center)
    }
}

/** A button inside a card. */
@Composable
fun SmallButton(label: String, tone: Tone, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 44.dp).glow(tone),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = tone.container(), contentColor = tone.content()),
        elevation = null,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Text(label, style = Type.buttonSmall, textAlign = TextAlign.Center)
    }
}

/** A button that is only text. */
@Composable
fun QuietButton(label: String, modifier: Modifier = Modifier, color: Color = palette.mint, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = color),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        Text(label, style = Type.buttonSmall, textAlign = TextAlign.Center)
    }
}

// ---- bottom sheets ----

/**
 * The frame of every bottom sheet. Sheets hold choices; [content] gets a `close` function
 * that slides the sheet away.
 */
@Composable
fun SheetFrame(onDismiss: () -> Unit, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.surface,
        scrimColor = palette.scrim,
        dragHandle = null,
    ) {
        content { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } }
    }
}

/** What is inside a sheet: handle, title, one line of explanation, then the choices. */
@Composable
fun SheetBody(title: String, text: String?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp)) {
        Box(
            Modifier
                .padding(top = 12.dp, bottom = 18.dp)
                .align(Alignment.CenterHorizontally)
                .size(32.dp, 4.dp)
                .background(palette.lineStrong.copy(alpha = 0.5f), CircleShape)
        )
        Text(title, style = Type.h2, color = palette.ink, modifier = Modifier.padding(horizontal = 24.dp))
        if (text != null) {
            Text(
                text, style = Type.body, color = palette.inkSoft,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp),
            )
        }
        Column(Modifier.padding(start = Margin, end = Margin, top = 18.dp), content = content)
    }
}

/** One choice in a sheet. */
@Composable
fun Tile(title: String, text: String? = null, icon: ImageVector? = null, value: String? = null, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        shape = RoundedCornerShape(18.dp),
        color = palette.sunken,
    ) {
        Row(
            Modifier.heightIn(min = 64.dp).padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = palette.mint)
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = Type.lead, color = palette.ink)
                if (text != null) Text(text, style = Type.caption, color = palette.inkSoft)
            }
            if (value != null) {
                Spacer(Modifier.width(12.dp))
                Text(value, style = Type.bodySmall, color = palette.inkSoft)
            }
        }
    }
}

// ---- times ----

fun clock(t: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(t))

/** "today", "yesterday", "tomorrow", or null for any other day. */
private fun nearDay(t: Long): String? {
    val day = Calendar.getInstance().apply { timeInMillis = t }
    fun isToday(shift: Int): Boolean {
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, shift) }
        return c.get(Calendar.YEAR) == day.get(Calendar.YEAR) && c.get(Calendar.DAY_OF_YEAR) == day.get(Calendar.DAY_OF_YEAR)
    }
    return when {
        isToday(0) -> "today"
        isToday(-1) -> "yesterday"
        isToday(1) -> "tomorrow"
        else -> null
    }
}

private fun date(t: Long): String = SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(t))

/** For a sentence: "at 14:32", "yesterday at 09:10", "on 3 Dec at 14:32". */
fun atTime(t: Long, sayToday: Boolean = false): String {
    val day = nearDay(t)
    val prefix = when {
        day == "today" && !sayToday -> ""
        day != null -> "$day "
        else -> "on ${date(t)} "
    }
    return prefix + "at " + clock(t)
}

/** For the corner of a card: "Today 14:32", "Yesterday 09:10", "3 Dec 14:32". */
fun stampTime(t: Long): String =
    (nearDay(t)?.replaceFirstChar { it.uppercase() } ?: date(t)) + " " + clock(t)

/** For "until ...": "15:40", "tomorrow 02:30". */
fun untilTime(t: Long): String = when (val day = nearDay(t)) {
    "today" -> clock(t)
    else -> "${day ?: date(t)} ${clock(t)}"
}
