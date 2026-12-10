package id.neotica.tethys.feature.tethys

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.neotica.tethys.ui.theme.AquariumColors
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random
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
    onExit: () -> Unit
) {
    val density = LocalDensity.current

    var state by remember { mutableStateOf(initialSerpent()) }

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
                if (dt > 0f) {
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
                        "TIDAL SERPENT · TAP OR SWIPE TO START · BEST $bestScore"
                    SerpentPhase.PLAYING ->
                        "FOOD ${state.score} · BEST ${maxOf(bestScore, state.score)}"
                    SerpentPhase.DEAD ->
                        "GAME OVER · FOOD ${state.score} · +${state.score / 2} COINS · " +
                            "TAP TO RETRY"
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
                    heightPx * 0.95f / ROWS,
                    widthPx * 0.95f / (COLS * 0.62f)
                )
                val fontSp = with(density) { fontPx.toSp() }

                val grid = remember(state.body, state.food, fontSp, colors) {
                    buildGrid(state, colors)
                }

                Text(
                    text = grid,
                    fontFamily = FontFamily.Monospace,
                    fontSize = fontSp,
                    lineHeight = fontSp,
                    softWrap = false,
                    modifier = Modifier
                        .pointerInput(Unit) {
                            detectTapGestures {
                                if (state.phase != SerpentPhase.PLAYING) {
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
                                if (state.phase == SerpentPhase.PLAYING) {
                                    dx += dragAmount.x
                                    dy += dragAmount.y
                                    val threshold = 20.dp.toPx()
                                    if (abs(dx) >= threshold || abs(dy) >= threshold) {
                                        val direction = if (abs(dx) > abs(dy)) {
                                            if (dx > 0f) Direction.RIGHT else Direction.LEFT
                                        } else {
                                            if (dy > 0f) Direction.DOWN else Direction.UP
                                        }
                                        state = applyDirection(state, direction)
                                        dx = 0f
                                        dy = 0f
                                    }
                                }
                            }
                        }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            ArrowPad(
                colors = colors,
                onDirection = { direction ->
                    state = applyDirection(state, direction)
                }
            )
        }

        Text(
            text = "X",
            color = colors.shark.copy(alpha = 0.7f),
            fontFamily = FontFamily.Monospace,
            fontSize = 16.sp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(20.dp)
                .clickable(onClick = onExit)
        )
    }
}

@Composable
private fun ArrowPad(
    colors: AquariumColors,
    onDirection: (Direction) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        ArrowButton("\u25b2", colors) { onDirection(Direction.UP) }
        Row {
            ArrowButton("\u25c0", colors) { onDirection(Direction.LEFT) }
            Spacer(modifier = Modifier.width(54.dp))
            ArrowButton("\u25b6", colors) { onDirection(Direction.RIGHT) }
        }
        ArrowButton("\u25bc", colors) { onDirection(Direction.DOWN) }
    }
}

@Composable
private fun ArrowButton(
    label: String,
    colors: AquariumColors,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .border(1.dp, colors.shark.copy(alpha = 0.4f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = colors.shark.copy(alpha = 0.8f),
            fontFamily = FontFamily.Monospace,
            fontSize = 16.sp
        )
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
