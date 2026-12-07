package com.oni3xe.cybrcalc

import com.oni3xe.cybrcalc.engine.CalcState
import com.oni3xe.cybrcalc.engine.Evaluator
import com.oni3xe.cybrcalc.engine.Item
import com.oni3xe.cybrcalc.engine.MAX_HISTORY
import com.oni3xe.cybrcalc.engine.MAX_LITERAL
import com.oni3xe.cybrcalc.engine.Mode
import com.oni3xe.cybrcalc.engine.NumItem
import com.oni3xe.cybrcalc.engine.Operator
import com.oni3xe.cybrcalc.engine.backspace
import com.oni3xe.cybrcalc.engine.clear
import com.oni3xe.cybrcalc.engine.clearHistory
import com.oni3xe.cybrcalc.engine.decimal
import com.oni3xe.cybrcalc.engine.digit
import com.oni3xe.cybrcalc.engine.equals
import com.oni3xe.cybrcalc.engine.operator
import com.oni3xe.cybrcalc.engine.closeParen
import com.oni3xe.cybrcalc.engine.openParen
import com.oni3xe.cybrcalc.engine.percent
import com.oni3xe.cybrcalc.engine.readout
import com.oni3xe.cybrcalc.engine.recall
import com.oni3xe.cybrcalc.engine.takeResult
import com.oni3xe.cybrcalc.engine.toggleSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CalcEngineTest {
    @Test fun startsBlankWithZero() {
        val shown = CalcState().readout()
        assertEquals("", shown.expression)
        assertEquals("0", shown.result)
        assertFalse(shown.error)
    }

    @Test fun pointOnePlusPointTwoIsExact() {
        val s = CalcState().type("0.1+0.2")
        assertEquals("0.1 + 0.2", s.readout().expression)
        assertEquals("0.3", s.readout().result)
        assertEquals("0.3", s.type("=").readout().result)
        assertNotEquals(BigDecimal.valueOf(0.1 + 0.2).toPlainString(), s.readout().result)
    }

    @Test fun additionAndSubtractionAreLeftAssociative() {
        assertEquals("14", CalcState().type("2+3*4").readout().result)
        assertEquals("26", CalcState().type("2*3+4*5").readout().result)
        assertEquals("5", CalcState().type("10-3-2").readout().result)
        assertEquals("3", CalcState().type("8-3-2").readout().result)
        assertEquals("8", CalcState().type("8/2*2").readout().result)
        assertEquals("2", CalcState().type("8/2/2").readout().result)
        assertEquals("2.5", CalcState().type("10/4").readout().result)
        assertEquals("5", CalcState().type("10/2").readout().result)
    }

    @Test fun percentOfLeftOperandForAddAndSubtract() {
        assertEquals("55", CalcState().type("50+10%").readout().result)
        assertEquals("45", CalcState().type("50-10%").readout().result)
        assertEquals("0", CalcState().type("100-100%").readout().result)
        assertEquals("200", CalcState().type("200+0%").readout().result)
        assertEquals("66", CalcState().type("50+10%+20%").readout().result)
        assertEquals("40.5", CalcState().type("50-10%-10%").readout().result)
        assertEquals("6.6", CalcState().type("2*3+10%").readout().result)
        assertEquals("60", CalcState().type("50+10%+5").readout().result)
    }

    @Test fun percentAloneAndOnMultiplyDivide() {
        assertEquals("0.1", CalcState().type("10%").readout().result)
        assertEquals("0.001", CalcState().type("10%%").readout().result)
        assertEquals("20", CalcState().type("200*10%").readout().result)
        assertEquals("2000", CalcState().type("200/10%").readout().result)
        assertEquals("105", CalcState().type("100+50*10%").readout().result)
        assertEquals("50.2", CalcState().type("50+10%*2").readout().result)
        assertEquals("50.05", CalcState().type("50+10%%").readout().result)
        assertEquals("5", CalcState().type("10%*50").readout().result)
    }

    @Test fun negativePercentUsesSignedLeftSide() {
        assertEquals("-0.1", CalcState().type("s10%").readout().result)
        assertEquals("-55", CalcState().type("s50+10%").readout().result)
        assertEquals("45", CalcState().type("50+10s%").readout().result)
        assertEquals("40", CalcState().type("50+s10").readout().result)
    }

    @Test fun signToggleFlipsTheEntry() {
        assertEquals("-0", CalcState().toggleSign().readout().result)
        val neg = CalcState().type("5").toggleSign()
        assertEquals("-5", neg.readout().result)
        assertEquals("5", neg.toggleSign().readout().result)
        assertEquals("-12", CalcState().type("12").toggleSign().readout().result)
    }

    @Test fun decimalPointIsSingleAndLeading() {
        assertEquals("0.", CalcState().decimal().readout().result)
        assertEquals("1.23", CalcState().type("1.2.3").readout().result)
        assertEquals("0.5", CalcState().type("+.5").readout().result)
        assertEquals("0.1", CalcState().type("0.10=").readout().result)
    }

    @Test fun operatorsReplaceAndEqualsDropsATrailingOne() {
        assertEquals("1 −", CalcState().type("1+-").readout().expression)
        assertEquals("1 ×", CalcState().type("1+*").readout().expression)
        val eq = CalcState().type("5+=")
        assertEquals("5 =", eq.readout().expression)
        assertEquals("5", eq.readout().result)
    }

    @Test fun equalsContinuesFromTheResult() {
        val s = CalcState().type("2+3=*4=")
        assertEquals("5 × 4 =", s.readout().expression)
        assertEquals("20", s.readout().result)
        assertEquals("20", s.equals().readout().result)
    }

    @Test fun divisionByZeroIsAnErrorAndDoesNotThrow() {
        val live = CalcState().type("1/0")
        assertTrue(live.readout().error)
        assertEquals("!! DIV/0", live.readout().result)
        assertEquals("0.2", live.type("5").readout().result)
        val locked = CalcState().type("5/0%=")
        assertEquals("!! DIV/0", locked.readout().result)
        assertEquals(Mode.ERROR, locked.mode)
        assertEquals("!! DIV/0", locked.digit(9).readout().result)
        assertEquals("0", locked.clear().readout().result)
        assertEquals("0", locked.backspace().readout().result)
        assertEquals("0", CalcState().type("0/1").readout().result)
    }

    @Test fun backspaceRemovesDigitsOperatorsAndPercents() {
        assertEquals("1", CalcState().type("12b").readout().result)
        assertEquals("0", CalcState().type("12bb").readout().result)
        assertEquals("1 +", CalcState().type("1+2b").readout().expression)
        assertEquals("1", CalcState().type("1+2bb").readout().result)
        assertEquals("12", CalcState().type("12+b").readout().result)
        assertEquals("", CalcState().type("10%b").readout().expression)
        assertEquals("10", CalcState().type("10%b").readout().result)
        assertEquals("10%", CalcState().type("10%%b").readout().expression)
        assertEquals("1", CalcState().type("12+3=b").readout().result)
    }

    @Test fun closedPercentIgnoresAnotherDigit() {
        val s = CalcState().type("10%5")
        assertEquals("10%", s.readout().expression)
        assertEquals("0.1", s.readout().result)
    }

    @Test fun longLiteralIsCappedAndLongMathStaysExact() {
        val digits = "9".repeat(MAX_LITERAL + 4)
        val typed = CalcState().type(digits)
        assertEquals(MAX_LITERAL, typed.readout().result.length)
        val a = "9".repeat(40)
        val got = Evaluator.eval(
            listOf(
                Item.Num(NumItem(a)),
                Item.Op(Operator.ADD),
                Item.Num(NumItem("1")),
            ),
        )
        assertEquals(0, got.compareTo(BigDecimal(a).add(BigDecimal.ONE)))
        val sum = Evaluator.eval(
            listOf(
                Item.Num(NumItem("0.1")),
                Item.Op(Operator.ADD),
                Item.Num(NumItem("0.2")),
            ),
        )
        assertEquals(0, sum.compareTo(BigDecimal("0.3")))
    }

    @Test fun oneThirdUsesDecimalRoundingNotBinary() {
        val third = Evaluator.eval(
            listOf(Item.Num(NumItem("1")), Item.Op(Operator.DIV), Item.Num(NumItem("3"))),
        )
        assertTrue(third.toPlainString().startsWith("0.3333333333333333333333333333333333"))
        assertEquals(0, third.compareTo(BigDecimal.ONE.divide(BigDecimal(3), java.math.MathContext(34, java.math.RoundingMode.HALF_UP))))
    }

    @Test fun historyIsInMemoryNewestFirstAndClearable() {
        val once = CalcState().type("50+10%=")
        assertEquals(1, once.history.size)
        assertEquals("50 + 10%", once.history[0].expression)
        assertEquals("55", once.history[0].result)
        val twice = once.type("2+2=")
        assertEquals("2 + 2", twice.history[0].expression)
        assertEquals("4", twice.history[0].result)
        assertEquals("50 + 10%", twice.history[1].expression)
        val clearedEntry = twice.clear()
        assertEquals(2, clearedEntry.history.size)
        assertEquals("0", clearedEntry.readout().result)
        assertTrue(clearedEntry.clearHistory().history.isEmpty())
        var many = CalcState()
        repeat(MAX_HISTORY + 5) { many = many.type("1+1=") }
        assertEquals(MAX_HISTORY, many.history.size)
        assertEquals("2", many.history[0].result)
    }

    @Test fun plainEqualsDoesNotRecordHistory() {
        assertTrue(CalcState().type("5=").history.isEmpty())
    }

    @Test fun parenthesesAndImplicitMultiply() {
        assertEquals("14", CalcState().type("2*(3+4)").readout().result)
        assertEquals("20", CalcState().type("(2+3)*4").readout().result)
        assertEquals("14", CalcState().type("2(3+4)").readout().result)
        assertEquals("20", CalcState().type("(2+3)4").readout().result)
        assertEquals("46", CalcState().type("2*(3+4*5)").readout().result)
        assertEquals("5", CalcState().type("(2+3").readout().result)
        assertEquals("(2 + 3) =", CalcState().type("(2+3=").readout().expression)
        assertEquals("5", CalcState().type("(2+3=").readout().result)
        assertEquals("!! ( )", CalcState().type("(=").readout().result)
        assertEquals(Mode.ERROR, CalcState().type("(=").mode)
    }

    @Test fun percentOnAGroupIsNotPercentOfTheLeft() {
        assertEquals("0.6", CalcState().type("(50+10)%").readout().result)
        assertEquals("50.1", CalcState().type("50+(10)%").readout().result)
        assertEquals("55", CalcState().type("50+10%").readout().result)
        assertEquals("0", CalcState().type("()").readout().result)
    }

    @Test fun recallAndTakeResultContinueFromThatValue() {
        val saved = CalcState().type("2+3=")
        val again = saved.recall(saved.history[0])
        assertEquals("2 + 3 =", again.readout().expression)
        assertEquals("5", again.readout().result)
        assertEquals("20", again.type("*4=").readout().result)
        val live = CalcState().type("8-3").takeResult()
        assertEquals("5", live.readout().result)
        assertEquals(Mode.AFTER_EQUALS, live.mode)
    }

    @Test fun backspaceWalksOutOfAGroup() {
        assertEquals("(12", CalcState().type("(12)b").readout().expression)
        assertEquals("(", CalcState().type("(12)bbb").readout().expression)
        assertEquals("", CalcState().type("(12)bbbb").readout().expression)
    }

    private fun CalcState.type(seq: String): CalcState {
        var s = this
        for (ch in seq) {
            s = when (ch) {
                in '0'..'9' -> s.digit(ch - '0')
                '.' -> s.decimal()
                '+' -> s.operator(Operator.ADD)
                '-' -> s.operator(Operator.SUB)
                '*' -> s.operator(Operator.MUL)
                '/' -> s.operator(Operator.DIV)
                '%' -> s.percent()
                '(' -> s.openParen()
                ')' -> s.closeParen()
                's' -> s.toggleSign()
                'b' -> s.backspace()
                'c' -> s.clear()
                '=' -> s.equals()
                else -> error("bad test key $ch")
            }
        }
        return s
    }
}
