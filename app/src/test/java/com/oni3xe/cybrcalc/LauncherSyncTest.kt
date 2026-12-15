package com.oni3xe.cybrcalc

import com.oni3xe.chromekit.theme.BackgroundMode
import com.oni3xe.chromekit.theme.LAUNCHER_CERT_SHA256
import com.oni3xe.chromekit.theme.LAUNCHER_DEBUG_CERT_SHA256
import com.oni3xe.chromekit.theme.LauncherThemeContract
import com.oni3xe.chromekit.theme.LauncherTrust
import com.oni3xe.cybrcalc.ui.wallpaperUriToDraw
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherSyncTest {
    @Test fun releaseDoesNotFollowADebugLauncher() {
        assertEquals("bc51dd8ea779083cd3daff1d0d37fecbeb469c31b04167f982e86e591f96c2fc", LAUNCHER_CERT_SHA256)
        assertEquals(setOf(LAUNCHER_CERT_SHA256), LauncherTrust.acceptedPins(LAUNCHER_CERT_SHA256, allowDebug = false))
        val debugCert = hexBytes(LAUNCHER_DEBUG_CERT_SHA256)
        assertFalse(
            LauncherTrust.isTrusted(
                LauncherThemeContract.LAUNCHER_PACKAGE,
                listOf(debugCert),
                allowDebug = false,
            ),
        )
        assertTrue(
            LauncherTrust.isTrusted(
                LauncherThemeContract.LAUNCHER_PACKAGE,
                listOf(debugCert),
                allowDebug = true,
            ),
        )
    }

    @Test fun wallpaperFollowsEffectiveBackgroundOnlyWhileFollowing() {
        val uri = "content://com.oni3xe.cybrlauncher.chromekit.theme/wallpaper/katana_1"
        assertEquals(uri, wallpaperUriToDraw(true, BackgroundMode.DEFAULT, uri))
        assertEquals(uri, wallpaperUriToDraw(true, BackgroundMode.IMPORT, uri))
        assertNull(wallpaperUriToDraw(false, BackgroundMode.DEFAULT, uri))
        assertNull(wallpaperUriToDraw(true, BackgroundMode.DEFAULT, null))
        assertNull(wallpaperUriToDraw(true, BackgroundMode.THEME, uri))
        assertNull(wallpaperUriToDraw(true, BackgroundMode.NONE, null))
    }

    private fun hexBytes(hex: String): ByteArray =
        ByteArray(hex.length / 2) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
}
