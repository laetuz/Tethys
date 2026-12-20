package id.neotica.tethys.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.neotica.tethys.data.ScoreShare
import id.neotica.tethys.ui.screen.characters.ANGLER_LURE_ON_LEFT
import id.neotica.tethys.ui.screen.characters.SHARK_NORMAL
import id.neotica.tethys.ui.theme.AquariumColors
import id.neotica.tethys.utils.mirror
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

const val DUEL_ENTRY_COST = 3
const val DUEL_WIN_REWARD = 12

private const val RESOLVE_SECONDS = 0.7f
private const val INVULN_SECONDS = 1.1f
private const val BOSS_HP = 10
private const val MAX_HEARTS = 3
private const val WAVE_COUNT = 3
private const val BOSS_INTRO_SECONDS = 1.8f
private const val BITE_RADIUS = 76f
private const val UNDERLING_BITE_RADIUS = 90f
private const val UNDERLING_DANGER_RADIUS = 72f
private const val EMBER_NORMAL = 2.2f
private const val EMBER_WARN = 0.5f
private const val EMBER_RED = 1.5f
private const val EMBER_CYCLE = EMBER_NORMAL + EMBER_WARN + EMBER_RED
private const val SPITTER_COOLDOWN = 2.8f
private const val SPITTER_TELEGRAPH = 0.5f
private const val BOLT_SPEED = 520f

private val DANGER_RED = Color(0xFFFF5252)

private enum class DuelPhase {
    READY,
    WAVES,
    BOSS_INTRO,
    FIGHT,
    WON,
    LOST
}

private enum class BossAttack {
    INK,
    SLAM,
    WHIRL
}

private enum class Facing {
    LEFT,
    RIGHT,
    UP,
    DOWN
}

private enum class UnderlingType {
    EMBER,
    SPITTER
}

private data class InkDrop(
    val x: Float,
    val y: Float,
    val vy: Float
)

private data class Bolt(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float
)

private data class Underling(
    val type: UnderlingType,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val cycle: Float,
    val cooldown: Float,
    val telegraph: Float
)

private data class DuelArena(
    val widthPx: Float,
    val heightPx: Float,
    val bossY: Float,
    val bossW: Float,
    val bossH: Float,
    val minSharkX: Float,
    val maxSharkX: Float,
    val minSharkY: Float,
    val maxSharkY: Float,
    val headOffset: Float
)

private data class DuelState(
    val phase: DuelPhase = DuelPhase.READY,
    val sharkX: Float = 0f,
    val sharkY: Float = 0f,
    val facing: Facing = Facing.LEFT,
    val hearts: Int = MAX_HEARTS,
    val bossHp: Int = BOSS_HP,
    val waveIndex: Int = 0,
    val underlings: List<Underling> = emptyList(),
    val bolts: List<Bolt> = emptyList(),
    val attack: BossAttack = BossAttack.INK,
    val stage: Int = 0,
    val stageTime: Float = 0.9f,
    val invuln: Float = 0f,
    val time: Float = 0f,
    val drops: List<InkDrop> = emptyList(),
    val slamX: Float = 0f,
    val weakPoint: Offset? = null,
    val introTimer: Float = 0f,
    val flash: Float = 0f,
    val message: String = ""
)

