package id.neotica.tethys.data

enum class FoodKind(
    val id: String,
    val title: String,
    val glyph: String,
    val bundleSize: Int,
    val price: Int,
    val satietyGain: Float,
    val joyGain: Float,
    val eatenByFish: Boolean = true
) {
    PELLETS("pellets", "PELLETS", "\u2022", 5, 5, 18f, 2f),
    FLAKES("flakes", "FLAKES", "*", 5, 8, 6f, 10f),
    KRILL("krill", "KRILL", "~", 3, 9, 30f, 1f),
    MINNOW("minnow", "MINNOW", "><>", 3, 6, 10f, 8f, eatenByFish = false),
    TUNA("tuna", "TUNA", "<><", 2, 10, 24f, 4f, eatenByFish = false),
    PUFFER("puffer", "PUFFER", "<o>", 1, 12, 16f, 14f, eatenByFish = false);

    companion object {
        val default: FoodKind = PELLETS

        fun fromId(value: String): FoodKind? = entries.firstOrNull { it.id == value }
    }
}

const val MAX_FOOD_STOCK = 999

fun emptyFoodStock(): Map<FoodKind, Int> = FoodKind.entries.associateWith { 0 }

fun parseFoodStock(value: String): Map<FoodKind, Int> {
    val stock = emptyFoodStock().toMutableMap()
    if (value.isBlank()) return stock
    value.split(',').forEach { part ->
        val index = part.indexOf(':')
        if (index <= 0) return@forEach
        val kind = FoodKind.fromId(part.substring(0, index).trim()) ?: return@forEach
        val count = part.substring(index + 1).trim().toIntOrNull() ?: return@forEach
        stock[kind] = count.coerceIn(0, MAX_FOOD_STOCK)
    }
    return stock
}

fun encodeFoodStock(stock: Map<FoodKind, Int>): String =
    FoodKind.entries.joinToString(",") { kind ->
        "${kind.id}:${(stock[kind] ?: 0).coerceIn(0, MAX_FOOD_STOCK)}"
    }

fun legacyFoodStock(count: Int): String =
    if (count <= 0) "" else encodeFoodStock(mapOf(FoodKind.PELLETS to count))
