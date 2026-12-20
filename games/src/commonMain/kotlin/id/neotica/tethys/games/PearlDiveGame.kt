package id.neotica.tethys.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.neotica.tethys.data.ScoreShare
import id.neotica.tethys.ui.screen.characters.SHARK_NORMAL
import id.neotica.tethys.ui.theme.AquariumColors
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private enum class PearlPhase {
    READY,
    PLAYING,
    DONE
}

private data class PearlState(
    val phase: PearlPhase = PearlPhase.READY,
    val marker: Float = 0f,
    val direction: Float = 1f,
    val speed: Float = 0.55f,
    val zoneCenter: Float = 0.5f,
    val zoneWidth: Float = 0.28f,
    val pearls: Int = 0,
    val lives: Int = 3,
    val perfects: Int = 0,
    val pause: Float = 0f,
    val flash: Float = 0f,
    val message: String = "",
    val time: Float = 0f
)

private const val MAX_LIVES = 3
private const val START_SPEED = 0.55f
private const val MAX_SPEED = 1.6f
private const val START_ZONE = 0.28f
private const val MIN_ZONE = 0.10f
private const val RESOLVE_PAUSE = 0.35f

private fun freshPearlRun(): PearlState = PearlState(
    phase = PearlPhase.PLAYING,
    marker = 0f,
    direction = 1f,
    speed = START_SPEED,
    zoneCenter = 0.15f + Random.nextFloat() * 0.70f,
    zoneWidth = START_ZONE,
    lives = MAX_LIVES
)

