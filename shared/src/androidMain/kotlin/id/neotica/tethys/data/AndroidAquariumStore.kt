package id.neotica.tethys.data

import android.content.Context

class AndroidAquariumStore(context: Context) : AquariumStore {
    private val prefs = context.getSharedPreferences("tethys_aquarium", Context.MODE_PRIVATE)

    override fun load(): AquariumProgress {
        val owned = prefs.getString(KEY_OWNED_ITEMS, "") ?: ""
        val equipped = prefs.getString(KEY_EQUIPPED_ITEMS, null) ?: owned
        return AquariumProgress(
        totalFishEaten = prefs.getInt(KEY_FISH, 0),
        themeIndex = prefs.getInt(KEY_THEME, 0),
        hunger = prefs.getFloat(KEY_HUNGER, 70f),
        joy = prefs.getFloat(KEY_JOY, 70f),
        energy = prefs.getFloat(KEY_ENERGY, 80f),
        bornAtMillis = prefs.getLong(KEY_BORN_AT, 0L),
        savedAtMillis = prefs.getLong(KEY_SAVED_AT, 0L),
        loreSeen = prefs.getInt(KEY_LORE_SEEN, 0),
        reefBest = prefs.getInt(KEY_REEF_BEST, 0),
        bubbleBest = prefs.getInt(KEY_BUBBLE_BEST, 0),
        serpentBest = prefs.getInt(KEY_SERPENT_BEST, 0),
        duelBest = prefs.getInt(KEY_DUEL_BEST, 0),
        pearlBest = prefs.getInt(KEY_PEARL_BEST, 0),
        coins = prefs.getInt(KEY_COINS, 0),
        ownedItems = owned,
        equippedItems = equipped,
        foodStock = prefs.getString(KEY_FOOD_STOCK, null)
            ?.takeIf { it.isNotBlank() }
            ?: legacyFoodStock(prefs.getInt(KEY_FOOD_COUNT, 0))
        )
    }

    override fun save(progress: AquariumProgress) {
        prefs.edit()
            .putInt(KEY_FISH, progress.totalFishEaten)
            .putInt(KEY_THEME, progress.themeIndex)
            .putFloat(KEY_HUNGER, progress.hunger)
            .putFloat(KEY_JOY, progress.joy)
            .putFloat(KEY_ENERGY, progress.energy)
            .putLong(KEY_BORN_AT, progress.bornAtMillis)
            .putLong(KEY_SAVED_AT, progress.savedAtMillis)
            .putInt(KEY_LORE_SEEN, progress.loreSeen)
            .putInt(KEY_REEF_BEST, progress.reefBest)
            .putInt(KEY_BUBBLE_BEST, progress.bubbleBest)
            .putInt(KEY_SERPENT_BEST, progress.serpentBest)
            .putInt(KEY_DUEL_BEST, progress.duelBest)
            .putInt(KEY_PEARL_BEST, progress.pearlBest)
            .putInt(KEY_COINS, progress.coins)
            .putString(KEY_OWNED_ITEMS, progress.ownedItems)
            .putString(KEY_EQUIPPED_ITEMS, progress.equippedItems)
            .putString(KEY_FOOD_STOCK, progress.foodStock)
            .putInt(
                KEY_FOOD_COUNT,
                parseFoodStock(progress.foodStock)[FoodKind.PELLETS] ?: 0
            )
            .apply()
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
