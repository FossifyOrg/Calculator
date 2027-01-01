package org.fossify.math.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CalculatorNumberFormatterTest {
    @Test
    fun localizesDecimalAndFunctionArgumentSeparators() {
        val formatter = CalculatorNumberFormatter(',', '.')
        assertEquals("12,5+3", formatter.localizeExpression("12.5+3"))
        assertEquals("root(81,5;2)", formatter.localizeExpression("root(81.5;2)"))

        assertEquals("root(81.5;2)", dotDecimalFormat.localizeExpression("root(81.5;2)"))
    }

    @Test
    fun resultsUseTheSameDigitsAsTheKeypad() {
        val formatter = CalculatorNumberFormatter('٫', '٬')
        assertEquals("-12٫5", formatter.localizeExpression("-12.5"))
        assertEquals("1E-20", formatter.localizeExpression("1E-20"))
    }
}
