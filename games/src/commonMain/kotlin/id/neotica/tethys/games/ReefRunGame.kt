package id.neotica.tethys.games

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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.neotica.tethys.data.ScoreShare
import id.neotica.tethys.ui.screen.characters.SHARK_NORMAL
import id.neotica.tethys.ui.screen.characters.SHARK_NORMAL2
import id.neotica.tethys.ui.theme.AquariumColors
import id.neotica.tethys.utils.mirror
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private enum class ReefPhase {
    READY,
    PLAYING,
    DEAD
}

private data class ReefObstacle(
    val x: Float,
    val gapCenter: Float,
    val gapHeight: Float,
    val topRows: Int,
    val bottomRows: Int,
    val variant: Int,
    val passed: Boolean = false
)

private data class ReefState(
    val phase: ReefPhase = ReefPhase.READY,
    val playerY: Float = 0f,
    val playerVy: Float = 0f,
    val obstacles: List<ReefObstacle> = emptyList(),
    val score: Int = 0,
    val time: Float = 0f,
    val spawnAccum: Float = 0f
)

private fun columnArt(rows: Int, glyph: String): String = buildString {
    repeat(rows.coerceAtLeast(1)) { appendLine(glyph) }
}.trimEnd()

@Composable
fun ReefRunGame(
    colors: AquariumColors,
    bestScore: Int,
    onScore: (Int) -> Unit,
    onExit: () -> Unit,
    onShareScore: ((ScoreShare) -> Unit)? = null
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val sharkStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 4.sp,
        lineHeight = 4.sp
    )
    val sharkRight = remember { SHARK_NORMAL.mirror() }
    val sharkRight2 = remember { SHARK_NORMAL2.mirror() }
    val sharkSize = remember(density) {
        textMeasurer.measure(AnnotatedString(sharkRight), sharkStyle).size
    }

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
            val playerW = sharkSize.width.toFloat().coerceAtLeast(1f)
            val playerH = sharkSize.height.toFloat().coerceAtLeast(1f)
            val playerX = widthPx * 0.18f
            val obstacleWidth = widthPx * 0.10f
            val gapHeight = heightPx * 0.30f
            val margin = heightPx * 0.16f
            val scrollSpeed = widthPx * 0.42f
            val spawnDistance = widthPx * 0.80f
            val gravity = heightPx * 2.1f
            val flapVelocity = -heightPx * 0.85f
            val coralFont = 12.sp
            val coralLinePx = with(density) { coralFont.toPx() }

            fun initialState(): ReefState = ReefState(
                phase = ReefPhase.READY,
                playerY = heightPx * 0.68f,
                playerVy = 0f,
                obstacles = emptyList(),
                score = 0,
                time = 0f,
                spawnAccum = 0f
            )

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
                            state = advanceReef(
                                state = state,
                                dt = dt,
                                widthPx = widthPx,
                                heightPx = heightPx,
                                playerX = playerX,
                                playerW = playerW,
                                playerH = playerH,
                                obstacleWidth = obstacleWidth,
                                gapHeight = gapHeight,
                                margin = margin,
                                scrollSpeed = scrollSpeed,
                                spawnDistance = spawnDistance,
                                gravity = gravity,
                                coralLinePx = coralLinePx
                            )
                        }
                    }
                }
            }

            LaunchedEffect(state.phase) {
                if (state.phase == ReefPhase.DEAD) {
                    onScore(state.score)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .border(1.dp, colors.shark.copy(alpha = 0.6f))
            )

            state.obstacles.forEach { obstacle ->
                val glyph = if (obstacle.variant % 2 == 0) "▓" else "▒"
                if (obstacle.topRows > 0) {
                    Text(
                        text = columnArt(obstacle.topRows, glyph),
                        color = colors.plant.copy(alpha = 0.85f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = coralFont,
                        lineHeight = coralFont,
                        modifier = Modifier.offset(x = with(density) { obstacle.x.toDp() })
                    )
                }
                if (obstacle.bottomRows > 0) {
                    Text(
                        text = columnArt(obstacle.bottomRows, glyph),
                        color = colors.plant.copy(alpha = 0.85f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = coralFont,
                        lineHeight = coralFont,
                        modifier = Modifier.offset(
                            x = with(density) { obstacle.x.toDp() },
                            y = with(density) {
                                (heightPx - obstacle.bottomRows * coralLinePx).toDp()
                            }
                        )
                    )
                }
            }

            val sharkArt = if ((state.time * 5f).toInt() % 2 == 0) sharkRight else sharkRight2
            Text(
                text = sharkArt,
                color = colors.shark,
                fontFamily = FontFamily.Monospace,
                fontSize = 4.sp,
                lineHeight = 4.sp,
                modifier = Modifier.offset(
                    x = with(density) { playerX.toDp() },
                    y = with(density) { state.playerY.toDp() }
                )
            )

            Text(
                text = "SCORE ${state.score} · BEST ${maxOf(bestScore, state.score)}",
                color = colors.shark.copy(alpha = 0.8f),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
            )

            when (state.phase) {
                ReefPhase.READY -> Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "REEF RUN",
                        color = colors.shark,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 22.sp
                    )
                    Text(
                        text = "TAP TO SWIM",
                        color = colors.shark.copy(alpha = 0.7f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "BEST ${maxOf(bestScore, state.score)}",
                        color = colors.shark.copy(alpha = 0.5f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
                ReefPhase.PLAYING, ReefPhase.DEAD -> Unit
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures {
                            if (confirmExit) return@detectTapGestures
                            state = when (state.phase) {
                                ReefPhase.READY -> state.copy(
                                    phase = ReefPhase.PLAYING,
                                    playerVy = flapVelocity,
                                    obstacles = emptyList(),
                                    score = 0,
                                    spawnAccum = 0f
                                )
                                ReefPhase.PLAYING -> state.copy(playerVy = flapVelocity)
                                ReefPhase.DEAD -> state
                            }
                        }
                    }
            )

            if (state.phase == ReefPhase.DEAD) {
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
                        text = "SCORE ${state.score}",
                        color = colors.shark.copy(alpha = 0.85f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "BEST ${maxOf(bestScore, state.score)}",
                        color = colors.shark.copy(alpha = 0.6f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    GameOverActions(
                        colors = colors,
                        onRestart = {
                            state = initialState().copy(
                                phase = ReefPhase.PLAYING,
                                playerVy = flapVelocity
                            )
                        },
                        onQuit = onExit,
                        onShare = onShareScore?.let { share ->
                            {
                                share(
                                    ScoreShare(
                                        title = "REEF RUN",
                                        scoreLabel = "SCORE",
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
}

private fun advanceReef(
    state: ReefState,
    dt: Float,
    widthPx: Float,
    heightPx: Float,
    playerX: Float,
    playerW: Float,
    playerH: Float,
    obstacleWidth: Float,
    gapHeight: Float,
    margin: Float,
    scrollSpeed: Float,
    spawnDistance: Float,
    gravity: Float,
    coralLinePx: Float
): ReefState {
    var next = state.copy(time = state.time + dt)

    when (next.phase) {
        ReefPhase.READY -> {
            next = next.copy(
                playerY = heightPx * 0.68f + sin(next.time * 2.4f) * 10f
            )
            return next
        }
        ReefPhase.DEAD -> return next
        ReefPhase.PLAYING -> Unit
    }

    val vy = next.playerVy + gravity * dt
    val y = next.playerY + vy * dt

    var obstacles = next.obstacles
        .map { it.copy(x = it.x - scrollSpeed * dt) }
        .filter { it.x + obstacleWidth > -20f }

    var spawnAccum = next.spawnAccum + scrollSpeed * dt
    if (spawnAccum >= spawnDistance) {
        spawnAccum -= spawnDistance
        val gapCenter = margin + gapHeight / 2f +
            Random.nextFloat() * (heightPx - gapHeight - margin * 2f)
        val gapTop = gapCenter - gapHeight / 2f
        val gapBottom = gapCenter + gapHeight / 2f
        obstacles = obstacles + ReefObstacle(
            x = widthPx + obstacleWidth,
            gapCenter = gapCenter,
            gapHeight = gapHeight,
            topRows = (gapTop / coralLinePx).toInt().coerceAtLeast(0),
            bottomRows = ((heightPx - gapBottom) / coralLinePx).toInt().coerceAtLeast(0),
            variant = Random.nextInt(2)
        )
    }

    var score = next.score
    obstacles = obstacles.map { obstacle ->
        if (!obstacle.passed && obstacle.x + obstacleWidth < playerX) {
            score++
            obstacle.copy(passed = true)
        } else {
            obstacle
        }
    }

    val hitW = playerW * 0.6f
    val hitH = playerH * 0.7f
    val hitLeft = playerX + (playerW - hitW) / 2f
    val hitRight = hitLeft + hitW
    val hitTop = y + (playerH - hitH) / 2f
    val hitBottom = hitTop + hitH

    var dead = hitTop < 0f || hitBottom > heightPx
    if (!dead) {
        for (obstacle in obstacles) {
            val gapTop = obstacle.gapCenter - obstacle.gapHeight / 2f
            val gapBottom = obstacle.gapCenter + obstacle.gapHeight / 2f
            val overlapX = hitRight > obstacle.x && hitLeft < obstacle.x + obstacleWidth
            if (overlapX && (hitTop < gapTop || hitBottom > gapBottom)) {
                dead = true
                break
            }
        }
    }

    return next.copy(
        playerY = y.coerceIn(-playerH, heightPx),
        playerVy = vy,
        obstacles = obstacles,
        score = score,
        spawnAccum = spawnAccum,
        phase = if (dead) ReefPhase.DEAD else ReefPhase.PLAYING
    )
}
