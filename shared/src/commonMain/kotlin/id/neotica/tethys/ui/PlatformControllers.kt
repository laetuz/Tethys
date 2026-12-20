package id.neotica.tethys.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import id.neotica.tethys.data.ScoreShare

interface FullscreenController {
    fun setFullscreen(enabled: Boolean)
}

object NoOpFullscreenController : FullscreenController {
    override fun setFullscreen(enabled: Boolean) = Unit
}

val LocalFullscreenController = staticCompositionLocalOf<FullscreenController> {
    NoOpFullscreenController
}

interface BackupFileController {
    val supported: Boolean
    fun export(code: String)
    fun import(onCode: (String?) -> Unit)
}

object NoOpBackupFileController : BackupFileController {
    override val supported: Boolean = false
    override fun export(code: String) = Unit
    override fun import(onCode: (String?) -> Unit) = onCode(null)
}

val LocalBackupFileController = staticCompositionLocalOf<BackupFileController> {
    NoOpBackupFileController
}

interface WallpaperLauncher {
    val supported: Boolean
    fun openLiveWallpaperPreview(): Boolean
}

object NoOpWallpaperLauncher : WallpaperLauncher {
    override val supported: Boolean = false
    override fun openLiveWallpaperPreview(): Boolean = false
}

val LocalWallpaperLauncher = staticCompositionLocalOf<WallpaperLauncher> {
    NoOpWallpaperLauncher
}

interface ScoreSharer {
    val supported: Boolean
    val instagramStorySupported: Boolean
    suspend fun shareScore(image: ImageBitmap, summary: ScoreShare)
    suspend fun shareToInstagramStory(image: ImageBitmap, summary: ScoreShare): Boolean
}

object NoOpScoreSharer : ScoreSharer {
    override val supported: Boolean = false
    override val instagramStorySupported: Boolean = false
    override suspend fun shareScore(image: ImageBitmap, summary: ScoreShare) = Unit
    override suspend fun shareToInstagramStory(image: ImageBitmap, summary: ScoreShare): Boolean = false
}

val LocalScoreSharer = staticCompositionLocalOf<ScoreSharer> {
    NoOpScoreSharer
}
