package org.fossify.math.domain

enum class CalculatorMode {
    BASIC,
    SCIENTIFIC,
}

data class TextSelection(
    val start: Int,
    val end: Int = start,
) {
    val min: Int get() = minOf(start, end)
    val max: Int get() = maxOf(start, end)
    val isCollapsed: Boolean get() = start == end

    fun clamp(length: Int) = TextSelection(
        start = start.coerceIn(0, length),
        end = end.coerceIn(0, length),
    )
}

data class CalculatorState(
    val expression: String = "",
    val selection: TextSelection = TextSelection(0),
    val preview: EvaluationResult.Success? = null,
    val error: EvaluationError? = null,
    val resultText: String? = null,
    val lastEquation: String? = null,
    val continuationExpression: String? = null,
    val continuationAngleUnit: AngleUnit? = null,
    val angleUnit: AngleUnit = AngleUnit.DEGREES,
    val mode: CalculatorMode = CalculatorMode.BASIC,
    val memory: StoredCalculation? = null,
) {
    val justEvaluated get() = lastEquation != null
}

internal fun CalculatorState.restoreResult(
    equation: String?,
    continuation: String?,
    continuationUnit: AngleUnit?,
): CalculatorState {
    if (equation == null) return this
    val result = expression.toBigDecimalOrNull() ?: return this
    val evaluatedResult = EvaluationResult.Success(result, expression, continuation)
    val text = evaluatedResult.displayText
    return copy(
        expression = text,
        selection = TextSelection(text.length),
        preview = evaluatedResult,
        resultText = expression,
        lastEquation = equation,
        continuationExpression = continuation,
        continuationAngleUnit = continuationUnit,
    )
}

sealed interface CalculatorAction {
    data class ReplaceExpression(
        val expression: String,
        val selection: TextSelection,
    ) : CalculatorAction

    data class InsertExpression(val expression: String) : CalculatorAction
    data class Digit(val value: Int) : CalculatorAction
    data object Decimal : CalculatorAction
    data class Operator(val value: String) : CalculatorAction
    data object Percent : CalculatorAction
    data object Factorial : CalculatorAction
    data object Square : CalculatorAction
    data object Cube : CalculatorAction
    data object Root : CalculatorAction
    data object Reciprocal : CalculatorAction
    data class Constant(val value: String) : CalculatorAction
    data class ApplyFunction(val function: CalculatorFunction) : CalculatorAction
    data object ToggleParentheses : CalculatorAction
    data object ToggleSign : CalculatorAction
    data object Backspace : CalculatorAction
    data object Clear : CalculatorAction
    data object Equals : CalculatorAction
    data object MemoryStore : CalculatorAction
    data object MemoryClear : CalculatorAction
    data object MemoryRecall : CalculatorAction
    data object MemoryAdd : CalculatorAction
    data object MemorySubtract : CalculatorAction
    data class SetAngleUnit(val value: AngleUnit) : CalculatorAction
    data class SetMode(val value: CalculatorMode) : CalculatorAction
    data class UseHistoryExpression(
        val expression: String,
        val angleUnit: AngleUnit? = null,
    ) : CalculatorAction

    data class InsertHistoryResult(
        val result: String,
        val expression: String = result,
        val angleUnit: AngleUnit? = null,
    ) : CalculatorAction
}

data class HistoryEntry(
    val expression: String,
    val resultText: String,
    val angleUnit: AngleUnit,
)

private enum class MemoryOperation {
    STORE,
    ADD,
    SUBTRACT,
}

data class CalculatorReduction(
    val state: CalculatorState,
    val historyEntry: HistoryEntry? = null,
)

class CalculatorReducer {
    fun initialStateWithoutPreview(
        expression: String = "",
        selection: TextSelection = TextSelection(expression.length),
        angleUnit: AngleUnit = AngleUnit.DEGREES,
        mode: CalculatorMode = CalculatorMode.BASIC,
        memory: StoredCalculation? = null,
    ): CalculatorState {
        if (expression.length > MAX_NUMERIC_INPUT_LENGTH) {
            return CalculatorState(
                angleUnit = angleUnit,
                mode = mode,
                memory = memory,
                error = EvaluationError.RESULT_TOO_LARGE,
            )
        }
        return CalculatorState(
            expression = expression,
            selection = selection.clamp(expression.length),
            angleUnit = angleUnit,
            mode = mode,
            memory = memory,
        )
    }

