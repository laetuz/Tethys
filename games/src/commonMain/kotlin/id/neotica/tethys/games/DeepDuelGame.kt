package id.neotica.tethys.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import id.neotica.tethys.ui.screen.characters.ANGLER_LURE_ON_LEFT
import id.neotica.tethys.ui.screen.characters.SHARK_NORMAL
import id.neotica.tethys.ui.theme.AquariumColors
import id.neotica.tethys.utils.mirror
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

const val DUEL_ENTRY_COST = 3
const val DUEL_WIN_REWARD = 12

private const val TELEGRAPH_SECONDS = 0.9f
private const val RESOLVE_SECONDS = 0.7f
private const val OPENING_SECONDS = 2.4f
private const val INVULN_SECONDS = 1.1f
private const val BOSS_HP = 5
private const val MAX_HEARTS = 3
private const val BITE_RADIUS = 62f

private enum class DuelPhase {
    READY,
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

private data class InkDrop(
    val x: Float,
    val y: Float,
    val vy: Float
)

private data class DuelState(
    val phase: DuelPhase = DuelPhase.READY,
    val sharkX: Float = 0f,
    val sharkY: Float = 0f,
    val facing: Facing = Facing.LEFT,
    val hearts: Int = MAX_HEARTS,
    val bossHp: Int = BOSS_HP,
    val attack: BossAttack = BossAttack.INK,
    val stage: Int = 0,
    val stageTime: Float = TELEGRAPH_SECONDS,
    val invuln: Float = 0f,
    val time: Float = 0f,
    val drops: List<InkDrop> = emptyList(),
    val slamX: Float = 0f,
    val weakPoint: Offset? = null,
    val flash: Float = 0f,
    val message: String = ""
)

@Composable
fun DeepDuelGame(
    colors: AquariumColors,
    coins: Int,
    bestSeconds: Int,
    onPayEntry: () -> Boolean,
    onWin: (Int) -> Unit,
    onExit: () -> Unit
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

            val bossStyle = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 10.sp
            )
            val bossProbe = remember(widthPx) {
                textMeasurer.measure(
                    AnnotatedString(ANGLER_LURE_ON_LEFT),
                    bossStyle
                )
            }
            val bossScale = (widthPx * 0.55f) /
                bossProbe.size.width.toFloat().coerceAtLeast(1f)
            val bossFont = (10f * bossScale).sp
            val bossHeight = bossProbe.size.height * bossScale

