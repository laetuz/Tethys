package id.neotica.tethys.feature.tethys

import androidx.compose.ui.unit.IntSize
import id.neotica.tethys.data.FoodKind

enum class SharkMood {
    HAPPY,
    HUNGRY,
    BORED,
    SLEEPY,
    ANGRY
}

enum class EggPhase {
    INTACT,
    CRACKING,
    HATCHED
}

data class TethysUiState(
    val sharkX: Float = 0f,
    val sharkY: Float = 0f,
    val velocityX: Float = 1.3f,
    val velocityY: Float = 0.3f,
    val bitingTimer: Float = 0f,
    val frameCount: Float = 0f,
    val fish: List<FishState> = emptyList(),
    val food: List<FoodState> = emptyList(),
    val ripples: List<GlassRippleState> = emptyList(),
    val bubbles: List<BubbleState> = emptyList(),
    val plants: List<PlantState> = emptyList(),
    val totalFishEaten: Int = 0,
    val themeIndex: Int = 0,
    val bornAtMillis: Long = 0L,
    val isDragging: Boolean = false,
    val hasInteracted: Boolean = false,
    val textSize: IntSize = IntSize.Zero,
    val hunger: Float = 70f,
    val joy: Float = 70f,
    val energy: Float = 80f,
    val mood: SharkMood = SharkMood.HAPPY,
    val thought: String? = null,
    val thoughtTimer: Int = 0,
    val thoughtCooldown: Int = 0,
    val petCooldown: Int = 0,
    val eggPhase: EggPhase = EggPhase.HATCHED,
    val crackTimer: Int = 0,
    val eggX: Float = 0f,
    val eggY: Float = 0f,
    val eggWidth: Float = 0f,
    val eggHeight: Float = 0f,
    val loreSeen: Int = 0,
    val reefBest: Int = 0,
    val bubbleBest: Int = 0,
    val serpentBest: Int = 0,
    val duelBest: Int = 0,
    val pearlBest: Int = 0,
    val coins: Int = 0,
    val ownedItems: Set<String> = emptySet(),
    val equippedItems: Set<String> = emptySet(),
    val foodStock: Map<FoodKind, Int> = emptyMap(),
    val angerTimer: Int = 0
) {
    fun foodCount(kind: FoodKind): Int = foodStock[kind] ?: 0

    val isBiting: Boolean get() = bitingTimer > 0f
}

data class FishState(
    val species: FishSpecies,
    val x: Float,
    val y: Float,
    val velocityX: Float,
    val velocityY: Float,
    val alive: Boolean,
    val respawnTimer: Int = 0,
    val panicTimer: Int = 0,
    val puffedTimer: Int = 0,
    val eatingTimer: Int = 0,
    val wanderTimer: Int = 0,
    val huntCooldown: Int = 0,
    val roamX: Float = 0f,
    val roamY: Float = 0f
)

data class FoodState(
    val x: Float,
    val y: Float,
    val spawnFrame: Float,
    val kind: FoodKind = FoodKind.PELLETS
)

data class GlassRippleState(
    val x: Float,
    val y: Float,
    val spawnFrame: Float
)

data class BubbleState(
    val x: Float,
    val y: Float,
    val speed: Float
)

data class PlantState(
    val x: Float,
    val height: Float,
    val glyphVariant: Int,
    val phase: Float
)
