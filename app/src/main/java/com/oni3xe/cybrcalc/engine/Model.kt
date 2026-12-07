package com.oni3xe.cybrcalc.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Binary operators. [glyph] is what the expression line shows. */
enum class Operator(val glyph: String) {
    ADD("+"),
    SUB("−"),
    MUL("×"),
    DIV("÷"),
}

/** A typed number. [percents] is how many postfix % marks follow it. */
data class NumItem(val literal: String, val percents: Int = 0)

sealed class Item {
    data class Num(val n: NumItem) : Item()
    data class Op(val op: Operator) : Item()
    data object LParen : Item()
    data class RParen(val percents: Int = 0) : Item()
}

data class HistoryEntry(val expression: String, val result: String)

enum class Mode { ENTERING, AFTER_OP, AFTER_OPEN, AFTER_PERCENT, AFTER_GROUP, AFTER_EQUALS, ERROR }

data class CalcState(
    val items: List<Item> = emptyList(),
    val buffer: String = "0",
    val mode: Mode = Mode.ENTERING,
    val equation: String? = null,
    val history: List<HistoryEntry> = emptyList(),
)

data class Readout(val expression: String, val result: String, val error: Boolean)

const val DIV_ZERO = "!! DIV/0"
const val PAREN_ERROR = "!! ( )"
const val MAX_LITERAL = 32
const val MAX_PERCENTS = 8
const val MAX_HISTORY = 20

class DivideByZero : ArithmeticException("division by zero")

class ExprError(message: String) : IllegalArgumentException(message)

private val MC = MathContext(34, RoundingMode.HALF_UP)
private val HUNDRED = BigDecimal(100)

/** Parse a typed literal. A trailing dot is ignored. Never uses binary floating point. */
fun literalValue(literal: String): BigDecimal {
    var t = literal.trim()
    if (t.endsWith('.')) t = t.dropLast(1)
    if (t.isEmpty() || t == "-" || t == "+") return BigDecimal.ZERO
    return BigDecimal(t)
}

/**
 * Exact when the quotient terminates. Otherwise 34 significant digits, half up.
 * Addition and multiplication stay exact, so 0.1 + 0.2 is 0.3.
 */
fun quot(a: BigDecimal, b: BigDecimal): BigDecimal {
    if (b.signum() == 0) throw DivideByZero()
    return try {
        a.divide(b)
    } catch (_: ArithmeticException) {
        a.divide(b, MC)
    }
}

fun formatDecimal(value: BigDecimal): String {
    val stripped = value.stripTrailingZeros()
    val plain = if (stripped.scale() < 0) stripped.setScale(0) else stripped
    if (plain.compareTo(BigDecimal.ZERO) == 0) return "0"
    return plain.toPlainString()
}

fun render(items: List<Item>): String = items.joinToString("") { item ->
    when (item) {
        is Item.Num -> item.n.literal + "%".repeat(item.n.percents)
        is Item.Op -> " ${item.op.glyph} "
        Item.LParen -> "("
        is Item.RParen -> ")" + "%".repeat(item.percents)
    }
}.trim()