            val sharkStyle = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 10.sp
            )
            val sharkProbe = remember(widthPx) {
                textMeasurer.measure(AnnotatedString(SHARK_NORMAL), sharkStyle)
            }
            val sharkScale = (widthPx * 0.5f) /
                sharkProbe.size.width.toFloat().coerceAtLeast(1f)
            val sharkFont = (10f * sharkScale).sp
            val sharkWidth = sharkProbe.size.width * sharkScale
            val sharkHeight = sharkProbe.size.height * sharkScale

            val minSharkX = 70f
            val maxSharkX = widthPx - 70f
            val minSharkY = bossY + bossHeight + 80f
            val maxSharkY = (heightPx - 150f).coerceAtLeast(minSharkY + 40f)

            fun freshFight(): DuelState = DuelState(
                phase = DuelPhase.FIGHT,
                sharkX = widthPx / 2f,
                sharkY = maxSharkY,
                facing = Facing.LEFT,
                hearts = MAX_HEARTS,
                bossHp = BOSS_HP,
                attack = BossAttack.entries.random(),
                stage = 0,
                stageTime = TELEGRAPH_SECONDS,
                slamX = widthPx / 2f
            )

            var state by remember {
                mutableStateOf(freshFight().copy(phase = DuelPhase.READY))
            }
            var confirmExit by remember { mutableStateOf(false) }
            val confirmExitState by rememberUpdatedState(confirmExit)

            LaunchedEffect(confirmExit) {
                if (confirmExit) {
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
                            state = advanceDuel(
                                state = state,
                                dt = dt,
                                widthPx = widthPx,
                                heightPx = heightPx,
                                bossY = bossY,
                                minSharkX = minSharkX,
                                maxSharkX = maxSharkX,
                                minSharkY = minSharkY,
                                maxSharkY = maxSharkY
                            )
                        }
                    }
                }
            }

            LaunchedEffect(state.phase) {
                if (state.phase == DuelPhase.WON) {
                    onWin(state.time.toInt().coerceAtLeast(1))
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

            Canvas(modifier = Modifier.fillMaxSize()) {
                state.drops.forEach { drop ->
                    drawCircle(
                        color = colors.food,
                        radius = 9f,
                        center = Offset(drop.x, drop.y)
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
                        x = with(density) { (state.sharkX - sharkWidth / 2f).toDp() },
                        y = with(density) { (state.sharkY - sharkHeight / 2f).toDp() }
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
            Text(
                text = "$hearts · BOSS $bossBar · ${state.time.toInt()}s",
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
                state.phase != DuelPhase.FIGHT -> ""
                state.stage == 0 -> "$attackLabel INCOMING"
                state.stage == 2 -> "WEAK POINT · SWIM INTO IT"
                else -> ""
            }
            Text(
                text = if (state.message.isNotEmpty() && state.flash > 0f) {
                    state.message
                } else {
                    warning
                },
                color = if (state.stage == 2) colors.food else colors.shark.copy(alpha = 0.7f),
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
                        "ANGLER QUEEN",
                        "ENTRY $DUEL_ENTRY_COST COINS · WIN $DUEL_WIN_REWARD",
                        "COINS $coins",
                        if (bestSeconds > 0) "BEST ${bestSeconds}s" else "BEST —",
                        "DRAG TO SWIM · SWIM INTO THE WEAK POINT",
                        if (coins >= DUEL_ENTRY_COST) "TAP TO FIGHT" else "NEED $DUEL_ENTRY_COST COINS"
                    )
                )
                DuelPhase.WON -> DuelCenter(
                    colors = colors,
                    title = "VICTORY",
                    lines = listOf(
                        "TIME ${state.time.toInt()}s",
                        "+$DUEL_WIN_REWARD COINS",
                        "TAP FOR REMATCH ($DUEL_ENTRY_COST COINS)"
                    )
                )
                DuelPhase.LOST -> DuelCenter(
                    colors = colors,
                    title = "DEFEATED",
                    lines = listOf(
                        "TAP TO RETRY ($DUEL_ENTRY_COST COINS)"
                    )
                )
                DuelPhase.FIGHT -> Unit
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(
                        widthPx,
                        heightPx,
                        minSharkX,
                        maxSharkX,
                        minSharkY,
                        maxSharkY,
                        confirmExit
                    ) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            if (confirmExit) return@detectDragGestures
                            if (state.phase != DuelPhase.FIGHT) return@detectDragGestures
                            val dx = dragAmount.x
                            val dy = dragAmount.y
                            val facing = when {
                                abs(dx) > abs(dy) + 2f ->
                                    if (dx > 0f) Facing.RIGHT else Facing.LEFT
                                abs(dy) > 2f ->
                                    if (dy > 0f) Facing.DOWN else Facing.UP
                                else -> state.facing
                            }
                            state = state.copy(
                                sharkX = (state.sharkX + dx)
                                    .coerceIn(minSharkX, maxSharkX),
                                sharkY = (state.sharkY + dy)
                                    .coerceIn(minSharkY, maxSharkY),
                                facing = facing
                            )
                        }
                    }
                    .pointerInput(widthPx, heightPx, confirmExit) {
                        detectTapGestures {
                            if (confirmExit) return@detectTapGestures
                            state = when (state.phase) {
                                DuelPhase.READY, DuelPhase.WON, DuelPhase.LOST -> {
                                    if (onPayEntry()) {
                                        freshFight()
                                    } else {
                                        state.copy(message = "NEED $DUEL_ENTRY_COST COINS")
                                    }
                                }
                                DuelPhase.FIGHT -> state
                            }
                        }
                    }
            )

            GameCloseButton(
                colors = colors,
                onClick = { confirmExit = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            )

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
    lines: List<String>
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
    }
}

