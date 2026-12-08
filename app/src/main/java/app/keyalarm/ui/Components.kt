package app.keyalarm.ui

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

/** Big page title with an optional overflow menu on the right. */
@Composable
fun ScreenHeader(title: String, subtitle: String? = null, menu: List<MenuItem> = emptyList()) {
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 20.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Palette.Ink)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
            }
        }
        if (menu.isNotEmpty()) OverflowMenu(menu)
    }
}

class MenuItem(val label: String, val icon: ImageVector, val onClick: () -> Unit)

@Composable
fun OverflowMenu(items: List<MenuItem>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(AppIcons.More, contentDescription = "More options", tint = Palette.Ink)
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = Color.White,
            shape = MaterialTheme.shapes.medium,
        ) {
            for (item in items) {
                DropdownMenuItem(
                    text = { Text(item.label) },
                    leadingIcon = { Icon(item.icon, contentDescription = null, tint = Palette.Mint) },
                    onClick = {
                        open = false
                        item.onClick()
                    },
                )
            }
        }
    }
}

/** White rounded card with a hairline border: the basic building block of every page. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    color: Color = Palette.Card,
    border: Color? = Palette.Line,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    Surface(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = color,
        border = border?.let { BorderStroke(1.dp, it) },
    ) {
        Column(content = content)
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, background: Color, size: Dp = 40.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.32f)).background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.55f))
    }
}

/** One line in a settings-style list: icon, title, subtitle and something on the right. */
@Composable
fun ListRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color = Palette.Mint,
    badge: Color = Palette.MintPale,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, tint, badge)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Palette.InkSoft)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
fun RowDivider() {
    HorizontalDivider(Modifier.padding(start = 70.dp, end = 16.dp), color = Palette.Line)
}

@Composable
fun Chevron() {
    Icon(AppIcons.Chevron, contentDescription = null, tint = Palette.InkSoft)
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        style = SectionLabel,
        color = Palette.Mint,
        modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 24.dp, bottom = 10.dp),
    )
}

@Composable
fun StatusChip(text: String, color: Color, background: Color, icon: ImageVector? = null) {
    Row(
        Modifier.clip(CircleShape).background(background).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

/** Round emblem with an icon, optionally with a slow "breathing" ring behind it. */
@Composable
fun PulseEmblem(
    icon: ImageVector,
    iconTint: Color,
    ringColor: Color,
    circleColor: Color = Color.White,
    size: Dp = 128.dp,
    pulse: Boolean = true,
    periodMs: Int = 2400,
) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        if (pulse) {
            val t = rememberInfiniteTransition(label = "pulse")
            val p by t.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearOutSlowInEasing), RepeatMode.Restart),
                label = "p",
            )
            Box(
                Modifier
                    .size(size)
                    .graphicsLayer {
                        val s = 0.78f + 0.32f * p
                        scaleX = s
                        scaleY = s
                        alpha = 0.6f * (1f - p)
                    }
                    .background(ringColor, CircleShape)
            )
        }
        Box(
            Modifier.size(size * 0.78f).background(circleColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(size * 0.38f))
        }
    }
}

val PagePadding = PaddingValues(bottom = 28.dp)

/** "Today 14:32", "Yesterday 09:10" or "3 Dec 2026, 14:32". */
fun friendlyTime(t: Long): String {
    val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(t))
    val then = Calendar.getInstance().apply { timeInMillis = t }
    val now = Calendar.getInstance()
    fun sameDay(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    if (sameDay(then, now)) return "Today $time"
    now.add(Calendar.DAY_OF_YEAR, -1)
    if (sameDay(then, now)) return "Yesterday $time"
    return DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(t)) + ", " + time
}

/** "18:30" today, otherwise "tomorrow 02:30" or a date. */
fun untilTime(t: Long): String {
    val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(t))
    val then = Calendar.getInstance().apply { timeInMillis = t }
    val now = Calendar.getInstance()
    if (then.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) &&
        then.get(Calendar.YEAR) == now.get(Calendar.YEAR)
    ) return time
    now.add(Calendar.DAY_OF_YEAR, 1)
    if (then.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) &&
        then.get(Calendar.YEAR) == now.get(Calendar.YEAR)
    ) return "tomorrow $time"
    return DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(t)) + ", " + time
}
