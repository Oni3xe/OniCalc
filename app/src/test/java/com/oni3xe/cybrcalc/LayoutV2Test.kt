package com.oni3xe.cybrcalc

import android.os.Looper
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.RoborazziActivity
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.registerRoborazziActivityToRobolectricIfNeeded
import com.oni3xe.chromekit.HUD_BACK_CONFIRM_BODY
import com.oni3xe.chromekit.HUD_BACK_CONFIRM_TITLE
import com.oni3xe.chromekit.Tokens
import com.oni3xe.chromekit.theme.ChromekitTheme
import com.oni3xe.chromekit.theme.rememberChromekitThemeState
import com.oni3xe.cybrcalc.ui.SettingsScreen
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import java.time.Duration
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Layout standard v2 for OniCalc: no tabs, dock Settings then More, with the kit measuring the label,
 * Back on Settings, history as a separator list, keypad as in-window buttons.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h760dp-mdpi")
@OptIn(ExperimentalRoborazziApi::class)
class LayoutV2Test {
    private val rule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterShotActivity()).around(rule)

    @Test fun mainDockIsSettingsThenMoreAndThereIsNoTab() {
        fresh()
        rule.onAllNodesWithContentDescription("Settings").assertCountEquals(1)
        rule.onAllNodesWithContentDescription("More").assertCountEquals(1)
        rule.onAllNodesWithContentDescription("Back").assertCountEquals(0)
        assertTrue(rule.onAllNodesWithText("SETTINGS", substring = true).fetchSemanticsNodes().isNotEmpty())
        val header = bounds("header")
        val settings = rule.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        val more = rule.onNodeWithContentDescription("More").getUnclippedBoundsInRoot()
        assertTrue("Settings is left of More", settings.right.value <= more.left.value)
        assertEquals("equal dock slots", wide(settings), wide(more), 0.6)
        assertEquals("Settings flush to the left gutter", (header.left.value + Tokens.Layout.ACTION_GUTTER_DP).toDouble(), settings.left.value.toDouble(), 1.0)
        assertEquals("More flush to the right gutter", (header.right.value - Tokens.Layout.ACTION_GUTTER_DP).toDouble(), more.right.value.toDouble(), 1.0)
        assertEquals(
            "dock gap",
            Tokens.Layout.ACTION_GAP_DP.toDouble(),
            (more.left.value - settings.right.value).toDouble(),
            1.0,
        )
    }

    @Test fun settingsPageHasBackOnlyAndNoSettingsTab() {
        fresh()
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("SETTINGS").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Settings").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("More").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Back").assertCountEquals(1)
        rule.onNodeWithText("THEME").assertExists()
        val header = bounds("header")
        val back = rule.onNodeWithContentDescription("Back").getUnclippedBoundsInRoot()
        assertEquals("Back is the far-right slot", (header.right.value - Tokens.Layout.ACTION_GUTTER_DP).toDouble(), back.right.value.toDouble(), 1.0)
        assertEquals("a single Back fills the dock row", (header.left.value + Tokens.Layout.ACTION_GUTTER_DP).toDouble(), back.left.value.toDouble(), 1.0)
    }

    @Test fun settingsFieldsShareOneLeftEdge() {
        fresh()
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.waitForIdle()
        val follow = rule.onNodeWithText("Follow the launcher's theme when it shares one").performScrollTo().getUnclippedBoundsInRoot()
        val glass = rule.onNodeWithText("Glass panels (blurred background on Android 12+)", substring = true).performScrollTo().getUnclippedBoundsInRoot()
        val shadow = rule.onNodeWithText("Shadow (neon glow around panels)", substring = true).performScrollTo().getUnclippedBoundsInRoot()
        assertEquals(follow.left.value.toDouble(), glass.left.value.toDouble(), 0.5)
        assertEquals(glass.left.value.toDouble(), shadow.left.value.toDouble(), 0.5)
    }

    @Test fun cleanSettingsBackLeavesWithoutAsking() {
        fresh()
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText(HUD_BACK_CONFIRM_TITLE.uppercase()).assertCountEquals(0)
        rule.onNodeWithContentDescription("More").assertExists()
        rule.onAllNodesWithContentDescription("Back").assertCountEquals(0)
    }

    @Test fun systemBackOnCleanSettingsLeaves() {
        fresh()
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.waitForIdle()
        rule.runOnIdle { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodesWithText(HUD_BACK_CONFIRM_TITLE.uppercase()).assertCountEquals(0)
        rule.onNodeWithContentDescription("More").assertExists()
    }

    @Test fun historyIsAFullWidthSeparatorListAndWipeIsInMore() {
        fresh()
        tap("2"); tap("Add"); tap("3"); tap("Equals")
        tap("4"); tap("Add"); tap("5"); tap("Equals")
        rule.waitForIdle()
        val header = bounds("header")
        val list = bounds("history")
        assertEquals("list is edge to edge in the frame", header.left.value.toDouble(), list.left.value.toDouble(), 0.6)
        assertEquals(header.right.value.toDouble(), list.right.value.toDouble(), 0.6)
        val first = bounds("history-0")
        val second = bounds("history-1")
        assertEquals("row is as wide as the list", wide(list), wide(first), 0.6)
        assertEquals(wide(first), wide(second), 0.6)
        assertTrue(tall(first) >= Tokens.Layout.LIST_ROW_MIN_HEIGHT_DP - 0.6)
        assertEquals("1dp separator, no gap", first.bottom.value + 1.0, second.top.value.toDouble(), 0.6)
        rule.onNodeWithText("4 + 5", substring = false).assertExists()
        rule.onNodeWithText("2 + 3", substring = false).assertExists()
        rule.onAllNodesWithContentDescription("Clear history").assertCountEquals(0)
        tap("More")
        rule.onNodeWithContentDescription("More menu").assertExists()
        rule.onNodeWithContentDescription("Clear history").assertIsEnabled().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("history").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("More menu").assertCountEquals(0)
    }

    @Test fun wipeIsDisabledWhenHistoryIsEmpty() {
        fresh()
        tap("More")
        rule.onNodeWithContentDescription("More menu").assertExists()
        rule.onNodeWithContentDescription("Clear history").assertIsNotEnabled()
        Espresso.pressBack()
        rule.waitForIdle()
        rule.onAllNodesWithContentDescription("More menu").assertCountEquals(0)
        rule.onNodeWithContentDescription("More").assertExists()
    }

    @Test fun keypadFacesFillTheirCellsWithEvenGaps() {
        fresh()
        settle()
        val seven = rule.onNodeWithContentDescription("7").getUnclippedBoundsInRoot()
        val eight = rule.onNodeWithContentDescription("8").getUnclippedBoundsInRoot()
        val four = rule.onNodeWithContentDescription("4").getUnclippedBoundsInRoot()
        val percent = rule.onNodeWithContentDescription("Percent").getUnclippedBoundsInRoot()
        val equals = rule.onNodeWithContentDescription("Equals").getUnclippedBoundsInRoot()
        val gap = Tokens.Layout.ACTION_GAP_DP.toDouble()
        assertEquals(wide(seven), wide(eight), 0.6)
        assertEquals(wide(seven), wide(four), 0.6)
        assertEquals(gap, (eight.left.value - seven.right.value).toDouble(), 1.0)
        assertEquals(gap, (equals.left.value - percent.right.value).toDouble(), 1.0)
        assertEquals("equals spans three shares of its row", wide(percent) * 3, wide(equals), 1.5)
        assertTrue("7 face fills its cell", inkSpan("7") >= wide(seven) * 0.9)
        assertTrue("equals face fills its cell", inkSpan("Equals") >= wide(equals) * 0.9)
    }

    @Test fun keyPressClearsOnReleaseAndAfterLeavingTheScreen() {
        fresh()
        tap("2")
        tap("Add")
        tap("3")
        tap("Equals")
        settle()
        assertFalse(pressedFill("2"))
        assertFalse(pressedFill("3"))
        assertFalse(pressedFill("Add"))
        assertFalse(pressedFill("Equals"))
        tap("Divide")
        tap("Settings")
        settle()
        rule.onNodeWithContentDescription("Back").performClick()
        settle()
        assertFalse(pressedFill("Divide"))
        assertFalse(pressedFill("2"))
    }

    @Test fun keysStayInWindowAndEveryOperationStillWorks() {
        fresh()
        rule.onAllNodesWithText("[ 7 ]").assertCountEquals(0)
        rule.onNodeWithText("7").assertExists()
        tap("5"); tap("0"); tap("Add"); tap("1"); tap("0"); tap("Percent"); tap("Equals")
        assertTrue(rule.onAllNodesWithText("55", substring = false).fetchSemanticsNodes().isNotEmpty())
        rule.onNodeWithTag("history-0").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("50 + 10% =", substring = false).assertExists()
        tap("Clear")
        tap("1"); tap("Divide"); tap("0"); tap("Equals")
        rule.onNodeWithText("!! DIV/0", substring = false).assertExists()
        rule.onNodeWithContentDescription("7").assertIsNotEnabled()
        tap("Clear")
        rule.onNodeWithContentDescription("7").assertIsEnabled()
        tap("2"); tap("Multiply"); tap("Open parenthesis"); tap("3"); tap("Add"); tap("4"); tap("Equals")
        assertTrue(rule.onAllNodesWithText("14", substring = false).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    @Config(sdk = [33], qualifiers = "w360dp-h760dp-mdpi")
    fun shots360() = captureWidth("360")

    @Test
    @Config(sdk = [33], qualifiers = "w411dp-h760dp-mdpi")
    fun shots411() = captureWidth("411")

    private fun captureWidth(width: String) {
        fresh()
        settle()
        shot("after-calculator-$width.png")
        tap("2"); tap("Add"); tap("3"); tap("Equals")
        settle()
        shot("after-calculator-history-$width.png")
        tap("More")
        settle()
        shot("after-more-$width.png")
        Espresso.pressBack()
        rule.waitForIdle()
        tap("Clear")
        tap("1"); tap("Divide"); tap("0"); tap("Equals")
        settle()
        shot("after-calculator-error-$width.png")
        tap("Clear")
        tap("Settings")
        settle()
        shot("after-settings-$width.png")
    }

    @Test fun sourcesFollowTheSpec() {
        val screen = File("src/main/java/com/oni3xe/cybrcalc/ui/CalcScreen.kt").readText()
        assertTrue(screen.contains("HudMainDock("))
        assertTrue(screen.contains("hudSettingsAction("))
        assertTrue(screen.contains("HudDockEnd.Back"))
        assertTrue(screen.contains("rememberHudBackGuard"))
        assertTrue(screen.contains("ChromekitSettingsContent"))
        assertTrue(screen.contains("HudList("))
        assertTrue(screen.contains("HudListRow("))
        assertTrue(screen.contains("HudWindowButton("))
        assertTrue(screen.contains("fillCell = true"))
        assertFalse(screen.contains("minWidth"))
        assertTrue(screen.contains("HudWindow("))
        assertTrue(screen.contains("BUTTON_TOUCH_HEIGHT_DP"))
        assertTrue(screen.contains("moreItems"))
        assertTrue(screen.contains("HudMoreItem("))
        assertTrue(screen.contains("scrollbar = true"))
        assertTrue(screen.contains("rememberLazyListState()"))
        assertTrue(screen.contains("label = \"Settings\""))
        assertFalse(screen.contains("HudNavTabs"))
        assertFalse(screen.contains("HudBottomBar"))
        assertFalse(screen.contains("ChromekitCustomizationScreen"))
        assertFalse(screen.contains("HudButton("))
        assertFalse(screen.contains("Cancel"))
        assertFalse(screen.contains("fun MoreMenu"))
        assertFalse(screen.contains("hudPanel"))
        assertFalse(screen.contains("HudTextField"))
        assertFalse(screen.substringAfter("HudList(").substringBefore(") {").contains("hudPanel"))
        assertFalse(File("src/main/AndroidManifest.xml").readText().contains("android.permission.VIBRATE"))
    }

    private fun fresh() {
        rule.waitForIdle()
    }

    private fun tap(description: String) {
        rule.onNodeWithContentDescription(description).performClick()
    }

    private fun bounds(tag: String): DpRect = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun wide(b: DpRect) = (b.right.value - b.left.value).toDouble()

    private fun tall(b: DpRect) = (b.bottom.value - b.top.value).toDouble()

    private fun settle() {
        rule.mainClock.advanceTimeBy(500)
        rule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
        rule.waitForIdle()
    }

    /** Mid-line ink of a key, in px. At mdpi this is the face width in dp. */
    private fun inkSpan(description: String): Double {
        val bmp = rule.onNodeWithContentDescription(description).captureToImage().asAndroidBitmap()
        val y = bmp.height / 2
        var left = -1
        var right = -1
        for (x in 0 until bmp.width) {
            if (!dark(bmp.getPixel(x, y))) {
                if (left < 0) left = x
                right = x
            }
        }
        return if (left < 0) 0.0 else (right - left + 1).toDouble()
    }

    /** True when the key's fill is still the pressed red, not the idle surface. */
    private fun pressedFill(description: String): Boolean {
        val bmp = rule.onNodeWithContentDescription(description).captureToImage().asAndroidBitmap()
        val x = (bmp.width * 0.22f).toInt().coerceIn(1, bmp.width - 2)
        val p = bmp.getPixel(x, bmp.height / 2)
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        return r > 160 && r > g + 40
    }

    private fun dark(pixel: Int): Boolean {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return r < 40 && g < 40 && b < 40
    }

    private fun shot(name: String) = rule.saveShot(name)
}

/** Settings is clean in the app (theme commits immediately). This drives the same screen with unsaved edits. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h760dp-mdpi")
@OptIn(ExperimentalRoborazziApi::class)
class SettingsBackGuardTest {
    private val rule = createAndroidComposeRule<RoborazziActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(RegisterShotActivity()).around(rule)

    @Test fun dirtyBackAsksKeepEditingAndDiscard() = dirtyFlow("after-settings-discard-360.png")

    @Test
    @Config(sdk = [33], qualifiers = "w411dp-h760dp-mdpi")
    fun dirtyBackAt411() = dirtyFlow("after-settings-discard-411.png")

    private fun dirtyFlow(shotName: String) {
        var left = 0
        rule.setContent {
            val state = rememberChromekitThemeState(allowDebug = true)
            ChromekitTheme(state) {
                SettingsScreen(state = state, onBack = { left++ }, dirty = true)
            }
        }
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText(HUD_BACK_CONFIRM_TITLE.uppercase()).assertExists()
        rule.onNodeWithText(HUD_BACK_CONFIRM_BODY).assertExists()
        rule.runOnIdle { assertEquals(0, left) }
        Espresso.pressBack()
        rule.waitForIdle()
        rule.onAllNodesWithText(HUD_BACK_CONFIRM_TITLE.uppercase()).assertCountEquals(0)
        rule.runOnIdle { assertEquals(0, left) }
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("KEEP EDITING", substring = false).performClick()
        rule.onAllNodesWithText(HUD_BACK_CONFIRM_TITLE.uppercase()).assertCountEquals(0)
        rule.runOnIdle { assertEquals(0, left) }
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
        rule.saveShot(shotName)
        rule.onNodeWithText("DISCARD", substring = false).performClick()
        rule.runOnIdle { assertEquals(1, left) }
    }
}

@OptIn(ExperimentalRoborazziApi::class)
private class RegisterShotActivity : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            registerRoborazziActivityToRobolectricIfNeeded()
            base.evaluate()
        }
    }
}

/** Records the current root as `name` under the layout-v2 shots folder. */
@OptIn(ExperimentalRoborazziApi::class)
private fun SemanticsNodeInteractionsProvider.saveShot(name: String) {
    val dir = File(System.getProperty("onicalc.shots") ?: "build/reports/layout-v2")
    dir.mkdirs()
    val file = File(dir, name)
    onRoot().captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
    assertTrue("$file", file.isFile && file.length() > 0L)
}
