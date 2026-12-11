package com.oni3xe.cybrcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PrivacySourceTest {
    @Test fun manifestAsksForNothingAndDisablesBackup() {
        val text = File("src/main/AndroidManifest.xml").readText()
        assertTrue(text.contains("""android:allowBackup="false""""))
        val perms = Regex("""<uses-permission\b[^>]*>""").findAll(text).map { it.value }.toList()
        assertEquals(2, perms.size)
        assertTrue(perms.all { it.contains("""tools:node="remove"""") })
        assertTrue(text.contains("android.permission.INTERNET"))
        assertTrue(text.contains("android.permission.ACCESS_NETWORK_STATE"))
    }

    @Test fun sourcesDoNotRecordOrTransmitInput() {
        val root = File("src/main")
        assertTrue(root.isDirectory)
        val banned = listOf(
            "android.util.Log",
            "Log.d",
            "Log.e",
            "Log.i",
            "Log.v",
            "Log.w",
            "Log.wtf",
            "println(",
            "Timber",
            "Firebase",
            "Crashlytics",
            "Sentry",
            "http://",
            "https://",
            "getSharedPreferences",
            "openFileOutput",
            "FileOutputStream",
        )
        val hits = root.walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "xml") }
            .flatMap { file ->
                val needles = if (file.extension == "xml") banned.filterNot { it.startsWith("http") } else banned
                file.readLines().mapIndexedNotNull { index, line ->
                    val hit = needles.firstOrNull { needle -> line.contains(needle) } ?: return@mapIndexedNotNull null
                    "${file.path}:${index + 1}: $hit"
                }
            }
            .toList()
        assertEquals(emptyList<String>(), hits)
    }

    @Test fun launcherSyncIsFailClosedAndKeysMeetTouchSize() {
        val gradle = File("build.gradle.kts").readText()
        assertTrue(gradle.contains("buildConfig = true"))
        val activity = File("src/main/java/com/oni3xe/cybrcalc/MainActivity.kt").readText()
        assertTrue(activity.contains("ChromekitThemeState.get(applicationContext, allowDebug = BuildConfig.DEBUG || BuildConfig.TRUST_BOX_SIGNED_LAUNCHER)"))
        val screen = File("src/main/java/com/oni3xe/cybrcalc/ui/CalcScreen.kt").readText()
        assertTrue(screen.contains("rememberChromekitThemeState(allowDebug = BuildConfig.DEBUG || BuildConfig.TRUST_BOX_SIGNED_LAUNCHER)"))
        assertTrue(screen.contains("HudWindow("))
        assertTrue(screen.contains("BUTTON_TOUCH_HEIGHT_DP"))
        val chrome = File("src/main/java/com/oni3xe/cybrcalc/ui/Chrome.kt").readText()
        assertTrue(chrome.contains("chromekitGlassBackground"))
        assertTrue(chrome.contains("effectiveBackground"))
        assertTrue(chrome.contains("followingLauncher"))
        assertTrue(chrome.contains("openSharedWallpaper"))
        assertTrue(chrome.contains("Color.TRANSPARENT"))
    }
}