    fun reduce(state: CalculatorState, action: CalculatorAction): CalculatorReduction {
        val reduction = if (action == CalculatorAction.Equals) {
            evaluate(state)
        } else {
            CalculatorReduction(reduceWithoutPreview(state, action))
        }
        if (reduction.state.error != null) return reduction
        return reduction.copy(state = refreshPreview(reduction.state))
    }

    fun reduceWithoutPreview(state: CalculatorState, action: CalculatorAction): CalculatorState = when (action) {
        is CalculatorAction.ReplaceExpression -> edit(state, action.expression, action.selection)

        is CalculatorAction.InsertExpression -> insertExpression(state, action.expression)
        is CalculatorAction.Digit -> insertDigit(state, action.value)
        CalculatorAction.Decimal -> insertDecimal(state)
        is CalculatorAction.Operator -> insertOperator(state, action.value)
        CalculatorAction.Percent -> insertPostfix(state, "%")
        CalculatorAction.Factorial -> insertPostfix(state, "!")
        CalculatorAction.Square -> insertPostfix(state, "²")
        CalculatorAction.Cube -> insertPostfix(state, "³")
        CalculatorAction.Root -> insertRoot(state)
        CalculatorAction.Reciprocal -> applyToOperand(state, "(1÷(")
        is CalculatorAction.Constant -> insertValue(state, action.value)
        is CalculatorAction.ApplyFunction -> applyToOperand(state, "${action.function.prefix}(")
        CalculatorAction.ToggleParentheses -> toggleParentheses(state)
        CalculatorAction.ToggleSign -> toggleSign(state)
        CalculatorAction.Backspace -> backspace(state)
        CalculatorAction.Clear -> clear(state)
        CalculatorAction.Equals -> evaluate(state).state
        CalculatorAction.MemoryStore -> changeMemory(state, MemoryOperation.STORE)
        CalculatorAction.MemoryAdd -> changeMemory(state, MemoryOperation.ADD)
        CalculatorAction.MemorySubtract -> changeMemory(state, MemoryOperation.SUBTRACT)
        CalculatorAction.MemoryClear -> state.copy(memory = null)
        CalculatorAction.MemoryRecall -> state.memory?.let { insertCalculation(state, it) } ?: state
        is CalculatorAction.SetAngleUnit -> {
            val next = state.copy(angleUnit = action.value)
            if (state.justEvaluated) next else next.withoutEvaluation()
        }

        is CalculatorAction.SetMode -> state.copy(mode = action.value)
        is CalculatorAction.UseHistoryExpression -> edit(
            if (state.justEvaluated) clear(state) else state,
            canonicalizeTypedExpression(action.expression),
            TextSelection(action.expression.length),
            action.angleUnit ?: state.angleUnit,
        )

        is CalculatorAction.InsertHistoryResult -> {
            val unit = action.angleUnit ?: state.angleUnit
            val result = ExpressionEngine.evaluate(action.expression, unit) as? EvaluationResult.Success
            val value = result?.stored(unit) ?: StoredCalculation(action.result, unit, action.result)
            insertCalculation(state, value)
        }
    }

    private fun insertExpression(state: CalculatorState, text: String): CalculatorState {
        if (state.justEvaluated && text.equals("x", ignoreCase = true)) return insertOperator(state, "×")
        val inserted = replaceSelection(prepareForInput(state, beginsValue = true), text)
        if (text == "," && inserted.expression.withRootSeparators() == inserted.expression) return insertDecimal(state)
        val expression = canonicalizeTypedExpression(inserted.expression)
        if (expression == inserted.expression) return inserted
        val cursor = canonicalizeTypedExpression(inserted.expression.take(inserted.selection.min)).length
        return inserted.copy(expression = expression, selection = TextSelection(cursor.coerceAtMost(expression.length)))
    }

