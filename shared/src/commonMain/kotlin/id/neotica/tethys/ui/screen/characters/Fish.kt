package id.neotica.tethys.ui.screen.characters

import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import id.neotica.tethys.feature.tethys.FishSpecies
import id.neotica.tethys.feature.tethys.speciesProfile

@Composable
fun Fish(
    species: FishSpecies,
    x: Float,
    y: Float,
    velocityX: Float,
    puffed: Boolean,
    color: Color,
    lureOn: Boolean = false,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val profile = speciesProfile(species)
    val art = fishArt(
        species = species,
        facingRight = velocityX > 0,
        puffed = puffed,
        lureOn = lureOn
    )

    Text(
        text = art,
        color = color,
        fontFamily = FontFamily.Monospace,
        fontSize = profile.fontSizeSp.sp,
        style = TextStyle(lineHeight = profile.fontSizeSp.sp),
        modifier = modifier.offset(
            x = with(density) { x.toDp() },
            y = with(density) { y.toDp() }
        )
    )
}
