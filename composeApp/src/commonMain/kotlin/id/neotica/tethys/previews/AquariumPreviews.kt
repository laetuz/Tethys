package id.neotica.tethys.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import id.neotica.tethys.data.AquariumProgress
import id.neotica.tethys.data.AquariumStore
import id.neotica.tethys.data.FoodKind
import id.neotica.tethys.data.encodeFoodStock
import id.neotica.tethys.feature.tethys.AquariumFoodRow
import id.neotica.tethys.feature.tethys.AquariumMenu
import id.neotica.tethys.feature.tethys.AquariumNavBar
import id.neotica.tethys.feature.tethys.LorePanel
import id.neotica.tethys.feature.tethys.MiniGamesPanel
import id.neotica.tethys.data.PurchaseResult
import id.neotica.tethys.feature.tethys.SettingsPanel
import id.neotica.tethys.feature.tethys.ShopPanel
import id.neotica.tethys.feature.tethys.StatsPanel
import id.neotica.tethys.feature.tethys.TethysScreen
import id.neotica.tethys.feature.tethys.TethysViewModel
import id.neotica.tethys.ui.theme.TethysTheme
import id.neotica.tethys.ui.theme.aquariumColors
import id.neotica.tethys.utils.nowMillis
import org.jetbrains.compose.ui.tooling.preview.Preview

private class PreviewAquariumStore(
    private var progress: AquariumProgress
) : AquariumStore {
    override fun load(): AquariumProgress = progress

    override fun save(progress: AquariumProgress) {
        this.progress = progress
    }
}

private fun previewProgress(
    born: Boolean = true,
    theme: Int = 0,
    fish: Int = 43,
    hunger: Float = 80f,
    joy: Float = 80f,
    energy: Float = 80f,
    coins: Int = 13,
    loreSeen: Int = 6,
    reef: Int = 7,
    bubble: Int = 5,
    serpent: Int = 6,
    duel: Int = 24,
    pearl: Int = 12,
    owned: String = "shell,crown,theme_ice",
    foodStock: String = encodeFoodStock(
        mapOf(FoodKind.PELLETS to 12, FoodKind.FLAKES to 5, FoodKind.KRILL to 2)
    )
): AquariumProgress = AquariumProgress(
    totalFishEaten = fish,
    themeIndex = theme,
    hunger = hunger,
    joy = joy,
    energy = energy,
    bornAtMillis = if (born) nowMillis() - 3_600_000L else 0L,
    savedAtMillis = nowMillis(),
    loreSeen = loreSeen,
    reefBest = reef,
    bubbleBest = bubble,
    serpentBest = serpent,
    duelBest = duel,
    pearlBest = pearl,
    coins = coins,
    ownedItems = owned,
    foodStock = foodStock
)

@Composable
private fun PreviewScreen(progress: AquariumProgress) {
    val store = remember(progress) { PreviewAquariumStore(progress) }
    val viewModel = remember(store) { TethysViewModel(store) }
    TethysTheme(content = { TethysScreen(viewModel = viewModel) })
}

@Preview
@Composable
private fun AquariumHappyPreview() {
    PreviewScreen(previewProgress())
}

@Preview
@Composable
private fun AquariumEggPreview() {
    PreviewScreen(previewProgress(born = false))
}

@Preview
@Composable
private fun AquariumCyanPreview() {
    PreviewScreen(previewProgress(theme = 1))
}

@Preview
@Composable
private fun AquariumAmberPreview() {
    PreviewScreen(previewProgress(theme = 2))
}

@Preview
@Composable
private fun AquariumMenuPreview() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AquariumMenu(
            colors = aquariumColors(0),
            loreLabel = "LORE 4/6",
            loreHasNew = true,
            onStats = {},
            onLore = {},
            onMinigames = {},
            onShop = {},
            onFullscreen = {},
            onSettings = {}
        )
    }
}

@Preview
@Composable
private fun StatsPanelPreview() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        StatsPanel(
            fishEaten = 43,
            sharkAgeMillis = 3_600_000L,
            coins = 13,
            colors = aquariumColors(0),
            onClose = {}
        )
    }
}

@Preview
@Composable
private fun LorePanelPreview() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        LorePanel(
            fishEaten = 120,
            sharkAgeMillis = 7_200_000L,
            colors = aquariumColors(0),
            onClose = {}
        )
    }
}

@Preview
@Composable
private fun MinigamesPanelPreview() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        MiniGamesPanel(
            reefBest = 7,
            bubbleBest = 5,
            serpentBest = 6,
            duelBest = 24,
            pearlBest = 12,
            coins = 13,
            colors = aquariumColors(0),
            onPlayReefRun = {},
            onPlayBubblePopper = {},
            onPlayTidalSerpent = {},
            onPlayDeepDuel = {},
            onPlayPearlDive = {},
            onClose = {}
        )
    }
}

@Preview
@Composable
private fun ShopPanelPreview() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        ShopPanel(
            coins = 13,
            ownedItems = setOf("shell", "crown", "theme_ice"),
            foodStock = mapOf(
                FoodKind.PELLETS to 12,
                FoodKind.FLAKES to 5,
                FoodKind.KRILL to 0
            ),
            colors = aquariumColors(0),
            onBuy = { PurchaseResult.NOT_ENOUGH_COINS },
            onBuyFood = { PurchaseResult.BOUGHT },
            onClose = {}
        )
    }
}

@Preview
@Composable
private fun AquariumNavBarPreview() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.BottomCenter
    ) {
        AquariumNavBar(
            foodTitle = "PELLETS",
            foodCount = 6,
            feeding = true,
            canGoLeft = true,
            canGoRight = false,
            sharkOnLeft = false,
            sharkOnRight = true,
            menuOpen = false,
            hasNewBadge = true,
            colors = aquariumColors(0),
            onPrev = {},
            onNext = {},
            onFood = {},
            onStore = {},
            onGames = {},
            onMenu = {},
            modifier = Modifier.padding(8.dp)
        )
    }
}

@Preview
@Composable
private fun AquariumFoodRowPreview() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.BottomCenter
    ) {
        AquariumFoodRow(
            foodStock = mapOf(
                FoodKind.PELLETS to 12,
                FoodKind.FLAKES to 5,
                FoodKind.KRILL to 2
            ),
            selected = FoodKind.PELLETS,
            colors = aquariumColors(0),
            onSelect = {},
            modifier = Modifier.padding(8.dp)
        )
    }
}

@Preview
@Composable
private fun SettingsPanelPreview() {
    val progress = previewProgress()
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        SettingsPanel(
            progressProvider = { progress },
            onRestore = {},
            themeLabel = "GREEN",
            onCycleTheme = {},
            colors = aquariumColors(0),
            onClose = {}
        )
    }
}
