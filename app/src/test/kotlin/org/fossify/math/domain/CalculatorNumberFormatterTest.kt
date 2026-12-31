package org.fossify.math.domain

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculatorNumberFormatterTest {
    @Test
    fun localizesDecimalAndFunctionArgumentSeparators() {
        val formatter = CalculatorNumberFormatter(Locale.GERMANY)
        assertEquals("12,5+3", formatter.localizeExpression("12.5+3"))
        assertEquals("root(81,5;2)", formatter.localizeExpression("root(81.5;2)"))

        val english = CalculatorNumberFormatter(Locale.US)
        assertEquals("root(81.5;2)", english.localizeExpression("root(81.5;2)"))
    }

    @Test
    fun resultsUseTheSameDigitsAsTheKeypad() {
        listOf("ar-EG", "fa-IR", "bn-BD", "ne-NP", "sv-SE").forEach { tag ->
            val formatter = CalculatorNumberFormatter(Locale.forLanguageTag(tag))
            assertEquals(tag, "-12${formatter.decimalSeparator}5", formatter.localizeExpression("-12.5"))
            assertEquals(tag, "1E-20", formatter.localizeExpression("1E-20"))
        }
    }
}
