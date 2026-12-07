package com.oni3xe.cybrcalc.engine

import java.math.BigDecimal

/**
 * Exact-decimal evaluator.
 *
 * Precedence, all left-associative: parentheses, then postfix % on a number or a group,
 * then × and ÷, then + and −.
 *
 * Percent:
 * - A whole expression that is only `n%` (repeated marks allowed) is `n / 100^k`.
 *   `10%` is 0.1. `10%%` is 0.001.
 * - `a + b%` is `a + (a × b / 100)`. `a − b%` is `a − (a × b / 100)`.
 *   `50+10%` is 55. `50−10%` is 45. The left side is the value already reduced
 *   by precedence, so `2×3+10%` is 6.6 and `50+10%+20%` is 66.
 * - Repeated marks divide by 100 again: `50+10%%` is `50 + 50×10/10000` = 50.05.
 * - If the percent number is multiplied or divided, each % only divides that number by 100.
 *   `200×10%` is 20. `200÷10%` is 2000. `100+50×10%` is 105. `50+10%×2` is 50.2.
 * - A group is evaluated on its own. `%` after `)` divides that result by 100.
 *   `(50+10)%` is 0.6. `50+(10)%` is 50.1. A bare `b%` is the only form that means
 *   "percent of the value on the left of + or −".
 * - A trailing + − × or ÷ is not valid input here; the session drops it before calling.
 */
object Evaluator {
    fun eval(items: List<Item>): BigDecimal = Parser(items).parse()

    private class Parser(private val items: List<Item>) {
        private var i = 0

        fun parse(): BigDecimal {
            if (items.isEmpty()) throw ExprError("empty")
            val value = parseExpr()
            if (i != items.size) throw ExprError("tail")
            return value
        }

        private fun parseExpr(): BigDecimal {
            var left = parseTerm(null)
            while (true) {
                val op = (peek() as? Item.Op)?.op
                if (op != Operator.ADD && op != Operator.SUB) break
                i += 1
                val right = parseTerm(left)
                left = if (op == Operator.ADD) left.add(right) else left.subtract(right)
            }
            return left
        }

        private fun parseTerm(addBase: BigDecimal?): BigDecimal {
            var acc = parsePrimary(addBase)
            while (true) {
                val op = (peek() as? Item.Op)?.op
                if (op != Operator.MUL && op != Operator.DIV) break
                i += 1
                val right = parsePrimary(null)
                acc = if (op == Operator.MUL) acc.multiply(right) else quot(acc, right)
            }
            return acc
        }

        private fun parsePrimary(addBase: BigDecimal?): BigDecimal {
            when (val tok = peek() ?: throw ExprError("end")) {
                Item.LParen -> {
                    i += 1
                    if (peek() is Item.RParen) throw ExprError("empty")
                    val inner = parseExpr()
                    val close = peek() as? Item.RParen ?: throw ExprError("unclosed")
                    i += 1
                    return scaleByPercent(inner, close.percents)
                }
                is Item.Num -> {
                    val next = items.getOrNull(i + 1)
                    val mulNext = next is Item.Op && (next.op == Operator.MUL || next.op == Operator.DIV)
                    i += 1
                    if (tok.n.percents > 0 && addBase != null && !mulNext) return percentOf(addBase, tok.n)
                    return factor(tok.n)
                }
                else -> throw ExprError("token")
            }
        }

        private fun peek(): Item? = items.getOrNull(i)
    }

    private fun factor(n: NumItem): BigDecimal = scaleByPercent(literalValue(n.literal), n.percents)

    /** `base × literal / 100^k`. */
    private fun percentOf(base: BigDecimal, n: NumItem): BigDecimal =
        quot(base.multiply(literalValue(n.literal)), percentDenominator(n.percents))

    private fun scaleByPercent(value: BigDecimal, percents: Int): BigDecimal {
        if (percents == 0) return value
        return quot(value, percentDenominator(percents))
    }

    /** `100^percents`. */
    private fun percentDenominator(percents: Int): BigDecimal {
        var denom = BigDecimal.ONE
        repeat(percents) { denom = denom.multiply(BigDecimal(100)) }
        return denom
    }
}
