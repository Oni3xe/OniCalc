package com.oni3xe.cybrcalc.engine

/** Button transitions. History stays in memory on this state object only. */
fun CalcState.digit(d: Int): CalcState {
    if (d !in 0..9) return this
    if (mode == Mode.ERROR || mode == Mode.AFTER_PERCENT) return this
    if (mode == Mode.AFTER_GROUP) {
        return copy(
            items = items + Item.Op(Operator.MUL),
            buffer = appendDigit("0", d),
            mode = Mode.ENTERING,
            equation = null,
        )
    }
    if (mode == Mode.AFTER_EQUALS || mode == Mode.AFTER_OP || mode == Mode.AFTER_OPEN) {
        return copy(
            items = if (mode == Mode.AFTER_EQUALS) emptyList() else items,
            buffer = d.toString(),
            mode = Mode.ENTERING,
            equation = null,
        )
    }
    return copy(buffer = appendDigit(buffer, d))
}

fun CalcState.decimal(): CalcState {
    if (mode == Mode.ERROR || mode == Mode.AFTER_PERCENT) return this
    if (mode == Mode.AFTER_GROUP) {
        return copy(items = items + Item.Op(Operator.MUL), buffer = "0.", mode = Mode.ENTERING, equation = null)
    }
    if (mode == Mode.AFTER_EQUALS) {
        return copy(items = emptyList(), buffer = "0.", mode = Mode.ENTERING, equation = null)
    }
    if (mode == Mode.AFTER_OP || mode == Mode.AFTER_OPEN) {
        return copy(buffer = "0.", mode = Mode.ENTERING, equation = null)
    }
    if ('.' in buffer || buffer.length >= MAX_LITERAL) return this
    return copy(buffer = "$buffer.")
}

fun CalcState.operator(op: Operator): CalcState {
    if (mode == Mode.ERROR || mode == Mode.AFTER_OPEN) return this
    if (mode == Mode.AFTER_OP) {
        return copy(items = items.dropLast(1) + Item.Op(op), equation = null)
    }
    return copy(items = committed() + Item.Op(op), buffer = "0", mode = Mode.AFTER_OP, equation = null)
}

fun CalcState.percent(): CalcState {
    if (mode == Mode.ERROR) return this
    if (mode == Mode.AFTER_PERCENT) {
        val last = items.last() as Item.Num
        if (last.n.percents >= MAX_PERCENTS) return this
        val updated = last.copy(n = last.n.copy(percents = last.n.percents + 1))
        return copy(items = items.dropLast(1) + updated, equation = null)
    }
    if (mode == Mode.AFTER_GROUP) {
        val last = items.last() as Item.RParen
        if (last.percents >= MAX_PERCENTS) return this
        return copy(items = items.dropLast(1) + last.copy(percents = last.percents + 1), equation = null)
    }
    val literal = when (mode) {
        Mode.ENTERING -> buffer
        Mode.AFTER_EQUALS -> (items.last() as Item.Num).n.literal
        Mode.AFTER_OP, Mode.AFTER_OPEN -> "0"
        Mode.AFTER_PERCENT, Mode.AFTER_GROUP, Mode.ERROR -> buffer
    }
    val base = when (mode) {
        Mode.ENTERING, Mode.AFTER_OP, Mode.AFTER_OPEN -> items
        Mode.AFTER_EQUALS, Mode.AFTER_PERCENT, Mode.AFTER_GROUP, Mode.ERROR -> emptyList()
    }
    return copy(items = base + Item.Num(NumItem(literal, 1)), buffer = "0", mode = Mode.AFTER_PERCENT, equation = null)
}

fun CalcState.openParen(): CalcState {
    if (mode == Mode.ERROR) return this
    if (unclosed(items) >= MAX_PARENS) return this
    val multiply = when (mode) {
        Mode.AFTER_PERCENT, Mode.AFTER_GROUP, Mode.AFTER_EQUALS -> true
        Mode.ENTERING -> items.isNotEmpty() || (buffer != "0" && buffer != "-0")
        Mode.AFTER_OP, Mode.AFTER_OPEN, Mode.ERROR -> false
    }
    val base = when (mode) {
        Mode.ENTERING -> if (multiply) items + Item.Num(NumItem(buffer)) else items
        else -> items
    }
    val next = if (multiply) base + Item.Op(Operator.MUL) + Item.LParen else base + Item.LParen
    return copy(items = next, buffer = "0", mode = Mode.AFTER_OPEN, equation = null)
}

fun CalcState.closeParen(): CalcState {
    if (mode == Mode.ERROR || mode == Mode.AFTER_OP || mode == Mode.AFTER_OPEN) return this
    if (unclosed(items) <= 0) return this
    val committed = committed()
    val last = committed.lastOrNull()
    if (last is Item.Op || last is Item.LParen || last == null) return this
    return copy(items = committed + Item.RParen(), buffer = "0", mode = Mode.AFTER_GROUP, equation = null)
}

