package id.neotica.tethys.ui.screen.characters

import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

data class DecorationSpec(
    val id: String,
    val art: String,
    val xFraction: Float
)

val tankDecorations = listOf(
    DecorationSpec("shell", "⢀⣤⣤⡀\n⠘⣿⣿⠃", 0.10f),
    DecorationSpec("rock", "⢀⣀⡀\n⣿⣿⣿", 0.24f),
    DecorationSpec("coral", "⢀⡠⠤⡀\n⢸⣿⡇⢸\n⠈⠉⠉⠁", 0.44f),
    DecorationSpec("urchin", "⢠⣿⣿⡄\n⠘⠿⠿⠃", 0.66f),
    DecorationSpec("starfish", "⢀⡠⡀\n⢰⣿⡆\n⠈⠿⠁", 0.86f)
)

@Composable
fun TankDecoration(
    art: String,
    x: Float,
    y: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    Text(
        text = art,
        color = color,
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        lineHeight = 12.sp,
        modifier = modifier.offset(
            x = with(density) { x.toDp() },
            y = with(density) { y.toDp() }
        )
    )
}
