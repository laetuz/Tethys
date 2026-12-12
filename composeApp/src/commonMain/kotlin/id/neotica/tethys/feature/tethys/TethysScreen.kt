package id.neotica.tethys.feature.tethys

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.neotica.tethys.games.BubblePopperGame
import id.neotica.tethys.games.DUEL_ENTRY_COST
import id.neotica.tethys.games.DUEL_WIN_REWARD
import id.neotica.tethys.games.DeepDuelGame
import id.neotica.tethys.games.MiniGame
import id.neotica.tethys.games.PearlDiveGame
import id.neotica.tethys.games.ReefRunGame
import id.neotica.tethys.data.FoodKind
import id.neotica.tethys.games.TidalSerpentGame
import id.neotica.tethys.ui.LocalFullscreenController
import id.neotica.tethys.ui.screen.characters.Bubble
import id.neotica.tethys.ui.screen.characters.DirtSurface
import id.neotica.tethys.ui.screen.characters.GlassRipple
import id.neotica.tethys.ui.screen.characters.TankDecoration
import id.neotica.tethys.ui.screen.characters.tankDecorations
import id.neotica.tethys.ui.screen.characters.Egg
import id.neotica.tethys.ui.screen.characters.Fish
import id.neotica.tethys.ui.screen.characters.Food
import id.neotica.tethys.ui.screen.characters.Seaweed
import id.neotica.tethys.ui.screen.characters.Shark
import id.neotica.tethys.ui.screen.characters.ThoughtBubble
import id.neotica.tethys.ui.screen.characters.eggArt
import id.neotica.tethys.ui.screen.characters.eggMeasureArts
import id.neotica.tethys.ui.screen.characters.fishArt
import id.neotica.tethys.ui.theme.AquariumColors
import id.neotica.tethys.ui.theme.aquariumColors
import id.neotica.tethys.ui.theme.aquariumThemeName
import id.neotica.tethys.utils.nowMillis
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private const val SHARK_FONT_SIZE = 5

