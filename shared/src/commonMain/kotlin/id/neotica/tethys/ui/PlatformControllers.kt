package id.neotica.tethys.ui

import androidx.compose.runtime.staticCompositionLocalOf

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
