package id.neotica.tethys.games.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import id.neotica.tethys.games.BubblePopperGame
import id.neotica.tethys.games.DeepDuelGame
import id.neotica.tethys.games.PearlDiveGame
import id.neotica.tethys.games.ReefRunGame
import id.neotica.tethys.games.TidalSerpentGame
import id.neotica.tethys.ui.theme.aquariumColors
import org.jetbrains.compose.ui.tooling.preview.Preview

@Preview
@Composable
private fun ReefRunPreview() {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        ReefRunGame(
            colors = aquariumColors(0),
            bestScore = 7,
            onScore = {},
            onExit = {}
        )
    }
}

@Preview
@Composable
private fun BubblePopperPreview() {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        BubblePopperGame(
            colors = aquariumColors(0),
            bestScore = 5,
            onScore = {},
            onExit = {}
        )
    }
}

@Preview
@Composable
private fun TidalSerpentPreview() {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        TidalSerpentGame(
            colors = aquariumColors(0),
            bestScore = 6,
            onScore = {},
            onExit = {}
        )
    }
}

@Preview
@Composable
private fun PearlDivePreview() {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        PearlDiveGame(
            colors = aquariumColors(0),
            bestScore = 12,
            onScore = {},
            onExit = {}
        )
    }
}

@Preview
@Composable
private fun DeepDuelPreview() {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        DeepDuelGame(
            colors = aquariumColors(0),
            coins = 13,
            bestSeconds = 24,
            onPayEntry = { true },
            onEatUnderling = {},
            onWin = {},
            onExit = {}
        )
    }
}
