package id.neotica.tethys.ui.screen.characters

import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

@Composable
fun ThoughtBubble(
    x: Float,
    y: Float,
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    Text(
        text = text,
        color = color.copy(alpha = 0.9f),
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        modifier = modifier.offset(
            x = with(density) { x.toDp() },
            y = with(density) { y.toDp() }
        )
    )
}
