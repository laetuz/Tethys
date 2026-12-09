package id.neotica.tethys.data

import android.content.Context

class AndroidAquariumStore(context: Context) : AquariumStore {
    private val prefs = context.getSharedPreferences("tethys_aquarium", Context.MODE_PRIVATE)

    override fun load(): AquariumProgress = AquariumProgress(
        totalFishEaten = prefs.getInt(KEY_FISH, 0),
        themeIndex = prefs.getInt(KEY_THEME, 0)
    )

    override fun save(progress: AquariumProgress) {
        prefs.edit()
            .putInt(KEY_FISH, progress.totalFishEaten)
            .putInt(KEY_THEME, progress.themeIndex)
            .apply()
    }

    private companion object {
        const val KEY_FISH = "total_fish_eaten"
        const val KEY_THEME = "theme_index"
    }
}
