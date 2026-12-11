package com.oni3xe.cybrcalc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.oni3xe.chromekit.HudDock
import com.oni3xe.chromekit.HudDockEnd
import com.oni3xe.chromekit.HudHeader
import com.oni3xe.chromekit.HudList
import com.oni3xe.chromekit.HudListRow
import com.oni3xe.chromekit.HudMainDock
import com.oni3xe.chromekit.HudMoreItem
import com.oni3xe.chromekit.HudWindow
import com.oni3xe.chromekit.HudWindowButton
import com.oni3xe.chromekit.LocalReduceMotion
import com.oni3xe.chromekit.Tokens
import com.oni3xe.chromekit.hudPress
import com.oni3xe.chromekit.hudSettingsAction
import com.oni3xe.chromekit.rememberHudBackGuard
import com.oni3xe.chromekit.rememberHudPress
import com.oni3xe.chromekit.systemReduceMotion
import com.oni3xe.chromekit.theme.ChromekitSettingsContent
import com.oni3xe.chromekit.theme.ChromekitTheme
import com.oni3xe.chromekit.theme.ChromekitThemeState
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.chromekit.theme.rememberChromekitThemeState
import com.oni3xe.cybrcalc.BuildConfig
import com.oni3xe.cybrcalc.engine.HistoryEntry
import com.oni3xe.cybrcalc.engine.Mode
import com.oni3xe.cybrcalc.engine.Operator
import com.oni3xe.cybrcalc.engine.clearsAll
import com.oni3xe.cybrcalc.engine.pendingOperator
import com.oni3xe.cybrcalc.engine.readout
import com.oni3xe.cybrcalc.engine.statusLabel

@Composable
fun CalcRoot(vm: CalcViewModel = viewModel()) {
    val theme = rememberChromekitThemeState(allowDebug = BuildConfig.DEBUG || BuildConfig.TRUST_BOX_SIGNED_LAUNCHER)
    ChromekitTheme(theme) {
        CompositionLocalProvider(LocalReduceMotion provides systemReduceMotion()) {
            SyncBars()
            var settingsOpen by rememberSaveable { mutableStateOf(false) }
            val inset = CybrTheme.tokens.spacing.s
            // The frame already sits inside the safe drawing area, so the dock does not add a second inset.
            HudWindow(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(inset),
                backdrop = { ThemeBackdrop(theme) },
            ) {
                if (settingsOpen) {
                    SettingsScreen(
                        state = theme,
                        onBack = { settingsOpen = false },
                    )
                } else {
                    Calculator(vm, onSettings = { settingsOpen = true })
                }
            }
        }
    }
}

/** The app name shown in every header. */
@Composable
private fun AppTitle() {
    val t = CybrTheme.tokens
    Text("// ONICALC", style = t.type.header, color = t.colors.red, maxLines = 1, softWrap = false)
}

/**
 * Theme, glass, shadow and launcher sync. Changes commit as they are made, so the page is clean
 * and Back leaves at once. [dirty] is for a caller that really does have unsaved edits; Back then
 * asks first, and the system back gesture uses the same guard.
 */
@Composable
internal fun SettingsScreen(
    state: ChromekitThemeState,
    onBack: () -> Unit,
    dirty: Boolean = false,
) {
    val t = CybrTheme.tokens
    val back = rememberHudBackGuard(dirty = dirty, onBack = onBack)
    Column(Modifier.fillMaxSize()) {
        HudHeader(
            modifier = Modifier.testTag("header"),
            title = { AppTitle() },
            status = {},
        )
        ChromekitSettingsContent(state = state, modifier = Modifier.weight(1f).testTag("settings"))
        HudDock(end = HudDockEnd.Back(back), windowInsets = WindowInsets(0.dp))
    }
}

