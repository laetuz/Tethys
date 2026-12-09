package id.neotica.tethys.ui.screen.characters

import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

private const val TOP_PATTERN = "⠒⠲⠂⠦⠒⠂⠤⠢⠂⠖⠒⠂⠦⠢⠤⠂⠒⠲"
private const val BOTTOM_PATTERN = "⠉⠡⠈⠢⠉⠄⠘⠡⠉⠂⠐⠢⠉⠄⠘⠡⠈⠢"

@Composable
fun DirtSurface(
    x: Float,
    y: Float,
    widthPx: Float,
    heightPx: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val rows = 2
    val lineHeightPx = heightPx / rows
    val fontSizePx = lineHeightPx / 1.15f
    val fontSize = with(density) { fontSizePx.toSp() }
    val lineHeight = with(density) { lineHeightPx.toSp() }
    val charWidthPx = (fontSizePx * 0.62f).coerceAtLeast(1f)
    val chars = ((widthPx / charWidthPx).toInt() + 4).coerceAtLeast(1)

    val top = buildString {
        while (length < chars) append(TOP_PATTERN)
    }.take(chars)
    val bottom = buildString {
        while (length < chars) append(BOTTOM_PATTERN)
    }.take(chars)

    Text(
        text = "$top\n$bottom",
        color = color,
        fontSize = fontSize,
        maxLines = rows,
        softWrap = false,
        style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = fontSize,
            lineHeight = lineHeight
        ),
        modifier = modifier
            .offset(
                x = with(density) { x.toDp() },
                y = with(density) { y.toDp() }
            )
            .clipToBounds()
    )
}
