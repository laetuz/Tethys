package id.neotica.tethys.feature.share

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.neotica.tethys.data.ScoreShare
import id.neotica.tethys.ui.LocalScoreSharer
import id.neotica.tethys.ui.screen.characters.SHARK_NORMAL
import id.neotica.tethys.ui.theme.AquariumColors
import kotlinx.coroutines.launch

private val PLAY_STORE_MARK = """
    ███
    █████
    ███████
    █████████
    ███████
    █████
    ███
""".trimIndent()

@Composable
fun ScoreShareCard(
    summary: ScoreShare,
    colors: AquariumColors,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color.Black)
            .border(1.dp, colors.shark.copy(alpha = 0.55f))
            .padding(horizontal = 18.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "TETHYS",
            color = colors.shark.copy(alpha = 0.7f),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            letterSpacing = 4.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = summary.title,
            color = colors.food,
            fontFamily = FontFamily.Monospace,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = SHARK_NORMAL,
            color = colors.shark,
            fontFamily = FontFamily.Monospace,
            fontSize = 4.sp,
            lineHeight = 4.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = summary.scoreLabel,
            color = colors.shark.copy(alpha = 0.65f),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            letterSpacing = 2.sp
        )
        Text(
            text = summary.scoreValue,
            color = colors.shark,
            fontFamily = FontFamily.Monospace,
            fontSize = 42.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 44.sp
        )
        if (summary.bestLabel != null && summary.bestValue != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${summary.bestLabel} ${summary.bestValue}",
                color = colors.shark.copy(alpha = 0.7f),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        }
        val detail = summary.detail
        if (!detail.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = detail,
                color = colors.food,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                textAlign = TextAlign.Center
            )
        }
        if (summary.stats.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                summary.stats.forEachIndexed { index, (label, value) ->
                    if (index > 0) Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            color = colors.shark.copy(alpha = 0.7f),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                        Text(
                            text = value,
                            color = colors.shark,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = PLAY_STORE_MARK,
                color = colors.food,
                fontFamily = FontFamily.Monospace,
                fontSize = 4.sp,
                lineHeight = 4.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = "GET IT ON",
                    color = colors.shark.copy(alpha = 0.55f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.sp,
                    lineHeight = 8.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Google Play",
                    color = colors.shark.copy(alpha = 0.85f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 12.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Shared from Tethys",
            color = colors.shark.copy(alpha = 0.55f),
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun ScoreSharePreview(
    summary: ScoreShare,
    colors: AquariumColors,
    onDismiss: () -> Unit
) {
    val scoreSharer = LocalScoreSharer.current
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    var busy by remember { mutableStateOf(false) }
    val scrimInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = minOf(
                320.dp,
                maxWidth,
                (maxHeight - 72.dp) * 9f / 16f
            ).coerceAtLeast(160.dp)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ScoreShareCard(
                    summary = summary,
                    colors = colors,
                    modifier = Modifier
                        .width(cardWidth)
                        .aspectRatio(9f / 16f)
                        .drawWithContent {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(graphicsLayer)
                        }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShareActionButton(
                        label = "SHARE",
                        color = colors.shark,
                        enabled = !busy,
                        onClick = {
                            if (busy) return@ShareActionButton
                            busy = true
                            scope.launch {
                                try {
                                    val image = graphicsLayer.toImageBitmap()
                                    scoreSharer.shareScore(image, summary)
                                } finally {
                                    busy = false
                                    onDismiss()
                                }
                            }
                        }
                    )
                    if (scoreSharer.instagramStorySupported) {
                        ShareActionButton(
                            label = "STORY",
                            color = colors.food,
                            enabled = !busy,
                            onClick = {
                                if (busy) return@ShareActionButton
                                busy = true
                                scope.launch {
                                    try {
                                        val image = graphicsLayer.toImageBitmap()
                                        val opened = scoreSharer.shareToInstagramStory(image, summary)
                                        if (!opened) scoreSharer.shareScore(image, summary)
                                    } finally {
                                        busy = false
                                        onDismiss()
                                    }
                                }
                            }
                        )
                    }
                    ShareActionButton(
                        label = "CANCEL",
                        color = colors.shark.copy(alpha = 0.65f),
                        enabled = true,
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareActionButton(
    label: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .border(1.dp, color.copy(alpha = if (enabled) 0.7f else 0.3f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = color.copy(alpha = if (enabled) 1f else 0.4f),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp
        )
    }
}
