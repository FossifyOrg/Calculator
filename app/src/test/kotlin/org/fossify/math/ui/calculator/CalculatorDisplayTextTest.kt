package org.fossify.math.ui.calculator

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Test
import org.fossify.math.domain.CalculatorNumberFormatter

class CalculatorDisplayTextTest {
    private val us = CalculatorNumberFormatter('.', ',')
    private val germany = CalculatorNumberFormatter(',', '.')

    @Test
    fun secondaryGroupingMatchesBetweenEditorAndResult() {
        val formatter = CalculatorNumberFormatter('.', ',', secondaryGrouping = 2)
        assertEquals("1,23,45,678.9", formatter.displayExpression("12345678.9"))
        assertEquals("১,২৩,৪৫,৬৭৮.৯", formatter.displayExpression("১২৩৪৫৬৭৮.৯"))
        assertEquals("−1,23,45,678.9+1,000", formatter.displayExpression("−12345678.9+1000"))
        val editor = formatter.expressionVisualTransformation().filter(AnnotatedString("12345678.9"))
        assertEquals("1,23,45,678.9", editor.text.text)
    }

    @Test
    fun groupsIntegerDigitsOnly() {
        assertEquals("1,234,567.891+12,345", us.displayExpression("1234567.891+12345"))
        assertEquals("0.123456×−1,000", us.displayExpression("0.123456×−1000"))
        assertEquals("999+1,000", us.displayExpression("999+1000"))
    }

    @Test
    fun exponentDigitsAreNotGrouped() {
        assertEquals("1.5E+1234", us.displayExpression("1.5E+1234"))
        assertEquals("2E1234", us.displayExpression("2E1234"))
        assertEquals("1,000E-1234", us.displayExpression("1000E-1234"))
    }

    @Test
    fun localizesDecimalArgumentAndGroupingSeparators() {
        assertEquals("root(1.234,5;3)", germany.displayExpression("root(1234.5;3)"))
        assertEquals("root(1,234.5;3)", us.displayExpression("root(1234.5;3)"))
        val editor = germany.expressionVisualTransformation().filter(AnnotatedString("1234,5678"))
        assertEquals("1.234,5678", editor.text.text)
    }

    @Test
    fun editorOffsetsMapAroundInsertedSeparators() {
        val transformed = us.expressionVisualTransformation().filter(AnnotatedString("12345+6"))
        val mapping = transformed.offsetMapping

        assertEquals("12,345+6", transformed.text.text)
        assertEquals(3, mapping.originalToTransformed(2))
        assertEquals(2, mapping.transformedToOriginal(2))
        assertEquals(2, mapping.transformedToOriginal(3))
        assertEquals(8, mapping.originalToTransformed(7))
        for (offset in 0..7) {
            assertEquals(offset, mapping.transformedToOriginal(mapping.originalToTransformed(offset)))
        }
    }
}
