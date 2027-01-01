package org.fossify.math.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test
import org.fossify.math.domain.CalculatorNumberFormatter
import org.fossify.math.domain.canonicalizeExternalExpression

class LocaleTextFieldTest {
    @Test
    fun canonicalizationRemapsSelectionAfterGroupingIsRemoved() {
        val paste = TextFieldValue("1.234,5", TextRange(7))
        val german = CalculatorNumberFormatter(',', '.')
        val result = paste.canonicalized(canonicalizeExternalExpression(paste.text, german), german.decimalSeparator)

        assertEquals("1234.5", result.text)
        assertEquals(TextRange(6), result.selection)
    }

    @Test
    fun canonicalizationPreservesAReversedSelection() {
        val result = TextFieldValue("1,25+2,34", TextRange(7, 2)).canonicalized("1.25+2.34", ',')

        assertEquals("1.25+2.34", result.text)
        assertEquals(TextRange(7, 2), result.selection)
    }
}
