package org.fossify.math.ui.calculator

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import org.fossify.math.domain.CalculatorNumberFormatter

internal fun CalculatorNumberFormatter.displayExpression(expression: String): String {
    return groupedText(expression)
}

internal fun String.forClipboard(groupingSeparator: Char): String =
    replace(groupingSeparator.toString(), "").replace('−', '-')

internal fun CalculatorNumberFormatter.expressionVisualTransformation() = VisualTransformation { text ->
    val offsets = IntArray(text.length + 1)
    val grouped = groupedText(text.text.replace(decimalSeparator, '.'), offsets)
    val mapping = object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = offsets[offset]

        override fun transformedToOriginal(offset: Int): Int {
            val index = offsets.binarySearch(offset)
            return if (index >= 0) index else -index - 1
        }
    }
    TransformedText(AnnotatedString(grouped), mapping)
}

private fun CalculatorNumberFormatter.groupedText(expression: String, offsets: IntArray? = null): String {
    val separatorBefore = groupSeparatorPositions(expression)
    return buildString {
        expression.forEachIndexed { index, character ->
            if (separatorBefore[index]) append(groupingSeparator)
            offsets?.set(index, length)
            append(
                when (character) {
                    '.' -> decimalSeparator
                    '-' -> '−'
                    '\n', '\r', '\t' -> ' '
                    else -> character
                }
            )
        }
        offsets?.set(expression.length, length)
    }
}

private fun CalculatorNumberFormatter.groupSeparatorPositions(expression: String): BooleanArray {
    val separatorBefore = BooleanArray(expression.length)
    var index = 0
    while (index < expression.length) {
        if (!expression[index].isNumberCharacter()) {
            index++
            continue
        }
        val start = index
        while (index < expression.length && expression[index].isNumberCharacter()) index++
        if (expression.continuesExponentOrName(start)) continue
        var integerEnd = start
        while (integerEnd < index && expression[integerEnd] != '.') integerEnd++
        for (position in start + 1 until integerEnd) {
            if (groupBefore(integerEnd - position)) separatorBefore[position] = true
        }
    }
    return separatorBefore
}

private fun String.continuesExponentOrName(numberStart: Int): Boolean {
    val previous = getOrNull(numberStart - 1) ?: return false
    if (previous in 'a'..'z' || previous in 'A'..'Z') return true
    if (previous != '+' && previous != '-' && previous != '−') return false
    val marker = getOrNull(numberStart - 2)
    return (marker == 'e' || marker == 'E') && getOrNull(numberStart - 3)?.isNumberCharacter() == true
}

private fun Char.isNumberCharacter() = isDigit() || this == '.'