    private fun insertDigit(state: CalculatorState, digit: Int): CalculatorState {
        require(digit in 0..9)
        var prepared = prepareForInput(state, beginsValue = true)
        val selection = prepared.selection.clamp(prepared.expression.length)
        val currentNumber = prepared.expression.currentNumberRange(selection.min)
        if (selection.isCollapsed && currentNumber != null) {
            val number = prepared.expression.substring(currentNumber)
            if (number == "0" && selection.min > currentNumber.first) {
                return replaceSelection(
                    prepared.copy(selection = TextSelection(currentNumber.first, currentNumber.last + 1)),
                    digit.toString(),
                )
            }
        }
        val previous = prepared.expression.charBefore(selection.min)
        val startsExponent = previous == 'e' &&
                prepared.expression.getOrNull(selection.min - 2)?.let { it.isDigit() || it == '.' } == true
        if (selection.isCollapsed && previous.endsNonNumericValue() && !startsExponent) {
            prepared = replaceSelection(prepared, "×")
        }
        return replaceSelection(prepared, digit.toString())
    }

    private fun insertDecimal(state: CalculatorState): CalculatorState {
        var prepared = prepareForInput(state, beginsValue = true)
        val cursor = prepared.selection.min
        val remaining = prepared.expression.removeRange(cursor, prepared.selection.max)
        val numberRange = remaining.currentNumberRange(cursor)
        if (numberRange != null && remaining.substring(numberRange).contains('.')) return prepared
        if (prepared.selection.isCollapsed && prepared.expression.charBefore(cursor).endsNonNumericValue()) {
            prepared = replaceSelection(prepared, "×")
        }
        val prefix = if (prepared.expression.charBefore(prepared.selection.min)?.isDigit() == true) "." else "0."
        return replaceSelection(prepared, prefix)
    }

    private fun CalculatorState.afterRootDegree(): CalculatorState {
        val cursor = selection.max
        if (expression.getOrNull(cursor) != ')') return this
        val degree = expression.take(cursor).substringAfterLast(';', "").replace('−', '-')
        return if (degree.toIntOrNull() != null) copy(selection = TextSelection(cursor + 1)) else this
    }

    private fun insertOperator(state: CalculatorState, operator: String): CalculatorState {
        var prepared = prepareForInput(state, beginsValue = false, groupNegative = operator == "^").afterRootDegree()
        val selection = prepared.selection.clamp(prepared.expression.length)
        if (!selection.isCollapsed) {
            return replaceSelection(prepared, operator)
        }
        val previousIndex = prepared.expression.previousNonSpaceIndex(selection.max)
        val previous = prepared.expression.getOrNull(previousIndex)
        if (previous == null || previous == '(') {
            return if (operator == "−") replaceSelection(prepared, operator) else prepared
        }
        if (previous.isBinaryOperator()) {
            return replaceTrailingOperator(prepared, operator, previousIndex, previous)
        }
        if (previous == '.') prepared = replaceSelection(prepared, "0")
        return replaceSelection(prepared, operator)
    }

    private fun replaceTrailingOperator(
        state: CalculatorState,
        operator: String,
        previousIndex: Int,
        previous: Char,
    ): CalculatorState {
        if (operator == "−" && previous in "×÷^") return replaceSelection(state, operator)
        val beforeIndex = state.expression.previousNonSpaceIndex(previousIndex)
        val before = state.expression.getOrNull(beforeIndex)
        val unaryMinus = previous.isMinus() && (before == null || before.isBinaryOperator() || before in "(;")
        if (unaryMinus && operator == "−") return state

        val start = if (unaryMinus && before.isBinaryOperator()) beforeIndex else previousIndex
        val selected = state.copy(selection = TextSelection(start, state.selection.max))
        if (unaryMinus && !before.isBinaryOperator()) {
            return if (operator == "+") replaceSelection(selected, "") else state
        }
        return replaceSelection(selected, operator)
    }

    private fun insertPostfix(state: CalculatorState, postfix: String): CalculatorState {
        val prepared = prepareForInput(state, beginsValue = false, groupNegative = true).afterRootDegree()
        if (!prepared.selection.isCollapsed) {
            val selected = prepared.selectedText()
            return replaceSelection(prepared, "($selected)$postfix")
        }
        if (!prepared.expression.charBefore(prepared.selection.min).endsValue()) return prepared
        return replaceSelection(prepared, postfix)
    }

