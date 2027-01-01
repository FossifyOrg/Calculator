package org.fossify.math.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.fossify.math.domain.AngleUnit
import org.fossify.math.domain.CalculatorNumberFormatter
import org.fossify.math.domain.canonicalizeExternalExpression

@Entity(tableName = "history", indices = [(Index(value = ["id"], unique = true))])
data class History(
    @PrimaryKey(autoGenerate = true) val id: Long?,
    @ColumnInfo(name = "formula") val formula: String,
    @ColumnInfo(name = "result") val result: String,
    @ColumnInfo(name = "timestamp") val timestamp: Long,
    @ColumnInfo(name = "angle_unit", defaultValue = "NULL")
    val angleUnit: AngleUnit? = null,
)

fun History.expressionForReuse(): String? = if (angleUnit == null) formula.legacyCanonicalOrNull() else formula

fun History.resultForReuse(): String? = if (angleUnit == null) result.legacyCanonicalOrNull() else result

private val trigFunction = Regex("""(sin|cos|tan)(⁻¹)?\s*\(""", RegexOption.IGNORE_CASE)

val History.trigAngleUnit: AngleUnit?
    get() = angleUnit?.takeIf { trigFunction.containsMatchIn(formula) }

private fun String.legacyCanonicalOrNull(): String? {
    if ('٫' in this || '٬' in this) return canonicalizeExternalExpression(this, CalculatorNumberFormatter('٫', '٬'))
    val text = replace('’', ' ').replace('\'', ' ')
    val dotDecimal = canonicalizeExternalExpression(text)
    val commaDecimal = canonicalizeExternalExpression(text, CalculatorNumberFormatter(',', '.'))
    return dotDecimal.takeIf { it == commaDecimal }
}
