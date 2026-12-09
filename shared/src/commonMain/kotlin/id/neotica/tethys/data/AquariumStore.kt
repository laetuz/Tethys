package id.neotica.tethys.data

data class AquariumProgress(
    val totalFishEaten: Int = 0,
    val themeIndex: Int = 0
)

interface AquariumStore {
    fun load(): AquariumProgress
    fun save(progress: AquariumProgress)
}
