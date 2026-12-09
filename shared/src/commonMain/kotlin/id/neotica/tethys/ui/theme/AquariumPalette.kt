package id.neotica.tethys.ui.theme

import androidx.compose.ui.graphics.Color
import id.neotica.tethys.feature.tethys.FishSpecies

data class AquariumColors(
    val shark: Color,
    val minnow: Color,
    val tuna: Color,
    val puffer: Color,
    val angler: Color,
    val food: Color,
    val bubble: Color,
    val plant: Color,
    val ground: Color
) {
    fun fishColor(species: FishSpecies): Color = when (species) {
        FishSpecies.MINNOW -> minnow
        FishSpecies.TUNA -> tuna
        FishSpecies.PUFFER -> puffer
        FishSpecies.ANGLER -> angler
    }
}

val aquariumThemeNames = listOf("GREEN", "CYAN", "AMBER")

fun aquariumThemeName(index: Int): String =
    aquariumThemeNames[index % aquariumThemeNames.size]

val aquariumThemes = listOf(
    AquariumColors(
        shark = Color(0xFF00FF41),
        minnow = Color(0xFF00FF41),
        tuna = Color(0xFF00B84A),
        puffer = Color(0xFFC6FF00),
        angler = Color(0xFF009E3C),
        food = Color(0xFFB6FF7A),
        bubble = Color(0xFF00A32A),
        plant = Color(0xFF00C853),
        ground = Color(0xFF0C5220)
    ),
    AquariumColors(
        shark = Color(0xFF00E5FF),
        minnow = Color(0xFF00E5FF),
        tuna = Color(0xFF0097A7),
        puffer = Color(0xFFB2EBF2),
        angler = Color(0xFF00A3B5),
        food = Color(0xFFB2EBF2),
        bubble = Color(0xFF00838F),
        plant = Color(0xFF26C6DA),
        ground = Color(0xFF074B57)
    ),
    AquariumColors(
        shark = Color(0xFFFFB300),
        minnow = Color(0xFFFFC107),
        tuna = Color(0xFFFF6F00),
        puffer = Color(0xFFFFE082),
        angler = Color(0xFFB87400),
        food = Color(0xFFFFE082),
        bubble = Color(0xFF8D6E63),
        plant = Color(0xFFFFA000),
        ground = Color(0xFF543800)
    )
)

fun aquariumColors(index: Int): AquariumColors = aquariumThemes[index % aquariumThemes.size]
