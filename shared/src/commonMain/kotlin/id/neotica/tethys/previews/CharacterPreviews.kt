package id.neotica.tethys.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.neotica.tethys.feature.tethys.EggPhase
import id.neotica.tethys.feature.tethys.FishSpecies
import id.neotica.tethys.ui.screen.characters.Bubble
import id.neotica.tethys.ui.screen.characters.DirtSurface
import id.neotica.tethys.ui.screen.characters.Egg
import id.neotica.tethys.ui.screen.characters.Fish
import id.neotica.tethys.ui.screen.characters.Food
import id.neotica.tethys.ui.screen.characters.Seaweed
import id.neotica.tethys.ui.screen.characters.Shark
import id.neotica.tethys.ui.screen.characters.ThoughtBubble
import id.neotica.tethys.ui.screen.characters.eggArt
import id.neotica.tethys.ui.theme.aquariumColors
import org.jetbrains.compose.ui.tooling.preview.Preview

@Preview
@Composable
private fun SharkPreview() {
    val colors = aquariumColors(0)
    Box(Modifier.size(360.dp, 160.dp).background(Color.Black)) {
        Shark(
            x = 20f,
            y = 40f,
            velocityX = 1f,
            isBiting = false,
            frameCount = 0f,
            color = colors.shark,
            onSizeChanged = {},
            fontSize = 10.sp
        )
    }
}

@Preview
@Composable
private fun FishPreview() {
    val colors = aquariumColors(0)
    Row(Modifier.background(Color.Black)) {
        Box(Modifier.size(90.dp, 70.dp)) {
            Fish(
                species = FishSpecies.MINNOW,
                x = 0f,
                y = 0f,
                velocityX = 1f,
                puffed = false,
                color = colors.minnow
            )
        }
        Box(Modifier.size(90.dp, 70.dp)) {
            Fish(
                species = FishSpecies.TUNA,
                x = 0f,
                y = 0f,
                velocityX = 1f,
                puffed = false,
                color = colors.tuna
            )
        }
        Box(Modifier.size(90.dp, 70.dp)) {
            Fish(
                species = FishSpecies.PUFFER,
                x = 0f,
                y = 0f,
                velocityX = 1f,
                puffed = true,
                color = colors.puffer
            )
        }
        Box(Modifier.size(90.dp, 70.dp)) {
            Fish(
                species = FishSpecies.ANGLER,
                x = 0f,
                y = 0f,
                velocityX = 1f,
                puffed = false,
                color = colors.angler,
                lureOn = true
            )
        }
    }
}

@Preview
@Composable
private fun EggPreview() {
    val colors = aquariumColors(0)
    Row(Modifier.background(Color.Black)) {
        Box(Modifier.size(120.dp, 140.dp)) {
            Egg(
                x = 0f,
                y = 0f,
                art = eggArt(EggPhase.INTACT, 0),
                color = colors.shark,
                fontSize = 14.sp
            )
        }
        Box(Modifier.size(120.dp, 140.dp)) {
            Egg(
                x = 0f,
                y = 0f,
                art = eggArt(EggPhase.CRACKING, 0),
                color = colors.shark,
                fontSize = 14.sp
            )
        }
    }
}

@Preview
@Composable
private fun PropsPreview() {
    val colors = aquariumColors(0)
    Box(Modifier.size(400.dp, 220.dp).background(Color.Black)) {
        Bubble(x = 20f, y = 20f, color = colors.bubble)
        Food(x = 60f, y = 20f, text = "•", color = colors.food, fontSize = 14.sp)
        ThoughtBubble(x = 100f, y = 20f, text = "z z z", color = colors.shark)
        Seaweed(
            x = 30f,
            bottomY = 200f,
            height = 110f,
            variant = 1,
            phase = 0f,
            frameCount = 0f,
            color = colors.plant
        )
        DirtSurface(
            x = 0f,
            y = 190f,
            widthPx = 400f,
            heightPx = 22f,
            color = colors.ground
        )
    }
}