@Composable
private fun Calculator(vm: CalcViewModel, onSettings: () -> Unit) {
    val t = CybrTheme.tokens
    val state = vm.state
    val shown = state.readout()
    val locked = state.mode == Mode.ERROR
    val pending = state.pendingOperator()
    val clearLabel = if (state.clearsAll()) "AC" else "C"
    val gutter = t.spacing.gutter
    val historyList = rememberLazyListState()
    Column(Modifier.fillMaxSize()) {
        HudHeader(
            modifier = Modifier.testTag("header"),
            title = { AppTitle() },
            status = {
                Text(state.statusLabel(), style = t.type.header, color = t.colors.cyan, maxLines = 1, softWrap = false)
            },
        )
        Column(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = gutter, vertical = t.spacing.s)) {
                Text(
                    shown.expression.ifEmpty { " " },
                    style = t.type.data,
                    color = t.colors.textMuted,
                    modifier = Modifier.fillMaxWidth().heightIn(min = t.spacing.xl),
                )
                val resultPress = rememberHudPress()
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.dp)
                        .hudPress(resultPress, enabled = !shown.error, onClick = vm::takeResult),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        shown.result,
                        style = if (shown.result.length > 16) t.type.body else t.type.display,
                        color = if (shown.error) t.colors.error else t.colors.text,
                    )
                }
            }
            if (state.history.isNotEmpty()) {
                Text(
                    "HISTORY",
                    style = t.type.section,
                    color = t.colors.textMuted,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = gutter, vertical = t.spacing.s),
                )
                val rows = state.history.mapIndexed { index, entry -> index to entry }
                HudList(
                    rows,
                    Modifier.weight(1f).fillMaxWidth().testTag("history"),
                    key = { it.first },
                    state = historyList,
                    scrollbar = true,
                ) { (index, entry) ->
                    HistoryRow(index, entry, onClick = { vm.recall(entry) })
                }
            }
        }
        Keypad(vm, locked, pending, clearLabel, Modifier.fillMaxWidth().padding(horizontal = gutter, vertical = t.spacing.s))
        // No page action, so Settings is the primary. The kit measures the word; More opens Wipe.
        HudMainDock(
            primary = hudSettingsAction(onSettings).copy(label = "Settings", shortLabel = "Set"),
            moreItems = listOf(
                HudMoreItem(
                    "Wipe",
                    onClick = vm::clearHistory,
                    enabled = state.history.isNotEmpty(),
                    contentDescription = "Clear history",
                ),
            ),
            windowInsets = WindowInsets(0.dp),
        )
    }
}

/**
 * Four equal columns, the same gap on every row. [fillCell] makes each face fill its weight,
 * so a short glyph is not a small wrapped button. `=` takes three shares of the last row.
 */
@Composable
private fun Keypad(
    vm: CalcViewModel,
    locked: Boolean,
    pending: Operator?,
    clearLabel: String,
    modifier: Modifier = Modifier,
) {
    val gap = Tokens.Layout.ACTION_GAP_DP.dp
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        KeyRow(gap) {
            Cell(clearLabel, "Clear", onClick = vm::clear)
            Cell("BS", "Backspace", onClick = vm::backspace)
            Cell("(", "Open parenthesis", enabled = !locked, onClick = vm::openParen)
            Cell(")", "Close parenthesis", enabled = !locked, onClick = vm::closeParen)
        }
        KeyRow(gap) {
            DigitKey("7", locked, vm)
            DigitKey("8", locked, vm)
            DigitKey("9", locked, vm)
            OpKey("÷", "Divide", Operator.DIV, pending, locked, vm)
        }
        KeyRow(gap) {
            DigitKey("4", locked, vm)
            DigitKey("5", locked, vm)
            DigitKey("6", locked, vm)
            OpKey("×", "Multiply", Operator.MUL, pending, locked, vm)
        }
        KeyRow(gap) {
            DigitKey("1", locked, vm)
            DigitKey("2", locked, vm)
            DigitKey("3", locked, vm)
            OpKey("−", "Subtract", Operator.SUB, pending, locked, vm)
        }
        KeyRow(gap) {
            Cell("±", "Change sign", enabled = !locked, onClick = vm::toggleSign)
            DigitKey("0", locked, vm)
            Cell(".", "Decimal point", enabled = !locked, onClick = vm::decimal)
            OpKey("+", "Add", Operator.ADD, pending, locked, vm)
        }
        KeyRow(gap) {
            Cell("%", "Percent", enabled = !locked, onClick = vm::percent)
            Cell("=", "Equals", weight = 3f, enabled = !locked, selected = !locked, onClick = vm::equals)
        }
    }
}

@Composable
private fun KeyRow(gap: Dp, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.dp),
        horizontalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

@Composable
private fun HistoryRow(index: Int, entry: HistoryEntry, onClick: () -> Unit) {
    HudListRow(
        title = entry.expression,
        subtitle = entry.result,
        modifier = Modifier.testTag("history-$index"),
        onClick = onClick,
    )
}

@Composable
private fun RowScope.Cell(
    label: String,
    description: String,
    weight: Float = 1f,
    enabled: Boolean = true,
    selected: Boolean = false,
    fill: Color = Color.Transparent,
    onClick: () -> Unit,
) {
    HudWindowButton(
        label,
        modifier = Modifier.weight(weight).fillMaxHeight(),
        enabled = enabled,
        selected = selected,
        fill = fill,
        contentDescription = description,
        fillCell = true,
        onClick = onClick,
    )
}

@Composable
private fun RowScope.DigitKey(label: String, locked: Boolean, vm: CalcViewModel) {
    Cell(
        label, label,
        enabled = !locked,
        fill = CybrTheme.tokens.colors.surface1,
        onClick = { vm.digit(label.toInt()) },
    )
}

@Composable
private fun RowScope.OpKey(
    label: String,
    description: String,
    op: Operator,
    pending: Operator?,
    locked: Boolean,
    vm: CalcViewModel,
) {
    Cell(
        label, description,
        enabled = !locked,
        selected = pending == op,
        onClick = { vm.operator(op) },
    )
}
