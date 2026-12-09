package id.neotica.tethys.ui.theme

import androidx.compose.ui.graphics.Color

data class AquariumColors(
    val shark: Color,
    val fish: Color,
    val food: Color,
    val bubble: Color,
    val plant: Color
)

val aquariumThemes = listOf(
    AquariumColors(
        shark = Color(0xFF00FF41),
        fish = Color(0xFF00FF41),
        food = Color(0xFFB6FF7A),
        bubble = Color(0xFF00A32A),
        plant = Color(0xFF00C853)
    ),
    AquariumColors(
        shark = Color(0xFF00E5FF),
        fish = Color(0xFF80DEEA),
        food = Color(0xFFB2EBF2),
        bubble = Color(0xFF00838F),
        plant = Color(0xFF26C6DA)
    ),
    AquariumColors(
        shark = Color(0xFFFFB300),
        fish = Color(0xFFFFD54F),
        food = Color(0xFFFFE082),
        bubble = Color(0xFF8D6E63),
        plant = Color(0xFFFFA000)
    )
)

fun aquariumColors(index: Int): AquariumColors = aquariumThemes[index % aquariumThemes.size]
