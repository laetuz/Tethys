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
        val alpha = (1f - clamped) * 0.6f
        val radius = 4.dp.toPx() + clamped * 24.dp.toPx()
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = radius,
            center = Offset(x, y),
            style = Stroke(width = 1.2.dp.toPx())
        )
        if (clamped > 0.2f) {
            drawCircle(
                color = color.copy(alpha = alpha * 0.6f),
                radius = radius * 0.55f,
                center = Offset(x, y),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}