    private fun toggleParentheses(state: CalculatorState): CalculatorState {
        var prepared = prepareForInput(state, beginsValue = true)
        val cursor = prepared.selection.min
        if (!prepared.selection.isCollapsed) {
            return replaceSelection(prepared, "(${prepared.selectedText()})")
        }
        val before = prepared.expression.substring(0, cursor)
        val unmatched = before.count { it == '(' } - before.count { it == ')' }
        val previous = prepared.expression.charBefore(cursor)
        val next = prepared.expression.getOrNull(cursor)
        val shouldClose = unmatched > 0 && previous.endsValue() && !next.startsValue()
        if (shouldClose && prepared.expression.startsWith(ROOT_SUFFIX, cursor)) {
            return prepared.copy(selection = TextSelection(cursor + 1, cursor + 2))
        }
        if (shouldClose) return replaceSelection(prepared, ")")
        if (previous.endsValue()) prepared = replaceSelection(prepared, "×")
        return replaceSelection(prepared, "(")
    }

    private fun toggleSign(state: CalculatorState): CalculatorState {
        val prepared = prepareForInput(state, beginsValue = false)
        val range = prepared.targetOperandRange(includeLoneSign = true) ?: return replaceSelection(prepared, "−")
        val operand = prepared.expression.substring(range)
        val replacement = when {
            !prepared.selection.isCollapsed && !operand.isPlainCalculatorNumber() -> "−($operand)"
            operand.first().isMinus() -> {
                val sign = if (prepared.expression.charBefore(range.first).endsValue()) "+" else ""
                sign + operand.drop(1)
            }

            else -> "−$operand"
        }
        return replaceSelection(
            prepared.copy(selection = TextSelection(range.first, range.last + 1)),
            replacement,
        )
    }

    private fun applyToOperand(
        state: CalculatorState,
        prefix: String,
    ): CalculatorState {
        val prepared = prepareForInput(state, beginsValue = false).afterRootDegree()
        val range = prepared.targetOperandRange() ?: return replaceSelection(prepared, prefix)
        val value = prepared.expression.substring(range)
        val suffix = if (prefix.startsWith('(')) "))" else ")"
        return replaceSelection(
            prepared.copy(selection = TextSelection(range.first, range.last + 1)),
            "$prefix$value$suffix",
        )
    }

    private fun insertRoot(state: CalculatorState): CalculatorState {
        val prepared = prepareForInput(state, beginsValue = false)
        val range = prepared.targetOperandRange()
        val insertionStart = range?.first ?: prepared.selection.min
        val value = range?.let(prepared.expression::substring).orEmpty()
        val replacement = "$ROOT_PREFIX$value$ROOT_SUFFIX"
        val selection = range?.let { TextSelection(it.first, it.last + 1) } ?: prepared.selection
        val replaced = replaceSelection(prepared.copy(selection = selection), replacement)
        val target = if (range == null) {
            insertionStart + ROOT_PREFIX.length
        } else {
            insertionStart + replacement.lastIndexOf('2')
        }
        return replaced.copy(
            selection = if (range == null) TextSelection(target) else TextSelection(target, target + 1)
        )
    }

    private fun backspace(state: CalculatorState): CalculatorState {
        val selection = state.selection.clamp(state.expression.length)
        if (!selection.isCollapsed) return replaceSelection(state, "")
        if (selection.min == 0) return state
        val prefix = state.expression.take(selection.min)
        if (prefix.endsWith(ROOT_PREFIX) && state.expression.startsWith(ROOT_SUFFIX, selection.min)) {
            val template = TextSelection(selection.min - ROOT_PREFIX.length, selection.min + ROOT_SUFFIX.length)
            return replaceSelection(state.copy(selection = template), "")
        }
        val function = CalculatorFunction.entries.firstOrNull { prefix.endsWith("${it.prefix}(") }
        val start = selection.min - 1 - (function?.prefix?.length ?: 0)
        return replaceSelection(state.copy(selection = TextSelection(start, selection.min)), "")
    }

    private fun clear(state: CalculatorState): CalculatorState {
        return state.copy(
            expression = "",
            selection = TextSelection(0),
            lastEquation = null,
        ).withoutEvaluation()
    }

