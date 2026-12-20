package id.neotica.tethys.feature.tethys

import androidx.compose.ui.unit.IntSize
import id.neotica.tethys.data.AquariumProgress
import id.neotica.tethys.data.AquariumStore
import kotlin.math.hypot
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

class FishSpreadTest {
    private val sizes = mapOf(
        FishSpecies.MINNOW to (42f to 22f),
        FishSpecies.TUNA to (60f to 32f),
        FishSpecies.PUFFER to (46f to 30f),
        FishSpecies.ANGLER to (50f to 28f)
    )

    private class FakeStore(private val progress: AquariumProgress) : AquariumStore {
        override fun load(): AquariumProgress = progress
        override fun save(progress: AquariumProgress) = Unit
    }

    @Test
    fun idleFishDoNotCollapseIntoOnePoint() {
        val store = FakeStore(
            AquariumProgress(
                totalFishEaten = 40,
                bornAtMillis = 1_000L,
                savedAtMillis = System.currentTimeMillis()
            )
        )
        val vm = TethysViewModel(store, Random(1))
        vm.setSpeciesSizes(sizes)
        vm.updateTextSize(IntSize(459, 144))
        vm.setBounds(1080f, 2200f, 283.5f)

        var maxCluster = 0
        var occupiedCellTotal = 0
        var samples = 0

        repeat(3000) { frame ->
            vm.tick()
            if (frame >= 1000 && frame % 30 == 0) {
                val centers = vm.uiState.value.fish
                    .filter { it.alive }
                    .map { fish ->
                        val (w, h) = sizes.getValue(fish.species)
                        (fish.x + w / 2f) to (fish.y + h / 2f)
                    }
                val frameMax = centers.maxOfOrNull { center ->
                    centers.count { other ->
                        hypot(center.first - other.first, center.second - other.second) < 80f
                    }
                } ?: 0
                if (frameMax > maxCluster) maxCluster = frameMax
                val cells = centers.map { center ->
                    val col = ((center.first / 1080f) * 3f).toInt().coerceIn(0, 2)
                    val row = ((center.second / 2200f) * 3f).toInt().coerceIn(0, 2)
                    col + row * 3
                }.distinct().size
                occupiedCellTotal += cells
                samples++
            }
        }

        val averageCells = if (samples > 0) occupiedCellTotal.toFloat() / samples else 0f
        println("FishSpreadTest maxCluster=$maxCluster averageCells=$averageCells")
        assertTrue(maxCluster <= 9, "Fish clustered: $maxCluster fish within 80px")
        assertTrue(averageCells >= 4f, "Fish did not spread: $averageCells cells occupied")
    }
}
