package id.neotica.tethys.feature.tethys

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.neotica.tethys.data.AquariumProgress
import id.neotica.tethys.data.FoodKind
import id.neotica.tethys.data.PurchaseResult
import id.neotica.tethys.data.ShopItem
import id.neotica.tethys.data.ShopItemKind
import id.neotica.tethys.data.shopItems
import id.neotica.tethys.data.decodeAquariumProgress
import id.neotica.tethys.data.encodeAquariumProgress
import id.neotica.tethys.feature.lore.fishToNextLevel
import id.neotica.tethys.feature.lore.levelForFish
import id.neotica.tethys.feature.lore.loreBody
import id.neotica.tethys.feature.lore.loreCharacters
import id.neotica.tethys.feature.lore.loreEntries
import id.neotica.tethys.feature.lore.loreEntryLabel
import id.neotica.tethys.feature.lore.unlockedLoreCount
import id.neotica.tethys.ui.LocalBackupFileController
import id.neotica.tethys.ui.LocalWallpaperLauncher
import id.neotica.tethys.ui.theme.AquariumColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.random.Random

enum class AquariumPanel {
    STATS,
    LORE,
    MINIGAMES,
    SHOP,
    SETTINGS
}

fun formatSharkAge(millis: Long): String {
    val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
    return when {
        totalMinutes < 60L -> "${totalMinutes}m"
        totalMinutes < 24L * 60L -> "${totalMinutes / 60L}h ${totalMinutes % 60L}m"
        else -> "${totalMinutes / (24L * 60L)}d ${(totalMinutes % (24L * 60L)) / 60L}h"
    }
}

@Composable
fun AquariumFab(
    open: Boolean,
    hasNewBadge: Boolean,
    colors: AquariumColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Color.Black)
            .border(1.dp, colors.shark.copy(alpha = 0.6f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (open) "×" else "+",
            color = colors.shark,
            fontFamily = FontFamily.Monospace,
            fontSize = 20.sp
        )
        if (hasNewBadge && !open) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(colors.shark)
            )
        }
    }
}