    private fun evaluate(state: CalculatorState): CalculatorReduction {
        if (state.lastEquation != null) {
            val operation = ExpressionEngine.repeatOperation(
                state.lastEquation, state.continuationAngleUnit ?: state.angleUnit, state.angleUnit
            ) ?: return CalculatorReduction(state)
            val base = prepareForInput(
                state.copy(selection = TextSelection(state.expression.length)),
                beginsValue = false, groupNegative = true
            )
            return evaluate(replaceSelection(base, operation))
        }
        val expression = state.expression.completedForEvaluation()
        val evaluation = state.preview?.takeIf { state.resultText != null }
            ?: ExpressionEngine.evaluate(expression, state.angleUnit)
        if (evaluation !is EvaluationResult.Success) {
            return CalculatorReduction(
                state.copy(
                    expression = expression,
                    selection = TextSelection(expression.length),
                    preview = null,
                    error = (evaluation as? EvaluationResult.Failure)?.error,
                )
            )
        }
        val text = evaluation.displayText
        val next = state.copy(
            expression = text,
            selection = TextSelection(text.length),
            preview = evaluation,
            error = null,
            resultText = evaluation.decimalText,
            lastEquation = expression,
            continuationExpression = evaluation.continuationExpression,
            continuationAngleUnit = state.angleUnit,
        )
        return CalculatorReduction(
            state = next,
            historyEntry = HistoryEntry(expression, text, state.angleUnit),
        )
    }

    private fun changeMemory(
        state: CalculatorState,
        operation: MemoryOperation,
    ): CalculatorState {
        val current = state.memoryOperand() ?: return state
        if (operation == MemoryOperation.STORE || (operation == MemoryOperation.ADD && state.memory == null)) {
            return state.copy(memory = current)
        }
        val previous = state.memory?.expressionIn(current.angleUnit) ?: "0"
        val operator = if (operation == MemoryOperation.ADD) "+" else "−"
        val expression = if (current.expression == previous || current.expression == "($previous)") {
            if (operation == MemoryOperation.SUBTRACT) "0" else "2×($previous)"
        } else "($previous)$operator(${current.expression})"
        val result = ExpressionEngine.evaluate(expression, current.angleUnit) as? EvaluationResult.Success
            ?: return state
        return state.copy(memory = result.stored(current.angleUnit))
    }

    private fun insertCalculation(state: CalculatorState, calculation: StoredCalculation): CalculatorState {
        val expression = calculation.expressionIn(state.angleUnit)
        val value = if (expression.toBigDecimalOrNull() != null) expression else "($expression)"
        return insertValue(state, canonicalizeTypedExpression(value))
    }

    private fun insertValue(state: CalculatorState, rawValue: String): CalculatorState {
        var prepared = prepareForInput(state, beginsValue = true)
        var value = rawValue
        if (value.startsWith('-') || value.startsWith('−')) value = "($value)"
        if (prepared.selection.isCollapsed && prepared.expression.charBefore(prepared.selection.min).endsValue()) {
            prepared = replaceSelection(prepared, "×")
        }
        return replaceSelection(prepared, value)
    }

    private fun prepareForInput(
        state: CalculatorState,
        beginsValue: Boolean,
        groupNegative: Boolean = false,
    ): CalculatorState {
        if (!state.justEvaluated && (beginsValue || state.continuationExpression == null)) return state
        val atEnd = state.selection == TextSelection(state.expression.length)
        if (!atEnd && (beginsValue || !state.entireExpressionSelected())) {
            return state.copy(lastEquation = null).withoutEvaluation()
        }
        if (beginsValue) return clear(state)
        val result = state.resultText.orEmpty()
        val continuation = state.continuationExpression
        val base = when {
            continuation != null && continuation != result -> {
                val unit = state.continuationAngleUnit ?: state.angleUnit
                val calculation = StoredCalculation(continuation, unit, result)
                "(${calculation.expressionIn(state.angleUnit)})"
            }

            groupNegative && result.startsWith('-') -> "($result)"
            else -> result
        }
        return clear(state).copy(
            expression = base,
            selection = TextSelection(base.length),
            resultText = state.resultText,
        )
    }

