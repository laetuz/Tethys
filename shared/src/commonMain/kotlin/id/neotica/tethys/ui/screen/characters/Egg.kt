package id.neotica.tethys.ui.screen.characters

import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import id.neotica.tethys.feature.tethys.EggPhase

private val EGG_INTACT = """
⠑⢄⠀⠀⠀⠀⠀⠀⠀⡠⠊
⠀⠀⡏⠉⠉⡏⠉⠉⢹⠀⠀
⠀⠀⡇⠀⠀⡇⠀⠀⢸⠀⠀
⠀⠀⣇⣀⣀⣇⣀⣀⣸⠀⠀
⡠⠊⠀⠀⠀⠀⠀⠀⠀⠑⢄
""".trimIndent()

private val EGG_CRACK_1 = """
⠑⢄⠀⠀⠀⠀⠀⠀⠀⡠⠊
⠀⠀⡏⠉⠉⡏⢕⠉⢹⠀⠀
⠀⠀⡇⠀⠀⡇⢕⠀⢸⠀⠀
⠀⠀⣇⣀⣀⣇⢱⣀⣸⠀⠀
⡠⠊⠀⠀⠀⠀⠀⠀⠀⠑⢄
""".trimIndent()

private val EGG_CRACK_2 = """
⠑⢄⠀⠀⠀⠀⠀⠀⠀⡠⠊
⠀⠀⡏⢉⠉⡏⢕⠉⢹⠀⠀
⠀⠀⡇⢔⠁⡏⢕⠀⢸⠀⠀
⠀⠀⣇⣀⣁⣇⢱⣀⣸⠀⠀
⡠⠊⠀⠀⠀⠀⠀⠀⠀⠑⢄
""".trimIndent()

fun eggArt(phase: EggPhase, frame: Int): String = when (phase) {
    EggPhase.INTACT -> EGG_INTACT
    EggPhase.CRACKING -> if (frame % 2 == 0) EGG_CRACK_1 else EGG_CRACK_2
    EggPhase.HATCHED -> EGG_INTACT
}

fun eggMeasureArts(): List<String> = listOf(EGG_INTACT, EGG_CRACK_1, EGG_CRACK_2)

@Composable
fun Egg(
    x: Float,
    y: Float,
    art: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    Text(
        text = art,
        color = color,
        fontFamily = FontFamily.Monospace,
        fontSize = fontSize,
        style = TextStyle(lineHeight = fontSize),
        modifier = modifier.offset(
            x = with(density) { x.toDp() },
            y = with(density) { y.toDp() }
        )
    )
}