fun CalcState.toggleSign(): CalcState {
    if (mode == Mode.ERROR || mode == Mode.AFTER_GROUP) return this
    if (mode == Mode.AFTER_OP || mode == Mode.AFTER_OPEN) {
        return copy(buffer = "-0", mode = Mode.ENTERING, equation = null)
    }
    if (mode == Mode.AFTER_PERCENT) {
        val last = items.last() as Item.Num
        val flipped = last.copy(n = last.n.copy(literal = negateLiteral(last.n.literal)))
        return copy(items = items.dropLast(1) + flipped, equation = null)
    }
    if (mode == Mode.AFTER_EQUALS) {
        val lit = (items.last() as Item.Num).n.literal
        val flipped = negateLiteral(lit)
        return copy(items = listOf(Item.Num(NumItem(flipped))), buffer = flipped, equation = null)
    }
    return copy(buffer = negateLiteral(buffer))
}

fun CalcState.backspace(): CalcState {
    if (mode == Mode.ERROR) {
        return copy(items = emptyList(), buffer = "0", mode = Mode.ENTERING, equation = null)
    }
    if (mode == Mode.AFTER_EQUALS) {
        val lit = (items.lastOrNull() as? Item.Num)?.n?.literal ?: buffer
        return copy(items = emptyList(), buffer = dropChar(lit), mode = Mode.ENTERING, equation = null)
    }
    if (mode == Mode.ENTERING) {
        val single = buffer.matches(Regex("-?\\d")) || buffer == "0" || buffer == "-0"
        if (!single) return copy(buffer = dropChar(buffer))
        if (buffer != "0" && buffer != "-0") {
            return when (items.lastOrNull()) {
                is Item.Op -> copy(buffer = "0", mode = Mode.AFTER_OP)
                is Item.LParen -> copy(buffer = "0", mode = Mode.AFTER_OPEN)
                else -> copy(buffer = "0")
            }
        }
        return pop()
    }
    return pop()
}

fun CalcState.clear(): CalcState = CalcState(history = history)

/** Clears the number being typed when an expression is already under way. Otherwise [clear]. */
fun CalcState.clearEntry(): CalcState {
    if (mode == Mode.ENTERING && items.isNotEmpty() && buffer != "0" && buffer != "-0") {
        return copy(buffer = "0")
    }
    return clear()
}

fun CalcState.clearsAll(): Boolean =
    !(mode == Mode.ENTERING && items.isNotEmpty() && buffer != "0" && buffer != "-0")

fun CalcState.clearHistory(): CalcState = copy(history = emptyList())

fun CalcState.equals(): CalcState {
    if (mode == Mode.ERROR || mode == Mode.AFTER_EQUALS) return this
    val done = complete(committed()) ?: return parenError(committed())
    val expr = render(done)
    return try {
        val shown = formatDecimal(Evaluator.eval(done))
        val record = done.any { item ->
            when (item) {
                is Item.Op, Item.LParen -> true
                is Item.RParen -> item.percents > 0
                is Item.Num -> item.n.percents > 0
            }
        }
        val nextHistory = if (record) (listOf(HistoryEntry(expr, shown)) + history).take(MAX_HISTORY) else history
        copy(
            items = listOf(Item.Num(NumItem(shown))),
            buffer = shown,
            mode = Mode.AFTER_EQUALS,
            equation = "$expr =",
            history = nextHistory,
        )
    } catch (_: DivideByZero) {
        copy(mode = Mode.ERROR, equation = expr, buffer = "0")
    } catch (_: ExprError) {
        parenError(done)
    }
}

/** Use a stored result as the current value. The old sum stays on the expression line. */
fun CalcState.recall(entry: HistoryEntry): CalcState {
    if (mode == Mode.ERROR) return this
    return copy(
        items = listOf(Item.Num(NumItem(entry.result))),
        buffer = entry.result,
        mode = Mode.AFTER_EQUALS,
        equation = "${entry.expression} =",
    )
}

/** Commit the live preview, the same as `=` when the preview is a number. */
fun CalcState.takeResult(): CalcState {
    if (readout().error || mode == Mode.AFTER_EQUALS) return this
    return equals()
}