@Composable
fun DeepDuelGame(
    colors: AquariumColors,
    coins: Int,
    bestSeconds: Int,
    onPayEntry: () -> Boolean,
    onEatUnderling: () -> Unit,
    onWin: (Int) -> Unit,
    onExit: () -> Unit,
    onShareScore: ((ScoreShare) -> Unit)? = null
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val bossY = heightPx * 0.14f

            val probeStyle = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 10.sp
            )

            fun measure(art: String) = textMeasurer.measure(
                AnnotatedString(art),
                probeStyle
            )

            val bossProbe = remember(widthPx) { measure(ANGLER_LURE_ON_LEFT) }
            val bossScale = (widthPx * 0.55f) /
                bossProbe.size.width.toFloat().coerceAtLeast(1f)
            val bossFont = (10f * bossScale).sp
            val bossWidth = bossProbe.size.width * bossScale
            val bossHeight = bossProbe.size.height * bossScale

            val sharkProbe = remember(widthPx) { measure(SHARK_NORMAL) }
            val sharkScale = (widthPx * 0.5f) /
                sharkProbe.size.width.toFloat().coerceAtLeast(1f)
            val sharkFont = (10f * sharkScale).sp
            val sharkWidth = sharkProbe.size.width * sharkScale
            val sharkHeight = sharkProbe.size.height * sharkScale

            val emberProbe = remember(widthPx) { measure(EMBER_JELLY_ART) }
            val emberScale = (widthPx * 0.17f) /
                emberProbe.size.width.toFloat().coerceAtLeast(1f)
            val emberFont = (10f * emberScale).sp
            val emberWidth = emberProbe.size.width * emberScale
            val emberHeight = emberProbe.size.height * emberScale

            val spitterProbe = remember(widthPx) { measure(SPITTER_JELLY_ART) }
            val spitterScale = (widthPx * 0.15f) /
                spitterProbe.size.width.toFloat().coerceAtLeast(1f)
            val spitterFont = (10f * spitterScale).sp
            val spitterWidth = spitterProbe.size.width * spitterScale
            val spitterHeight = spitterProbe.size.height * spitterScale

            val minSharkX = 0f
            val maxSharkX = widthPx
            val minSharkY = bossY + bossHeight * 0.35f
            val maxSharkY = (heightPx - 150f).coerceAtLeast(minSharkY + 40f)

            val arena = DuelArena(
                widthPx = widthPx,
                heightPx = heightPx,
                bossY = bossY,
                bossW = bossWidth,
                bossH = bossHeight,
                minSharkX = minSharkX,
                maxSharkX = maxSharkX,
                minSharkY = minSharkY,
                maxSharkY = maxSharkY,
                headOffset = sharkWidth * 0.38f
            )

            fun freshEncounter(): DuelState = DuelState(
                phase = DuelPhase.WAVES,
                sharkX = widthPx / 2f,
                sharkY = maxSharkY,
                facing = Facing.LEFT,
                hearts = MAX_HEARTS,
                bossHp = BOSS_HP,
                waveIndex = 0,
                underlings = spawnWave(0, arena),
                attack = BossAttack.entries.random(),
                stage = 0,
                stageTime = telegraphFor(BOSS_HP),
                slamX = widthPx / 2f
            )

            var state by remember {
                mutableStateOf(
                    DuelState(
                        phase = DuelPhase.READY,
                        sharkX = widthPx / 2f,
                        sharkY = maxSharkY,
                        facing = Facing.LEFT
                    )
                )
            }
            var confirmExit by remember { mutableStateOf(false) }
            var stickVector by remember { mutableStateOf(Offset.Zero) }
            var knobOffset by remember { mutableStateOf(Offset.Zero) }
            val confirmExitState by rememberUpdatedState(confirmExit)
            val eatUnderlingState by rememberUpdatedState(onEatUnderling)
            val stickState by rememberUpdatedState(stickVector)

            LaunchedEffect(confirmExit) {
                if (confirmExit) {
                    stickVector = Offset.Zero
                    knobOffset = Offset.Zero
                    delay(4000)
                    confirmExit = false
                }
            }

            LaunchedEffect(widthPx, heightPx) {
                var last = 0L
                while (isActive) {
                    withFrameNanos { now ->
                        val dt = if (last == 0L) {
                            0f
                        } else {
                            ((now - last) / 1_000_000_000.0)
                                .toFloat()
                                .coerceIn(0f, 0.1f)
                        }
                        last = now
                        if (dt > 0f && !confirmExitState) {
                            state = applyStick(state, stickState, dt, arena)
                            state = advanceDuel(
                                state = state,
                                dt = dt,
                                arena = arena,
                                onEatUnderling = eatUnderlingState
                            )
                        }
                    }
                }
            }

            LaunchedEffect(state.phase) {
                if (state.phase == DuelPhase.WON) {
                    onWin(state.time.toInt().coerceAtLeast(1))
                }
                if (state.phase != DuelPhase.WAVES && state.phase != DuelPhase.FIGHT) {
                    stickVector = Offset.Zero
                    knobOffset = Offset.Zero
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .border(1.dp, colors.shark.copy(alpha = 0.6f))
            )

            if (state.phase == DuelPhase.FIGHT &&
                state.attack == BossAttack.SLAM &&
                state.stage <= 1
            ) {
                val dangerAlpha = if (state.stage == 0) 0.22f else 0.4f
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(10.dp)
                        .offset(x = with(density) { (state.slamX - 13f).toDp() })
                        .background(colors.food.copy(alpha = dangerAlpha))
                )
            }

            if (state.phase != DuelPhase.WAVES) {
                Text(
                    text = ANGLER_LURE_ON_LEFT,
                    color = if (state.flash > 0f) {
                        colors.food
                    } else {
                        colors.angler
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = bossFont,
                    lineHeight = bossFont,
                    softWrap = false,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = with(density) { bossY.toDp() })
                )
            }

            state.underlings.forEach { underling ->
                val isEmber = underling.type == UnderlingType.EMBER
                val color = if (isEmber) {
                    val cycle = underling.cycle % EMBER_CYCLE
                    when {
                        cycle < EMBER_NORMAL -> colors.puffer
                        cycle < EMBER_NORMAL + EMBER_WARN ->
                            if (((cycle - EMBER_NORMAL) * 12f).toInt() % 2 == 0) {
                                DANGER_RED
                            } else {
                                colors.puffer
                            }
                        else -> DANGER_RED
                    }
                } else {
                    if (underling.telegraph > 0f) colors.food else colors.tuna
                }
                val art = if (isEmber) EMBER_JELLY_ART else SPITTER_JELLY_ART
                val font = if (isEmber) emberFont else spitterFont
                val artWidth = if (isEmber) emberWidth else spitterWidth
                val artHeight = if (isEmber) emberHeight else spitterHeight
                Text(
                    text = art,
                    color = color,
                    fontFamily = FontFamily.Monospace,
                    fontSize = font,
                    lineHeight = font,
                    softWrap = false,
                    modifier = Modifier.offset(
                        x = with(density) { (underling.x - artWidth / 2f).toDp() },
                        y = with(density) { (underling.y - artHeight / 2f).toDp() }
                    )
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                state.drops.forEach { drop ->
                    drawCircle(
                        color = colors.food,
                        radius = 9f,
                        center = Offset(drop.x, drop.y)
                    )
                }
                state.bolts.forEach { bolt ->
                    drawCircle(
                        color = colors.food,
                        radius = 7f,
                        center = Offset(bolt.x, bolt.y)
                    )
                }
                val weakPoint = state.weakPoint
                if (weakPoint != null) {
                    val pulse = 1f + 0.15f * sin(state.time * 6f)
                    drawCircle(
                        color = colors.food.copy(alpha = 0.9f),
                        radius = 20f * pulse,
                        center = weakPoint,
                        style = Stroke(width = 4f)
                    )
                    drawCircle(
                        color = colors.food,
                        radius = 7f,
                        center = weakPoint
                    )
                }
            }

            val targetAngle = when (state.facing) {
                Facing.LEFT, Facing.RIGHT -> 0f
                Facing.UP -> 90f
                Facing.DOWN -> -90f
            }
            val rotation by animateFloatAsState(targetAngle, label = "sharkRotation")
            val mirroredShark = remember { SHARK_NORMAL.mirror() }
            val sharkArt = if (state.facing == Facing.RIGHT) mirroredShark else SHARK_NORMAL
            val unit = facingUnit(state.facing)
            val artCenterX = state.sharkX - unit.x * arena.headOffset
            val artCenterY = state.sharkY - unit.y * arena.headOffset

            Text(
                text = sharkArt,
                color = if (state.invuln > 0f && (state.time * 10f).toInt() % 2 == 0) {
                    colors.shark.copy(alpha = 0.4f)
                } else {
                    colors.shark
                },
                fontFamily = FontFamily.Monospace,
                fontSize = sharkFont,
                lineHeight = sharkFont,
                softWrap = false,
                modifier = Modifier
                    .offset(
                        x = with(density) { (artCenterX - sharkWidth / 2f).toDp() },
                        y = with(density) { (artCenterY - sharkHeight / 2f).toDp() }
                    )
                    .rotate(rotation)
            )

            val hearts = buildString {
                repeat(MAX_HEARTS) { index ->
                    append(if (index < state.hearts) "\u2665\uFE0E" else "\u2661\uFE0E")
                }
            }
            val bossBar = buildString {
                repeat(BOSS_HP) { index ->
                    append(if (index < state.bossHp) "\u25ae" else "\u25af")
                }
            }
            val hud = when (state.phase) {
                DuelPhase.READY -> "$hearts · DEEP DUEL"
                DuelPhase.WAVES ->
                    "$hearts · WAVE ${state.waveIndex + 1}/$WAVE_COUNT · " +
                        "JELLIES ${state.underlings.size}"
                DuelPhase.BOSS_INTRO -> "$hearts · THE ANGLER QUEEN"
                else -> "$hearts · BOSS $bossBar · ${state.time.toInt()}s"
            }
            Text(
                text = hud,
                color = colors.shark.copy(alpha = 0.85f),
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
            )

            val attackLabel = when (state.attack) {
                BossAttack.INK -> "INK VOLLEY"
                BossAttack.SLAM -> "TENTACLE SLAM"
                BossAttack.WHIRL -> "WHIRLPOOL"
            }
            val warning = when {
                state.phase == DuelPhase.WAVES -> "EAT THE JELLIES · RED ONES BITE BACK"
                state.phase == DuelPhase.FIGHT && state.stage == 0 ->
                    "$attackLabel INCOMING"
                state.phase == DuelPhase.FIGHT && state.stage == 2 ->
                    "WEAK POINT · BITE WITH YOUR HEAD"
                else -> ""
            }
            Text(
                text = if (state.message.isNotEmpty() && state.flash > 0f) {
                    state.message
                } else {
                    warning
                },
                color = if (state.phase == DuelPhase.FIGHT && state.stage == 2) {
                    colors.food
                } else {
                    colors.shark.copy(alpha = 0.7f)
                },
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 44.dp)
            )

            when (state.phase) {
                DuelPhase.READY -> DuelCenter(
                    colors = colors,
                    title = "DEEP DUEL",
                    lines = listOf(
                        "ANGLER QUEEN AWAITS BEYOND $WAVE_COUNT WAVES",
                        "ENTRY $DUEL_ENTRY_COST COINS · WIN $DUEL_WIN_REWARD",
                        "COINS $coins",
                        if (bestSeconds > 0) "BEST ${bestSeconds}s" else "BEST —",
                        "JOYSTICK TO SWIM · HEADBUTT TO BITE"
                    ),
                    actionLabel = if (coins >= DUEL_ENTRY_COST) {
                        "FIGHT · $DUEL_ENTRY_COST COINS"
                    } else {
                        "NEED $DUEL_ENTRY_COST COINS"
                    },
                    onAction = {
                        state = if (onPayEntry()) {
                            freshEncounter()
                        } else {
                            state.copy(message = "NEED $DUEL_ENTRY_COST COINS")
                        }
                    }
                )
                DuelPhase.BOSS_INTRO -> DuelCenter(
                    colors = colors,
                    title = "THE ANGLER QUEEN",
                    lines = listOf("APPROACHES")
                )
                else -> Unit
            }

            if (state.phase == DuelPhase.WAVES || state.phase == DuelPhase.FIGHT) {
                DuelJoystick(
                    colors = colors,
                    knobOffset = knobOffset,
                    onStick = { offset, vector ->
                        knobOffset = offset
                        stickVector = vector
                    },
                    onRelease = {
                        knobOffset = Offset.Zero
                        stickVector = Offset.Zero
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(20.dp)
                )
            }

            GameCloseButton(
                colors = colors,
                onClick = { confirmExit = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            )

            when (state.phase) {
                DuelPhase.WON -> DuelEndOverlay(
                    colors = colors,
                    title = "VICTORY",
                    lines = listOf(
                        "TIME ${state.time.toInt()}s",
                        "+$DUEL_WIN_REWARD COINS"
                    ),
                    message = if (state.message.startsWith("NEED")) {
                        state.message
                    } else {
                        null
                    },
                    restartLabel = "REMATCH ($DUEL_ENTRY_COST COINS)",
                    onRestart = {
                        state = if (onPayEntry()) {
                            freshEncounter()
                        } else {
                            state.copy(message = "NEED $DUEL_ENTRY_COST COINS")
                        }
                    },
                    onQuit = onExit,
                    onShare = onShareScore?.let { share ->
                        {
                            val time = state.time.toInt()
                            share(
                                ScoreShare(
                                    title = "DEEP DUEL",
                                    scoreLabel = "TIME",
                                    scoreValue = "${time}s",
                                    bestLabel = "BEST",
                                    bestValue = if (bestSeconds > 0) {
                                        "${minOf(bestSeconds, time)}s"
                                    } else {
                                        "${time}s"
                                    },
                                    detail = "ANGLER QUEEN DEFEATED · +$DUEL_WIN_REWARD COINS"
                                )
                            )
                        }
                    }
                )
                DuelPhase.LOST -> DuelEndOverlay(
                    colors = colors,
                    title = "DEFEATED",
                    lines = listOf("UNDERLINGS: ${state.waveIndex + 1}/$WAVE_COUNT"),
                    message = if (state.message.startsWith("NEED")) {
                        state.message
                    } else {
                        null
                    },
                    restartLabel = "RETRY ($DUEL_ENTRY_COST COINS)",
                    onRestart = {
                        state = if (onPayEntry()) {
                            freshEncounter()
                        } else {
                            state.copy(message = "NEED $DUEL_ENTRY_COST COINS")
                        }
                    },
                    onQuit = onExit,
                    onShare = onShareScore?.let { share ->
                        {
                            share(
                                ScoreShare(
                                    title = "DEEP DUEL",
                                    scoreLabel = "WAVE",
                                    scoreValue = "${state.waveIndex + 1}/$WAVE_COUNT",
                                    bestLabel = "BEST",
                                    bestValue = if (bestSeconds > 0) "${bestSeconds}s" else "—",
                                    detail = "DEFEATED"
                                )
                            )
                        }
                    }
                )
                else -> Unit
            }

            if (confirmExit) {
                ExitConfirmBar(
                    colors = colors,
                    onExit = onExit,
                    onDismiss = { confirmExit = false },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun DuelCenter(
    colors: AquariumColors,
    title: String,
    lines: List<String>,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Text(
            text = title,
            color = colors.shark,
            fontFamily = FontFamily.Monospace,
            fontSize = 22.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        lines.forEach { line ->
            Text(
                text = line,
                color = colors.shark.copy(alpha = 0.7f),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(14.dp))
            GameActionButton(
                label = actionLabel,
                color = colors.shark,
                onClick = onAction
            )
        }
    }
}

@Composable
private fun DuelEndOverlay(
    colors: AquariumColors,
    title: String,
    lines: List<String>,
    message: String?,
    restartLabel: String,
    onRestart: () -> Unit,
    onQuit: () -> Unit,
    onShare: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Text(
            text = title,
            color = colors.shark,
            fontFamily = FontFamily.Monospace,
            fontSize = 22.sp
        )
        lines.forEach { line ->
            Text(
                text = line,
                color = colors.shark.copy(alpha = 0.75f),
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp
            )
        }
        if (message != null) {
            Text(
                text = message,
                color = colors.food,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        GameOverActions(
            colors = colors,
            onRestart = onRestart,
            onQuit = onQuit,
            restartLabel = restartLabel,
            onShare = onShare
        )
    }
}

@Composable
private fun DuelJoystick(
    colors: AquariumColors,
    knobOffset: Offset,
    onStick: (Offset, Offset) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val maxTravel = with(density) { 36.dp.toPx() }
    Box(
        modifier = modifier
            .size(180.dp)
            .pointerInput(Unit) {
                fun update(position: Offset) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    var offset = position - center
                    val length = hypot(offset.x, offset.y)
                    if (length > maxTravel) {
                        offset = offset * (maxTravel / length)
                    }
                    val vector = if (maxTravel > 0f) {
                        offset / maxTravel
                    } else {
                        Offset.Zero
                    }
                    onStick(offset, vector)
                }
                detectDragGestures(
                    onDragStart = { update(it) },
                    onDragEnd = { onRelease() },
                    onDragCancel = { onRelease() }
                ) { change, _ ->
                    change.consume()
                    update(change.position)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(128.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension / 2f - 2f
            drawCircle(
                color = colors.shark.copy(alpha = 0.35f),
                radius = baseRadius,
                center = center,
                style = Stroke(width = 2f)
            )
            val knobCenter = center + knobOffset
            val knobRadius = 28.dp.toPx()
            drawCircle(
                color = colors.shark.copy(alpha = 0.5f),
                radius = knobRadius,
                center = knobCenter
            )
            drawCircle(
                color = colors.shark.copy(alpha = 0.85f),
                radius = knobRadius,
                center = knobCenter,
                style = Stroke(width = 2f)
            )
        }
    }
}

private fun applyStick(
    state: DuelState,
    stick: Offset,
    dt: Float,
    arena: DuelArena
): DuelState {
    if (state.phase != DuelPhase.WAVES && state.phase != DuelPhase.FIGHT) {
        return state
    }
    val magnitude = hypot(stick.x, stick.y)
    if (magnitude < 0.15f) return state
    val strength = ((magnitude - 0.15f) / 0.85f).coerceIn(0f, 1f)
    val speed = arena.heightPx * 0.40f * strength
    val ux = stick.x / magnitude
    val uy = stick.y / magnitude
    val facing = when {
        abs(ux) > abs(uy) + 0.15f ->
            if (ux > 0f) Facing.RIGHT else Facing.LEFT
        abs(uy) > 0.15f ->
            if (uy > 0f) Facing.DOWN else Facing.UP
        else -> state.facing
    }
    val range = arena.maxSharkX - arena.minSharkX
    var nextX = state.sharkX + ux * speed * dt
    if (range > 0f) {
        nextX = ((nextX - arena.minSharkX) % range + range) % range + arena.minSharkX
    }
    return state.copy(
        sharkX = nextX,
        sharkY = (state.sharkY + uy * speed * dt)
            .coerceIn(arena.minSharkY, arena.maxSharkY),
        facing = facing
    )
}

private fun facingUnit(facing: Facing): Offset = when (facing) {
    Facing.LEFT -> Offset(-1f, 0f)
    Facing.RIGHT -> Offset(1f, 0f)
    Facing.UP -> Offset(0f, -1f)
    Facing.DOWN -> Offset(0f, 1f)
}

private fun bodyCenter(state: DuelState, headOffset: Float): Offset {
    val unit = facingUnit(state.facing)
    return Offset(
        state.sharkX - unit.x * headOffset,
        state.sharkY - unit.y * headOffset
    )
}

private fun bossPhase(hp: Int): Int = when {
    hp > 7 -> 1
    hp > 3 -> 2
    else -> 3
}

private fun telegraphFor(hp: Int): Float = when (bossPhase(hp)) {
    1 -> 0.9f
    2 -> 0.78f
    else -> 0.62f
}

private fun openingFor(hp: Int): Float = when (bossPhase(hp)) {
    1 -> 2.4f
    2 -> 2.2f
    else -> 2.0f
}

private fun inkCountFor(hp: Int): Int = when (bossPhase(hp)) {
    1 -> 3
    2 -> 4
    else -> 5
}

private fun whirlPullFor(hp: Int): Float = when (bossPhase(hp)) {
    1 -> 1.6f
    2 -> 2.1f
    else -> 2.6f
}

private fun emberIsRed(underling: Underling): Boolean {
    val cycle = underling.cycle % EMBER_CYCLE
    return cycle >= EMBER_NORMAL + EMBER_WARN
}

private fun spawnWave(index: Int, arena: DuelArena): List<Underling> {
    val types: List<UnderlingType> = when (index) {
        0 -> listOf(UnderlingType.EMBER, UnderlingType.EMBER)
        1 -> listOf(UnderlingType.EMBER, UnderlingType.SPITTER, UnderlingType.SPITTER)
        else -> listOf(
            UnderlingType.EMBER,
            UnderlingType.EMBER,
            UnderlingType.SPITTER,
            UnderlingType.SPITTER
        )
    }
    val minX = 100f
    val maxX = arena.widthPx - 100f
    val minY = arena.minSharkY + 60f
    val maxY = (arena.heightPx * 0.58f).coerceAtLeast(minY + 40f)
    return types.map { type ->
        val angle = Random.nextFloat() * 6.2832f
        val speed = 30f + Random.nextFloat() * 40f
        Underling(
            type = type,
            x = minX + Random.nextFloat() * (maxX - minX),
            y = minY + Random.nextFloat() * (maxY - minY),
            vx = cos(angle) * speed,
            vy = sin(angle) * speed,
            cycle = Random.nextFloat() * EMBER_CYCLE,
            cooldown = 1.2f + Random.nextFloat() * 1.5f,
            telegraph = 0f
        )
    }
}

private fun hurt(state: DuelState): DuelState = state.copy(
    hearts = state.hearts - 1,
    invuln = INVULN_SECONDS,
    flash = 0.35f,
    message = "HIT!"
)

private fun nextAttackState(state: DuelState, widthPx: Float): DuelState = state.copy(
    attack = BossAttack.entries.random(),
    stage = 0,
    stageTime = telegraphFor(state.bossHp),
    slamX = 100f + Random.nextFloat() * (widthPx - 200f),
    weakPoint = null
)

private fun randomWeakPoint(arena: DuelArena): Offset {
    val bossLeft = (arena.widthPx - arena.bossW) / 2f
    val weakX = (bossLeft - 20f + Random.nextFloat() * (arena.bossW + 40f))
        .coerceIn(arena.minSharkX, arena.maxSharkX)
    val weakTop = (arena.bossY + arena.bossH * 0.45f)
        .coerceAtLeast(arena.minSharkY)
    val weakBottom = (arena.bossY + arena.bossH + 40f)
        .coerceIn(weakTop, arena.maxSharkY)
    val weakY = weakTop + Random.nextFloat() * (weakBottom - weakTop).coerceAtLeast(1f)
    return Offset(weakX, weakY)
}

private fun advanceDuel(
    state: DuelState,
    dt: Float,
    arena: DuelArena,
    onEatUnderling: () -> Unit
): DuelState = when (state.phase) {
    DuelPhase.READY, DuelPhase.WON, DuelPhase.LOST -> state
    DuelPhase.BOSS_INTRO -> {
        val remaining = state.introTimer - dt
        if (remaining <= 0f) {
            state.copy(
                phase = DuelPhase.FIGHT,
                introTimer = 0f,
                bossHp = BOSS_HP,
                attack = BossAttack.entries.random(),
                stage = 0,
                stageTime = telegraphFor(BOSS_HP),
                weakPoint = null,
                slamX = arena.widthPx / 2f
            )
        } else {
            state.copy(introTimer = remaining)
        }
    }
    DuelPhase.WAVES -> advanceWaves(state, dt, arena, onEatUnderling)
    DuelPhase.FIGHT -> advanceFight(state, dt, arena)
}

private fun advanceWaves(
    state: DuelState,
    dt: Float,
    arena: DuelArena,
    onEatUnderling: () -> Unit
): DuelState {
    var s = state.copy(
        time = state.time + dt,
        invuln = (state.invuln - dt).coerceAtLeast(0f),
        flash = (state.flash - dt).coerceAtLeast(0f)
    )
    val body = bodyCenter(s, arena.headOffset)

    var bolts = s.bolts
        .map { bolt -> bolt.copy(x = bolt.x + bolt.vx * dt, y = bolt.y + bolt.vy * dt) }
        .filter {
            it.x > -40f && it.x < arena.widthPx + 40f &&
                it.y > -40f && it.y < arena.heightPx + 40f
        }

    val spawned = mutableListOf<Bolt>()
    var underlings = s.underlings.map { underling ->
        updateUnderling(underling, dt, arena, body, spawned)
    }
    bolts = bolts + spawned

    if (s.invuln <= 0f) {
        val hitBolt = bolts.firstOrNull { bolt ->
            hypot(bolt.x - body.x, bolt.y - body.y) < 50f
        }
        if (hitBolt != null) {
            bolts = bolts - hitBolt
            s = hurt(s)
        }
    }

    val head = Offset(s.sharkX, s.sharkY)
    val bodyNow = bodyCenter(s, arena.headOffset)
    underlings = underlings.filter { underling ->
        val headDistance = hypot(underling.x - head.x, underling.y - head.y)
        val bodyDistance = hypot(underling.x - bodyNow.x, underling.y - bodyNow.y)
        if (underling.type == UnderlingType.EMBER && emberIsRed(underling)) {
            if (bodyDistance <= UNDERLING_DANGER_RADIUS && s.invuln <= 0f) {
                s = hurt(s)
            }
            true
        } else if (headDistance <= UNDERLING_BITE_RADIUS) {
            onEatUnderling()
            s = s.copy(flash = 0.2f, message = "ATE +1")
            false
        } else {
            true
        }
    }

    if (underlings.isEmpty()) {
        if (s.waveIndex < WAVE_COUNT - 1) {
            val nextIndex = s.waveIndex + 1
            s = s.copy(
                waveIndex = nextIndex,
                hearts = (s.hearts + 1).coerceAtMost(MAX_HEARTS),
                underlings = spawnWave(nextIndex, arena),
                bolts = emptyList(),
                flash = 0.4f,
                message = "WAVE CLEAR · +1 HEART"
            )
        } else {
            s = s.copy(
                phase = DuelPhase.BOSS_INTRO,
                underlings = emptyList(),
                bolts = emptyList(),
                introTimer = BOSS_INTRO_SECONDS,
                flash = 0f,
                message = ""
            )
        }
    }

    if (s.hearts <= 0) {
        return s.copy(
            phase = DuelPhase.LOST,
            underlings = emptyList(),
            bolts = emptyList()
        )
    }
    return s.copy(underlings = underlings, bolts = bolts)
}

private fun updateUnderling(
    underling: Underling,
    dt: Float,
    arena: DuelArena,
    sharkBody: Offset,
    outBolts: MutableList<Bolt>
): Underling {
    var x = underling.x + underling.vx * dt
    var y = underling.y + underling.vy * dt
    var vx = underling.vx
    var vy = underling.vy
    val minX = 100f
    val maxX = arena.widthPx - 100f
    val minY = arena.minSharkY + 20f
    val maxY = arena.heightPx * 0.62f
    if (x < minX) {
        x = minX
        vx = abs(vx)
    }
    if (x > maxX) {
        x = maxX
        vx = -abs(vx)
    }
    if (y < minY) {
        y = minY
        vy = abs(vy)
    }
    if (y > maxY) {
        y = maxY
        vy = -abs(vy)
    }

    var cycle = (underling.cycle + dt) % EMBER_CYCLE
    var cooldown = underling.cooldown - dt
    var telegraph = underling.telegraph

    if (underling.type == UnderlingType.SPITTER) {
        if (telegraph > 0f) {
            telegraph -= dt
            if (telegraph <= 0f) {
                telegraph = 0f
                cooldown = SPITTER_COOLDOWN
                val dx = sharkBody.x - x
                val dy = sharkBody.y - y
                val length = hypot(dx, dy).coerceAtLeast(1f)
                outBolts.add(
                    Bolt(
                        x = x,
                        y = y,
                        vx = dx / length * BOLT_SPEED,
                        vy = dy / length * BOLT_SPEED
                    )
                )
            }
        } else if (cooldown <= 0f) {
            telegraph = SPITTER_TELEGRAPH
        }
    }

    return underling.copy(
        x = x,
        y = y,
        vx = vx,
        vy = vy,
        cycle = cycle,
        cooldown = cooldown,
        telegraph = telegraph
    )
}

private fun advanceFight(
    state: DuelState,
    dt: Float,
    arena: DuelArena
): DuelState {
    var s = state.copy(
        time = state.time + dt,
        stageTime = state.stageTime - dt,
        invuln = (state.invuln - dt).coerceAtLeast(0f),
        flash = (state.flash - dt).coerceAtLeast(0f)
    )

    var drops = s.drops
        .map { it.copy(y = it.y + it.vy * dt) }
        .filter { it.y < arena.heightPx + 60f }

    if (s.attack == BossAttack.WHIRL && s.stage == 1) {
        val pull = whirlPullFor(s.bossHp) * dt
        s = s.copy(
            sharkX = (s.sharkX + (arena.widthPx / 2f - s.sharkX) * pull)
                .coerceIn(arena.minSharkX, arena.maxSharkX),
            sharkY = (s.sharkY + (arena.heightPx / 2f - s.sharkY) * pull)
                .coerceIn(arena.minSharkY, arena.maxSharkY)
        )
    }

    val body = bodyCenter(s, arena.headOffset)

    if (s.invuln <= 0f) {
        val hitDrop = drops.firstOrNull { drop ->
            abs(drop.x - body.x) < 46f && abs(drop.y - body.y) < 60f
        }
        if (hitDrop != null) {
            drops = drops - hitDrop
            s = hurt(s)
        }
    }

    val weakPoint = s.weakPoint
    if (s.stage == 2 && weakPoint != null) {
        val distance = hypot(s.sharkX - weakPoint.x, s.sharkY - weakPoint.y)
        if (distance <= BITE_RADIUS) {
            s = nextAttackState(
                s.copy(
                    bossHp = s.bossHp - 1,
                    flash = 0.25f,
                    message = "BITE!"
                ),
                arena.widthPx
            )
        }
    }

    if (s.stageTime <= 0f) {
        when (s.stage) {
            0 -> {
                s = s.copy(stage = 1, stageTime = RESOLVE_SECONDS)
                if (s.attack == BossAttack.INK) {
                    val count = inkCountFor(s.bossHp)
                    drops = drops + List(count) {
                        InkDrop(
                            x = 90f + Random.nextFloat() * (arena.widthPx - 180f),
                            y = arena.bossY + 120f,
                            vy = arena.heightPx * (0.45f + Random.nextFloat() * 0.2f)
                        )
                    }
                }
            }
            1 -> {
                val bodyNow = bodyCenter(s, arena.headOffset)
                if (s.invuln <= 0f) {
                    when (s.attack) {
                        BossAttack.SLAM -> if (abs(bodyNow.x - s.slamX) < 90f) {
                            s = hurt(s)
                        }
                        BossAttack.WHIRL -> if (
                            hypot(
                                bodyNow.x - arena.widthPx / 2f,
                                bodyNow.y - arena.heightPx / 2f
                            ) < 110f
                        ) {
                            s = hurt(s)
                        }
                        BossAttack.INK -> Unit
                    }
                }
                s = s.copy(
                    stage = 2,
                    stageTime = openingFor(s.bossHp),
                    weakPoint = randomWeakPoint(arena)
                )
            }
            else -> {
                if (s.weakPoint != null) {
                    s = s.copy(flash = 0.3f, message = "MISSED")
                }
                s = nextAttackState(s, arena.widthPx)
            }
        }
    }

    if (s.hearts <= 0) {
        return s.copy(phase = DuelPhase.LOST, drops = emptyList())
    }
    if (s.bossHp <= 0) {
        return s.copy(phase = DuelPhase.WON, drops = emptyList())
    }
    return s.copy(drops = drops)
}
