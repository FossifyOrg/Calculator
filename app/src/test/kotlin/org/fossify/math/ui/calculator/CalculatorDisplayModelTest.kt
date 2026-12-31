package org.fossify.math.ui.calculator

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.fossify.math.domain.CalculatorAction
import org.fossify.math.domain.CalculatorNumberFormatter
import org.fossify.math.domain.CalculatorReducer

class CalculatorDisplayModelTest {
    private val reducer = CalculatorReducer()
    private val formatter = CalculatorNumberFormatter(Locale.US)

    @Test
    fun disabledLiveResultsStillPromoteTheFinalResult() {
        val typing = typed("5+5")
        assertNull(calculatorDisplayModel(typing, formatter, showLiveResult = false).supportingResult)
        assertEquals("10", calculatorDisplayModel(typing, formatter, showLiveResult = true).supportingResult)
        val evaluated = reducer.reduce(
            typing,
            CalculatorAction.Equals,
        ).state

        val display = calculatorDisplayModel(evaluated, formatter, showLiveResult = false)

        assertEquals("10", display.primaryText)
        assertNull(display.supportingResult)
    }

    @Test
    fun previewMatchesEqualsForExactAndRoundedResults() {
        val cases = listOf(
            "1234+5678" to "6,912",
            "10^20" to "100,000,000,000,000,000,000",
            "2^53−1" to "9,007,199,254,740,991",
            "1−10^−16" to "0.9999999999999999",
            "1÷8" to "0.125",
            "2−5000" to "-4,998",
            "2÷3" to "0.666666666666667",
        )
        for ((expression, expected) in cases) {
            val typing = typed(expression)
            val evaluated = reducer.reduce(typing, CalculatorAction.Equals)
            assertEquals(expression, expected, calculatorDisplayModel(typing, formatter, true).supportingResult)
            assertEquals(expression, expected, calculatorDisplayModel(evaluated.state, formatter, true).primaryText)
            assertEquals(expression, expected, formatter.displayExpression(evaluated.historyEntry!!.resultText))
        }
    }

    @Test
    fun expressionIsGroupedAndLocalizedLikeThePreview() {
        val german = CalculatorNumberFormatter(Locale.GERMANY)
        val display = calculatorDisplayModel(typed("1234.5×2"), german, showLiveResult = true)

        assertEquals("1.234,5×2", display.primaryText)
        assertEquals("2.469", display.supportingResult)
    }

    private fun typed(expression: String) = reducer.refreshPreview(reducer.initialStateWithoutPreview(expression))
}
