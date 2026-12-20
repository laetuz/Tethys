package id.neotica.tethys.feature.tethys

import androidx.compose.ui.unit.IntSize
import id.neotica.tethys.data.AquariumProgress
import id.neotica.tethys.data.AquariumStore
import id.neotica.tethys.data.FREE_THEME_COUNT
import id.neotica.tethys.data.FoodKind
import id.neotica.tethys.data.MAX_FOOD_STOCK
import id.neotica.tethys.data.PurchaseResult
import id.neotica.tethys.data.encodeFoodStock
import id.neotica.tethys.data.parseFoodStock
import id.neotica.tethys.data.ShopItem
import id.neotica.tethys.data.ShopItemKind
import id.neotica.tethys.data.isThemeOwned
import id.neotica.tethys.data.ownedItemsString
import id.neotica.tethys.data.parseOwnedItems
import id.neotica.tethys.data.shopItems
import id.neotica.tethys.feature.lore.unlockedLoreCount
import id.neotica.tethys.utils.nowMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class TethysViewModel(
    private val store: AquariumStore,
    private val random: Random = Random.Default
) {
    private val _uiState = MutableStateFlow(TethysUiState())
    val uiState: StateFlow<TethysUiState> = _uiState.asStateFlow()

    private var maxWidthPx = 0f
    private var maxHeightPx = 0f
    private var viewportWidthPx = 0f
    private var sharkBottomInsetPx = 0f
    private var boundsInitialized = false
    private var worldInitialized = false
    private var dragLastX = 0f
    private var dragLastY = 0f
    private var dragStartedAtMillis = 0L
    private var dragDistancePx = 0f
    private var lastNeedsCheckMillis = 0L
    private var needsSaveAccumulatorMs = 0L
    private var curiousX = 0f
    private var curiousY = 0f
    private var curiosityTimer = 0

    private val speciesSizes = mutableMapOf(
        FishSpecies.MINNOW to (42f to 22f),
        FishSpecies.TUNA to (60f to 32f),
        FishSpecies.PUFFER to (46f to 30f)
    )

    init {
        val progress = store.load()
        val unborn = progress.bornAtMillis <= 0L
        var hunger = progress.hunger
        var joy = progress.joy
        var energy = progress.energy
        if (!unborn && progress.savedAtMillis > 0L) {
            val elapsed = (nowMillis() - progress.savedAtMillis)
                .coerceIn(0L, TethysConfig.OFFLINE_DECAY_CAP_MS)
            val minutes = elapsed / 60_000f
            hunger = (hunger - minutes * TethysConfig.HUNGER_DECAY_PER_MIN)
                .coerceAtLeast(TethysConfig.NEED_FLOOR)
            joy = (joy - minutes * TethysConfig.JOY_DECAY_PER_MIN)
                .coerceAtLeast(TethysConfig.NEED_FLOOR)
            energy = (energy - minutes * TethysConfig.ENERGY_DECAY_PER_MIN)
                .coerceAtLeast(TethysConfig.NEED_FLOOR)
        }
        _uiState.value = _uiState.value.copy(
            totalFishEaten = progress.totalFishEaten,
            themeIndex = progress.themeIndex,
            hunger = hunger,
            joy = joy,
            energy = energy,
            bornAtMillis = if (unborn) 0L else progress.bornAtMillis,
            mood = resolveMood(SharkMood.HAPPY, hunger, joy, energy, 0),
            eggPhase = if (unborn) EggPhase.INTACT else EggPhase.HATCHED,
            loreSeen = progress.loreSeen.coerceIn(
                0,
                unlockedLoreCount(progress.totalFishEaten)
            ),
            reefBest = progress.reefBest.coerceAtLeast(0),
            bubbleBest = progress.bubbleBest.coerceAtLeast(0),
            serpentBest = progress.serpentBest.coerceAtLeast(0),
            duelBest = progress.duelBest.coerceAtLeast(0),
            pearlBest = progress.pearlBest.coerceAtLeast(0),
            coins = progress.coins.coerceAtLeast(0),
            ownedItems = parseOwnedItems(progress.ownedItems),
            equippedItems = parseOwnedItems(progress.equippedItems)
                .intersect(parseOwnedItems(progress.ownedItems)),
            foodStock = parseFoodStock(progress.foodStock)
        )
        lastNeedsCheckMillis = nowMillis()
    }

    fun setBounds(widthPx: Float, heightPx: Float, sharkBottomInsetPx: Float = 0f) {
        viewportWidthPx = widthPx
        this.sharkBottomInsetPx = sharkBottomInsetPx.coerceAtLeast(0f)
        maxWidthPx = widthPx
        maxHeightPx = heightPx
        if (!boundsInitialized && widthPx > 0 && heightPx > 0) {
            boundsInitialized = true
            val plantCount = TethysConfig.PLANT_INITIAL
            _uiState.value = _uiState.value.copy(
                sharkX = maxWidthPx / 2f,
                sharkY = maxHeightPx / 2f,
                plants = List(plantCount) { i ->
                    PlantState(
                        x = maxWidthPx * (i + 0.5f) / plantCount +
                            (random.nextFloat() - 0.5f) * 24f,
                        height = 40f + random.nextFloat() * 60f,
                        glyphVariant = random.nextInt(3),
                        phase = random.nextFloat() * 6.2832f
                    )
                }
            )
            updateEggPosition()
            if (_uiState.value.eggPhase == EggPhase.HATCHED) {
                initializeWorld()
            }
        } else {
            updateEggPosition()
        }
    }

    fun setEggSize(widthPx: Float, heightPx: Float) {
        if (widthPx <= 0f || heightPx <= 0f) return
        _uiState.value = _uiState.value.copy(eggWidth = widthPx, eggHeight = heightPx)
        updateEggPosition()
    }

    private fun updateEggPosition() {
        val s = _uiState.value
        if (s.eggWidth <= 0f || s.eggHeight <= 0f) return
        val eggX = (maxWidthPx - s.eggWidth) / 2f
        val eggY = (maxHeightPx - s.eggHeight - TethysConfig.EGG_FLOOR_GAP).coerceAtLeast(0f)
        _uiState.value = s.copy(eggX = eggX, eggY = eggY)
    }

    private fun initializeWorld() {
        if (worldInitialized) return
        if (maxWidthPx <= 0f || maxHeightPx <= 0f) return
        worldInitialized = true
        val s = _uiState.value
        val slots = fishSpawnSlots.shuffled(random)
        val spacing = maxWidthPx / (slots.size + 1)
        _uiState.value = s.copy(
            sharkX = maxWidthPx / 2f,
            sharkY = maxHeightPx / 2f,
            fish = slots.mapIndexed { i, species ->
                newFish(
                    species = species,
                    x = spacing * (i + 1),
                    y = maxHeightPx * (0.15f + 0.7f * i / slots.size)
                )
            }
        )
    }

    private fun clearWorld() {
        worldInitialized = false
        val s = _uiState.value
        _uiState.value = s.copy(fish = emptyList(), food = emptyList(), bubbles = emptyList())
    }

    fun setSpeciesSizes(sizes: Map<FishSpecies, Pair<Float, Float>>) {
        speciesSizes.putAll(sizes)
    }

    fun tick() {
        val s = _uiState.value
        if (!boundsInitialized) return
        val frame = s.frameCount + 1f

        when (s.eggPhase) {
            EggPhase.INTACT -> {
                lastNeedsCheckMillis = nowMillis()
                _uiState.value = s.copy(frameCount = frame, bubbles = nextBubbles(s, frame))
                return
            }
            EggPhase.CRACKING -> {
                lastNeedsCheckMillis = nowMillis()
                val timer = s.crackTimer - 1
                val bubbles = nextBubbles(s, frame)
                if (timer <= 0) {
                    completeHatch(s.copy(frameCount = frame, bubbles = bubbles))
                } else {
                    _uiState.value = s.copy(
                        frameCount = frame,
                        crackTimer = timer,
                        bubbles = bubbles
                    )
                }
                return
            }
            EggPhase.HATCHED -> Unit
        }

        val tw = s.textSize.width.toFloat()
        val th = s.textSize.height.toFloat()
        val fleeRadius = maxOf(TethysConfig.FLEE_RADIUS, tw * 0.35f).coerceAtMost(220f)

        val now = nowMillis()
        val elapsedMs = (now - lastNeedsCheckMillis)
            .coerceIn(0L, TethysConfig.OFFLINE_DECAY_CAP_MS)
        lastNeedsCheckMillis = now
        var hunger = s.hunger
        var joy = s.joy
        var energy = s.energy
        if (elapsedMs > 0L) {
            val minutes = elapsedMs / 60_000f
            hunger = (hunger - minutes * TethysConfig.HUNGER_DECAY_PER_MIN)
                .coerceAtLeast(TethysConfig.NEED_FLOOR)
            joy = (joy - minutes * TethysConfig.JOY_DECAY_PER_MIN)
                .coerceAtLeast(TethysConfig.NEED_FLOOR)
            energy = if (s.mood == SharkMood.SLEEPY) {
                (energy + minutes * TethysConfig.REST_ENERGY_GAIN_PER_MIN)
                    .coerceAtMost(TethysConfig.NEED_MAX)
            } else {
                (energy - minutes * TethysConfig.ENERGY_DECAY_PER_MIN)
                    .coerceAtLeast(TethysConfig.NEED_FLOOR)
            }
        }

        val food = s.food.filter { frame - it.spawnFrame < TethysConfig.FOOD_LIFETIME_FRAMES }

        var x = s.sharkX
        var y = s.sharkY
        var vx = s.velocityX
        var vy = s.velocityY

        if (!s.isDragging) {
            val foodTarget = food.minByOrNull {
                d2(s.sharkX + tw / 2f, s.sharkY + th / 2f, it.x, it.y)
            }
            val starving = s.mood == SharkMood.HUNGRY && s.hunger <= TethysConfig.STARVING_HUNGER
            val prey = if (foodTarget == null && starving) {
                s.fish.filter { it.alive }.minByOrNull { f ->
                    val (fw, fh) = sizeOf(f.species)
                    d2(
                        s.sharkX + tw / 2f, s.sharkY + th / 2f,
                        f.x + fw / 2f, f.y + fh / 2f
                    )
                }
            } else {
                null
            }

            if (foodTarget != null) {
                val chaseMult = when (s.mood) {
                    SharkMood.HUNGRY -> 1.25f
                    SharkMood.BORED -> 0.7f
                    SharkMood.ANGRY -> 1.35f
                    else -> 1f
                }
                val dx = foodTarget.x - (s.sharkX + tw / 2f)
                val dy = foodTarget.y - (s.sharkY + th / 2f)
                val len = hypot(dx, dy).coerceAtLeast(1f)
                vx += dx / len * TethysConfig.SHARK_CHASE_ACCEL * chaseMult
                vy += dy / len * TethysConfig.SHARK_CHASE_ACCEL * chaseMult
            } else if (prey != null) {
                val (pw, ph) = sizeOf(prey.species)
                val dx = (prey.x + pw / 2f) - (s.sharkX + tw / 2f)
                val dy = (prey.y + ph / 2f) - (s.sharkY + th / 2f)
                val len = hypot(dx, dy).coerceAtLeast(1f)
                vx += dx / len * TethysConfig.SHARK_CHASE_ACCEL * 1.2f
                vy += dy / len * TethysConfig.SHARK_CHASE_ACCEL * 1.2f
            } else if (curiosityTimer > 0) {
                val dx = curiousX - (s.sharkX + tw / 2f)
                val dy = curiousY - (s.sharkY + th / 2f)
                val len = hypot(dx, dy).coerceAtLeast(1f)
                vx += dx / len * TethysConfig.SHARK_CHASE_ACCEL * 0.6f
                vy += dy / len * TethysConfig.SHARK_CHASE_ACCEL * 0.6f
            } else {
                val bobScale = when (s.mood) {
                    SharkMood.SLEEPY -> 0.5f
                    SharkMood.HUNGRY -> 1.1f
                    SharkMood.BORED -> 0.9f
                    SharkMood.ANGRY -> 1.3f
                    SharkMood.HAPPY -> 1f
                }
                vy += sin(frame * TethysConfig.SHARK_BOB_FREQUENCY) *
                    TethysConfig.SHARK_BOB_AMPLITUDE * bobScale
            }

            val speedMult = when (s.mood) {
                SharkMood.SLEEPY -> 0.6f
                SharkMood.HUNGRY -> 1.15f
                SharkMood.ANGRY -> 1.2f
                else -> 1f
            }
            val maxSpeed = TethysConfig.SHARK_MAX_SPEED * speedMult
            val speed = hypot(vx, vy)
            if (speed > maxSpeed) {
                vx = vx / speed * maxSpeed
                vy = vy / speed * maxSpeed
            }

            x += vx
            y += vy

            val maxSharkX = (maxWidthPx - tw).coerceAtLeast(0f)
            val maxSharkY = (maxHeightPx - sharkBottomInsetPx - th).coerceAtLeast(0f)
            if (x > maxSharkX) {
                vx = -vx
                x = maxSharkX
            } else if (x < 0f) {
                vx = -vx
                x = 0f
            }

            if (y > maxSharkY) {
                vy = -vy
                y = maxSharkY
            } else if (y < 0f) {
                vy = -vy
                y = 0f
            }
        }

        val maxSharkX = (maxWidthPx - tw).coerceAtLeast(0f)
        val maxSharkY = (maxHeightPx - sharkBottomInsetPx - th).coerceAtLeast(0f)
        if (!x.isFinite() || !y.isFinite() || !vx.isFinite() || !vy.isFinite()) {
            x = maxWidthPx / 2f
            y = maxHeightPx / 2f
            vx = 0f
            vy = 0f
        }
        x = x.coerceIn(0f, maxSharkX)
        y = y.coerceIn(0f, maxSharkY)

        val sharkCenterX = x + tw / 2f
        val sharkCenterY = y + th / 2f

        val eatenFood = food.filter { f ->
            hypot(f.x - sharkCenterX, f.y - sharkCenterY) < TethysConfig.SHARK_EAT_RADIUS
        }
        val remainingFood = food.filterNot { f ->
            hypot(f.x - sharkCenterX, f.y - sharkCenterY) < TethysConfig.SHARK_EAT_RADIUS
        }
        val ateFood = eatenFood.isNotEmpty()

        val moved = s.fish.map { f ->
            if (!f.alive) {
                val next = f.copy(respawnTimer = f.respawnTimer - 1)
                if (next.respawnTimer <= 0) {
                    val edge = random.nextInt(4)
                    val (fx, fy) = when (edge) {
                        0 -> Pair(random.nextFloat() * maxWidthPx, -sizeOf(f.species).second)
                        1 -> Pair(random.nextFloat() * maxWidthPx, maxHeightPx + sizeOf(f.species).second)
                        2 -> Pair(-sizeOf(f.species).first, random.nextFloat() * maxHeightPx)
                        else -> Pair(maxWidthPx + sizeOf(f.species).first, random.nextFloat() * maxHeightPx)
                    }
                    newFish(f.species, fx, fy)
                } else {
                    next
                }
            } else {
                steerFish(
                    f,
                    s.fish,
                    food.filter { it.kind.eatenByFish },
                    sharkCenterX,
                    sharkCenterY,
                    fleeRadius
                )
            }
        }

        val foodAfterFish = remainingFood.toMutableList()
        val fishAfterFood = moved.toMutableList()
        var foodIndex = 0
        while (foodIndex < foodAfterFish.size) {
            val item = foodAfterFish[foodIndex]
            if (!item.kind.eatenByFish) {
                foodIndex++
                continue
            }
            var eaterIndex = -1
            var bestDistance = Float.MAX_VALUE
            fishAfterFood.forEachIndexed { index, f ->
                if (!f.alive || f.eatingTimer > 0) return@forEachIndexed
                val (fw, fh) = sizeOf(f.species)
                val cx = f.x + fw / 2f
                val cy = f.y + fh / 2f
                val distance = hypot(cx - item.x, cy - item.y)
                val eatRadius = speciesProfile(f.species).eatRadius
                if (distance < eatRadius && distance < bestDistance) {
                    bestDistance = distance
                    eaterIndex = index
                }
            }
            if (eaterIndex >= 0) {
                val eater = fishAfterFood[eaterIndex]
                fishAfterFood[eaterIndex] = eater.copy(
                    velocityX = eater.velocityX * 0.2f,
                    velocityY = eater.velocityY * 0.2f,
                    eatingTimer = TethysConfig.EATING_FRAMES
                )
                foodAfterFish.removeAt(foodIndex)
            } else {
                foodIndex++
            }
        }

        for (anglerIndex in fishAfterFood.indices) {
            val hunter = fishAfterFood[anglerIndex]
            if (!hunter.alive || hunter.species != FishSpecies.ANGLER) continue
            if (hunter.eatingTimer > 0 || hunter.huntCooldown > 0) continue
            val (hw, hh) = sizeOf(hunter.species)
            val hx = hunter.x + hw / 2f
            val hy = hunter.y + hh / 2f
            var preyIndex = -1
            var bestDistance = Float.MAX_VALUE
            fishAfterFood.forEachIndexed { index, candidate ->
                if (!candidate.alive || candidate.species != FishSpecies.MINNOW) {
                    return@forEachIndexed
                }
                val (pw, ph) = sizeOf(candidate.species)
                val distance = hypot(
                    hx - (candidate.x + pw / 2f),
                    hy - (candidate.y + ph / 2f)
                )
                if (distance < speciesProfile(FishSpecies.ANGLER).eatRadius &&
                    distance < bestDistance
                ) {
                    bestDistance = distance
                    preyIndex = index
                }
            }
            if (preyIndex >= 0) {
                val prey = fishAfterFood[preyIndex]
                fishAfterFood[preyIndex] = prey.copy(
                    alive = false,
                    respawnTimer = TethysConfig.RESPAWN_DELAY_FRAMES
                )
                fishAfterFood[anglerIndex] = hunter.copy(
                    eatingTimer = TethysConfig.EATING_FRAMES,
                    huntCooldown = TethysConfig.ANGLER_DIGEST_FRAMES
                )
            }
        }

        var eatenCount = 0
        val collided = fishAfterFood.map { f ->
            if (!f.alive) return@map f
            val (fw, fh) = sizeOf(f.species)
            if (x < f.x + fw && x + tw > f.x &&
                y < f.y + fh && y + th > f.y
            ) {
                eatenCount++
                f.copy(alive = false, respawnTimer = TethysConfig.RESPAWN_DELAY_FRAMES, panicTimer = 0, puffedTimer = 0)
            } else {
                f
            }
        }

        val totalFishEaten = s.totalFishEaten + eatenCount
        if (ateFood) {
            val satietyGain = eatenFood.sumOf { it.kind.satietyGain.toDouble() }.toFloat()
            val joyGain = eatenFood.sumOf { it.kind.joyGain.toDouble() }.toFloat()
            hunger = (hunger + satietyGain).coerceAtMost(TethysConfig.NEED_MAX)
            joy = (joy + joyGain).coerceAtMost(TethysConfig.NEED_MAX)
        }
        if (eatenCount > 0) {
            hunger = (hunger + TethysConfig.FISH_HUNGER_GAIN).coerceAtMost(TethysConfig.NEED_MAX)
            joy = (joy + TethysConfig.FISH_JOY_GAIN).coerceAtMost(TethysConfig.NEED_MAX)
        }

        val bitingTimer = when {
            eatenCount > 0 || ateFood -> TethysConfig.BITE_DURATION_FRAMES.toFloat()
            else -> (s.bitingTimer - 1f).coerceAtLeast(0f)
        }

        val bubbles = nextBubbles(s, frame)
        val ripples = s.ripples.filter {
            frame - it.spawnFrame < TethysConfig.GLASS_RIPPLE_LIFETIME_FRAMES
        }

        val angerTimer = (s.angerTimer - 1).coerceAtLeast(0)
        if (curiosityTimer > 0) curiosityTimer -= 1
        val mood = resolveMood(s.mood, hunger, joy, energy, angerTimer)
        var thought = s.thought
        var thoughtTimer = (s.thoughtTimer - 1).coerceAtLeast(0)
        var thoughtCooldown = (s.thoughtCooldown - 1).coerceAtLeast(0)
        if (thoughtTimer == 0) thought = null
        if (mood != s.mood) {
            thought = thoughtFor(mood)
            thoughtTimer = if (thought != null) TethysConfig.THOUGHT_DURATION_FRAMES else 0
            thoughtCooldown = TethysConfig.THOUGHT_COOLDOWN_FRAMES
        } else if (thought == null && thoughtCooldown == 0) {
            val recurring = thoughtFor(mood)
            if (recurring != null) {
                thought = recurring
                thoughtTimer = TethysConfig.THOUGHT_DURATION_FRAMES
                thoughtCooldown = TethysConfig.THOUGHT_COOLDOWN_FRAMES
            }
        }

        needsSaveAccumulatorMs += elapsedMs
        val shouldPersist = eatenCount > 0 || ateFood || mood != s.mood ||
            needsSaveAccumulatorMs >= TethysConfig.NEEDS_SAVE_INTERVAL_MS
        if (shouldPersist) {
            needsSaveAccumulatorMs = 0L
            store.save(
                AquariumProgress(
                    totalFishEaten = totalFishEaten,
                    themeIndex = s.themeIndex,
                    hunger = hunger,
                    joy = joy,
                    energy = energy,
                    bornAtMillis = s.bornAtMillis,
                    savedAtMillis = now,
                    loreSeen = s.loreSeen,
                    reefBest = s.reefBest,
                    bubbleBest = s.bubbleBest,
                    serpentBest = s.serpentBest,
                    duelBest = s.duelBest,
                    pearlBest = s.pearlBest,
                    coins = s.coins,
                    ownedItems = ownedItemsString(s.ownedItems),
                    equippedItems = ownedItemsString(s.equippedItems),
                    foodStock = encodeFoodStock(s.foodStock)
                )
            )
        }

        _uiState.value = s.copy(
            sharkX = x,
            sharkY = y,
            velocityX = vx,
            velocityY = vy,
            frameCount = frame,
            fish = collided,
            food = foodAfterFish,
            ripples = ripples,
            bubbles = bubbles,
            bitingTimer = bitingTimer,
            totalFishEaten = totalFishEaten,
            hunger = hunger,
            joy = joy,
            energy = energy,
            mood = mood,
            thought = thought,
            thoughtTimer = thoughtTimer,
            thoughtCooldown = thoughtCooldown,
            petCooldown = (s.petCooldown - 1).coerceAtLeast(0),
            angerTimer = angerTimer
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
        val profile = speciesProfile(f.species)
        val (fw, fh) = sizeOf(f.species)
        var fvx = f.velocityX
        var fvy = f.velocityY
        val cx = f.x + fw / 2f
        val cy = f.y + fh / 2f

        var puffedTimer = f.puffedTimer
        var eatingTimer = (f.eatingTimer - 1).coerceAtLeast(0)
        var wanderTimer = f.wanderTimer - 1
        var roamX = f.roamX
        var roamY = f.roamY

        val sharkDx = cx - sharkCenterX
        val sharkDy = cy - sharkCenterY
        val sharkDist = hypot(sharkDx, sharkDy)
        if (sharkDist < fleeRadius && sharkDist > 0.001f) {
            val strength = (1f - sharkDist / fleeRadius) * profile.fleeAccel
            fvx += sharkDx / sharkDist * strength
            fvy += sharkDy / sharkDist * strength
            if (f.species == FishSpecies.PUFFER) {
                puffedTimer = TethysConfig.PUFF_DURATION_FRAMES
            }
        }

        val fleeing = sharkDist < fleeRadius && sharkDist > 0.001f
        if (eatingTimer <= 0) {
            if (!fleeing) {
                val foodTarget = food.minByOrNull { d2(cx, cy, it.x, it.y) }
                if (foodTarget != null) {
                    val foodDx = foodTarget.x - cx
                    val foodDy = foodTarget.y - cy
                    val foodDist = hypot(foodDx, foodDy)
                    if (foodDist < profile.seekRadius && foodDist > 0.001f) {
                        val myFoodD2 = d2(cx, cy, foodTarget.x, foodTarget.y)
                        val closerCount = allFish.count { other ->
                            if (other === f || !other.alive || other.eatingTimer > 0) {
                                false
                            } else {
                                val (ofw, ofh) = sizeOf(other.species)
                                val ocx = other.x + ofw / 2f
                                val ocy = other.y + ofh / 2f
                                d2(ocx, ocy, foodTarget.x, foodTarget.y) < myFoodD2
                            }
                        }
                        if (closerCount < TethysConfig.FOOD_SEEKERS_PER_FOOD) {
                            fvx += foodDx / foodDist * TethysConfig.FISH_SEEK_ACCEL
                            fvy += foodDy / foodDist * TethysConfig.FISH_SEEK_ACCEL
                        }
                    }
                }
            }
        } else {
            fvx *= 0.85f
            fvy *= 0.85f
        }

        val huntCooldown = (f.huntCooldown - 1).coerceAtLeast(0)
        if (f.species == FishSpecies.ANGLER && huntCooldown == 0 && eatingTimer <= 0 && !fleeing) {
            val prey = allFish
                .filter { it.alive && it.species == FishSpecies.MINNOW }
                .minByOrNull { other ->
                    val (pw, ph) = sizeOf(other.species)
                    d2(cx, cy, other.x + pw / 2f, other.y + ph / 2f)
                }
            if (prey != null) {
                val (pw, ph) = sizeOf(prey.species)
                val preyX = prey.x + pw / 2f
                val preyY = prey.y + ph / 2f
                val huntDx = preyX - cx
                val huntDy = preyY - cy
                val huntDist = hypot(huntDx, huntDy)
                if (huntDist < TethysConfig.ANGLER_HUNT_RADIUS && huntDist > 0.001f) {
                    fvx += huntDx / huntDist * TethysConfig.ANGLER_HUNT_ACCEL
                    fvy += huntDy / huntDist * TethysConfig.ANGLER_HUNT_ACCEL
                }
            }
        }

        var separationX = 0f
        var separationY = 0f
        var cohesionX = 0f
        var cohesionY = 0f
        var alignmentX = 0f
        var alignmentY = 0f
        var schoolNeighbors = 0
        for (other in allFish) {
            if (other === f || !other.alive) continue
            val (ofw, ofh) = sizeOf(other.species)
            val ox = other.x + ofw / 2f
            val oy = other.y + ofh / 2f
            val dx = cx - ox
            val dy = cy - oy
            val dist = hypot(dx, dy)
            val sepRadius = (fw + ofw) * 0.5f +
                TethysConfig.SCHOOL_SEPARATION_PADDING
            if (dist < sepRadius) {
                if (dist > 0.001f) {
                    val falloff = 1f - dist / sepRadius
                    separationX += dx / dist * falloff
                    separationY += dy / dist * falloff
                } else {
                    val angle = random.nextFloat() * 6.2832f
                    separationX += cos(angle)
                    separationY += sin(angle)
                }
            }
            if (profile.schooling > 0f && other.species == f.species &&
                dist < TethysConfig.SCHOOL_RADIUS && dist > 0.001f
            ) {
                schoolNeighbors++
                cohesionX += ox
                cohesionY += oy
                alignmentX += other.velocityX
                alignmentY += other.velocityY
            }
        }
        if (separationX != 0f || separationY != 0f) {
            fvx += separationX * TethysConfig.SCHOOL_SEPARATION
            fvy += separationY * TethysConfig.SCHOOL_SEPARATION
        }
        if (profile.schooling > 0f && schoolNeighbors > 0) {
            val cohDx = cohesionX / schoolNeighbors - cx
            val cohDy = cohesionY / schoolNeighbors - cy
            val cohDist = hypot(cohDx, cohDy)
            if (cohDist > 0.001f) {
                val cohAccel = (cohDist * TethysConfig.SCHOOL_COHESION *
                    profile.schooling).coerceAtMost(TethysConfig.SCHOOL_MAX_COHESION)
                fvx += cohDx / cohDist * cohAccel
                fvy += cohDy / cohDist * cohAccel
            }
            val alignWeight = TethysConfig.SCHOOL_ALIGNMENT * profile.schooling
            fvx += (alignmentX / schoolNeighbors) * alignWeight
            fvy += (alignmentY / schoolNeighbors) * alignWeight
        }

        if (eatingTimer <= 0) {
            val roamDx = roamX - cx
            val roamDy = roamY - cy
            val roamDist = hypot(roamDx, roamDy)
            if (wanderTimer <= 0 || roamDist < TethysConfig.FISH_ROAM_ARRIVE_RADIUS) {
                val target = randomRoamTarget()
                roamX = target.first
                roamY = target.second
                wanderTimer = random.nextInt(
                    TethysConfig.WANDER_INTERVAL_MIN,
                    TethysConfig.WANDER_INTERVAL_MAX
                )
            } else if (roamDist > 0.001f) {
                fvx += roamDx / roamDist * TethysConfig.WANDER_ACCEL
                fvy += roamDy / roamDist * TethysConfig.WANDER_ACCEL
            }
        }

        val edgeMargin = TethysConfig.FISH_EDGE_MARGIN
        if (cx < edgeMargin) {
            fvx += (1f - cx / edgeMargin).coerceIn(0f, 1f) *
                TethysConfig.FISH_EDGE_ACCEL
        } else if (cx > maxWidthPx - edgeMargin) {
            fvx -= (1f - (maxWidthPx - cx) / edgeMargin).coerceIn(0f, 1f) *
                TethysConfig.FISH_EDGE_ACCEL
        }
        if (cy < edgeMargin) {
            fvy += (1f - cy / edgeMargin).coerceIn(0f, 1f) *
                TethysConfig.FISH_EDGE_ACCEL
        } else if (cy > maxHeightPx - edgeMargin) {
            fvy -= (1f - (maxHeightPx - cy) / edgeMargin).coerceIn(0f, 1f) *
                TethysConfig.FISH_EDGE_ACCEL
        }

        fvx *= TethysConfig.FISH_VELOCITY_DAMPING
        fvy *= TethysConfig.FISH_VELOCITY_DAMPING

        val speed = hypot(fvx, fvy)
        val maxSpeed = if (f.panicTimer > 0) {
            profile.speedMax * TethysConfig.PANIC_SPEED_MULT
        } else {
            profile.speedMax
        }
        if (speed > maxSpeed) {
            fvx = fvx / speed * maxSpeed
            fvy = fvy / speed * maxSpeed
        }

        val maxFx = (maxWidthPx - fw).coerceAtLeast(0f)
        val maxFy = (maxHeightPx - fh).coerceAtLeast(0f)
        val fx = (f.x + fvx).coerceIn(0f, maxFx)
        val fy = (f.y + fvy).coerceIn(0f, maxFy)
        if (fx <= 0f && fvx < 0f) fvx = -fvx
        if (fx >= maxFx && fvx > 0f) fvx = -fvx
        if (fy <= 0f && fvy < 0f) fvy = -fvy
        if (fy >= maxFy && fvy > 0f) fvy = -fvy

        return f.copy(
            x = fx,
            y = fy,
            velocityX = fvx,
            velocityY = fvy,
            panicTimer = (f.panicTimer - 1).coerceAtLeast(0),
            puffedTimer = (puffedTimer - 1).coerceAtLeast(0),
            eatingTimer = eatingTimer,
            wanderTimer = wanderTimer,
            huntCooldown = huntCooldown,
            roamX = roamX,
            roamY = roamY
        )
    }

    fun tap(x: Float, y: Float) {
        val s = _uiState.value
        when (s.eggPhase) {
            EggPhase.INTACT -> {
                val pad = TethysConfig.EGG_HITBOX_PADDING
                val hit = x >= s.eggX - pad && x <= s.eggX + s.eggWidth + pad &&
                    y >= s.eggY - pad && y <= s.eggY + s.eggHeight + pad
                if (hit) {
                    _uiState.value = s.copy(
                        eggPhase = EggPhase.CRACKING,
                        crackTimer = TethysConfig.CRACK_DURATION_FRAMES,
                        hasInteracted = true
                    )
                }
            }
            EggPhase.CRACKING -> Unit
            EggPhase.HATCHED -> handleAliveTap(x, y, s)
        }
    }

    private fun handleAliveTap(x: Float, y: Float, s: TethysUiState) {
        val tw = s.textSize.width.toFloat()
        val th = s.textSize.height.toFloat()

        if (x >= s.sharkX && x <= s.sharkX + tw && y >= s.sharkY && y <= s.sharkY + th) {
            petShark()
            return
        }

        val fishHit = s.fish.any { f ->
            if (!f.alive) return@any false
            val (fw, fh) = sizeOf(f.species)
            x >= f.x - 4f && x <= f.x + fw + 4f &&
                y >= f.y - 4f && y <= f.y + fh + 4f
        }
        if (fishHit) {
            scareFishAt(x, y)
            return
        }

        tapGlass(x, y)
    }

    private fun completeHatch(s: TethysUiState) {
        val bornAt = nowMillis()
        val hatched = s.copy(
            eggPhase = EggPhase.HATCHED,
            crackTimer = 0,
            bornAtMillis = bornAt,
            bitingTimer = TethysConfig.BITE_DURATION_FRAMES.toFloat(),
            hasInteracted = true
        )
        _uiState.value = hatched
        initializeWorld()
        persist(hatched)
    }

    private fun nextBubbles(s: TethysUiState, frame: Float): List<BubbleState> {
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
                x = random.nextFloat() * maxWidthPx,
                y = maxHeightPx + 10f,
                speed = TethysConfig.BUBBLE_SPEED_MIN +
                    random.nextFloat() * (TethysConfig.BUBBLE_SPEED_MAX - TethysConfig.BUBBLE_SPEED_MIN)
            )
        }
        return bubbles
    }

    fun bite() {
        _uiState.value = _uiState.value.copy(bitingTimer = TethysConfig.BITE_DURATION_FRAMES.toFloat())
    }

    fun dropFood(x: Float, y: Float) {
        val s = _uiState.value
        val food = (s.food + FoodState(
            x = x.coerceIn(0f, maxWidthPx),
            y = y.coerceIn(0f, maxHeightPx),
            spawnFrame = s.frameCount
        )).takeLast(TethysConfig.MAX_FOOD)
        _uiState.value = s.copy(food = food, hasInteracted = true)
    }

    fun feedAt(x: Float, y: Float, kind: FoodKind = FoodKind.default): Boolean {
        val s = _uiState.value
        val count = s.foodCount(kind)
        if (s.eggPhase != EggPhase.HATCHED || count <= 0) return false
        val food = (s.food + FoodState(
            x = x.coerceIn(0f, maxWidthPx),
            y = y.coerceIn(0f, maxHeightPx),
            spawnFrame = s.frameCount,
            kind = kind
        )).takeLast(TethysConfig.MAX_FOOD)
        val stock = s.foodStock.toMutableMap().apply {
            this[kind] = (count - 1).coerceAtLeast(0)
        }
        val updated = s.copy(
            food = food,
            foodStock = stock,
            hasInteracted = true
        )
        _uiState.value = updated
        persist(updated)
        return true
    }

    fun tapGlass(x: Float, y: Float) {
        val s = _uiState.value
        if (s.eggPhase != EggPhase.HATCHED) return
        val worldX = x.coerceIn(0f, maxWidthPx)
        val worldY = y.coerceIn(0f, maxHeightPx)

        val ripple = GlassRippleState(worldX, worldY, s.frameCount)
        val ripples = (s.ripples + ripple).takeLast(TethysConfig.MAX_GLASS_RIPPLES)
        val startleRadius = (viewportWidthPx * TethysConfig.GLASS_STARTLE_RADIUS_FACTOR)
            .coerceAtLeast(TethysConfig.GLASS_STARTLE_MIN_RADIUS)

        val startled = s.fish.map { f ->
            if (!f.alive) return@map f
            val (fw, fh) = sizeOf(f.species)
            val cx = f.x + fw / 2f
            val cy = f.y + fh / 2f
            val distance = hypot(cx - worldX, cy - worldY)
            if (distance > startleRadius) return@map f
            val dx = cx - worldX
            val dy = cy - worldY
            val len = hypot(dx, dy).coerceAtLeast(1f)
            f.copy(
                velocityX = f.velocityX + dx / len * 0.9f,
                velocityY = f.velocityY + dy / len * 0.9f,
                panicTimer = TethysConfig.PANIC_FRAMES
            )
        }

        val sharkCenterX = s.sharkX + s.textSize.width / 2f
        val sharkCenterY = s.sharkY + s.textSize.height / 2f
        if (hypot(sharkCenterX - worldX, sharkCenterY - worldY) <=
            viewportWidthPx * TethysConfig.GLASS_CURIOSITY_DISTANCE_FACTOR
        ) {
            curiousX = worldX
            curiousY = worldY
            curiosityTimer = TethysConfig.GLASS_CURIOSITY_FRAMES
        }

        _uiState.value = s.copy(
            fish = startled,
            ripples = ripples,
            hasInteracted = true
        )
    }

    fun scareFishAt(x: Float, y: Float) {
        val s = _uiState.value
        val updated = s.fish.map { f ->
            if (!f.alive) return@map f
            val (fw, fh) = sizeOf(f.species)
            val hit = x >= f.x - 4f && x <= f.x + fw + 4f &&
                y >= f.y - 4f && y <= f.y + fh + 4f
            if (!hit) return@map f

            val cx = f.x + fw / 2f
            val cy = f.y + fh / 2f
            val dx = cx - x
            val dy = cy - y
            val len = hypot(dx, dy).coerceAtLeast(1f)
            f.copy(
                velocityX = f.velocityX + dx / len * 1.6f,
                velocityY = f.velocityY + dy / len * 1.6f,
                panicTimer = TethysConfig.PANIC_FRAMES,
                puffedTimer = if (f.species == FishSpecies.PUFFER) {
                    TethysConfig.PUFF_DURATION_FRAMES
                } else {
                    f.puffedTimer
                }
            )
        }
        _uiState.value = s.copy(fish = updated, hasInteracted = true)
    }

    fun isOnShark(x: Float, y: Float): Boolean {
        val s = _uiState.value
        val tw = s.textSize.width.toFloat()
        val th = s.textSize.height.toFloat()
        return x >= s.sharkX && x <= s.sharkX + tw &&
            y >= s.sharkY && y <= s.sharkY + th
    }

    fun beginDragShark(x: Float, y: Float) {
        val s = _uiState.value
        if (s.eggPhase != EggPhase.HATCHED) return
        dragLastX = x
        dragLastY = y
        dragStartedAtMillis = nowMillis()
        dragDistancePx = 0f
        _uiState.value = s.copy(isDragging = true, hasInteracted = true)
    }

    fun beginDragIfOnShark(x: Float, y: Float) {
        if (!isOnShark(x, y)) return
        beginDragShark(x, y)
    }

    fun dragShark(x: Float, y: Float) {
        val s = _uiState.value
        if (!s.isDragging) return

        val tw = s.textSize.width.toFloat()
        val th = s.textSize.height.toFloat()
        val maxSharkX = (maxWidthPx - tw).coerceAtLeast(0f)
        val maxSharkY = (maxHeightPx - sharkBottomInsetPx - th).coerceAtLeast(0f)
        val newX = (x - tw / 2f).coerceIn(0f, maxSharkX)
        val newY = (y - th / 2f).coerceIn(0f, maxSharkY)
        val vx = (x - dragLastX).coerceIn(-12f, 12f)
        val vy = (y - dragLastY).coerceIn(-12f, 12f)
        dragDistancePx += hypot(x - dragLastX, y - dragLastY)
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

        val heldMs = (nowMillis() - dragStartedAtMillis).coerceAtLeast(0L)
        val fatigueWidth = if (viewportWidthPx > 0f) viewportWidthPx else maxWidthPx
        val fatigued = heldMs >= TethysConfig.DRAG_FATIGUE_MS ||
            dragDistancePx >= fatigueWidth * TethysConfig.DRAG_FATIGUE_DISTANCE_FACTOR

        val joy = if (fatigued) {
            (s.joy - TethysConfig.DRAG_ANGER_JOY_PENALTY).coerceAtLeast(TethysConfig.NEED_FLOOR)
        } else {
            s.joy
        }
        val energy = if (fatigued) {
            (s.energy - TethysConfig.DRAG_ANGER_ENERGY_PENALTY).coerceAtLeast(TethysConfig.NEED_FLOOR)
        } else {
            s.energy
        }
        val angerTimer = if (fatigued) TethysConfig.ANGER_DURATION_FRAMES else s.angerTimer
        val updated = s.copy(
            isDragging = false,
            velocityX = s.velocityX.coerceIn(-2f, 2f),
            velocityY = s.velocityY.coerceIn(-2f, 2f),
            joy = joy,
            energy = energy,
            angerTimer = angerTimer,
            mood = resolveMood(s.mood, s.hunger, joy, energy, angerTimer),
            thought = if (fatigued) "!!" else s.thought,
            thoughtTimer = if (fatigued) TethysConfig.THOUGHT_DURATION_FRAMES else s.thoughtTimer,
            thoughtCooldown = if (fatigued) TethysConfig.THOUGHT_COOLDOWN_FRAMES else s.thoughtCooldown
        )
        _uiState.value = updated
        dragStartedAtMillis = 0L
        dragDistancePx = 0f
        if (fatigued) {
            persist(updated)
        }
    }

    fun petShark() {
        val s = _uiState.value
        if (s.petCooldown > 0) {
            bite()
            return
        }
        val joy = (s.joy + TethysConfig.PET_JOY_GAIN).coerceAtMost(TethysConfig.NEED_MAX)
        val energy = (s.energy + TethysConfig.PET_ENERGY_GAIN).coerceAtMost(TethysConfig.NEED_MAX)
        val updated = s.copy(
            joy = joy,
            energy = energy,
            mood = resolveMood(s.mood, s.hunger, joy, energy, s.angerTimer),
            petCooldown = TethysConfig.PET_COOLDOWN_FRAMES,
            bitingTimer = TethysConfig.BITE_DURATION_FRAMES.toFloat(),
            thought = "\u2665\uFE0E",
            thoughtTimer = TethysConfig.THOUGHT_DURATION_FRAMES,
            hasInteracted = true
        )
        _uiState.value = updated
        persist(updated)
    }

    private fun persist(s: TethysUiState) {
        store.save(
            AquariumProgress(
                totalFishEaten = s.totalFishEaten,
                themeIndex = s.themeIndex,
                hunger = s.hunger,
                joy = s.joy,
                energy = s.energy,
                bornAtMillis = s.bornAtMillis,
                savedAtMillis = nowMillis(),
                loreSeen = s.loreSeen,
                reefBest = s.reefBest,
                bubbleBest = s.bubbleBest,
                serpentBest = s.serpentBest,
                duelBest = s.duelBest,
                pearlBest = s.pearlBest,
                coins = s.coins,
                ownedItems = ownedItemsString(s.ownedItems),
                equippedItems = ownedItemsString(s.equippedItems),
                foodStock = encodeFoodStock(s.foodStock)
            )
        )
    }

    fun currentProgress(): AquariumProgress {
        val s = _uiState.value
        return AquariumProgress(
            totalFishEaten = s.totalFishEaten,
            themeIndex = s.themeIndex,
            hunger = s.hunger,
            joy = s.joy,
            energy = s.energy,
            bornAtMillis = s.bornAtMillis,
            savedAtMillis = nowMillis(),
            loreSeen = s.loreSeen,
            reefBest = s.reefBest,
            bubbleBest = s.bubbleBest,
            serpentBest = s.serpentBest,
            duelBest = s.duelBest,
            pearlBest = s.pearlBest,
            coins = s.coins,
            ownedItems = ownedItemsString(s.ownedItems),
            equippedItems = ownedItemsString(s.equippedItems),
            foodStock = encodeFoodStock(s.foodStock)
        )
    }

    fun restoreProgress(progress: AquariumProgress) {
        val s = _uiState.value
        val hatched = progress.bornAtMillis > 0L
        val owned = parseOwnedItems(progress.ownedItems)
        val equipped = parseOwnedItems(progress.equippedItems).intersect(owned)
        val restoredTheme = if (isThemeOwned(progress.themeIndex, owned)) {
            progress.themeIndex
        } else {
            0
        }
        val updated = s.copy(
            totalFishEaten = progress.totalFishEaten,
            themeIndex = restoredTheme,
            hunger = progress.hunger,
            joy = progress.joy,
            energy = progress.energy,
            bornAtMillis = if (hatched) progress.bornAtMillis else 0L,
            eggPhase = if (hatched) EggPhase.HATCHED else EggPhase.INTACT,
            crackTimer = 0,
            mood = resolveMood(SharkMood.HAPPY, progress.hunger, progress.joy, progress.energy, 0),
            thought = null,
            thoughtTimer = 0,
            loreSeen = progress.loreSeen.coerceIn(
                0,
                unlockedLoreCount(progress.totalFishEaten)
            ),
            reefBest = progress.reefBest.coerceAtLeast(0),
            bubbleBest = progress.bubbleBest.coerceAtLeast(0),
            serpentBest = progress.serpentBest.coerceAtLeast(0),
            duelBest = progress.duelBest.coerceAtLeast(0),
            pearlBest = progress.pearlBest.coerceAtLeast(0),
            coins = progress.coins.coerceAtLeast(0),
            ownedItems = owned,
            equippedItems = equipped,
            foodStock = parseFoodStock(progress.foodStock)
        )
        _uiState.value = updated
        if (hatched) {
            initializeWorld()
        } else {
            clearWorld()
        }
        persist(updated)
    }

    fun markLoreSeen() {
        val s = _uiState.value
        val unlocked = unlockedLoreCount(s.totalFishEaten)
        if (s.loreSeen >= unlocked) return
        val updated = s.copy(loreSeen = unlocked)
        _uiState.value = updated
        persist(updated)
    }

    fun submitReefScore(score: Int) {
        val s = _uiState.value
        val clean = score.coerceAtLeast(0)
        val updated = s.copy(
            reefBest = maxOf(s.reefBest, clean),
            coins = s.coins + clean / 2
        )
        _uiState.value = updated
        persist(updated)
    }

    fun submitBubbleScore(bubbles: Int) {
        val s = _uiState.value
        val clean = bubbles.coerceAtLeast(0)
        val updated = s.copy(
            bubbleBest = maxOf(s.bubbleBest, clean),
            coins = s.coins + clean / 3
        )
        _uiState.value = updated
        persist(updated)
    }

    fun submitSerpentScore(foods: Int) {
        val s = _uiState.value
        val clean = foods.coerceAtLeast(0)
        val updated = s.copy(
            serpentBest = maxOf(s.serpentBest, clean),
            coins = s.coins + clean / 2
        )
        _uiState.value = updated
        persist(updated)
    }

    fun tryStartDuel(cost: Int): Boolean {
        val s = _uiState.value
        if (s.coins < cost) return false
        val updated = s.copy(coins = s.coins - cost)
        _uiState.value = updated
        persist(updated)
        return true
    }

    fun submitDuelWin(seconds: Int, reward: Int) {
        val s = _uiState.value
        val clean = seconds.coerceAtLeast(1)
        val best = if (s.duelBest == 0 || clean < s.duelBest) clean else s.duelBest
        val updated = s.copy(
            duelBest = best,
            coins = s.coins + reward.coerceAtLeast(0)
        )
        _uiState.value = updated
        persist(updated)
    }

    fun awardCoins(amount: Int) {
        if (amount <= 0) return
        val s = _uiState.value
        val updated = s.copy(coins = s.coins + amount)
        _uiState.value = updated
        persist(updated)
    }

    private fun resolveMood(
        previous: SharkMood,
        hunger: Float,
        joy: Float,
        energy: Float,
        angerTimer: Int
    ): SharkMood {
        if (angerTimer > 0) return SharkMood.ANGRY

        val sleepy = if (previous == SharkMood.SLEEPY) {
            energy < TethysConfig.SLEEPY_EXIT
        } else {
            energy <= TethysConfig.SLEEPY_ENTER
        }
        if (sleepy) return SharkMood.SLEEPY

        val hungry = if (previous == SharkMood.HUNGRY) {
            hunger < TethysConfig.HUNGRY_EXIT
        } else {
            hunger <= TethysConfig.HUNGRY_ENTER
        }
        if (hungry) return SharkMood.HUNGRY

        val bored = if (previous == SharkMood.BORED) {
            joy < TethysConfig.BORED_EXIT
        } else {
            joy <= TethysConfig.BORED_ENTER
        }
        if (bored) return SharkMood.BORED

        return SharkMood.HAPPY
    }

    private fun thoughtFor(mood: SharkMood): String? = when (mood) {
        SharkMood.HUNGRY -> "><>"
        SharkMood.SLEEPY -> "z z z"
        SharkMood.BORED -> "?"
        SharkMood.ANGRY -> "!!"
        SharkMood.HAPPY -> null
    }

    fun cycleTheme() {
        val s = _uiState.value
        val premiumThemes = shopItems
            .filter { it.kind == ShopItemKind.THEME && it.id in s.ownedItems }
            .mapNotNull { it.themeIndex }
        val candidates = ((0 until FREE_THEME_COUNT) + premiumThemes)
            .distinct()
            .sorted()
        val currentIndex = candidates.indexOf(s.themeIndex)
        val next = candidates[
            if (currentIndex == -1) 0 else (currentIndex + 1) % candidates.size
        ]
        val updated = s.copy(themeIndex = next, hasInteracted = true)
        _uiState.value = updated
        persist(updated)
    }

    fun buyItem(item: ShopItem): PurchaseResult {
        val s = _uiState.value
        if (item.id in s.ownedItems) return PurchaseResult.ALREADY_OWNED
        if (s.coins < item.price) return PurchaseResult.NOT_ENOUGH_COINS
        val updateEquipped = item.kind == ShopItemKind.DECORATION ||
            item.kind == ShopItemKind.ACCESSORY
        val updated = s.copy(
            coins = s.coins - item.price,
            ownedItems = s.ownedItems + item.id,
            equippedItems = if (updateEquipped) s.equippedItems + item.id else s.equippedItems
        )
        _uiState.value = updated
        persist(updated)
        return PurchaseResult.BOUGHT
    }

    fun toggleEquip(item: ShopItem) {
        val s = _uiState.value
        if (item.kind == ShopItemKind.THEME) return
        if (item.id !in s.ownedItems) return
        val equipped = if (item.id in s.equippedItems) {
            s.equippedItems - item.id
        } else {
            s.equippedItems + item.id
        }
        val updated = s.copy(equippedItems = equipped, hasInteracted = true)
        _uiState.value = updated
        persist(updated)
    }

    fun buyFood(kind: FoodKind): PurchaseResult {
        val s = _uiState.value
        val count = s.foodCount(kind)
        if (s.coins < kind.price) return PurchaseResult.NOT_ENOUGH_COINS
        if (count >= MAX_FOOD_STOCK) return PurchaseResult.FULL
        val stock = s.foodStock.toMutableMap().apply {
            this[kind] = (count + kind.bundleSize).coerceAtMost(MAX_FOOD_STOCK)
        }
        val updated = s.copy(
            coins = s.coins - kind.price,
            foodStock = stock
        )
        _uiState.value = updated
        persist(updated)
        return PurchaseResult.BOUGHT
    }

    fun submitPearlScore(pearls: Int) {
        val s = _uiState.value
        val clean = pearls.coerceAtLeast(0)
        val updated = s.copy(
            pearlBest = maxOf(s.pearlBest, clean),
            coins = s.coins + clean / 2
        )
        _uiState.value = updated
        persist(updated)
    }

    fun updateTextSize(size: IntSize) {
        _uiState.value = _uiState.value.copy(textSize = size)
    }

    private fun newFish(species: FishSpecies, x: Float, y: Float): FishState {
        val profile = speciesProfile(species)
        val speed = profile.speedMin + random.nextFloat() * (profile.speedMax - profile.speedMin)
        val direction = if (random.nextBoolean()) -1f else 1f
        val target = randomRoamTarget()
        return FishState(
            species = species,
            x = x,
            y = y,
            velocityX = speed * direction,
            velocityY = (random.nextFloat() - 0.5f) * 0.3f,
            alive = true,
            wanderTimer = random.nextInt(
                TethysConfig.WANDER_INTERVAL_MIN,
                TethysConfig.WANDER_INTERVAL_MAX
            ),
            roamX = target.first,
            roamY = target.second
        )
    }

    private fun randomRoamTarget(): Pair<Float, Float> {
        val margin = TethysConfig.FISH_ROAM_MARGIN
        val maxX = (maxWidthPx - margin).coerceAtLeast(margin)
        val maxY = (maxHeightPx - margin).coerceAtLeast(margin)
        val targetX = margin + random.nextFloat() * (maxX - margin)
        val targetY = margin + random.nextFloat() * (maxY - margin)
        return targetX to targetY
    }

    private fun sizeOf(species: FishSpecies): Pair<Float, Float> =
        speciesSizes[species] ?: (40f to 24f)

    private fun d2(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        return dx * dx + dy * dy
    }
}