@Composable
fun PearlDiveGame(
    colors: AquariumColors,
    bestScore: Int,
    onScore: (Int) -> Unit,
    onExit: () -> Unit,
    onShareScore: ((ScoreShare) -> Unit)? = null
) {
    val density = LocalDensity.current
    var state by remember { mutableStateOf(PearlState()) }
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
                    state = advancePearl(state, dt)
                }
            }
        }
    }

    LaunchedEffect(state.phase) {
        if (state.phase == PearlPhase.DONE) {
            onScore(state.pearls)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val hearts = buildString {
                repeat(MAX_LIVES) { index ->
                    append(if (index < state.lives) "\u2665\uFE0E" else "\u2661\uFE0E")
                }
            }
            Text(
                text = "PEARLS ${state.pearls} · $hearts · " +
                    "BEST ${maxOf(bestScore, state.pearls)}",
                color = colors.shark.copy(alpha = 0.85f),
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
            )

            Text(
                text = if (state.message.isNotEmpty() && state.flash > 0f) {
                    state.message
                } else {
                    "TAP WHEN THE MARKER IS IN THE ZONE"
                },
                color = colors.shark.copy(alpha = 0.65f),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 44.dp)
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val barLeft = size.width * 0.10f
                val barRight = size.width * 0.90f
                val barWidth = barRight - barLeft
                val barY = size.height * 0.40f

                drawLine(
                    color = colors.shark.copy(alpha = 0.35f),
                    start = Offset(barLeft, barY),
                    end = Offset(barRight, barY),
                    strokeWidth = 3f
                )

                val zoneLeft = barLeft +
                    (state.zoneCenter - state.zoneWidth / 2f) * barWidth
                val zoneRight = barLeft +
                    (state.zoneCenter + state.zoneWidth / 2f) * barWidth
                val zoneSize = Size(
                    width = (zoneRight - zoneLeft).coerceAtLeast(1f),
                    height = 52f
                )
                val zoneTopLeft = Offset(zoneLeft, barY - zoneSize.height / 2f)
                drawRect(
                    color = colors.food.copy(alpha = 0.18f),
                    topLeft = zoneTopLeft,
                    size = zoneSize
                )
                drawRect(
                    color = colors.food.copy(alpha = 0.8f),
                    topLeft = zoneTopLeft,
                    size = zoneSize,
                    style = Stroke(width = 2f)
                )
                drawCircle(
                    color = colors.food,
                    radius = 4f,
                    center = Offset(
                        barLeft + state.zoneCenter * barWidth,
                        barY
                    )
                )

                val markerX = barLeft + state.marker * barWidth
                drawCircle(
                    color = colors.shark.copy(alpha = 0.35f),
                    radius = 20f,
                    center = Offset(markerX, barY),
                    style = Stroke(width = 2f)
                )
                drawCircle(
                    color = colors.shark,
                    radius = 11f,
                    center = Offset(markerX, barY)
                )
            }

            Text(
                text = SHARK_NORMAL,
                color = colors.shark.copy(alpha = 0.8f),
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                lineHeight = 8.sp,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 80.dp)
            )

            if (state.phase == PearlPhase.READY) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "PEARL DIVE",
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
                        text = "3 LIVES · PERFECT CENTER = +2 PEARLS",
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
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures {
                            if (confirmExit) return@detectTapGestures
                            state = handlePearlTap(state)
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

            if (state.phase == PearlPhase.DONE) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                ) {
                    Text(
                        text = "RUN OVER",
                        color = colors.shark,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 22.sp
                    )
                    Text(
                        text = "PEARLS ${state.pearls}",
                        color = colors.shark.copy(alpha = 0.85f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "PERFECTS ${state.perfects} · +${state.pearls / 2} COINS",
                        color = colors.food,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    GameOverActions(
                        colors = colors,
                        onRestart = { state = freshPearlRun() },
                        onQuit = onExit,
                        onShare = onShareScore?.let { share ->
                            {
                                share(
                                    ScoreShare(
                                        title = "PEARL DIVE",
                                        scoreLabel = "PEARLS",
                                        scoreValue = state.pearls.toString(),
                                        bestLabel = "BEST",
                                        bestValue = maxOf(bestScore, state.pearls).toString(),
                                        detail = "PERFECTS ${state.perfects} · COINS +${state.pearls / 2}"
                                    )
                                )
                            }
                        }
                    )
                }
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

private fun advancePearl(state: PearlState, dt: Float): PearlState {
    if (state.phase != PearlPhase.PLAYING) {
        return state.copy(time = state.time + dt)
    }
    var pause = (state.pause - dt).coerceAtLeast(0f)
    var marker = state.marker
    var direction = state.direction
    if (pause <= 0f) {
        marker += direction * state.speed * dt
        if (marker < 0f) {
            marker = -marker
            direction = 1f
        }
        if (marker > 1f) {
            marker = 2f - marker
            direction = -1f
        }
    }
    return state.copy(
        phase = state.phase,
        marker = marker.coerceIn(0f, 1f),
        direction = direction,
        pause = pause,
        flash = (state.flash - dt).coerceAtLeast(0f),
        time = state.time + dt
    )
}

private fun handlePearlTap(state: PearlState): PearlState = when (state.phase) {
    PearlPhase.READY -> freshPearlRun()
    PearlPhase.PLAYING -> {
        val half = state.zoneWidth / 2f
        val distance = abs(state.marker - state.zoneCenter)
        if (distance <= half) {
            val perfect = distance <= half / 3f
            val gain = if (perfect) 2 else 1
            state.copy(
                pearls = state.pearls + gain,
                perfects = state.perfects + if (perfect) 1 else 0,
                speed = (state.speed + 0.05f).coerceAtMost(MAX_SPEED),
                zoneWidth = (state.zoneWidth - 0.012f).coerceAtLeast(MIN_ZONE),
                zoneCenter = 0.15f + Random.nextFloat() * 0.70f,
                pause = RESOLVE_PAUSE,
                flash = 0.25f,
                message = if (perfect) "PERFECT +2" else "PEARL +1"
            )
        } else {
            val lives = state.lives - 1
            state.copy(
                lives = lives,
                flash = 0.3f,
                message = "MISS",
                phase = if (lives <= 0) PearlPhase.DONE else PearlPhase.PLAYING
            )
        }
    }
    PearlPhase.DONE -> state
}
