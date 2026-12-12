package id.neotica.tethys.data

data class AquariumProgress(
    val totalFishEaten: Int = 0,
    val themeIndex: Int = 0,
    val hunger: Float = 70f,
    val joy: Float = 70f,
    val energy: Float = 80f,
    val bornAtMillis: Long = 0L,
    val savedAtMillis: Long = 0L,
    val loreSeen: Int = 0,
    val reefBest: Int = 0,
    val bubbleBest: Int = 0,
    val serpentBest: Int = 0,
    val duelBest: Int = 0,
    val pearlBest: Int = 0,
    val coins: Int = 0,
    val ownedItems: String = "",
    val equippedItems: String = "",
    val foodStock: String = ""
)

interface AquariumStore {
    fun load(): AquariumProgress
    fun save(progress: AquariumProgress)
}