private fun hurt(state: DuelState): DuelState = state.copy(
    hearts = state.hearts - 1,
    invuln = INVULN_SECONDS,
    flash = 0.35f,
    message = "HIT!"
)

private fun nextAttackState(state: DuelState, widthPx: Float): DuelState {
    val next = BossAttack.entries.random()
    val telegraph = if (state.bossHp <= 2) {
        TELEGRAPH_SECONDS * 0.75f
    } else {
        TELEGRAPH_SECONDS
    }
    return state.copy(
        attack = next,
        stage = 0,
        stageTime = telegraph,
        slamX = 100f + Random.nextFloat() * (widthPx - 200f),
        weakPoint = null
    )
}

private fun advanceDuel(
    state: DuelState,
    dt: Float,
    widthPx: Float,
    heightPx: Float,
    bossY: Float,
    minSharkX: Float,
    maxSharkX: Float,
    minSharkY: Float,
    maxSharkY: Float
): DuelState {
    if (state.phase != DuelPhase.FIGHT) return state

    var s = state.copy(
        time = state.time + dt,
        stageTime = state.stageTime - dt,
        invuln = (state.invuln - dt).coerceAtLeast(0f),
        flash = (state.flash - dt).coerceAtLeast(0f)
    )

    var drops = s.drops
        .map { it.copy(y = it.y + it.vy * dt) }
        .filter { it.y < heightPx + 60f }

    if (s.attack == BossAttack.WHIRL && s.stage == 1) {
        val centerX = widthPx / 2f
        val centerY = heightPx / 2f
        val pullX = (centerX - s.sharkX) * 1.6f * dt
        val pullY = (centerY - s.sharkY) * 1.6f * dt
        s = s.copy(
            sharkX = (s.sharkX + pullX).coerceIn(minSharkX, maxSharkX),
            sharkY = (s.sharkY + pullY).coerceIn(minSharkY, maxSharkY)
        )
    }

    if (s.invuln <= 0f) {
        val hitDrop = drops.firstOrNull { drop ->
            abs(drop.x - s.sharkX) < 46f && abs(drop.y - s.sharkY) < 60f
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
                widthPx
            )
        }
    }

    if (s.stageTime <= 0f) {
        when (s.stage) {
            0 -> {
                s = s.copy(stage = 1, stageTime = RESOLVE_SECONDS)
                if (s.attack == BossAttack.INK) {
                    val count = if (s.bossHp <= 2) 5 else 3
                    drops = drops + List(count) {
                        InkDrop(
                            x = 90f + Random.nextFloat() * (widthPx - 180f),
                            y = bossY + 120f,
                            vy = heightPx * (0.45f + Random.nextFloat() * 0.2f)
                        )
                    }
                }
            }
            1 -> {
                if (s.invuln <= 0f) {
                    when (s.attack) {
                        BossAttack.SLAM -> if (abs(s.sharkX - s.slamX) < 90f) {
                            s = hurt(s)
                        }
                        BossAttack.WHIRL -> if (
                            hypot(
                                s.sharkX - widthPx / 2f,
                                s.sharkY - heightPx / 2f
                            ) < 110f
                        ) {
                            s = hurt(s)
                        }
                        BossAttack.INK -> Unit
                    }
                }
                val weakX = widthPx * (0.18f + Random.nextFloat() * 0.64f)
                val weakTop = minSharkY + 20f
                val weakBottom = (heightPx * 0.6f).coerceAtLeast(weakTop + 60f)
                val weakY = weakTop + Random.nextFloat() * (weakBottom - weakTop)
                s = s.copy(
                    stage = 2,
                    stageTime = OPENING_SECONDS,
                    weakPoint = Offset(weakX, weakY)
                )
            }
            else -> {
                if (s.weakPoint != null) {
                    s = s.copy(flash = 0.3f, message = "MISSED")
                }
                s = nextAttackState(s, widthPx)
            }
        }
    }

    if (s.hearts <= 0) return s.copy(phase = DuelPhase.LOST, drops = emptyList())
    if (s.bossHp <= 0) return s.copy(phase = DuelPhase.WON, drops = emptyList())
    return s.copy(drops = drops)
}