@Composable
fun AquariumNavBar(
    foodTitle: String,
    foodCount: Int,
    feeding: Boolean,
    menuOpen: Boolean,
    hasNewBadge: Boolean,
    colors: AquariumColors,
    onFood: () -> Unit,
    onStore: () -> Unit,
    onGames: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(Color.Black)
            .border(1.dp, colors.shark.copy(alpha = 0.5f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavBarSegment(
            label = "$foodTitle \u00d7$foodCount",
            selected = feeding,
            accent = colors.food,
            colors = colors,
            onClick = onFood,
            modifier = Modifier.weight(1.25f)
        )
        NavBarDivider(colors)
        NavBarSegment(
            label = "STORE",
            selected = false,
            accent = colors.shark,
            colors = colors,
            onClick = onStore,
            modifier = Modifier.weight(1f)
        )
        NavBarDivider(colors)
        NavBarSegment(
            label = "GAMES",
            selected = false,
            accent = colors.shark,
            colors = colors,
            onClick = onGames,
            modifier = Modifier.weight(1f)
        )
        NavBarDivider(colors)
        Box(
            modifier = Modifier
                .weight(0.75f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            AquariumFab(
                open = menuOpen,
                hasNewBadge = hasNewBadge,
                colors = colors,
                onClick = onMenu,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

@Composable
fun AquariumFoodRow(
    foodStock: Map<FoodKind, Int>,
    selected: FoodKind,
    colors: AquariumColors,
    onSelect: (FoodKind) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(Color.Black)
            .border(1.dp, colors.shark.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FoodKind.entries.forEachIndexed { index, kind ->
                if (index > 0) NavBarDivider(colors)
                val isSelected = kind == selected
                Box(
                    modifier = Modifier
                        .width(112.dp)
                        .fillMaxHeight()
                        .background(
                            if (isSelected) colors.food.copy(alpha = 0.16f)
                            else Color.Transparent
                        )
                        .clickable { onSelect(kind) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${kind.glyph} ${kind.title} \u00d7${foodStock[kind] ?: 0}",
                        color = if (isSelected) colors.food else colors.shark.copy(alpha = 0.8f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun NavBarSegment(
    label: String,
    selected: Boolean,
    accent: Color,
    colors: AquariumColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accent else colors.shark.copy(alpha = 0.8f),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun NavBarDivider(colors: AquariumColors) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(colors.shark.copy(alpha = 0.25f))
    )
}

@Composable
fun AquariumMenu(
    colors: AquariumColors,
    loreLabel: String,
    loreHasNew: Boolean,
    onStats: () -> Unit,
    onLore: () -> Unit,
    onMinigames: () -> Unit,
    onShop: () -> Unit,
    onFullscreen: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(180.dp)
            .background(Color.Black)
            .border(1.dp, colors.shark.copy(alpha = 0.6f))
    ) {
        MenuRow("STATS", enabled = true, colors = colors, onClick = onStats)
        MenuRow(
            label = if (loreHasNew) "$loreLabel · NEW" else loreLabel,
            enabled = true,
            colors = colors,
            onClick = onLore
        )
        MenuRow("MINIGAMES", enabled = true, colors = colors, onClick = onMinigames)
        MenuRow("STORE", enabled = true, colors = colors, onClick = onShop)
        MenuRow("FULLSCREEN", enabled = true, colors = colors, onClick = onFullscreen)
        MenuRow("SETTINGS", enabled = true, colors = colors, onClick = onSettings)
    }
}

@Composable
private fun MenuRow(
    label: String,
    enabled: Boolean,
    colors: AquariumColors,
    onClick: () -> Unit
) {
    Text(
        text = label,
        color = colors.shark.copy(alpha = if (enabled) 0.9f else 0.35f),
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    )
}

@Composable
fun TerminalPanel(
    title: String,
    colors: AquariumColors,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose
                )
        )
        Column(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth(0.86f)
                .background(Color.Black)
                .border(1.dp, colors.shark.copy(alpha = 0.7f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "[ $title ]",
                    color = colors.shark,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp
                )
                Text(
                    text = "X",
                    color = colors.shark.copy(alpha = 0.7f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable(onClick = onClose)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun StatsPanel(
    fishEaten: Int,
    sharkAgeMillis: Long,
    coins: Int,
    colors: AquariumColors,
    onClose: () -> Unit,
    onShare: (() -> Unit)? = null
) {
    val level = levelForFish(fishEaten)
    val toNext = fishToNextLevel(fishEaten)
    TerminalPanel(title = "STATS", colors = colors, onClose = onClose) {
        StatRow("FISH EATEN", fishEaten.toString(), colors)
        StatRow("SHARK AGE", formatSharkAge(sharkAgeMillis), colors)
        StatRow("LEVEL", level.toString(), colors)
        StatRow("COINS", coins.toString(), colors)
        if (toNext != null) {
            StatRow("TO LV ${level + 1}", "$toNext FISH", colors)
        } else {
            StatRow("NEXT", "MAX", colors)
        }
        if (onShare != null) {
            Spacer(modifier = Modifier.height(8.dp))
            ActionRow(label = "SHARE SCORE", colors = colors, onClick = onShare)
        }
    }
}

@Composable
private fun StatRow(label: String, value: String, colors: AquariumColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = colors.shark.copy(alpha = 0.75f),
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp
        )
        Text(
            text = value,
            color = colors.shark,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp
        )
    }
}

@Composable
fun LorePanel(
    fishEaten: Int,
    sharkAgeMillis: Long,
    colors: AquariumColors,
    onClose: () -> Unit
) {
    val level = levelForFish(fishEaten)
    val unlocked = unlockedLoreCount(fishEaten)
    var tab by remember { mutableStateOf(LoreTab.STORY) }
    TerminalPanel(title = "LORE", colors = colors, onClose = onClose) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LoreTabButton(
                label = "STORY",
                selected = tab == LoreTab.STORY,
                colors = colors,
                onClick = { tab = LoreTab.STORY }
            )
            LoreTabButton(
                label = "CHARACTER",
                selected = tab == LoreTab.CHARACTER,
                colors = colors,
                onClick = { tab = LoreTab.CHARACTER }
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        when (tab) {
            LoreTab.STORY -> {
                Text(
                    text = "DEEP-SEA OBSERVATION FEED 7-B · LV $level · " +
                        "$unlocked/${loreEntries.size} DECLASSIFIED",
                    color = colors.shark.copy(alpha = 0.55f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    loreEntries.forEachIndexed { index, entry ->
                        val isUnlocked = level >= entry.unlockLevel
                        Text(
                            text = ">> ${loreEntryLabel(entry)} · LV ${entry.unlockLevel}",
                            color = colors.shark.copy(alpha = if (isUnlocked) 0.8f else 0.35f),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                        if (isUnlocked) {
                            Text(
                                text = entry.title,
                                color = colors.shark,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                            Text(
                                text = loreBody(entry, fishEaten, sharkAgeMillis),
                                color = colors.shark.copy(alpha = 0.85f),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        } else {
                            Text(
                                text = "[ SEALED — LV ${entry.unlockLevel} ]",
                                color = colors.shark.copy(alpha = 0.35f),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        }
                        if (index != loreEntries.lastIndex) {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }

            LoreTab.CHARACTER -> CharacterArchive(colors)
        }
    }
}

private enum class LoreTab {
    STORY,
    CHARACTER
}

@Composable
private fun LoreTabButton(
    label: String,
    selected: Boolean,
    colors: AquariumColors,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(
                if (selected) colors.shark.copy(alpha = 0.14f) else Color.Transparent
            )
            .border(
                1.dp,
                colors.shark.copy(alpha = if (selected) 0.7f else 0.25f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) colors.shark else colors.shark.copy(alpha = 0.5f),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun CharacterArchive(colors: AquariumColors) {
    if (loreCharacters.isEmpty()) {
        Text(
            text = "[ NO CHARACTERS ON FILE ]",
            color = colors.shark.copy(alpha = 0.5f),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
        return
    }
    val character = remember { loreCharacters.random() }
    var frame by remember(character.id) {
        mutableStateOf(character.frames.random())
    }
    LaunchedEffect(character.id) {
        while (isActive) {
            delay(Random.nextLong(2_200L, 3_800L))
            frame = character.frames.filter { it.id != frame.id }.random()
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 460.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "CHARACTER ${character.number.toString().padStart(3, '0')} · ${character.name}",
            color = colors.shark.copy(alpha = 0.6f),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp
        )
        Text(
            text = "POSE · ${frame.label}",
            color = colors.shark,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = frame.art,
            color = colors.shark,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            lineHeight = 12.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "THE ARCHIVE SHUFFLES ITSELF",
            color = colors.shark.copy(alpha = 0.35f),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp
        )
    }
}

@Composable
fun MiniGamesPanel(
    reefBest: Int,
    bubbleBest: Int,
    serpentBest: Int,
    duelBest: Int,
    pearlBest: Int,
    coins: Int,
    colors: AquariumColors,
    onPlayReefRun: () -> Unit,
    onPlayBubblePopper: () -> Unit,
    onPlayTidalSerpent: () -> Unit,
    onPlayDeepDuel: () -> Unit,
    onPlayPearlDive: () -> Unit,
    onClose: () -> Unit
) {
    TerminalPanel(title = "MINIGAMES", colors = colors, onClose = onClose) {
        Text(
            text = "COINS $coins",
            color = colors.shark.copy(alpha = 0.75f),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .heightIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
        ) {
            GameInfo(
                title = "REEF RUN",
                description = "Tap to swim through coral gaps.",
                bestText = "BEST $reefBest",
                colors = colors,
                onClick = onPlayReefRun
            )
            GameInfo(
                title = "BUBBLE POPPER",
                description = "Pop bubbles; avoid the angler lure.",
                bestText = "BEST $bubbleBest",
                colors = colors,
                onClick = onPlayBubblePopper
            )
            GameInfo(
                title = "TIDAL SERPENT",
                description = "Swipe to eat and grow without biting yourself.",
                bestText = "BEST $serpentBest",
                colors = colors,
                onClick = onPlayTidalSerpent
            )
            GameInfo(
                title = "DEEP DUEL",
                description = "Survive the waves, then bite the Angler Queen.",
                bestText = "BEST ${duelBest}s",
                colors = colors,
                onClick = onPlayDeepDuel
            )
            GameInfo(
                title = "PEARL DIVE",
                description = "Tap when the marker is in the pearl zone.",
                bestText = "BEST $pearlBest",
                colors = colors,
                onClick = onPlayPearlDive
            )
        }
    }
}

@Composable
private fun GameInfo(
    title: String,
    description: String,
    bestText: String,
    colors: AquariumColors,
    onClick: () -> Unit
) {
    ActionRow(label = title, colors = colors, onClick = onClick)
    Text(
        text = description,
        color = colors.shark.copy(alpha = 0.5f),
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        modifier = Modifier.padding(bottom = 2.dp)
    )
    Text(
        text = bestText,
        color = colors.shark.copy(alpha = 0.7f),
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        modifier = Modifier.padding(bottom = 10.dp)
    )
}

@Composable
fun ShopPanel(
    coins: Int,
    ownedItems: Set<String>,
    equippedItems: Set<String>,
    foodStock: Map<FoodKind, Int>,
    colors: AquariumColors,
    onBuy: (ShopItem) -> PurchaseResult,
    onToggleEquip: (ShopItem) -> Unit,
    onBuyFood: (FoodKind) -> PurchaseResult,
    onClose: () -> Unit
) {
    var message by remember { mutableStateOf<String?>(null) }
    TerminalPanel(title = "STORE", colors = colors, onClose = onClose) {
        Text(
            text = "COINS $coins",
            color = colors.shark.copy(alpha = 0.8f),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .heightIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "FOOD",
                color = colors.shark.copy(alpha = 0.55f),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
            )
            FoodKind.entries.forEach { kind ->
                ActionRow(
                    label = "${kind.title} \u00d7${kind.bundleSize} \u00b7 ${kind.price} \u00b7 HELD ${foodStock[kind] ?: 0}",
                    colors = colors,
                    onClick = {
                        when (onBuyFood(kind)) {
                            PurchaseResult.BOUGHT ->
                                message = "BOUGHT ${kind.title} \u00d7${kind.bundleSize}"
                            PurchaseResult.NOT_ENOUGH_COINS ->
                                message = "NEED ${kind.price - coins} MORE COINS"
                            PurchaseResult.FULL -> message = "${kind.title} POUCH FULL"
                            PurchaseResult.ALREADY_OWNED -> message = "ALREADY OWNED"
                        }
                    }
                )
            }
            ShopSection(
                title = "TANK DECOR",
                kind = ShopItemKind.DECORATION,
                coins = coins,
                ownedItems = ownedItems,
                equippedItems = equippedItems,
                colors = colors,
                onBuy = onBuy,
                onToggleEquip = onToggleEquip,
                onMessage = { message = it }
            )
            ShopSection(
                title = "ACCESSORY",
                kind = ShopItemKind.ACCESSORY,
                coins = coins,
                ownedItems = ownedItems,
                equippedItems = equippedItems,
                colors = colors,
                onBuy = onBuy,
                onToggleEquip = onToggleEquip,
                onMessage = { message = it }
            )
            ShopSection(
                title = "THEMES",
                kind = ShopItemKind.THEME,
                coins = coins,
                ownedItems = ownedItems,
                equippedItems = equippedItems,
                colors = colors,
                onBuy = onBuy,
                onToggleEquip = onToggleEquip,
                onMessage = { message = it }
            )
        }
        Text(
            text = message ?: " ",
            color = colors.shark.copy(alpha = 0.7f),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun ShopSection(
    title: String,
    kind: ShopItemKind,
    coins: Int,
    ownedItems: Set<String>,
    equippedItems: Set<String>,
    colors: AquariumColors,
    onBuy: (ShopItem) -> PurchaseResult,
    onToggleEquip: (ShopItem) -> Unit,
    onMessage: (String) -> Unit
) {
    Text(
        text = title,
        color = colors.shark.copy(alpha = 0.55f),
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
    )
    shopItems.filter { it.kind == kind }.forEach { item ->
        val owned = item.id in ownedItems
        val canEquip = kind == ShopItemKind.DECORATION || kind == ShopItemKind.ACCESSORY
        val equipped = canEquip && item.id in equippedItems
        val label = when {
            !owned -> "${item.title} · ${item.price}"
            equipped -> "${item.title} · EQUIPPED"
            else -> "${item.title} · OWNED"
        }
        ActionRow(
            label = label,
            colors = colors,
            onClick = {
                if (!owned) {
                    when (onBuy(item)) {
                        PurchaseResult.BOUGHT -> onMessage("BOUGHT ${item.title}")
                        PurchaseResult.ALREADY_OWNED -> onMessage("ALREADY OWNED")
                        PurchaseResult.NOT_ENOUGH_COINS ->
                            onMessage("NEED ${item.price - coins} MORE COINS")
                        PurchaseResult.FULL -> onMessage("PELLET POUCH FULL")
                    }
                } else if (canEquip) {
                    onToggleEquip(item)
                    onMessage(
                        if (equipped) "UNEQUIPPED ${item.title}"
                        else "EQUIPPED ${item.title}"
                    )
                } else {
                    onMessage("COLOR CYCLE IN SETTINGS")
                }
            }
        )
    }
}

fun decorationColor(id: String, colors: AquariumColors): Color = when (id) {
    "shell" -> colors.food
    "rock" -> colors.plant.copy(alpha = 0.6f)
    "coral" -> colors.plant
    "urchin" -> colors.bubble
    "starfish" -> colors.food
    else -> colors.shark
}

@Composable
fun SettingsPanel(
    progressProvider: () -> AquariumProgress,
    onRestore: (AquariumProgress) -> Unit,
    themeLabel: String,
    onCycleTheme: () -> Unit,
    colors: AquariumColors,
    onClose: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val backupFiles = LocalBackupFileController.current
    val wallpaperLauncher = LocalWallpaperLauncher.current
    var message by remember { mutableStateOf<String?>(null) }

    TerminalPanel(title = "SETTINGS", colors = colors, onClose = onClose) {
        Text(
            text = "DISPLAY",
            color = colors.shark.copy(alpha = 0.55f),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        ActionRow(
            label = "COLOR: $themeLabel",
            colors = colors,
            onClick = onCycleTheme
        )
        if (wallpaperLauncher.supported) {
            ActionRow(
                label = "SET LIVE WALLPAPER",
                colors = colors,
                onClick = {
                    message = if (wallpaperLauncher.openLiveWallpaperPreview()) {
                        "OPENING WALLPAPER PREVIEW"
                    } else {
                        "WALLPAPER PICKER UNAVAILABLE"
                    }
                }
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "DATA BACKUP",
            color = colors.shark.copy(alpha = 0.55f),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        ActionRow(
            label = "COPY BACKUP CODE",
            colors = colors,
            onClick = {
                val code = encodeAquariumProgress(progressProvider())
                clipboard.setText(AnnotatedString(code))
                message = "COPIED TO CLIPBOARD"
            }
        )
        ActionRow(
            label = "PASTE BACKUP CODE",
            colors = colors,
            onClick = {
                val text = clipboard.getText()?.text
                val restored = text?.let { decodeAquariumProgress(it) }
                if (restored == null) {
                    message = "INVALID CODE"
                } else {
                    onRestore(restored)
                    message = "RESTORED"
                }
            }
        )
        if (backupFiles.supported) {
            ActionRow(
                label = "EXPORT TO FILE",
                colors = colors,
                onClick = {
                    backupFiles.export(encodeAquariumProgress(progressProvider()))
                    message = "EXPORT OPENED"
                }
            )
            ActionRow(
                label = "IMPORT FROM FILE",
                colors = colors,
                onClick = {
                    backupFiles.import { text ->
                        val restored = text?.let { decodeAquariumProgress(it) }
                        if (restored == null) {
                            message = "IMPORT FAILED"
                        } else {
                            onRestore(restored)
                            message = "RESTORED FROM FILE"
                        }
                    }
                }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message ?: " ",
            color = colors.shark.copy(alpha = 0.7f),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun ActionRow(
    label: String,
    colors: AquariumColors,
    onClick: () -> Unit
) {
    Text(
        text = "> $label",
        color = colors.shark.copy(alpha = 0.9f),
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp)
    )
}
