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

val aquariumThemeNames = listOf("GREEN", "CYAN", "AMBER", "ICE", "MAGMA", "ABYSS")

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
    ),
    AquariumColors(
        shark = Color(0xFFB3E5FC),
        minnow = Color(0xFFB3E5FC),
        tuna = Color(0xFF4FC3F7),
        puffer = Color(0xFFE1F5FE),
        angler = Color(0xFF0288D1),
        food = Color(0xFFE1F5FE),
        bubble = Color(0xFF4FC3F7),
        plant = Color(0xFF81D4FA),
        ground = Color(0xFF0A2F3A)
    ),
    AquariumColors(
        shark = Color(0xFFFF7043),
        minnow = Color(0xFFFF8A65),
        tuna = Color(0xFFD84315),
        puffer = Color(0xFFFFD180),
        angler = Color(0xFFBF360C),
        food = Color(0xFFFFD180),
        bubble = Color(0xFFFF5722),
        plant = Color(0xFFFF7043),
        ground = Color(0xFF3E1200)
    ),
    AquariumColors(
        shark = Color(0xFFB388FF),
        minnow = Color(0xFFB388FF),
        tuna = Color(0xFF7C4DFF),
        puffer = Color(0xFFE1BEE7),
        angler = Color(0xFF536DFE),
        food = Color(0xFFEDE7F6),
        bubble = Color(0xFF7C4DFF),
        plant = Color(0xFF9575CD),
        ground = Color(0xFF1A1030)
    )
)

fun aquariumColors(index: Int): AquariumColors = aquariumThemes[index % aquariumThemes.size]
