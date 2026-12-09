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
fun Bubble(
    x: Float,
    y: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    Text(
        text = "°",
        color = color,
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        modifier = modifier.offset(
            x = with(density) { x.toDp() },
            y = with(density) { y.toDp() }
        )
    )
}
