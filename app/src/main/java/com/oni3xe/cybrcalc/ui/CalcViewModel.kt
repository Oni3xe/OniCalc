package com.oni3xe.cybrcalc.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.oni3xe.cybrcalc.engine.CalcState
import com.oni3xe.cybrcalc.engine.HistoryEntry
import com.oni3xe.cybrcalc.engine.Operator
import com.oni3xe.cybrcalc.engine.backspace
import com.oni3xe.cybrcalc.engine.clearEntry
import com.oni3xe.cybrcalc.engine.clearHistory
import com.oni3xe.cybrcalc.engine.closeParen
import com.oni3xe.cybrcalc.engine.decimal
import com.oni3xe.cybrcalc.engine.digit
import com.oni3xe.cybrcalc.engine.equals
import com.oni3xe.cybrcalc.engine.openParen
import com.oni3xe.cybrcalc.engine.operator
import com.oni3xe.cybrcalc.engine.percent
import com.oni3xe.cybrcalc.engine.recall
import com.oni3xe.cybrcalc.engine.takeResult
import com.oni3xe.cybrcalc.engine.toggleSign

/** In-memory calculator. History is not written to disk. */
class CalcViewModel : ViewModel() {
    var state by mutableStateOf(CalcState())
        private set

    fun digit(d: Int) {
        state = state.digit(d)
    }

    fun decimal() {
        state = state.decimal()
    }

    fun operator(op: Operator) {
        state = state.operator(op)
    }

    fun percent() {
        state = state.percent()
    }

    fun openParen() {
        state = state.openParen()
    }

    fun closeParen() {
        state = state.closeParen()
    }

    fun toggleSign() {
        state = state.toggleSign()
    }

    fun backspace() {
        state = state.backspace()
    }

    fun clear() {
        state = state.clearEntry()
    }

    fun clearHistory() {
        state = state.clearHistory()
    }

    fun equals() {
        state = state.equals()
    }

    fun recall(entry: HistoryEntry) {
        state = state.recall(entry)
    }

    fun takeResult() {
        state = state.takeResult()
    }
}
