package id.neotica.tethys.data

import java.io.File
import java.util.Properties

class DesktopAquariumStore(
    private val file: File = File(System.getProperty("user.home"), ".tethys/aquarium.properties")
) : AquariumStore {

    override fun load(): AquariumProgress {
        if (!file.exists()) return AquariumProgress()
        return runCatching {
            val properties = Properties().apply {
                file.inputStream().use { load(it) }
            }
            val owned = properties.getProperty(KEY_OWNED_ITEMS) ?: ""
            val equipped = properties.getProperty(KEY_EQUIPPED_ITEMS) ?: owned
            AquariumProgress(
                totalFishEaten = properties.getProperty(KEY_FISH)?.toIntOrNull() ?: 0,
                themeIndex = properties.getProperty(KEY_THEME)?.toIntOrNull() ?: 0,
                hunger = properties.getProperty(KEY_HUNGER)?.toFloatOrNull() ?: 70f,
                joy = properties.getProperty(KEY_JOY)?.toFloatOrNull() ?: 70f,
                energy = properties.getProperty(KEY_ENERGY)?.toFloatOrNull() ?: 80f,
                bornAtMillis = properties.getProperty(KEY_BORN_AT)?.toLongOrNull() ?: 0L,
                savedAtMillis = properties.getProperty(KEY_SAVED_AT)?.toLongOrNull() ?: 0L,
                loreSeen = properties.getProperty(KEY_LORE_SEEN)?.toIntOrNull() ?: 0,
                reefBest = properties.getProperty(KEY_REEF_BEST)?.toIntOrNull() ?: 0,
                bubbleBest = properties.getProperty(KEY_BUBBLE_BEST)?.toIntOrNull() ?: 0,
                serpentBest = properties.getProperty(KEY_SERPENT_BEST)?.toIntOrNull() ?: 0,
                duelBest = properties.getProperty(KEY_DUEL_BEST)?.toIntOrNull() ?: 0,
                pearlBest = properties.getProperty(KEY_PEARL_BEST)?.toIntOrNull() ?: 0,
                coins = properties.getProperty(KEY_COINS)?.toIntOrNull() ?: 0,
                ownedItems = owned,
                equippedItems = equipped,
                foodStock = properties.getProperty(KEY_FOOD_STOCK)
                    ?.takeIf { it.isNotBlank() }
                    ?: legacyFoodStock(
                        properties.getProperty(KEY_FOOD_COUNT)?.toIntOrNull() ?: 0
                    )
            )
        }.getOrDefault(AquariumProgress())
    }

    override fun save(progress: AquariumProgress) {
        runCatching {
            file.parentFile?.mkdirs()
            val properties = Properties().apply {
                setProperty(KEY_FISH, progress.totalFishEaten.toString())
                setProperty(KEY_THEME, progress.themeIndex.toString())
                setProperty(KEY_HUNGER, progress.hunger.toString())
                setProperty(KEY_JOY, progress.joy.toString())
                setProperty(KEY_ENERGY, progress.energy.toString())
                setProperty(KEY_BORN_AT, progress.bornAtMillis.toString())
                setProperty(KEY_SAVED_AT, progress.savedAtMillis.toString())
                setProperty(KEY_LORE_SEEN, progress.loreSeen.toString())
                setProperty(KEY_REEF_BEST, progress.reefBest.toString())
                setProperty(KEY_BUBBLE_BEST, progress.bubbleBest.toString())
                setProperty(KEY_SERPENT_BEST, progress.serpentBest.toString())
                setProperty(KEY_DUEL_BEST, progress.duelBest.toString())
                setProperty(KEY_PEARL_BEST, progress.pearlBest.toString())
                setProperty(KEY_COINS, progress.coins.toString())
                setProperty(KEY_OWNED_ITEMS, progress.ownedItems)
                setProperty(KEY_EQUIPPED_ITEMS, progress.equippedItems)
                setProperty(KEY_FOOD_STOCK, progress.foodStock)
                setProperty(
                    KEY_FOOD_COUNT,
                    (parseFoodStock(progress.foodStock)[FoodKind.PELLETS] ?: 0).toString()
                )
            }
            file.outputStream().use { properties.store(it, "Tethys aquarium progress") }
        }
    }

    private companion object {
        const val KEY_FISH = "total_fish_eaten"
        const val KEY_THEME = "theme_index"
        const val KEY_HUNGER = "hunger"
        const val KEY_JOY = "joy"
        const val KEY_ENERGY = "energy"
        const val KEY_BORN_AT = "born_at_millis"
        const val KEY_SAVED_AT = "saved_at_millis"
        const val KEY_LORE_SEEN = "lore_seen"
        const val KEY_REEF_BEST = "reef_best"
        const val KEY_BUBBLE_BEST = "bubble_best"
        const val KEY_SERPENT_BEST = "serpent_best"
        const val KEY_DUEL_BEST = "duel_best"
        const val KEY_PEARL_BEST = "pearl_best"
        const val KEY_COINS = "coins"
        const val KEY_OWNED_ITEMS = "owned_items"
        const val KEY_EQUIPPED_ITEMS = "equipped_items"
        const val KEY_FOOD_STOCK = "food_stock"
        const val KEY_FOOD_COUNT = "food_count"
    }
}
