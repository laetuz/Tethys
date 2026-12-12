package id.neotica.tethys.data

import id.neotica.tethys.utils.nowMillis

private const val PREFIX = "tethys1"
private const val THEME_COUNT = 6

fun encodeAquariumProgress(progress: AquariumProgress): String = buildString {
    append(PREFIX)
    append(";f=").append(progress.totalFishEaten)
    append(";t=").append(progress.themeIndex)
    append(";hu=").append(progress.hunger)
    append(";jo=").append(progress.joy)
    append(";en=").append(progress.energy)
    append(";b=").append(progress.bornAtMillis)
    append(";ls=").append(progress.loreSeen)
    append(";rb=").append(progress.reefBest)
    append(";bb=").append(progress.bubbleBest)
    append(";sb=").append(progress.serpentBest)
    append(";db=").append(progress.duelBest)
    append(";pb=").append(progress.pearlBest)
    append(";c=").append(progress.coins)
    append(";ow=").append(progress.ownedItems)
    append(";eq=").append(progress.equippedItems)
    append(";fs=").append(progress.foodStock)
    append(";fd=").append(parseFoodStock(progress.foodStock)[FoodKind.PELLETS] ?: 0)
}

fun decodeAquariumProgress(code: String): AquariumProgress? {
    val trimmed = code.trim()
    if (!trimmed.startsWith("$PREFIX;")) return null
    val fields = trimmed.removePrefix("$PREFIX;")
        .split(';')
        .mapNotNull { part ->
            val index = part.indexOf('=')
            if (index <= 0) null else part.substring(0, index) to part.substring(index + 1)
        }
        .toMap()

    val fish = fields["f"]?.toIntOrNull() ?: return null
    val theme = fields["t"]?.toIntOrNull() ?: return null
    val hunger = fields["hu"]?.toFloatOrNull() ?: return null
    val joy = fields["jo"]?.toFloatOrNull() ?: return null
    val energy = fields["en"]?.toFloatOrNull() ?: return null
    val born = fields["b"]?.toLongOrNull() ?: 0L
    val loreSeen = (fields["ls"]?.toIntOrNull() ?: 0).coerceAtLeast(0)
    val reefBest = (fields["rb"]?.toIntOrNull() ?: 0).coerceAtLeast(0)
    val bubbleBest = (fields["bb"]?.toIntOrNull() ?: 0).coerceAtLeast(0)
    val serpentBest = (fields["sb"]?.toIntOrNull() ?: 0).coerceAtLeast(0)
    val duelBest = (fields["db"]?.toIntOrNull() ?: 0).coerceAtLeast(0)
    val pearlBest = (fields["pb"]?.toIntOrNull() ?: 0).coerceAtLeast(0)
    val coins = (fields["c"]?.toIntOrNull() ?: 0).coerceAtLeast(0)
    val ownedItems = fields["ow"] ?: ""
    val equippedItems = if (fields.containsKey("eq")) fields["eq"] ?: "" else ownedItems
    val stockField = fields["fs"]
    val legacyPellets = (fields["fd"]?.toIntOrNull() ?: 0).coerceIn(0, MAX_FOOD_STOCK)
    val foodStock = encodeFoodStock(
        if (!stockField.isNullOrBlank()) {
            parseFoodStock(stockField)
        } else {
            parseFoodStock(legacyFoodStock(legacyPellets))
        }
    )
    val owned = parseOwnedItems(ownedItems)
    val normalizedTheme = ((theme % THEME_COUNT) + THEME_COUNT) % THEME_COUNT
    val safeTheme = if (isThemeOwned(normalizedTheme, owned)) normalizedTheme else 0
    if (fish < 0) return null

    return AquariumProgress(
        totalFishEaten = fish,
        themeIndex = safeTheme,
        hunger = hunger.coerceIn(0f, 100f),
        joy = joy.coerceIn(0f, 100f),
        energy = energy.coerceIn(0f, 100f),
        bornAtMillis = born.coerceAtLeast(0L),
        savedAtMillis = nowMillis(),
        loreSeen = loreSeen,
        reefBest = reefBest,
        bubbleBest = bubbleBest,
        serpentBest = serpentBest,
        duelBest = duelBest,
        pearlBest = pearlBest,
        coins = coins,
        ownedItems = ownedItems,
        equippedItems = equippedItems,
        foodStock = foodStock
    )
}
