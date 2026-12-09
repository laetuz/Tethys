package id.neotica.tethys.wallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntSize
import id.neotica.tethys.data.AndroidAquariumStore
import id.neotica.tethys.data.AquariumProgress
import id.neotica.tethys.data.AquariumStore
import id.neotica.tethys.feature.tethys.EggPhase
import id.neotica.tethys.feature.tethys.FishSpecies
import id.neotica.tethys.feature.tethys.TethysUiState
import id.neotica.tethys.feature.tethys.TethysViewModel
import id.neotica.tethys.feature.tethys.speciesProfile
import id.neotica.tethys.ui.screen.characters.SHARK_NORMAL
import id.neotica.tethys.ui.screen.characters.SHARK_NORMAL2
import id.neotica.tethys.ui.screen.characters.eggArt
import id.neotica.tethys.ui.screen.characters.eggMeasureArts
import id.neotica.tethys.ui.screen.characters.fishArt
import id.neotica.tethys.ui.theme.AquariumColors
import id.neotica.tethys.ui.theme.aquariumColors
import id.neotica.tethys.utils.mirror
import kotlin.math.sin

class TethysWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = TethysEngine()

    private class ReadOnlyStore(private val delegate: AquariumStore) : AquariumStore {
        override fun load(): AquariumProgress = delegate.load()
        override fun save(progress: AquariumProgress) = Unit
    }

    private inner class TethysEngine : Engine() {
        private val store = ReadOnlyStore(AndroidAquariumStore(applicationContext))
        private val viewModel = TethysViewModel(store)
        private val handler = Handler(Looper.getMainLooper())
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
        }

        private var visible = false
        private var widthPx = 0
        private var heightPx = 0
        private var density = 1f
        private var scaledDensity = 1f
        private var groundPx = 0f
        private var waterBottomPx = 0f

        private val frameRunnable = object : Runnable {
            override fun run() {
                if (!visible) return
                viewModel.tick()
                drawFrame()
                handler.postDelayed(this, 33L)
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            val metrics = applicationContext.resources.displayMetrics
            density = metrics.density
            scaledDensity = metrics.scaledDensity
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder,
            format: Int,
            width: Int,
            height: Int
        ) {
            widthPx = width
            heightPx = height
            groundPx = 24f * density
            waterBottomPx = (height - groundPx).coerceAtLeast(1f)
            configureMetrics()
            drawFrame()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            handler.removeCallbacks(frameRunnable)
            if (visible) {
                viewModel.restoreProgress(store.load())
                configureMetrics()
                handler.post(frameRunnable)
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(frameRunnable)
            super.onSurfaceDestroyed(holder)
        }

        private fun configureMetrics() {
            if (widthPx <= 0 || heightPx <= 0) return
            viewModel.setBounds(widthPx.toFloat(), waterBottomPx)

            val sizes = mutableMapOf<FishSpecies, Pair<Float, Float>>()
            for (species in FishSpecies.entries) {
                paint.textSize = speciesProfile(species).fontSizeSp * scaledDensity
                var maxWidth = 1f
                var maxLines = 1
                for (facingRight in booleanArrayOf(false, true)) {
                    for (puffed in booleanArrayOf(false, true)) {
                        for (lureOn in booleanArrayOf(false, true)) {
                            val lines = fishArt(species, facingRight, puffed, lureOn).lines()
                            maxLines = maxOf(maxLines, lines.size)
                            for (line in lines) {
                                maxWidth = maxOf(maxWidth, paint.measureText(line))
                            }
                        }
                    }
                }
                sizes[species] = maxWidth to paint.fontSpacing * maxLines
            }
            viewModel.setSpeciesSizes(sizes)

            paint.textSize = 12f * scaledDensity
            var eggWidth = 1f
            var eggLines = 1
            for (art in eggMeasureArts()) {
                val lines = art.lines()
                eggLines = maxOf(eggLines, lines.size)
                for (line in lines) eggWidth = maxOf(eggWidth, paint.measureText(line))
            }
            viewModel.setEggSize(eggWidth, paint.fontSpacing * eggLines)

            paint.textSize = 5f * scaledDensity
            var sharkWidth = 1f
            var sharkLines = 1
            for (art in listOf(SHARK_NORMAL, SHARK_NORMAL2)) {
                val lines = art.lines()
                sharkLines = maxOf(sharkLines, lines.size)
                for (line in lines) sharkWidth = maxOf(sharkWidth, paint.measureText(line))
            }
            viewModel.updateTextSize(
                IntSize(sharkWidth.toInt(), (paint.fontSpacing * sharkLines).toInt())
            )
        }

        private fun drawFrame() {
            if (widthPx <= 0 || heightPx <= 0) return
            val holder = surfaceHolder
            val canvas = try {
                holder.lockCanvas()
            } catch (_: Exception) {
                null
            } ?: return
            try {
                draw(canvas)
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
        }

        private fun draw(canvas: Canvas) {
            canvas.drawColor(Color.BLACK)
            val state = viewModel.uiState.value
            val colors = aquariumColors(state.themeIndex)

            drawGround(canvas, colors)
            drawPlants(canvas, colors, state)
            drawBubbles(canvas, colors, state)
            drawFood(canvas, colors, state)

            if (state.eggPhase != EggPhase.HATCHED) {
                paint.textSize = 12f * scaledDensity
                drawTextArt(
                    canvas,
                    eggArt(state.eggPhase, (state.frameCount / 5f).toInt()),
                    state.eggX,
                    state.eggY,
                    colors.shark.toArgb()
                )
            } else {
                for (fish in state.fish) {
                    if (!fish.alive) continue
                    paint.textSize = speciesProfile(fish.species).fontSizeSp * scaledDensity
                    drawTextArt(
                        canvas,
                        fishArt(
                            fish.species,
                            fish.velocityX > 0,
                            fish.puffedTimer > 0,
                            (state.frameCount / 30f).toInt() % 2 == 0
                        ),
                        fish.x,
                        fish.y,
                        colors.fishColor(fish.species).toArgb()
                    )
                }
                drawShark(canvas, colors, state)
                state.thought?.let { thought ->
                    paint.textSize = 12f * scaledDensity
                    drawTextArt(
                        canvas,
                        thought,
                        state.sharkX + state.textSize.width * 0.65f,
                        (state.sharkY - 26f).coerceAtLeast(8f),
                        colors.shark.toArgb()
                    )
                }
            }
        }

        private fun drawGround(canvas: Canvas, colors: AquariumColors) {
            paint.textSize = 14f * scaledDensity
            paint.color = colors.ground.toArgb()
            val pattern = "⠒⠂⠤⠢"
            val charWidth = paint.measureText("⠒").coerceAtLeast(1f)
            val count = (widthPx / charWidth).toInt() + 1
            val line = buildString {
                while (length < count) append(pattern)
            }.take(count)
            val baseline = heightPx - paint.fontMetrics.descent - 4f * density
            canvas.drawText(line, 0f, baseline, paint)
        }

        private fun drawPlants(canvas: Canvas, colors: AquariumColors, state: TethysUiState) {
            paint.textSize = 14f * scaledDensity
            val color = colors.plant.copy(alpha = 0.7f).toArgb()
            for (plant in state.plants) {
                val rows = (plant.height / 18f).toInt().coerceIn(2, 6)
                val glyph = when (plant.glyphVariant % 3) {
                    0 -> "|"
                    1 -> "}"
                    else -> "{"
                }
                val art = buildString {
                    repeat(rows) { appendLine(glyph) }
                }.trimEnd()
                val sway = sin(state.frameCount * 0.04f + plant.phase) * 3f
                val totalHeight = paint.fontSpacing * rows
                drawTextArt(
                    canvas,
                    art,
                    plant.x + sway,
                    waterBottomPx - totalHeight,
                    color
                )
            }
        }

        private fun drawBubbles(canvas: Canvas, colors: AquariumColors, state: TethysUiState) {
            paint.textSize = 12f * scaledDensity
            paint.color = colors.bubble.toArgb()
            for (bubble in state.bubbles) {
                canvas.drawText("°", bubble.x, bubble.y, paint)
            }
        }

        private fun drawFood(canvas: Canvas, colors: AquariumColors, state: TethysUiState) {
            paint.textSize = 18f * scaledDensity
            paint.color = colors.food.toArgb()
            for (food in state.food) {
                canvas.drawText("•", food.x - 6f, food.y - 6f, paint)
            }
        }

        private fun drawShark(canvas: Canvas, colors: AquariumColors, state: TethysUiState) {
            val facingRight = state.velocityX > 0
            val swimFrame = (state.frameCount / 25f).toInt() % 2 == 0
            val art = if (swimFrame) SHARK_NORMAL else SHARK_NORMAL2
            val drawn = if (facingRight) art.mirror() else art
            paint.textSize = 5f * scaledDensity
            drawTextArt(canvas, drawn, state.sharkX, state.sharkY, colors.shark.toArgb())
        }

        private fun drawTextArt(canvas: Canvas, art: String, x: Float, y: Float, color: Int) {
            paint.color = color
            val metrics = paint.fontMetrics
            var baseline = y - metrics.ascent
            for (line in art.lines()) {
                canvas.drawText(line, x, baseline, paint)
                baseline += paint.fontSpacing
            }
        }
    }
}