fun CalcState.readout(): Readout {
    if (mode == Mode.ERROR) {
        val paren = equation == PAREN_ERROR
        val expr = if (paren) render(items) else equation ?: render(items)
        return Readout(expr, if (paren) PAREN_ERROR else DIV_ZERO, error = true)
    }
    if (mode == Mode.AFTER_EQUALS) {
        val value = (items.last() as Item.Num).n.literal
        return Readout(equation ?: value, value, error = false)
    }
    val expr = render(committed())
    if (mode == Mode.ENTERING && items.isEmpty()) {
        return Readout("", buffer, error = false)
    }
    val values = complete(committed())
    if (values == null) return Readout(expr, "0", error = false)
    return try {
        Readout(expr, formatDecimal(Evaluator.eval(values)), error = false)
    } catch (_: DivideByZero) {
        Readout(expr, DIV_ZERO, error = true)
    } catch (_: ExprError) {
        Readout(expr, PAREN_ERROR, error = true)
    }
}

fun CalcState.pendingOperator(): Operator? =
    if (mode == Mode.AFTER_OP) (items.lastOrNull() as? Item.Op)?.op else null

fun CalcState.statusLabel(): String {
    val shown = readout()
    return when {
        shown.error -> "ERR"
        mode == Mode.AFTER_EQUALS -> "DONE"
        shown.expression.any { it == '+' || it == '−' || it == '×' || it == '÷' || it == '%' || it == '(' || it == ')' } -> "LIVE"
        else -> "READY"
    }
}

/** The items plus the number being typed, if any. */
private fun CalcState.committed(): List<Item> =
    if (mode == Mode.ENTERING) items + Item.Num(NumItem(buffer)) else items

private fun CalcState.parenError(raw: List<Item>): CalcState =
    copy(mode = Mode.ERROR, equation = PAREN_ERROR, items = raw, buffer = "0")

/** Drop a trailing operator or an empty open group, then close any open groups. */
internal fun complete(items: List<Item>): List<Item>? {
    val out = items.toMutableList()
    while (out.isNotEmpty() && (out.last() is Item.Op || out.last() is Item.LParen)) {
        out.removeAt(out.lastIndex)
    }
    if (out.isEmpty()) return null
    var open = 0
    for (item in out) {
        if (item is Item.LParen) open += 1
        if (item is Item.RParen) open -= 1
        if (open < 0) return null
    }
    repeat(open) { out += Item.RParen() }
    return out
}

private fun unclosed(items: List<Item>): Int =
    items.count { it is Item.LParen } - items.count { it is Item.RParen }

private fun CalcState.pop(): CalcState {
    if (items.isEmpty()) return copy(buffer = "0", mode = Mode.ENTERING, equation = null)
    val last = items.last()
    val rest = items.dropLast(1)
    return when (last) {
        is Item.Op -> after(rest)
        is Item.LParen -> {
            val landed = when (rest.lastOrNull()) {
                is Item.Op -> Mode.AFTER_OP
                is Item.LParen -> Mode.AFTER_OPEN
                else -> Mode.ENTERING
            }
            copy(items = rest, buffer = "0", mode = landed, equation = null)
        }
        is Item.RParen -> {
            if (last.percents > 0) {
                copy(items = rest + last.copy(percents = last.percents - 1), mode = Mode.AFTER_GROUP, equation = null)
            } else {
                after(rest)
            }
        }
        is Item.Num -> {
            if (last.n.percents > 1) {
                copy(items = rest + last.copy(n = last.n.copy(percents = last.n.percents - 1)), mode = Mode.AFTER_PERCENT, equation = null)
            } else {
                copy(items = rest, buffer = last.n.literal, mode = Mode.ENTERING, equation = null)
            }
        }
    }
}

private fun CalcState.after(rest: List<Item>): CalcState {
    val prev = rest.lastOrNull()
    return when {
        prev is Item.Num && prev.n.percents > 0 -> copy(items = rest, mode = Mode.AFTER_PERCENT, equation = null)
        prev is Item.Num -> copy(items = rest.dropLast(1), buffer = prev.n.literal, mode = Mode.ENTERING, equation = null)
        prev is Item.RParen -> copy(items = rest, mode = Mode.AFTER_GROUP, equation = null)
        prev is Item.Op -> copy(items = rest, mode = Mode.AFTER_OP, equation = null)
        else -> copy(items = rest, buffer = "0", mode = Mode.ENTERING, equation = null)
    }
}

private fun appendDigit(buffer: String, d: Int): String {
    val digit = d.toString()
    val next = when (buffer) {
        "0" -> digit
        "-0" -> "-$digit"
        else -> buffer + digit
    }
    return if (next.length > MAX_LITERAL) buffer else next
}

private fun dropChar(literal: String): String {
    val next = literal.dropLast(1)
    return if (next.isEmpty() || next == "-" || next == "-0") "0" else next
}

private fun negateLiteral(literal: String): String = when {
    literal.startsWith("-") -> literal.drop(1).ifEmpty { "0" }
    literal == "0" -> "-0"
    else -> "-$literal"
}

private const val MAX_PARENS = 16
