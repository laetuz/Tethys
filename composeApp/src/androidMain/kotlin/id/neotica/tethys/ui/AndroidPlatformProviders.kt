package id.neotica.tethys.ui

import android.app.Activity
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import id.neotica.tethys.wallpaper.TethysWallpaperService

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

    CompositionLocalProvider(
        LocalFullscreenController provides fullscreenController,
        LocalBackupFileController provides backupFileController,
        LocalWallpaperLauncher provides wallpaperLauncher,
        content = content
    )
}
