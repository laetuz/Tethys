package id.neotica.tethys.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import id.neotica.tethys.data.AquariumProgress
import id.neotica.tethys.data.AquariumStore
import id.neotica.tethys.data.FoodKind
import id.neotica.tethys.data.PurchaseResult
import id.neotica.tethys.data.ScoreShare
import id.neotica.tethys.data.encodeFoodStock
import id.neotica.tethys.feature.share.ScoreShareCard
import id.neotica.tethys.feature.tethys.AquariumMenu
import id.neotica.tethys.feature.tethys.LorePanel
import id.neotica.tethys.feature.tethys.MiniGamesPanel
import id.neotica.tethys.feature.tethys.SettingsPanel
import id.neotica.tethys.feature.tethys.ShopPanel
import id.neotica.tethys.feature.tethys.StatsPanel
import id.neotica.tethys.feature.tethys.TethysScreen
import id.neotica.tethys.feature.tethys.TethysViewModel
import id.neotica.tethys.ui.BackupFileController
import id.neotica.tethys.ui.LocalBackupFileController
import id.neotica.tethys.ui.LocalWallpaperLauncher
import id.neotica.tethys.ui.WallpaperLauncher
import id.neotica.tethys.ui.theme.TethysTheme
import id.neotica.tethys.ui.theme.aquariumColors
import id.neotica.tethys.utils.nowMillis
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat

class ScreenshotRenderTest {
    private class FakeStore(private val progress: AquariumProgress) : AquariumStore {
        override fun load(): AquariumProgress = progress
        override fun save(progress: AquariumProgress) = Unit
    }

    private fun sampleProgress(
        born: Boolean = true,
        theme: Int = 0,
        hunger: Float = 80f,
        joy: Float = 80f,
        energy: Float = 80f,
        owned: String = "shell,crown,theme_ice",
        equipped: String = "shell,crown"
    ): AquariumProgress = AquariumProgress(
        totalFishEaten = 43,
        themeIndex = theme,
        hunger = hunger,
        joy = joy,
        energy = energy,
        bornAtMillis = if (born) nowMillis() - 3_600_000L else 0L,
        savedAtMillis = nowMillis(),
        loreSeen = 6,
        reefBest = 7,
        bubbleBest = 5,
        serpentBest = 6,
        duelBest = 24,
        pearlBest = 12,
        coins = 75,
        ownedItems = owned,
        equippedItems = equipped,
        foodStock = encodeFoodStock(
            mapOf(
                FoodKind.PELLETS to 12,
                FoodKind.FLAKES to 5,
                FoodKind.KRILL to 2,
                FoodKind.MINNOW to 1,
                FoodKind.TUNA to 1,
                FoodKind.PUFFER to 1
            )
        )
    )

    private val foodStock = mapOf(
        FoodKind.PELLETS to 12,
        FoodKind.FLAKES to 5,
        FoodKind.KRILL to 2,
        FoodKind.MINNOW to 1,
        FoodKind.TUNA to 1,
        FoodKind.PUFFER to 1
    )

    @OptIn(ExperimentalComposeUiApi::class)
    private fun render(
        file: File,
        width: Int,
        height: Int,
        density: Float = 1.375f,
        frames: Int = 8,
        content: @Composable () -> Unit
    ) {
        file.parentFile?.mkdirs()
        val scene = ImageComposeScene(
            width = width,
            height = height,
            density = Density(density),
            content = content
        )
        try {
            var image = scene.render(0L)
            repeat(frames) { frame ->
                image = scene.render((frame + 1) * 16_000_000L)
            }
            val data = image.encodeToData(EncodedImageFormat.PNG) ?: error("PNG encode failed")
            file.writeBytes(data.bytes)
        } finally {
            scene.close()
        }
    }

    private fun renderTank(
        targetRoot: File,
        name: String,
        born: Boolean = true,
        theme: Int = 0,
        hunger: Float = 80f,
        joy: Float = 80f,
        energy: Float = 80f,
        width: Int = 540,
        height: Int = 1200,
        density: Float = 1.375f,
        frames: Int = 8
    ) {
        render(File(targetRoot, "phone/$name.png"), width, height, density, frames) {
            val viewModel = TethysViewModel(
                FakeStore(
                    sampleProgress(
                        born = born,
                        theme = theme,
                        hunger = hunger,
                        joy = joy,
                        energy = energy
                    )
                )
            )
            TethysTheme(content = { TethysScreen(viewModel = viewModel) })
        }
    }

