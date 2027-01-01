package org.fossify.math.domain

import android.icu.text.DecimalFormat
import android.icu.text.DecimalFormatSymbols
import android.icu.text.NumberFormat
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale

internal const val DEFAULT_GROUPING_SIZE = 3

class CalculatorNumberFormatter internal constructor(
    val decimalSeparator: Char,
    val groupingSeparator: Char,
    internal val primaryGrouping: Int = DEFAULT_GROUPING_SIZE,
    secondaryGrouping: Int = 0,
) {
    private val secondaryGrouping = if (secondaryGrouping > 0) secondaryGrouping else primaryGrouping

    internal fun groupBefore(remaining: Int): Boolean =
        primaryGrouping in 1..remaining && (remaining - primaryGrouping) % secondaryGrouping == 0

    fun localizeExpression(expression: String): String {
        return expression.replace('.', decimalSeparator)
    }

    companion object {
        fun forLocale(locale: Locale): CalculatorNumberFormatter {
            val format = NumberFormat.getNumberInstance(locale) as? DecimalFormat
            val symbols = format?.decimalFormatSymbols ?: DecimalFormatSymbols.getInstance(locale)
            return CalculatorNumberFormatter(
                symbols.decimalSeparator,
                symbols.groupingSeparator,
                if (format?.isGroupingUsed == true) format.groupingSize else 0,
                format?.secondaryGroupingSize ?: 0,
            )
        }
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
