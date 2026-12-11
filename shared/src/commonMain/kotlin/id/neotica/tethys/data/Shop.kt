package id.neotica.tethys.data

enum class ShopItemKind {
    DECORATION,
    ACCESSORY,
    THEME
}

data class ShopItem(
    val id: String,
    val title: String,
    val price: Int,
    val kind: ShopItemKind,
    val themeIndex: Int? = null
)

val shopItems: List<ShopItem> = listOf(
    ShopItem("shell", "SHELL", 15, ShopItemKind.DECORATION),
    ShopItem("rock", "ROCK", 20, ShopItemKind.DECORATION),
    ShopItem("coral", "CORAL", 25, ShopItemKind.DECORATION),
    ShopItem("urchin", "URCHIN", 30, ShopItemKind.DECORATION),
    ShopItem("starfish", "STARFISH", 35, ShopItemKind.DECORATION),
    ShopItem("crown", "SHARK CROWN", 50, ShopItemKind.ACCESSORY),
    ShopItem("theme_ice", "ICE THEME", 60, ShopItemKind.THEME, themeIndex = 3),
    ShopItem("theme_magma", "MAGMA THEME", 60, ShopItemKind.THEME, themeIndex = 4),
    ShopItem("theme_abyss", "ABYSS THEME", 80, ShopItemKind.THEME, themeIndex = 5)
)

enum class PurchaseResult {
    BOUGHT,
    ALREADY_OWNED,
    NOT_ENOUGH_COINS,
    FULL
}

const val FREE_THEME_COUNT = 3

const val PELLET_BUNDLE_SIZE = 5
const val PELLET_PRICE = 5
const val MAX_PELLETS = 999

fun parseOwnedItems(value: String): Set<String> =
    value.split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()

fun ownedItemsString(items: Set<String>): String = items.sorted().joinToString(",")

fun isThemeOwned(themeIndex: Int, ownedItems: Set<String>): Boolean =
    themeIndex < FREE_THEME_COUNT ||
        shopItems.any { it.kind == ShopItemKind.THEME && it.themeIndex == themeIndex && it.id in ownedItems }
