package id.neotica.tethys.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.neotica.tethys.data.ScoreShare
import id.neotica.tethys.ui.theme.AquariumColors
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private const val COLS = 14
private const val ROWS = 22
private const val BASE_TICK = 0.16f

private enum class SerpentPhase {
    READY,
    PLAYING,
    DEAD
}

private enum class Direction {
    UP,
    DOWN,
    LEFT,
    RIGHT
}

private data class Cell(val x: Int, val y: Int)

private data class SerpentState(
    val phase: SerpentPhase = SerpentPhase.READY,
    val body: List<Cell> = emptyList(),
    val direction: Direction = Direction.RIGHT,
    val food: Cell? = null,
    val score: Int = 0,
    val tickAccum: Float = 0f
)

private fun initialSerpent(): SerpentState {
    val body = listOf(Cell(7, 11), Cell(6, 11), Cell(5, 11))
    return SerpentState(
        phase = SerpentPhase.READY,
        body = body,
        direction = Direction.RIGHT,
        food = Cell(10, 8),
        score = 0,
        tickAccum = 0f
    )
}

@Composable
fun TidalSerpentGame(
    colors: AquariumColors,
    bestScore: Int,
    onScore: (Int) -> Unit,
    onExit: () -> Unit,
    onShareScore: ((ScoreShare) -> Unit)? = null
) {
    val density = LocalDensity.current
    var state by remember { mutableStateOf(initialSerpent()) }
    var confirmExit by remember { mutableStateOf(false) }
            val confirmExitState by rememberUpdatedState(confirmExit)

    LaunchedEffect(confirmExit) {
        if (confirmExit) {
            delay(4000)
            confirmExit = false
        }
    }

    LaunchedEffect(Unit) {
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
                    state = advanceSerpent(state, dt)
                }
            }
        }
    }

    LaunchedEffect(state.phase) {
        if (state.phase == SerpentPhase.DEAD) {
            onScore(state.score)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = when (state.phase) {
                    SerpentPhase.READY ->
                        "TIDAL SERPENT · SWIPE TO START · BEST $bestScore"
                    SerpentPhase.PLAYING ->
                        "FOOD ${state.score} · BEST ${maxOf(bestScore, state.score)}"
                    SerpentPhase.DEAD ->
                        "GAME OVER · FOOD ${state.score} · +${state.score / 2} COINS"
                },
                color = colors.shark.copy(alpha = 0.8f),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }
                val fontPx = min(
                    heightPx * 0.94f / ROWS,
                    widthPx * 0.94f / (COLS * 0.62f)
                )
                val fontSp = with(density) { fontPx.toSp() }

                val grid = remember(state.body, state.food, fontSp, colors) {
                    buildGrid(state, colors)
                }

                Box(
                    modifier = Modifier
                        .border(2.dp, colors.shark.copy(alpha = 0.55f))
                        .padding(6.dp)
                        .pointerInput(Unit) {
                            detectTapGestures {
                                if (confirmExit) return@detectTapGestures
                                if (state.phase == SerpentPhase.READY) {
                                    state = initialSerpent().copy(
                                        phase = SerpentPhase.PLAYING
                                    )
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            var dx = 0f
                            var dy = 0f
                            detectDragGestures(
                                onDragStart = {
                                    dx = 0f
                                    dy = 0f
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                if (confirmExit) return@detectDragGestures
                                dx += dragAmount.x
                                dy += dragAmount.y
                                val threshold = 20.dp.toPx()
                                if (abs(dx) >= threshold || abs(dy) >= threshold) {
                                    val direction = if (abs(dx) > abs(dy)) {
                                        if (dx > 0f) Direction.RIGHT else Direction.LEFT
                                    } else {
                                        if (dy > 0f) Direction.DOWN else Direction.UP
                                    }
                                    if (state.phase != SerpentPhase.DEAD) {
                                        state = applyDirection(state, direction)
                                    }
                                    dx = 0f
                                    dy = 0f
                                }
                            }
                        }
                ) {
                    Text(
                        text = grid,
                        fontFamily = FontFamily.Monospace,
                        fontSize = fontSp,
                        lineHeight = fontSp,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        if (state.phase == SerpentPhase.DEAD) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "GAME OVER",
                    color = colors.shark,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 22.sp
                )
                Text(
                    text = "FOOD ${state.score} · +${state.score / 2} COINS",
                    color = colors.shark.copy(alpha = 0.8f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                GameOverActions(
                    colors = colors,
                    onRestart = {
                        state = initialSerpent().copy(
                            phase = SerpentPhase.PLAYING
                        )
                    },
                    onQuit = onExit,
                    onShare = onShareScore?.let { share ->
                        {
                            share(
                                ScoreShare(
                                    title = "TIDAL SERPENT",
                                    scoreLabel = "FOOD",
                                    scoreValue = state.score.toString(),
                                    bestLabel = "BEST",
                                    bestValue = maxOf(bestScore, state.score).toString(),
                                    detail = "COINS +${state.score / 2}"
                                )
                            )
                        }
                    }
                )
            }
        }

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

private fun buildGrid(state: SerpentState, colors: AquariumColors): AnnotatedString {
    val head = state.body.firstOrNull()
    val body = state.body.toSet()
    val food = state.food
    return buildAnnotatedString {
        for (y in 0 until ROWS) {
            for (x in 0 until COLS) {
                val cell = Cell(x, y)
                when {
                    cell == head -> withStyle(SpanStyle(color = colors.minnow)) {
                        append("\u28ff")
                    }
                    cell in body -> withStyle(
                        SpanStyle(color = colors.shark.copy(alpha = 0.8f))
                    ) {
                        append("\u28ff")
                    }
                    cell == food -> withStyle(SpanStyle(color = colors.food)) {
                        append("\u28c2")
                    }
                    else -> append(" ")
                }
            }
            if (y != ROWS - 1) append("\n")
        }
    }
}

private fun applyDirection(state: SerpentState, direction: Direction): SerpentState {
    if (state.phase != SerpentPhase.PLAYING) {
        return initialSerpent().copy(
            phase = SerpentPhase.PLAYING,
            direction = direction
        )
    }
    if (isOpposite(state.direction, direction)) return state
    return state.copy(direction = direction)
}

private fun isOpposite(a: Direction, b: Direction): Boolean = when (a) {
    Direction.UP -> b == Direction.DOWN
    Direction.DOWN -> b == Direction.UP
    Direction.LEFT -> b == Direction.RIGHT
    Direction.RIGHT -> b == Direction.LEFT
}

private fun advanceSerpent(state: SerpentState, dt: Float): SerpentState {
    if (state.phase != SerpentPhase.PLAYING) return state
    var current = state
    var accum = state.tickAccum + dt
    var ticks = 0
    while (ticks < 4) {
        val interval = (BASE_TICK - current.score * 0.004f).coerceAtLeast(0.09f)
        if (accum < interval) break
        accum -= interval
        current = tickSerpent(current)
        ticks++
        if (current.phase != SerpentPhase.PLAYING) break
    }
    return if (current.phase == SerpentPhase.PLAYING) {
        current.copy(tickAccum = accum)
    } else {
        current.copy(tickAccum = 0f)
    }
}

private fun tickSerpent(state: SerpentState): SerpentState {
    val head = state.body.firstOrNull() ?: return state
    val next = when (state.direction) {
        Direction.UP -> Cell(head.x, (head.y - 1 + ROWS) % ROWS)
        Direction.DOWN -> Cell(head.x, (head.y + 1) % ROWS)
        Direction.LEFT -> Cell((head.x - 1 + COLS) % COLS, head.y)
        Direction.RIGHT -> Cell((head.x + 1) % COLS, head.y)
    }
    val eating = next == state.food
    val collisionBody = if (eating) state.body else state.body.dropLast(1)
    if (next in collisionBody) {
        return state.copy(phase = SerpentPhase.DEAD)
    }
    val grown = listOf(next) + if (eating) state.body else state.body.dropLast(1)
    val food = if (eating) spawnFood(grown) else state.food
    return state.copy(
        body = grown,
        food = food,
        score = if (eating) state.score + 1 else state.score
    )
}

private fun spawnFood(body: List<Cell>): Cell? {
    val occupied = body.toSet()
    val free = buildList {
        for (y in 0 until ROWS) {
            for (x in 0 until COLS) {
                val cell = Cell(x, y)
                if (cell !in occupied) add(cell)
            }
        }
    }
    if (free.isEmpty()) return null
    return free.random(Random.Default)
}
