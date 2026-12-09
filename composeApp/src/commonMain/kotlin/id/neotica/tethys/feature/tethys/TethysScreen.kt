package id.neotica.tethys.feature.tethys

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.neotica.tethys.ui.screen.characters.Bubble
import id.neotica.tethys.ui.screen.characters.Food
import id.neotica.tethys.ui.screen.characters.LittleFish
import id.neotica.tethys.ui.screen.characters.Seaweed
import id.neotica.tethys.ui.screen.characters.Shark
import id.neotica.tethys.ui.theme.aquariumColors
import kotlinx.coroutines.isActive
import org.koin.compose.koinInject

private const val SHARK_FONT_SIZE = 5
private const val FISH_FONT_SIZE = 15

@Composable
fun TethysScreen(viewModel: TethysViewModel = koinInject()) {
    val state by viewModel.uiState.collectAsState()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val colors = aquariumColors(state.themeIndex)
    var lastScore by remember { mutableIntStateOf(state.totalFishEaten) }

    LaunchedEffect(state.totalFishEaten) {
        if (state.totalFishEaten > lastScore) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        lastScore = state.totalFishEaten
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        viewModel.setBounds(widthPx = widthPx, heightPx = heightPx)

        LaunchedEffect(Unit) {
            while (isActive) {
                withFrameNanos { _ ->
                    viewModel.tick()
                }
            }
        }

        state.plants.forEach { plant ->
            Seaweed(
                x = plant.x,
                bottomY = heightPx,
                height = plant.height,
                variant = plant.glyphVariant,
                phase = plant.phase,
                frameCount = state.frameCount,
                color = colors.plant
            )
        }

        state.bubbles.forEach { bubble ->
            Bubble(x = bubble.x, y = bubble.y, color = colors.bubble)
        }

        state.food.forEach { food ->
            Food(x = food.x, y = food.y, color = colors.food, fontSize = 18.sp)
        }

        state.fish.forEach { fish ->
            if (fish.alive) {
                LittleFish(
                    x = fish.x,
                    y = fish.y,
                    fontSize = FISH_FONT_SIZE.sp,
                    color = colors.fish
                )
            }
        }

        Shark(
            x = state.sharkX,
            y = state.sharkY,
            velocityX = state.velocityX,
            isBiting = state.isBiting,
            frameCount = state.frameCount,
            color = colors.shark,
            onSizeChanged = { viewModel.updateTextSize(it) },
            fontSize = SHARK_FONT_SIZE.sp
        )

        Text(
            text = "FISH ${state.totalFishEaten}",
            color = colors.shark.copy(alpha = 0.85f),
            fontFamily = FontFamily.Monospace,
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 24.dp)
        )

        if (!state.hasInteracted) {
            Text(
                text = "tap to feed · tap fish to scare · drag shark · hold to recolor",
                color = colors.shark.copy(alpha = 0.45f),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 104.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { offset -> viewModel.tap(offset.x, offset.y) },
                        onLongPress = { _ ->
                            viewModel.cycleTheme()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset -> viewModel.beginDragIfOnShark(offset.x, offset.y) },
                        onDragEnd = { viewModel.endDragShark() },
                        onDragCancel = { viewModel.endDragShark() }
                    ) { change, _ ->
                        change.consume()
                        viewModel.dragShark(change.position.x, change.position.y)
                    }
                }
        )
    }
}