    private fun replaceSelection(state: CalculatorState, replacement: String): CalculatorState {
        val selection = state.selection.clamp(state.expression.length)
        if (replacement == ")" && selection.isCollapsed && state.expression.getOrNull(selection.min) == ')') {
            return state.copy(selection = TextSelection(selection.min + 1))
        }
        val expression = buildString {
            append(state.expression, 0, selection.min)
            append(replacement)
            append(state.expression, selection.max, state.expression.length)
        }
        return edit(state, expression, TextSelection(selection.min + replacement.length))
    }

    private fun edit(
        state: CalculatorState,
        expression: String,
        selection: TextSelection,
        angleUnit: AngleUnit = state.angleUnit,
    ): CalculatorState {
        if (expression == state.expression && angleUnit == state.angleUnit) {
            return state.copy(selection = selection.clamp(expression.length))
        }
        if (expression.length > MAX_NUMERIC_INPUT_LENGTH) {
            return state.withoutEvaluation().copy(error = EvaluationError.RESULT_TOO_LARGE)
        }
        return state.copy(
            expression = expression,
            selection = selection.clamp(expression.length),
            angleUnit = angleUnit,
            lastEquation = null,
        ).withoutEvaluation()
    }

    fun refreshPreview(state: CalculatorState): CalculatorState {
        if (state.justEvaluated) return state
        val trailingOperator = state.expression.lastOrNull().isBinaryOperator()
        val input = if (trailingOperator) state.expression.dropLast(1) else state.expression
        val preview = ExpressionEngine.evaluate(input.completedForEvaluation(), state.angleUnit)
        return state.copy(
            preview = preview as? EvaluationResult.Success,
            error = (preview as? EvaluationResult.Failure)?.error,
            resultText = if (trailingOperator) null else (preview as? EvaluationResult.Success)?.decimalText,
            continuationExpression = null,
            continuationAngleUnit = null,
        )
    }
}

private const val ROOT_PREFIX = "root("
private const val ROOT_SUFFIX = ";2)"

private fun CalculatorState.withoutEvaluation(): CalculatorState = copy(
    preview = null,
    error = null,
    resultText = null,
    continuationExpression = null,
    continuationAngleUnit = null,
)

fun canonicalizeExternalExpression(
    value: String,
    decimalSeparator: Char = '.',
    groupingSeparator: Char = ',',
): String {
    val text = value.trim().removePrefix("=").trim()
    val result = canonicalizeLocalizedNumberSeparators(text, decimalSeparator, groupingSeparator)
    return canonicalizeTypedExpression(result)
}

private fun canonicalizeTypedExpression(value: String): String {
    return normalizeMultiplicationLetters(normalizeMinusSigns(value))
        .replace('*', '×')
        .replace('/', '÷')
        .replace(':', '÷')
        .replace(',', ';')
        .replace(Regex("\\s*;\\s*"), ";")
}

private fun normalizeMinusSigns(value: String): String = buildString(value.length) {
    value.forEachIndexed { index, character ->
        if (character != '-' && character != '−') {
            append(character)
        } else {
            val exponentSign = index >= 2 &&
                    (value[index - 1] == 'e' || value[index - 1] == 'E') &&
                    value[index - 2].isDigit()
            append(if (exponentSign) '-' else '−')
        }
    }
}

private fun normalizeMultiplicationLetters(value: String): String {
    val result = StringBuilder(value.length)
    var index = 0
    while (index < value.length) {
        val character = value[index]
        if (character != 'x' && character != 'X') {
            result.append(character)
            index++
            continue
        }

        val previous = value.previousNonSpaceIndex(index)
        var next = index + 1
        while (next < value.length && value[next].isWhitespace()) next++
        val insideIdentifier = previous == index - 1 && next == index + 1 &&
                value.getOrNull(previous)?.isLetter() == true &&
                (value.getOrNull(next)?.isLetter() == true || next == value.length && value[previous] == 'e')
        val multiplication = !insideIdentifier &&
                value.getOrNull(previous).endsValue() &&
                (
                        next == value.length ||
                                value.getOrNull(next).startsValue() ||
                                value.getOrNull(next) == '+' ||
                                value.getOrNull(next) == '-' ||
                                value.getOrNull(next) == '−'
                        )
        if (multiplication) {
            while (result.lastOrNull()?.isWhitespace() == true) result.deleteCharAt(result.lastIndex)
            result.append('×')
            index = next
        } else {
            result.append(character)
            index++
        }
    }
    return result.toString()
}

