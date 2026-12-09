package id.neotica.tethys.feature.tethys

import androidx.compose.ui.unit.IntSize
import id.neotica.tethys.data.AquariumProgress
import id.neotica.tethys.data.AquariumStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class TethysViewModel(private val store: AquariumStore) {
    private val _uiState = MutableStateFlow(TethysUiState())
    val uiState: StateFlow<TethysUiState> = _uiState.asStateFlow()

    private var maxWidthPx = 0f
    private var maxHeightPx = 0f
    private var initialized = false
    private var dragLastX = 0f
    private var dragLastY = 0f

    init {
        val progress = store.load()
        _uiState.value = _uiState.value.copy(
            totalFishEaten = progress.totalFishEaten,
            themeIndex = progress.themeIndex
        )
    }

    fun setBounds(widthPx: Float, heightPx: Float) {
        maxWidthPx = widthPx
        maxHeightPx = heightPx
        if (!initialized && widthPx > 0 && heightPx > 0) {
            initialized = true
            val spacing = maxWidthPx / (TethysConfig.FISH_COUNT + 1)
            _uiState.value = _uiState.value.copy(
                sharkX = maxWidthPx / 2f,
                sharkY = maxHeightPx / 2f,
                fish = List(TethysConfig.FISH_COUNT) { i ->
                    newFish(
                        x = spacing * (i + 1),
                        y = maxHeightPx * (0.2f + 0.6f * i / TethysConfig.FISH_COUNT)
                    )
                },
                plants = List(TethysConfig.PLANT_INITIAL) { i ->
                    PlantState(
                        x = maxWidthPx * (i + 0.5f) / TethysConfig.PLANT_INITIAL +
                            (Random.nextFloat() - 0.5f) * 24f,
                        height = 40f + Random.nextFloat() * 60f,
                        glyphVariant = Random.nextInt(3),
                        phase = Random.nextFloat() * 6.2832f
                    )
                }
            )
        }
    }

    fun tick() {
        val s = _uiState.value
        if (!initialized) return

        val tw = s.textSize.width.toFloat()
        val th = s.textSize.height.toFloat()
        val frame = s.frameCount + 1f
        val fleeRadius = maxOf(TethysConfig.FLEE_RADIUS, tw * 0.6f)

        val food = s.food.filter { frame - it.spawnFrame < TethysConfig.FOOD_LIFETIME_FRAMES }

        var x = s.sharkX
        var y = s.sharkY
        var vx = s.velocityX
        var vy = s.velocityY

        if (!s.isDragging) {
            val target = food.minByOrNull { d2(s.sharkX + tw / 2f, s.sharkY + th / 2f, it.x, it.y) }
            if (target != null) {
                val dx = target.x - (s.sharkX + tw / 2f)
                val dy = target.y - (s.sharkY + th / 2f)
                val len = hypot(dx, dy).coerceAtLeast(1f)
                vx += dx / len * TethysConfig.SHARK_CHASE_ACCEL
                vy += dy / len * TethysConfig.SHARK_CHASE_ACCEL
            } else {
                vy += sin(frame * 0.08f) * 0.5f
            }

            val speed = hypot(vx, vy)
            if (speed > TethysConfig.SHARK_MAX_SPEED) {
                vx = vx / speed * TethysConfig.SHARK_MAX_SPEED
                vy = vy / speed * TethysConfig.SHARK_MAX_SPEED
            }

            x += vx
            y += vy

            if (x + tw > maxWidthPx) {
                vx = -vx
                x = (maxWidthPx - tw).coerceAtLeast(0f)
            } else if (x < 0f) {
                vx = -vx
                x = 0f
            }

            if (y + th > maxHeightPx) {
                vy = -vy
                y = (maxHeightPx - th).coerceAtLeast(0f)
            } else if (y < 0f) {
                vy = -vy
                y = 0f
            }
        }

        val sharkCenterX = x + tw / 2f
        val sharkCenterY = y + th / 2f

        val remainingFood = food.filterNot { f ->
            hypot(f.x - sharkCenterX, f.y - sharkCenterY) < TethysConfig.SHARK_EAT_RADIUS
        }
        val ateFood = remainingFood.size < food.size

        val moved = s.fish.map { f ->
            if (!f.alive) {
                val next = f.copy(respawnTimer = f.respawnTimer - 1)
                if (next.respawnTimer <= 0) {
                    val edge = Random.nextInt(4)
                    val (fx, fy) = when (edge) {
                        0 -> Pair(Random.nextFloat() * maxWidthPx, -TethysConfig.FISH_H)
                        1 -> Pair(Random.nextFloat() * maxWidthPx, maxHeightPx + TethysConfig.FISH_H)
                        2 -> Pair(-TethysConfig.FISH_W, Random.nextFloat() * maxHeightPx)
                        else -> Pair(maxWidthPx + TethysConfig.FISH_W, Random.nextFloat() * maxHeightPx)
                    }
                    newFish(fx, fy)
                } else {
                    next
                }
            } else {
                steerFish(f, s.fish, food, sharkCenterX, sharkCenterY, fleeRadius)
            }
        }

        var eatenCount = 0
        val collided = moved.map { f ->
            if (!f.alive) return@map f
            if (x < f.x + TethysConfig.FISH_W && x + tw > f.x &&
                y < f.y + TethysConfig.FISH_H && y + th > f.y
            ) {
                eatenCount++
                f.copy(alive = false, respawnTimer = TethysConfig.RESPAWN_DELAY_FRAMES, panicTimer = 0)
            } else {
                f
            }
        }

        val totalFishEaten = s.totalFishEaten + eatenCount
        if (eatenCount > 0) {
            store.save(AquariumProgress(totalFishEaten, s.themeIndex))
        }

        val bitingTimer = when {
            eatenCount > 0 || ateFood -> TethysConfig.BITE_DURATION_FRAMES.toFloat()
            else -> (s.bitingTimer - 1f).coerceAtLeast(0f)
        }

        var bubbles = s.bubbles.mapNotNull { b ->
            val ny = b.y - b.speed
            if (ny < -12f) {
                null
            } else {
                b.copy(y = ny, x = b.x + sin(ny * 0.04f) * 0.15f)
            }
        }
        if (frame.toInt() % TethysConfig.BUBBLE_SPAWN_INTERVAL == 0 &&
            bubbles.size < TethysConfig.MAX_BUBBLES
        ) {
            bubbles = bubbles + BubbleState(
                x = Random.nextFloat() * maxWidthPx,
                y = maxHeightPx + 10f,
                speed = TethysConfig.BUBBLE_SPEED_MIN +
                    Random.nextFloat() * (TethysConfig.BUBBLE_SPEED_MAX - TethysConfig.BUBBLE_SPEED_MIN)
            )
        }

        _uiState.value = s.copy(
            sharkX = x,
            sharkY = y,
            velocityX = vx,
            velocityY = vy,
            frameCount = frame,
            fish = collided,
            food = remainingFood,
            bubbles = bubbles,
            bitingTimer = bitingTimer,
            totalFishEaten = totalFishEaten
        )
    }

    private fun steerFish(
        f: FishState,
        allFish: List<FishState>,
        food: List<FoodState>,
        sharkCenterX: Float,
        sharkCenterY: Float,
        fleeRadius: Float
    ): FishState {
        var fvx = f.velocityX
        var fvy = f.velocityY
        val cx = f.x + TethysConfig.FISH_W / 2f
        val cy = f.y + TethysConfig.FISH_H / 2f

        val sharkDx = cx - sharkCenterX
        val sharkDy = cy - sharkCenterY
        val sharkDist = hypot(sharkDx, sharkDy)
        if (sharkDist < fleeRadius && sharkDist > 0.001f) {
            val strength = (1f - sharkDist / fleeRadius) * TethysConfig.FLEE_ACCEL
            fvx += sharkDx / sharkDist * strength
            fvy += sharkDy / sharkDist * strength
        }

        val foodTarget = food.minByOrNull { d2(cx, cy, it.x, it.y) }
        if (foodTarget != null) {
            val foodDx = foodTarget.x - cx
            val foodDy = foodTarget.y - cy
            val foodDist = hypot(foodDx, foodDy)
            if (foodDist < TethysConfig.FISH_SEEK_RADIUS && foodDist > 0.001f) {
                fvx += foodDx / foodDist * TethysConfig.FISH_SEEK_ACCEL
                fvy += foodDy / foodDist * TethysConfig.FISH_SEEK_ACCEL
            }
        }

        var separationX = 0f
        var separationY = 0f
        var cohesionX = 0f
        var cohesionY = 0f
        var alignmentX = 0f
        var alignmentY = 0f
        var neighbors = 0
        for (other in allFish) {
            if (other === f || !other.alive) continue
            val ox = other.x + TethysConfig.FISH_W / 2f
            val oy = other.y + TethysConfig.FISH_H / 2f
            val dist = hypot(cx - ox, cy - oy)
            if (dist < TethysConfig.SCHOOL_RADIUS && dist > 0.001f) {
                neighbors++
                cohesionX += ox
                cohesionY += oy
                alignmentX += other.velocityX
                alignmentY += other.velocityY
                if (dist < TethysConfig.SCHOOL_RADIUS * 0.4f) {
                    separationX += (cx - ox) / dist
                    separationY += (cy - oy) / dist
                }
            }
        }
        if (neighbors > 0) {
            cohesionX = cohesionX / neighbors - cx
            cohesionY = cohesionY / neighbors - cy
            fvx += cohesionX * TethysConfig.SCHOOL_COHESION +
                separationX * TethysConfig.SCHOOL_SEPARATION +
                (alignmentX / neighbors) * TethysConfig.SCHOOL_ALIGNMENT
            fvy += cohesionY * TethysConfig.SCHOOL_COHESION +
                separationY * TethysConfig.SCHOOL_SEPARATION +
                (alignmentY / neighbors) * TethysConfig.SCHOOL_ALIGNMENT
        }

        val speed = hypot(fvx, fvy)
        val maxSpeed = if (f.panicTimer > 0) TethysConfig.FLEE_MAX_SPEED else TethysConfig.FISH_MAX_SPEED
        if (speed > maxSpeed) {
            fvx = fvx / speed * maxSpeed
            fvy = fvy / speed * maxSpeed
        }

        var fx = f.x + fvx
        var fy = f.y + fvy
        if (fx + TethysConfig.FISH_W > maxWidthPx || fx < 0f) fvx = -fvx
        if (fy + TethysConfig.FISH_H > maxHeightPx || fy < 0f) fvy = -fvy

        return f.copy(
            x = fx,
            y = fy,
            velocityX = fvx,
            velocityY = fvy,
            panicTimer = (f.panicTimer - 1).coerceAtLeast(0)
        )
    }

    fun tap(x: Float, y: Float) {
        val s = _uiState.value
        val tw = s.textSize.width.toFloat()
        val th = s.textSize.height.toFloat()

        if (x >= s.sharkX && x <= s.sharkX + tw && y >= s.sharkY && y <= s.sharkY + th) {
            bite()
            return
        }

        val fishHit = s.fish.any { f ->
            f.alive &&
                x >= f.x - 4f && x <= f.x + TethysConfig.FISH_W + 4f &&
                y >= f.y - 4f && y <= f.y + TethysConfig.FISH_H + 4f
        }
        if (fishHit) {
            scareFishAt(x, y)
            return
        }

        dropFood(x, y)
    }

    fun bite() {
        _uiState.value = _uiState.value.copy(bitingTimer = TethysConfig.BITE_DURATION_FRAMES.toFloat())
    }

    fun dropFood(x: Float, y: Float) {
        val s = _uiState.value
        val food = (s.food + FoodState(x, y, s.frameCount))
            .takeLast(TethysConfig.MAX_FOOD)
        _uiState.value = s.copy(food = food, hasInteracted = true)
    }

    fun scareFishAt(x: Float, y: Float) {
        val s = _uiState.value
        val updated = s.fish.map { f ->
            val hit = f.alive &&
                x >= f.x - 4f && x <= f.x + TethysConfig.FISH_W + 4f &&
                y >= f.y - 4f && y <= f.y + TethysConfig.FISH_H + 4f
            if (!hit) return@map f

            val cx = f.x + TethysConfig.FISH_W / 2f
            val cy = f.y + TethysConfig.FISH_H / 2f
            val dx = cx - x
            val dy = cy - y
            val len = hypot(dx, dy).coerceAtLeast(1f)
            f.copy(
                velocityX = f.velocityX + dx / len * 1.6f,
                velocityY = f.velocityY + dy / len * 1.6f,
                panicTimer = TethysConfig.PANIC_FRAMES
            )
        }
        _uiState.value = s.copy(fish = updated, hasInteracted = true)
    }

    fun beginDragIfOnShark(x: Float, y: Float) {
        val s = _uiState.value
        val tw = s.textSize.width.toFloat()
        val th = s.textSize.height.toFloat()
        if (x < s.sharkX || x > s.sharkX + tw || y < s.sharkY || y > s.sharkY + th) return

        dragLastX = x
        dragLastY = y
        _uiState.value = s.copy(isDragging = true, hasInteracted = true)
    }

    fun dragShark(x: Float, y: Float) {
        val s = _uiState.value
        if (!s.isDragging) return

        val tw = s.textSize.width.toFloat()
        val th = s.textSize.height.toFloat()
        val newX = (x - tw / 2f).coerceIn(0f, (maxWidthPx - tw).coerceAtLeast(0f))
        val newY = (y - th / 2f).coerceIn(0f, (maxHeightPx - th).coerceAtLeast(0f))
        val vx = (x - dragLastX).coerceIn(-12f, 12f)
        val vy = (y - dragLastY).coerceIn(-12f, 12f)
        dragLastX = x
        dragLastY = y

        _uiState.value = s.copy(
            sharkX = newX,
            sharkY = newY,
            velocityX = vx,
            velocityY = vy
        )
    }

    fun endDragShark() {
        val s = _uiState.value
        if (!s.isDragging) return
        _uiState.value = s.copy(
            isDragging = false,
            velocityX = s.velocityX.coerceIn(-2f, 2f),
            velocityY = s.velocityY.coerceIn(-2f, 2f)
        )
    }

    fun cycleTheme() {
        val s = _uiState.value
        val next = (s.themeIndex + 1) % TethysConfig.THEME_COUNT
        _uiState.value = s.copy(themeIndex = next, hasInteracted = true)
        store.save(AquariumProgress(s.totalFishEaten, next))
    }

    fun updateTextSize(size: IntSize) {
        _uiState.value = _uiState.value.copy(textSize = size)
    }

    private fun newFish(x: Float, y: Float) = FishState(
        x = x,
        y = y,
        velocityX = -(0.6f + Random.nextFloat() * 0.6f),
        velocityY = (Random.nextFloat() - 0.5f) * 0.4f,
        alive = true
    )

    private fun d2(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        return dx * dx + dy * dy
    }
}
