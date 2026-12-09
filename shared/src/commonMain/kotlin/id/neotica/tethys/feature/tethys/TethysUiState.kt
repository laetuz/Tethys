package id.neotica.tethys.feature.tethys

import androidx.compose.ui.unit.IntSize

data class TethysUiState(
    val sharkX: Float = 0f,
    val sharkY: Float = 0f,
    val velocityX: Float = 1.3f,
    val velocityY: Float = 0.3f,
    val bitingTimer: Float = 0f,
    val frameCount: Float = 0f,
    val fish: List<FishState> = emptyList(),
    val food: List<FoodState> = emptyList(),
    val bubbles: List<BubbleState> = emptyList(),
    val plants: List<PlantState> = emptyList(),
    val totalFishEaten: Int = 0,
    val themeIndex: Int = 0,
    val isDragging: Boolean = false,
    val hasInteracted: Boolean = false,
    val textSize: IntSize = IntSize.Zero
) {
    val isBiting: Boolean get() = bitingTimer > 0f
}

data class FishState(
    val x: Float,
    val y: Float,
    val velocityX: Float,
    val velocityY: Float,
    val alive: Boolean,
    val respawnTimer: Int = 0,
    val panicTimer: Int = 0
)

data class FoodState(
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
