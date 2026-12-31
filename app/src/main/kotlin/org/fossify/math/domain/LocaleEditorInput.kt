package org.fossify.math.domain

internal fun canonicalizeLocalizedNumberSeparators(
    value: String,
    decimalSeparator: Char,
    groupingSeparator: Char,
): String = buildString(value.length) {
    val text = value.replace(bidiControls, "").withRootSeparators()
    var index = 0
    while (index < text.length) {
        if (!text.isNumberStart(index, decimalSeparator, groupingSeparator)) {
            append(text[index])
            index++
            continue
        }

        val start = index
        index = text.numberEnd(start, decimalSeparator, groupingSeparator)
        val token = text.substring(start, index)
        val mixed = if (' ' in token) mixedFraction.matchAt(text, start) else null
        if (mixed != null && mixed.isProperFraction()) {
            val (whole, numerator, denominator) = mixed.destructured
            append("($whole+$numerator/$denominator)")
            index = mixed.range.last + 1
        } else if ('.' in token && (',' in token || groupingSeparator.isGroupingSpace())) {
            append(token.canonicalizeNumberToken('.', ','))
        } else {
            append(token.canonicalizeNumberToken(decimalSeparator, groupingSeparator))
        }
    }
}

private fun MatchResult.isProperFraction(): Boolean {
    val (_, numerator, denominator) = destructured
    return numerator.toBigInteger() < denominator.toBigInteger()
}

private fun String.isNumberStart(
    index: Int,
    decimalSeparator: Char,
    groupingSeparator: Char,
): Boolean {
    val character = this[index]
    return character.isDigit() ||
            (character == decimalSeparator || character == groupingSeparator && !character.isGroupingSpace()) &&
            getOrNull(index + 1)?.isDigit() == true
}

private fun String.numberEnd(
    start: Int,
    decimalSeparator: Char,
    groupingSeparator: Char,
): Int {
    var end = start
    while (end < length) {
        val character = this[end]
        when {
            character.isGroupingSpace() && getOrNull(end + 1)?.isDigit() != true -> return end
            character.isGroupingSpace() -> end++
            character.isDigit() || character in ".," ||
                    character == decimalSeparator || character == groupingSeparator -> end++

            else -> return end
        }
    }
    return end
}

private fun String.canonicalizeNumberToken(decimalSeparator: Char, groupingSeparator: Char): String {
    if (all(Char::isDigit)) return this
    val foreign = usesForeignDecimal(decimalSeparator, groupingSeparator)
    val decimal = if (foreign) groupingSeparator else decimalSeparator
    val grouping = if (foreign) decimalSeparator else groupingSeparator
    val groups = substringBefore(decimal).split(grouping, ' ', '\u00A0', '\u202F')
    if (groups.size > 1 && !groups.isGroupedInteger()) return this
    val integer = groups.joinToString("")
    return if (decimal in this) integer + "." + substringAfter(decimal) else integer
}

private fun String.usesForeignDecimal(decimalSeparator: Char, groupingSeparator: Char): Boolean {
    if (groupingSeparator !in this) return count { it == decimalSeparator } > 1
    if (groupingSeparator !in ".," || count { it == groupingSeparator } != 1) return false
    val separator = indexOf(groupingSeparator)
    val nativeDecimal = lastIndexOf(decimalSeparator)
    if (nativeDecimal >= 0) {
        return decimalSeparator in ".," && separator > nativeDecimal && separator != lastIndex
    }
    return separator !in 1..GROUPING_DIGITS || take(separator).all { it == '0' } ||
            lastIndex - separator != GROUPING_DIGITS
}

private fun List<String>.isGroupedInteger(): Boolean {
    val width = if (size > 2) this[1].length else GROUPING_DIGITS
    return width in 2..GROUPING_DIGITS && first().length in 1..width && last().length == GROUPING_DIGITS &&
            (1 until lastIndex).all { this[it].length == width }
}

private fun Char.isGroupingSpace(): Boolean {
    return this == ' ' || this == '\u00A0' || this == '\u202F'
}

internal fun String.withRootSeparators(): String {
    if (',' !in this || !contains("root", ignoreCase = true)) return this
    val text = StringBuilder(this)
    val commaByDepth = mutableMapOf<Int, Int?>()
    var depth = 0
    for (token in argumentTokens.findAll(this)) {
        when (token.value.last()) {
            '(' -> {
                depth++
                if (token.value != "(") commaByDepth[depth] = null
            }

            ')' -> {
                commaByDepth.remove(depth)?.let { text[it] = ';' }
                depth--
            }

            ';' -> commaByDepth.remove(depth)
            ',' -> if (depth in commaByDepth) commaByDepth[depth] = token.range.first
        }
    }
    commaByDepth[depth]?.let { text[it] = ';' }
    return text.toString()
}

private val mixedFraction = Regex("""(\d+) +([1-9]\d*)/(\d+)(?![\d.,eE])""")
private val argumentTokens = Regex("""root\s*\(|[(),;]""", RegexOption.IGNORE_CASE)
private val bidiControls = Regex("[\u061C\u200E\u200F\u202A-\u202E\u2066-\u2069]")
private const val GROUPING_DIGITS = 3