    private fun renderPanel(
        targetRoot: File,
        name: String,
        content: @Composable () -> Unit
    ) {
        render(File(targetRoot, "phone/$name.png"), 540, 1200) {
            TethysTheme(content = {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            })
        }
    }

    private fun renderScoreCard(targetRoot: File) {
        render(File(targetRoot, "phone/score-share.png"), 540, 960) {
            TethysTheme(content = {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black).padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ScoreShareCard(
                        summary = ScoreShare(
                            title = "SHARK PROFILE",
                            scoreLabel = "LEVEL",
                            scoreValue = "5",
                            detail = "FISH EATEN 43 · COINS 75",
                            stats = listOf(
                                "REEF RUN" to "7",
                                "BUBBLE POPPER" to "5",
                                "PEARL DIVE" to "12"
                            )
                        ),
                        colors = aquariumColors(0),
                        modifier = Modifier.width(280.dp).aspectRatio(9f / 16f)
                    )
                }
            })
        }
    }

    @Test
    fun renderDocumentationScreenshots() {
        val targetRoot = System.getenv("TETHYS_SCREENSHOT_DIR")?.let(::File) ?: return
        val green = aquariumColors(0)

        renderTank(targetRoot, "aquarium-green", theme = 0)
        renderTank(targetRoot, "aquarium-cyan", theme = 1)
        renderTank(targetRoot, "aquarium-amber", theme = 2)
        renderTank(targetRoot, "aquarium-ice", theme = 3)
        renderTank(targetRoot, "egg-intact", born = false, frames = 12)
        renderTank(targetRoot, "mood-hungry", hunger = 20f)
        renderTank(targetRoot, "mood-sleepy", energy = 20f)
        renderTank(targetRoot, "mood-bored", joy = 20f)

        renderPanel(targetRoot, "menu") {
            AquariumMenu(
                colors = green,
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
        renderPanel(targetRoot, "stats") {
            StatsPanel(
                fishEaten = 43,
                sharkAgeMillis = 3_600_000L,
                coins = 75,
                colors = green,
                onClose = {},
                onShare = {}
            )
        }
        renderPanel(targetRoot, "lore-unlocked") {
            LorePanel(
                fishEaten = 120,
                sharkAgeMillis = 7_200_000L,
                colors = green,
                onClose = {}
            )
        }
        renderPanel(targetRoot, "lore-sealed") {
            LorePanel(
                fishEaten = 43,
                sharkAgeMillis = 3_600_000L,
                colors = green,
                onClose = {}
            )
        }
        renderPanel(targetRoot, "minigames") {
            MiniGamesPanel(
                reefBest = 7,
                bubbleBest = 5,
                pearlBest = 12,
                coins = 75,
                colors = green,
                onPlayReefRun = {},
                onPlayBubblePopper = {},
                onPlayPearlDive = {},
                onClose = {}
            )
        }
        renderPanel(targetRoot, "shop") {
            ShopPanel(
                coins = 75,
                ownedItems = setOf("shell", "crown", "theme_ice"),
                equippedItems = setOf("shell", "crown"),
                foodStock = foodStock,
                colors = green,
                onBuy = { PurchaseResult.NOT_ENOUGH_COINS },
                onToggleEquip = {},
                onBuyFood = { PurchaseResult.BOUGHT },
                onClose = {}
            )
        }
        renderPanel(targetRoot, "settings") {
            val wallpaperLauncher = object : WallpaperLauncher {
                override val supported: Boolean = true
                override fun openLiveWallpaperPreview(): Boolean = true
            }
            val backupFiles = object : BackupFileController {
                override val supported: Boolean = true
                override fun export(code: String) = Unit
                override fun import(onCode: (String?) -> Unit) = onCode(null)
            }
            CompositionLocalProvider(
                LocalWallpaperLauncher provides wallpaperLauncher,
                LocalBackupFileController provides backupFiles
            ) {
                SettingsPanel(
                    progressProvider = { sampleProgress() },
                    onRestore = {},
                    themeLabel = "GREEN",
                    onCycleTheme = {},
                    colors = green,
                    onClose = {}
                )
            }
        }

        renderScoreCard(targetRoot)
        renderTank(
            targetRoot,
            "../desktop/app",
            width = 790,
            height = 597,
            density = 1f
        )
    }
}
