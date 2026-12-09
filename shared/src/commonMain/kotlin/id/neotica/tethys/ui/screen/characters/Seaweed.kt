package id.neotica.tethys.ui.screen.characters

import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sin

@Composable
fun Seaweed(
    x: Float,
    bottomY: Float,
    height: Float,
    variant: Int,
    phase: Float,
    frameCount: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val sway = sin(frameCount * 0.04f + phase) * 3f
    val rows = (height / 18f).toInt().coerceIn(2, 6)
    val glyph = when (variant % 3) {
        0 -> "|"
        1 -> "}"
        else -> "{"
    }
    val art = buildString {
        repeat(rows) { appendLine(glyph) }
    }.trimEnd()

    val lineHeightPx = with(density) { 14.dp.toPx() }
    val totalHeightPx = lineHeightPx * rows

    Text(
        text = art,
        color = color.copy(alpha = 0.7f),
        fontFamily = FontFamily.Monospace,
        fontSize = 14.sp,
        lineHeight = 14.sp,
        modifier = modifier.offset(
            x = with(density) { (x + sway).toDp() },
            y = with(density) { (bottomY - totalHeightPx).toDp() }
        )
    )
}