private fun CalculatorState.entireExpressionSelected() =
    selection.min == 0 && selection.max == expression.length

private fun CalculatorState.memoryOperand(): StoredCalculation? {
    val whole = selection.isCollapsed || entireExpressionSelected()
    if (whole && resultText != null) return preview?.stored(continuationAngleUnit ?: angleUnit)
    val input = if (whole) expression.completedForEvaluation() else selectedText()
    val result = ExpressionEngine.evaluate(input, angleUnit) as? EvaluationResult.Success ?: return null
    return result.stored(angleUnit)
}

private fun EvaluationResult.Success.stored(unit: AngleUnit) =
    StoredCalculation(continuationExpression ?: decimalText, unit, decimalText)

private fun String.previousNonSpaceIndex(cursor: Int): Int {
    var index = cursor - 1
    while (index >= 0 && this[index].isWhitespace()) index--
    return index
}

private fun CalculatorState.selectedText(): String {
    val range = selection.clamp(expression.length)
    return expression.substring(range.min, range.max)
}

private fun CalculatorState.targetOperandRange(includeLoneSign: Boolean = false): IntRange? {
    val selected = selection.clamp(expression.length)
    if (!selected.isCollapsed) return selected.min until selected.max
    val cursor = selected.min
    if (cursor == 0 || !includeLoneSign && expression[cursor - 1].isMinus()) return null

    var index = cursor - 1
    var depth = 0
    while (index >= 0) {
        val character = expression[index]
        val reachedBoundary = when {
            expression.isExponentSign(index) -> false
            character == '(' && depth == 0 -> true
            character == ';' && depth == 0 -> true
            character in charArrayOf('+', '×', '÷', '^') && depth == 0 -> true
            character.isMinus() && depth == 0 && index > 0 &&
                    !expression[index - 1].isBinaryOperator() && expression[index - 1] !in "(;" -> true

            else -> false
        }
        if (reachedBoundary) break
        when (character) {
            ')' -> depth++
            '(' -> depth--
            else -> Unit
        }
        index--
    }
    val start = index + 1
    return if (start < cursor) start until cursor else null
}

private fun String.isExponentSign(index: Int): Boolean {
    return index >= 2 && index < lastIndex && this[index] in charArrayOf('+', '-', '−') &&
            this[index - 1] in charArrayOf('e', 'E') && this[index - 2].isDigit() && this[index + 1].isDigit()
}

private fun String.currentNumberRange(cursor: Int): IntRange? {
    if (isEmpty()) return null
    var start = cursor.coerceIn(0, length)
    while (start > 0 && (this[start - 1].isDigit() || this[start - 1] == '.')) start--
    var end = cursor.coerceIn(0, length)
    while (end < length && (this[end].isDigit() || this[end] == '.')) end++
    return if (start < end) start until end else null
}

private fun String.charBefore(index: Int): Char? = getOrNull(index - 1)

private fun Char?.isMinus(): Boolean = this == '−' || this == '-'

private fun Char?.isBinaryOperator(): Boolean = this == '+' || isMinus() || this == '×' || this == '÷' || this == '^'

internal fun String.completedForEvaluation(): String {
    if (!lastOrNull().endsValue()) return this
    var unmatched = 0
    forEach { character ->
        when (character) {
            '(' -> unmatched++
            ')' -> if (unmatched == 0) return this else unmatched--
        }
    }
    return if (unmatched == 0) this else this + ")".repeat(unmatched)
}

private fun Char?.endsValue(): Boolean = this?.isDigit() == true || this == '.' || endsNonNumericValue()

private fun Char?.endsNonNumericValue(): Boolean {
    return this == ')' || this == '%' || this == '!' || this == '²' || this == '³' || this == 'π' || this == 'e'
}

private fun Char?.startsValue(): Boolean {
    return this != null && (
            isDigit() || this == '(' || this == '√' || this == '∛' || isLetter()
            )
}
