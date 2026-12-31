package org.fossify.math.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.util.Locale

class CalculatorNumberFormatter(locale: Locale = Locale.getDefault()) {
    private val symbols = DecimalFormatSymbols.getInstance(locale)
    private val secondaryGrouping = if (locale.country == "IN") 2 else 3

    internal fun groupBefore(remaining: Int): Boolean =
        remaining >= 3 && (remaining - 3) % secondaryGrouping == 0

    val decimalSeparator: Char get() = symbols.decimalSeparator
    val groupingSeparator: Char get() = symbols.groupingSeparator

    fun localizeExpression(expression: String): String {
        return expression.replace('.', decimalSeparator)
    }
}

internal fun String.isPlainCalculatorNumber(): Boolean {
    return replace('−', '-').toBigDecimalOrNull() != null
}

private val displayContext = MathContext(15, RoundingMode.HALF_EVEN)

internal fun BigDecimal.displayNumber(minDigits: Int = 0): String {
    val context = if (minDigits > displayContext.precision) {
        MathContext(minDigits, displayContext.roundingMode)
    } else displayContext
    return round(context).toCanonicalNumber()
}

internal val EvaluationResult.Success.displayText: String
    get() = if (continuationExpression == null) decimalText else value.displayNumber()
