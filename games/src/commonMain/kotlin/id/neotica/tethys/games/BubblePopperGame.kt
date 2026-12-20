package id.neotica.tethys.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.neotica.tethys.data.ScoreShare
import id.neotica.tethys.ui.theme.AquariumColors
import kotlin.math.ceil
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private enum class PopperPhase {
    READY,
    PLAYING,
    DONE
}

private data class PopperBubble(
    val x: Float,
    val y: Float,
    val radius: Float,
    val speed: Float,
    val drift: Float,
    val phase: Float,
    val points: Int,
    val lure: Boolean
)

private data class PopperState(
    val phase: PopperPhase = PopperPhase.READY,
    val bubbles: List<PopperBubble> = emptyList(),
    val score: Int = 0,
    val combo: Int = 1,
    val timeLeft: Float = 45f,
    val time: Float = 0f,
    val spawnAccum: Float = 0f
)

private const val POPPER_SECONDS = 45f
private const val LURE_RADIUS = 36f
private const val SMALL_RADIUS = 34f
private const val MEDIUM_RADIUS = 40f
private const val LARGE_RADIUS = 52f

@Composable
fun BubblePopperGame(
    colors: AquariumColors,
    bestScore: Int,
    onScore: (Int) -> Unit,
    onExit: () -> Unit,
    onShareScore: ((ScoreShare) -> Unit)? = null
) {
    val density = LocalDensity.current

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

            fun initialState(): PopperState = PopperState()

            var state by remember(widthPx, heightPx) { mutableStateOf(initialState()) }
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
                            state = advancePopper(state, dt, widthPx, heightPx)
                        }
                    }
                }
            }

            LaunchedEffect(state.phase) {
                if (state.phase == PopperPhase.DONE) {
                    onScore(state.score)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .border(1.dp, colors.shark.copy(alpha = 0.6f))
            )

            state.bubbles.forEach { bubble ->
                Canvas(
                    modifier = Modifier
                        .offset(
                            x = with(density) { (bubble.x - bubble.radius).toDp() },
                            y = with(density) { (bubble.y - bubble.radius).toDp() }
                        )
                        .size(with(density) { (bubble.radius * 2f).toDp() })
                ) {
                    val stroke = (size.minDimension * 0.09f).coerceAtLeast(2f)
                    drawCircle(
                        color = if (bubble.lure) colors.food else colors.bubble,
                        radius = (size.minDimension - stroke) / 2f,
                        style = Stroke(width = stroke)
                    )
                    if (bubble.lure) {
                        drawCircle(
                            color = colors.food,
                            radius = size.minDimension * 0.14f
                        )
                    }
                }
            }

            Text(
                text = "TIME ${ceil(state.timeLeft).toInt()} · SCORE ${state.score} · " +
                    "COMBO x${state.combo}",
                color = colors.shark.copy(alpha = 0.8f),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
            )

            when (state.phase) {
                PopperPhase.READY -> Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "BUBBLE POPPER",
                        color = colors.shark,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 22.sp
                    )
                    Text(
                        text = "TAP TO START",
                        color = colors.shark.copy(alpha = 0.7f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "45 SECONDS · POP BUBBLES · AVOID THE LURE",
                        color = colors.shark.copy(alpha = 0.5f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "BEST $bestScore",
                        color = colors.shark.copy(alpha = 0.5f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
                PopperPhase.PLAYING, PopperPhase.DONE -> Unit
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(widthPx, heightPx) {
                        detectTapGestures { offset ->
                            if (confirmExit) return@detectTapGestures
                            state = when (state.phase) {
                                PopperPhase.READY -> initialState().copy(
                                    phase = PopperPhase.PLAYING
                                )
                                PopperPhase.PLAYING -> popBubble(
                                    state,
                                    offset.x,
                                    offset.y
                                )
                                PopperPhase.DONE -> state
                            }
                        }
                    }
            )

            if (state.phase == PopperPhase.DONE) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "TIME UP",
                        color = colors.shark,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 22.sp
                    )
                    Text(
                        text = "SCORE ${state.score}",
                        color = colors.shark.copy(alpha = 0.85f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "+${state.score / 3} COINS",
                        color = colors.food,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    GameOverActions(
                        colors = colors,
                        onRestart = {
                            state = initialState().copy(
                                phase = PopperPhase.PLAYING
                            )
                        },
                        onQuit = onExit,
                        onShare = onShareScore?.let { share ->
                            {
                                share(
                                    ScoreShare(
                                        title = "BUBBLE POPPER",
                                        scoreLabel = "SCORE",
                                        scoreValue = state.score.toString(),
                                        bestLabel = "BEST",
                                        bestValue = maxOf(bestScore, state.score).toString(),
                                        detail = "COINS +${state.score / 3}"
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
}

private fun popBubble(state: PopperState, tapX: Float, tapY: Float): PopperState {
    if (state.phase != PopperPhase.PLAYING) return state
    val hit = state.bubbles.asReversed().firstOrNull { bubble ->
        val dx = tapX - bubble.x
        val dy = tapY - bubble.y
        val reach = bubble.radius * 2.0f
        dx * dx + dy * dy <= reach * reach
    } ?: return state
    val remaining = state.bubbles - hit
    return if (hit.lure) {
        state.copy(
            bubbles = remaining,
            timeLeft = (state.timeLeft - 3f).coerceAtLeast(0f),
            combo = 1
        )
    } else {
        state.copy(
            bubbles = remaining,
            score = state.score + hit.points * state.combo,
            combo = (state.combo + 1).coerceAtMost(5)
        )
    }
}

private fun advancePopper(
    state: PopperState,
    dt: Float,
    widthPx: Float,
    heightPx: Float
): PopperState {
    if (state.phase != PopperPhase.PLAYING) {
        return state.copy(time = state.time + dt)
    }

    val timeLeft = state.timeLeft - dt
    if (timeLeft <= 0f) {
        return state.copy(
            phase = PopperPhase.DONE,
            timeLeft = 0f,
            time = state.time + dt
        )
    }

    var bubbles = state.bubbles.mapNotNull { bubble ->
        val y = bubble.y - bubble.speed * dt
        if (y < -bubble.radius) {
            null
        } else {
            val x = (bubble.x + sin(state.time * 1.7f + bubble.phase) * bubble.drift * dt)
                .coerceIn(bubble.radius, widthPx - bubble.radius)
            bubble.copy(x = x, y = y)
        }
    }
    var combo = if (bubbles.size < state.bubbles.size) 1 else state.combo

    var spawnAccum = state.spawnAccum + dt
    val interval = (0.65f - state.score * 0.004f).coerceAtLeast(0.3f)
    val time = state.time + dt
    while (spawnAccum >= interval) {
        spawnAccum -= interval
        val lure = Random.nextFloat() < 0.12f
        val sizeRoll = Random.nextFloat()
        val (radius, points) = when {
            lure -> LURE_RADIUS to 0
            sizeRoll < 0.5f -> SMALL_RADIUS to 1
            sizeRoll < 0.85f -> MEDIUM_RADIUS to 2
            else -> LARGE_RADIUS to 3
        }
        bubbles = bubbles + PopperBubble(
            x = radius + Random.nextFloat() * (widthPx - radius * 2f),
            y = heightPx + radius,
            radius = radius,
            speed = heightPx * (0.09f + Random.nextFloat() * 0.07f) *
                if (lure) 1.2f else 1f,
            drift = widthPx * 0.01f,
            phase = Random.nextFloat() * 6.2832f,
            points = points,
            lure = lure
        )
    }

    return state.copy(
        bubbles = bubbles,
        combo = combo,
        timeLeft = timeLeft,
        time = time,
        spawnAccum = spawnAccum
    )
}
