package com.oni3xe.cybrcalc.ui

import android.app.Activity
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowInsetsControllerCompat
import com.oni3xe.chromekit.Tokens
import com.oni3xe.chromekit.theme.BackgroundMode
import com.oni3xe.chromekit.theme.ChromekitThemeState
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.chromekit.theme.LauncherThemeContract
import com.oni3xe.chromekit.theme.chromekitGlassBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val WALLPAPER_MAX_BYTES = 8 * 1024 * 1024

/**
 * Wallpaper to draw behind the frame. Only while following the launcher, and only when
 * [LauncherThemeContract.effectiveBackground] says the shared image should be shown
 * (IMPORT, or DEFAULT that carries a valid wallpaper URI).
 */
fun wallpaperUriToDraw(following: Boolean, background: BackgroundMode, wallpaperUri: String?): String? {
    if (!following) return null
    val mode = LauncherThemeContract.effectiveBackground(background, wallpaperUri)
    return if (mode == BackgroundMode.IMPORT) wallpaperUri else null
}

private fun readCapped(stream: java.io.InputStream, max: Int): ByteArray? {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(8192)
    var total = 0
    while (true) {
        val n = stream.read(buf)
        if (n < 0) break
        total += n
        if (total > max) return null
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

/** Transparent system bars so the edge-to-edge backdrop shows through. Icons stay light. */
@Composable
fun SyncBars() {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val clear = android.graphics.Color.TRANSPARENT
        window.statusBarColor = clear
        window.navigationBarColor = clear
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
    }
}

/**
 * Edge-to-edge ground for [com.oni3xe.chromekit.HudWindow]: theme colour or the launcher image.
 * Blur and grain only. The theme tint stays inside the frame.
 */
@Composable
fun ThemeBackdrop(state: ChromekitThemeState) {
    val tokens = CybrTheme.tokens
    val mode = LauncherThemeContract.effectiveBackground(state.background, state.wallpaperUri)
    val uri = wallpaperUriToDraw(state.followingLauncher, state.background, state.wallpaperUri)
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uri) {
        image = withContext(Dispatchers.IO) {
            if (uri == null) {
                null
            } else {
                state.openSharedWallpaper()?.use { stream ->
                    val bytes = readCapped(stream, WALLPAPER_MAX_BYTES) ?: return@use null
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
            }
        }
    }
    val fill = if (mode == BackgroundMode.NONE) Color(Tokens.Color.BG) else tokens.colors.bg
    Box(Modifier.fillMaxSize().background(fill).chromekitGlassBackground(tokens)) {
        val bmp = image
        if (bmp != null) {
            Image(
                bmp,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}