@Composable
fun TethysScreen(viewModel: TethysViewModel = koinInject()) {
    val state by viewModel.uiState.collectAsState()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()
    val colors = aquariumColors(state.themeIndex)
    val fullscreenController = LocalFullscreenController.current
    var lastScore by remember { mutableIntStateOf(state.totalFishEaten) }
    var isFullscreen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var activePanel by remember { mutableStateOf<AquariumPanel?>(null) }
    var activeGame by remember { mutableStateOf<MiniGame?>(null) }
    val pagerState = rememberPagerState(
        initialPage = TethysConfig.REEF_SECTIONS / 2
    ) { TethysConfig.REEF_SECTIONS }
    val pagerScope = rememberCoroutineScope()
    var feeding by remember { mutableStateOf(false) }
    var foodRowOpen by remember { mutableStateOf(false) }
    var selectedFood by remember { mutableStateOf(FoodKind.default) }
    val unlockedLore = unlockedLoreCount(state.totalFishEaten)
    val hasUnseenLore = state.eggPhase == EggPhase.HATCHED && unlockedLore > state.loreSeen

    DisposableEffect(Unit) {
        onDispose { fullscreenController.setFullscreen(false) }
    }

    LaunchedEffect(state.totalFishEaten) {
        if (state.totalFishEaten > lastScore) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        lastScore = state.totalFishEaten
    }

    LaunchedEffect(density) {
        val sizes = FishSpecies.entries.associateWith { species ->
            val profile = speciesProfile(species)
            val style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = profile.fontSizeSp.sp,
                lineHeight = profile.fontSizeSp.sp
            )
            val arts = buildList {
                for (facingRight in booleanArrayOf(false, true)) {
                    for (puffed in booleanArrayOf(false, true)) {
                        for (lureOn in booleanArrayOf(false, true)) {
                            add(fishArt(species, facingRight, puffed, lureOn))
                        }
                    }
                }
            }
            val measured = arts.map { textMeasurer.measure(AnnotatedString(it), style) }
            measured.maxOf { it.size.width }.toFloat() to
                measured.maxOf { it.size.height }.toFloat()
        }
        viewModel.setSpeciesSizes(sizes)

        val eggStyle = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            lineHeight = 12.sp
        )
        val eggSizes = eggMeasureArts().map {
            textMeasurer.measure(AnnotatedString(it), eggStyle)
        }
        viewModel.setEggSize(
            widthPx = eggSizes.maxOf { it.size.width }.toFloat(),
            heightPx = eggSizes.maxOf { it.size.height }.toFloat()
        )
    }

    var lastEggPhase by remember { mutableStateOf(state.eggPhase) }
    LaunchedEffect(state.eggPhase) {
        if (state.eggPhase != lastEggPhase) {
            if (state.eggPhase == EggPhase.CRACKING || state.eggPhase == EggPhase.HATCHED) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            lastEggPhase = state.eggPhase
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val topInsetPx = with(density) {
            WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx()
        }
        val bottomInsetPx = with(density) {
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx()
        }
        val dirtHeightPx = with(density) { 24.dp.toPx() }
        val waterBottomY = (heightPx - bottomInsetPx - dirtHeightPx).coerceAtLeast(0f)
        val worldWidthPx = widthPx * TethysConfig.REEF_SECTIONS
        val sharkSection = if (widthPx > 0f) {
            ((state.sharkX + state.textSize.width / 2f) / widthPx).toInt()
                .coerceIn(0, TethysConfig.REEF_SECTIONS - 1)
        } else {
            pagerState.currentPage
        }
        val bottomBarVisible = !isFullscreen && activeGame == null &&
            activePanel == null && state.eggPhase == EggPhase.HATCHED
        val sharkBottomInsetPx = if (bottomBarVisible) {
            with(density) { 108.dp.toPx() }
        } else {
            0f
        }

        viewModel.setBounds(
            widthPx = widthPx,
            heightPx = waterBottomY,
            sections = TethysConfig.REEF_SECTIONS,
            sharkBottomInsetPx = sharkBottomInsetPx
        )

        LaunchedEffect(Unit) {
            while (isActive) {
                withFrameNanos { _ ->
                    if (activeGame == null) viewModel.tick()
                }
            }
        }

        DirtSurface(
            x = 0f,
            y = waterBottomY,
            widthPx = widthPx,
            heightPx = dirtHeightPx,
            color = colors.ground
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = false
        ) { page ->
            val pageOffsetPx = page * widthPx
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .pointerInput(page, feeding, selectedFood) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val start = down.position
                            val startWorldX = start.x + pageOffsetPx
                            val startY = start.y
                            val canDragShark = !isFullscreen && activeGame == null &&
                                activePanel == null && state.eggPhase == EggPhase.HATCHED &&
                                viewModel.isOnShark(startWorldX, startY)
                            val dragSlop = viewConfiguration.touchSlop * 2f
                            var dragging = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.changedToUpIgnoreConsumed()) break
                                if (!dragging && canDragShark &&
                                    (change.position - start).getDistance() > dragSlop
                                ) {
                                    dragging = true
                                    viewModel.beginDragShark(startWorldX, startY)
                                }
                                if (dragging) {
                                    change.consume()
                                    viewModel.dragShark(
                                        change.position.x + pageOffsetPx,
                                        change.position.y
                                    )
                                }
                            }

                            if (dragging) {
                                viewModel.endDragShark()
                            } else if (activeGame == null && activePanel == null) {
                                if (isFullscreen) {
                                    isFullscreen = false
                                    fullscreenController.setFullscreen(false)
                                } else {
                                    if (menuOpen) menuOpen = false
                                    if (feeding && state.eggPhase == EggPhase.HATCHED) {
                                        val fed = viewModel.feedAt(startWorldX, startY, selectedFood)
                                        if (fed) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        } else {
                                            viewModel.tapGlass(startWorldX, startY)
                                        }
                                    } else {
                                        viewModel.tap(startWorldX, startY)
                                    }
                                }
                            }
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .requiredWidth(with(density) { worldWidthPx.toDp() })
                        .fillMaxHeight()
                        .offset { IntOffset(-pageOffsetPx.roundToInt(), 0) }
                ) {
                        val decorationStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 12.sp
                        )
                        tankDecorations
                            .filter { it.id in state.ownedItems }
                            .forEach { decoration ->
                                val measured = remember(decoration.art) {
                                    textMeasurer.measure(
                                        AnnotatedString(decoration.art),
                                        decorationStyle
                                    )
                                }
                                TankDecoration(
                                    art = decoration.art,
                                    x = worldWidthPx * decoration.xFraction - measured.size.width / 2f,
                                    y = waterBottomY - measured.size.height,
                                    color = decorationColor(decoration.id, colors)
                                )
                            }

                        state.plants.forEach { plant ->
                            Seaweed(
                                x = plant.x,
                                bottomY = waterBottomY,
                                height = plant.height,
                                variant = plant.glyphVariant,
                                phase = plant.phase,
                                frameCount = state.frameCount,
                                color = colors.plant
                            )
                        }

                        state.bubbles.forEach { bubble ->
                            Bubble(x = bubble.x, y = bubble.y, color = colors.bubble)
                        }

                        state.food.forEach { food ->
                            Food(
                                x = food.x,
                                y = food.y,
                                text = food.kind.glyph,
                                color = foodColor(food.kind, colors),
                                fontSize = 18.sp
                            )
                        }

                        state.fish.forEach { fish ->
                            if (fish.alive) {
                                Fish(
                                    species = fish.species,
                                    x = fish.x,
                                    y = fish.y,
                                    velocityX = fish.velocityX,
                                    puffed = fish.puffedTimer > 0,
                                    color = colors.fishColor(fish.species),
                                    lureOn = (state.frameCount / 30f).toInt() % 2 == 0
                                )
                            }
                        }

                        if (state.eggPhase != EggPhase.HATCHED) {
                            val wobble = sin(state.frameCount * 0.09f) * 2.5f
                            Egg(
                                x = state.eggX + wobble,
                                y = state.eggY,
                                art = eggArt(state.eggPhase, (state.frameCount / 5f).toInt()),
                                color = colors.shark,
                                fontSize = 12.sp
                            )
                            val blink = (0.55f + 0.45f * sin(state.frameCount * 0.07f)).coerceIn(0.15f, 1f)
                            val promptY = (state.eggY - with(density) { 20.dp.toPx() })
                                .coerceAtLeast(topInsetPx + 8f)
                            Text(
                                text = "TAP THE EGG TO HATCH",
                                color = colors.shark.copy(alpha = blink),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(y = with(density) { promptY.toDp() })
                            )
                        }

                        if (state.eggPhase == EggPhase.HATCHED) {
                            Shark(
                                x = state.sharkX,
                                y = state.sharkY,
                                velocityX = state.velocityX,
                                isBiting = state.isBiting,
                                frameCount = state.frameCount,
                                color = colors.shark,
                                onSizeChanged = { viewModel.updateTextSize(it) },
                                fontSize = SHARK_FONT_SIZE.sp
                            )
                            if ("crown" in state.ownedItems) {
                                Text(
                                    text = "♛",
                                    color = colors.food,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 14.sp,
                                    modifier = Modifier.offset(
                                        x = with(density) {
                                            (state.sharkX + state.textSize.width * 0.42f).toDp()
                                        },
                                        y = with(density) {
                                            (state.sharkY - 24f)
                                                .coerceAtLeast(topInsetPx + 4f)
                                                .toDp()
                                        }
                                    )
                                )
                            }
                        }

                        state.thought?.let { thought ->
                            ThoughtBubble(
                                x = state.sharkX + state.textSize.width * 0.65f,
                                y = (state.sharkY - 26f).coerceAtLeast(topInsetPx + 8f),
                                text = thought,
                                color = colors.shark
                            )
                        }

                        state.ripples.forEach { ripple ->
                            GlassRipple(
                                x = ripple.x,
                                y = ripple.y,
                                progress = ((state.frameCount - ripple.spawnFrame) /
                                    TethysConfig.GLASS_RIPPLE_LIFETIME_FRAMES).coerceIn(0f, 1f),
                                color = colors.shark,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                }
                if (!isFullscreen && activeGame == null && activePanel == null) {
                    Text(
                        text = "${page + 1}",
                        color = colors.shark.copy(alpha = 0.22f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 8.dp)
                    )
                }
            }
        }

        if (!isFullscreen && activeGame == null && state.eggPhase == EggPhase.HATCHED) {
            val heartCount = (state.joy / 20f).toInt().coerceIn(0, 5)
            val hearts = buildString {
                repeat(5) { index ->
                    append(if (index < heartCount) "\u2665\uFE0E" else "\u2661\uFE0E")
                }
            }
            Text(
                text = "${state.mood.name} $hearts",
                color = colors.shark.copy(alpha = 0.85f),
                fontFamily = FontFamily.Monospace,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 8.dp)
            )
            val hungerPercent = (100f - state.hunger).coerceIn(0f, 100f)
            val hungerCells = (hungerPercent / 10f).roundToInt().coerceIn(0, 10)
            val hungerBar = "#".repeat(hungerCells) + "-".repeat(10 - hungerCells)
            Text(
                text = "HUNGER [$hungerBar] ${hungerPercent.toInt()}",
                color = colors.food.copy(alpha = 0.9f),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 28.dp)
            )
            Text(
                text = moodPhrase(state.mood),
                color = colors.shark.copy(alpha = 0.5f),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 46.dp)
            )
        }

        if (!state.hasInteracted && !isFullscreen && activeGame == null &&
            !foodRowOpen && state.eggPhase == EggPhase.HATCHED
        ) {
            val hintBottomPadding = with(density) {
                (dirtHeightPx + bottomInsetPx).toDp()
            } + 70.dp
            Text(
                text = "tap glass · FOOD to feed · tap shark to pet · fish to scare",
                color = colors.shark.copy(alpha = 0.45f),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = hintBottomPadding)
            )
        }

        if (!isFullscreen && activeGame == null && activePanel == null &&
            state.eggPhase == EggPhase.HATCHED
        ) {
            val barBottom = with(density) {
                (dirtHeightPx + bottomInsetPx).toDp()
            } + 8.dp
            val selectedFoodCount = state.foodCount(selectedFood)

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .padding(bottom = barBottom),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (menuOpen) {
                    AquariumMenu(
                        colors = colors,
                        loreLabel = "LORE $unlockedLore/${loreEntries.size}",
                        loreHasNew = hasUnseenLore,
                        onStats = {
                            menuOpen = false
                            activePanel = AquariumPanel.STATS
                        },
                        onLore = {
                            menuOpen = false
                            activePanel = AquariumPanel.LORE
                            viewModel.markLoreSeen()
                        },
                        onMinigames = {
                            menuOpen = false
                            activePanel = AquariumPanel.MINIGAMES
                        },
                        onShop = {
                            menuOpen = false
                            activePanel = AquariumPanel.SHOP
                        },
                        onFullscreen = {
                            menuOpen = false
                            isFullscreen = true
                            fullscreenController.setFullscreen(true)
                        },
                        onSettings = {
                            menuOpen = false
                            activePanel = AquariumPanel.SETTINGS
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (foodRowOpen) {
                    if (selectedFoodCount <= 0) {
                        Text(
                            text = "OUT OF ${selectedFood.title} \u2014 VISIT STORE",
                            color = colors.food.copy(alpha = 0.9f),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    AquariumFoodRow(
                        foodStock = state.foodStock,
                        selected = selectedFood,
                        colors = colors,
                        onSelect = { kind ->
                            selectedFood = kind
                            feeding = true
                            foodRowOpen = true
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                AquariumNavBar(
                    foodTitle = selectedFood.title,
                    foodCount = selectedFoodCount,
                    feeding = feeding,
                    canGoLeft = pagerState.currentPage > 0,
                    canGoRight = pagerState.currentPage < TethysConfig.REEF_SECTIONS - 1,
                    sharkOnLeft = sharkSection < pagerState.currentPage,
                    sharkOnRight = sharkSection > pagerState.currentPage,
                    menuOpen = menuOpen,
                    hasNewBadge = hasUnseenLore,
                    colors = colors,
                    onPrev = {
                        val target = pagerState.currentPage - 1
                        if (target >= 0) {
                            pagerScope.launch { pagerState.animateScrollToPage(target) }
                        }
                    },
                    onNext = {
                        val target = pagerState.currentPage + 1
                        if (target < TethysConfig.REEF_SECTIONS) {
                            pagerScope.launch { pagerState.animateScrollToPage(target) }
                        }
                    },
                    onFood = {
                        if (foodRowOpen) {
                            foodRowOpen = false
                            feeding = false
                        } else {
                            menuOpen = false
                            foodRowOpen = true
                            feeding = true
                        }
                    },
                    onStore = {
                        menuOpen = false
                        foodRowOpen = false
                        feeding = false
                        activePanel = AquariumPanel.SHOP
                    },
                    onGames = {
                        menuOpen = false
                        foodRowOpen = false
                        feeding = false
                        activePanel = AquariumPanel.MINIGAMES
                    },
                    onMenu = {
                        menuOpen = !menuOpen
                        if (menuOpen) {
                            foodRowOpen = false
                            feeding = false
                        }
                    }
                )
            }
        }

        if (!isFullscreen && activeGame == null && state.eggPhase == EggPhase.HATCHED) {
            when (activePanel) {
                AquariumPanel.STATS -> StatsPanel(
                    fishEaten = state.totalFishEaten,
                    sharkAgeMillis = nowMillis() - state.bornAtMillis,
                    coins = state.coins,
                    colors = colors,
                    onClose = { activePanel = null }
                )
                AquariumPanel.LORE -> LorePanel(
                    fishEaten = state.totalFishEaten,
                    sharkAgeMillis = nowMillis() - state.bornAtMillis,
                    colors = colors,
                    onClose = { activePanel = null }
                )
                AquariumPanel.MINIGAMES -> MiniGamesPanel(
                    reefBest = state.reefBest,
                    bubbleBest = state.bubbleBest,
                    serpentBest = state.serpentBest,
                    duelBest = state.duelBest,
                    pearlBest = state.pearlBest,
                    coins = state.coins,
                    colors = colors,
                    onPlayReefRun = {
                        activePanel = null
                        activeGame = MiniGame.REEF_RUN
                    },
                    onPlayBubblePopper = {
                        activePanel = null
                        activeGame = MiniGame.BUBBLE_POPPER
                    },
                    onPlayTidalSerpent = {
                        activePanel = null
                        activeGame = MiniGame.TIDAL_SERPENT
                    },
                    onPlayDeepDuel = {
                        activePanel = null
                        activeGame = MiniGame.DEEP_DUEL
                    },
                    onPlayPearlDive = {
                        activePanel = null
                        activeGame = MiniGame.PEARL_DIVE
                    },
                    onClose = { activePanel = null }
                )
                AquariumPanel.SHOP -> ShopPanel(
                    coins = state.coins,
                    ownedItems = state.ownedItems,
                    foodStock = state.foodStock,
                    colors = colors,
                    onBuy = { viewModel.buyItem(it) },
                    onBuyFood = { viewModel.buyFood(it) },
                    onClose = { activePanel = null }
                )
                AquariumPanel.SETTINGS -> SettingsPanel(
                    progressProvider = { viewModel.currentProgress() },
                    onRestore = { viewModel.restoreProgress(it) },
                    themeLabel = aquariumThemeName(state.themeIndex),
                    onCycleTheme = { viewModel.cycleTheme() },
                    colors = colors,
                    onClose = { activePanel = null }
                )
                null -> Unit
            }
        }

        when (activeGame) {
            MiniGame.REEF_RUN -> ReefRunGame(
                colors = colors,
                bestScore = state.reefBest,
                onScore = { viewModel.submitReefScore(it) },
                onExit = { activeGame = null }
            )
            MiniGame.BUBBLE_POPPER -> BubblePopperGame(
                colors = colors,
                bestScore = state.bubbleBest,
                onScore = { viewModel.submitBubbleScore(it) },
                onExit = { activeGame = null }
            )
            MiniGame.TIDAL_SERPENT -> TidalSerpentGame(
                colors = colors,
                bestScore = state.serpentBest,
                onScore = { viewModel.submitSerpentScore(it) },
                onExit = { activeGame = null }
            )
            MiniGame.DEEP_DUEL -> DeepDuelGame(
                colors = colors,
                coins = state.coins,
                bestSeconds = state.duelBest,
                onPayEntry = { viewModel.tryStartDuel(DUEL_ENTRY_COST) },
                onEatUnderling = { viewModel.awardCoins(1) },
                onWin = { viewModel.submitDuelWin(it, DUEL_WIN_REWARD) },
                onExit = { activeGame = null }
            )
            MiniGame.PEARL_DIVE -> PearlDiveGame(
                colors = colors,
                bestScore = state.pearlBest,
                onScore = { viewModel.submitPearlScore(it) },
                onExit = { activeGame = null }
            )
            null -> Unit
        }
    }
}

private fun foodColor(kind: FoodKind, colors: AquariumColors): Color = when (kind) {
    FoodKind.PELLETS -> colors.food
    FoodKind.FLAKES -> colors.bubble
    FoodKind.KRILL -> colors.plant
}
