package id.neotica.tethys.ui

import android.app.Activity
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import id.neotica.tethys.data.ScoreShare
import id.neotica.tethys.wallpaper.TethysWallpaperService
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
fun AndroidPlatformProviders(content: @Composable () -> Unit) {
    val context = LocalContext.current

    val fullscreenController = remember(context) {
        object : FullscreenController {
            override fun setFullscreen(enabled: Boolean) {
                val window = context.findActivity()?.window ?: return
                val controller: WindowInsetsControllerCompat =
                    WindowCompat.getInsetsController(window, window.decorView)
                if (enabled) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
    }

    var pendingExportCode by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<((String?) -> Unit)?>(null) }

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val code = pendingExportCode
        if (uri != null && code != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)
                    ?.bufferedWriter(Charsets.UTF_8)
                    ?.use { it.write(code) }
            }
        }
        pendingExportCode = null
    }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val callback = pendingImport
        val text = if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
            }.getOrNull()
        } else {
            null
        }
        callback?.invoke(text)
        pendingImport = null
    }

    val backupFileController = remember(context) {
        object : BackupFileController {
            override val supported: Boolean = true

            override fun export(code: String) {
                pendingExportCode = code
                createLauncher.launch("tethys-backup.txt")
            }

            override fun import(onCode: (String?) -> Unit) {
                pendingImport = onCode
                openLauncher.launch(arrayOf("text/plain"))
            }
        }
    }

    val wallpaperLauncher = remember(context) {
        object : WallpaperLauncher {
            override val supported: Boolean = true

            override fun openLiveWallpaperPreview(): Boolean {
                val activity = context.findActivity() ?: return false
                val component = ComponentName(
                    context,
                    TethysWallpaperService::class.java
                )
                val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                    .putExtra(
                        WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        component
                    )
                return try {
                    activity.startActivity(intent)
                    true
                } catch (_: ActivityNotFoundException) {
                    try {
                        activity.startActivity(
                            Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
                        )
                        true
                    } catch (_: ActivityNotFoundException) {
                        false
                    }
                }
            }
        }
    }

    val scoreSharer = remember(context) {
        object : ScoreSharer {
            private val instagramInstalled: Boolean = runCatching {
                context.packageManager.getPackageInfo("com.instagram.android", 0)
                true
            }.getOrDefault(false)

            override val supported: Boolean = true
            override val instagramStorySupported: Boolean = instagramInstalled

            override suspend fun shareScore(image: ImageBitmap, summary: ScoreShare) {
                val uri = writeShareImage(context, image) ?: return
                val activity = context.findActivity() ?: return
                val send = buildSendIntent(context, uri, summary)
                withContext(Dispatchers.Main) {
                    runCatching {
                        activity.startActivity(
                            Intent.createChooser(send, "Share score").apply {
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                        )
                    }
                }
            }

            override suspend fun shareToInstagramStory(
                image: ImageBitmap,
                summary: ScoreShare
            ): Boolean {
                if (!instagramStorySupported) return false
                val uri = writeShareImage(context, image) ?: return false
                val activity = context.findActivity() ?: return false
                val send = buildSendIntent(context, uri, summary).apply {
                    setPackage("com.instagram.android")
                }
                return withContext(Dispatchers.Main) {
                    runCatching {
                        activity.startActivity(send)
                        true
                    }.getOrDefault(false)
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalFullscreenController provides fullscreenController,
        LocalBackupFileController provides backupFileController,
        LocalWallpaperLauncher provides wallpaperLauncher,
        LocalScoreSharer provides scoreSharer,
        content = content
    )
}

private fun buildSendIntent(context: Context, uri: Uri, summary: ScoreShare): Intent =
    Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, summary.shareText())
        clipData = ClipData.newUri(context.contentResolver, "Tethys score", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

private suspend fun writeShareImage(context: Context, image: ImageBitmap): Uri? =
    withContext(Dispatchers.IO) {
        runCatching {
            val original = image.asAndroidBitmap()
            val bitmap = if (original.width == 1080 && original.height == 1920) {
                original
            } else {
                Bitmap.createScaledBitmap(original, 1080, 1920, true)
            }
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            val file = File(dir, "tethys-score.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }
