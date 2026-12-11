package id.neotica.tethys.ui.screen.characters

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun GlassRipple(
    x: Float,
    y: Float,
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val clamped = progress.coerceIn(0f, 1f)
        val alpha = (1f - clamped) * 0.75f
        val radius = 5.dp.toPx() + clamped * 38.dp.toPx()
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = radius,
            center = Offset(x, y),
            style = Stroke(width = 1.8.dp.toPx())
        )
        if (clamped > 0.15f) {
            drawCircle(
                color = color.copy(alpha = alpha * 0.7f),
                radius = radius * 0.62f,
                center = Offset(x, y),
                style = Stroke(width = 1.3.dp.toPx())
            )
        }
        if (clamped > 0.4f) {
            drawCircle(
                color = color.copy(alpha = alpha * 0.5f),
                radius = radius * 0.32f,
                center = Offset(x, y),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}
