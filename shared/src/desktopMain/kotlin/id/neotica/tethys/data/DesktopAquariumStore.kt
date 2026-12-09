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
            AquariumProgress(
                totalFishEaten = properties.getProperty(KEY_FISH)?.toIntOrNull() ?: 0,
                themeIndex = properties.getProperty(KEY_THEME)?.toIntOrNull() ?: 0
            )
        }.getOrDefault(AquariumProgress())
    }

    override fun save(progress: AquariumProgress) {
        runCatching {
            file.parentFile?.mkdirs()
            val properties = Properties().apply {
                setProperty(KEY_FISH, progress.totalFishEaten.toString())
                setProperty(KEY_THEME, progress.themeIndex.toString())
            }
            file.outputStream().use { properties.store(it, "Tethys aquarium progress") }
        }
    }

    private companion object {
        const val KEY_FISH = "total_fish_eaten"
        const val KEY_THEME = "theme_index"
    }
}
