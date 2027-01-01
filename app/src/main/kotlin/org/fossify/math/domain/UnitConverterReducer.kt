package org.fossify.math.domain

import org.fossify.math.helpers.converters.Converter
import org.fossify.math.helpers.converters.LengthConverter
import org.fossify.math.helpers.converters.TemperatureConverter
import java.math.BigDecimal

enum class ConverterSource {
    TOP,
    BOTTOM,
}

enum class ConverterError {
    INVALID_NUMBER,
    DIVISION_BY_ZERO,
    BELOW_ABSOLUTE_ZERO,
}

data class UnitConverterState(
    val converter: Converter,
    val topUnit: Converter.Unit,
    val bottomUnit: Converter.Unit,
    val input: CalculatorState,
    val source: ConverterSource,
    val other: CalculatorState = CalculatorState(),
    val error: ConverterError? = null,
) {
    val inputValue get() = input.expression
    val output get() = other.expression
    val topValue get() = if (source == ConverterSource.TOP) inputValue else output
    val bottomValue get() = if (source == ConverterSource.BOTTOM) inputValue else output
    val topSelection get() = if (source == ConverterSource.TOP) input.selection else TextSelection(output.length)
    val bottomSelection get() = if (source == ConverterSource.BOTTOM) input.selection else TextSelection(output.length)
}

class UnitConverterReducer {
    private val editor = CalculatorReducer()

    fun initialState(
        converter: Converter = LengthConverter,
        topUnit: Converter.Unit = converter.defaultTopUnit,
        bottomUnit: Converter.Unit = converter.defaultBottomUnit,
        value: String = "",
        source: ConverterSource = ConverterSource.TOP,
        selection: TextSelection = TextSelection(value.length),
        equation: String? = null,
        continuation: String? = null,
    ): UnitConverterState {
        val converted = if (equation == null) continuation?.toBigDecimalOrNull() else null
        val input = if (converted != null) {
            convertedField(converted).copy(selection = selection.clamp(value.length))
        } else {
            editor.initialStateWithoutPreview(value, selection)
                .restoreResult(equation, continuation, AngleUnit.DEGREES)
        }
        return recalculate(UnitConverterState(converter, topUnit, bottomUnit, input, source))
    }

    fun editTop(
        state: UnitConverterState,
        value: String,
        selection: TextSelection = TextSelection(value.length),
    ) = edit(state, ConverterSource.TOP, value, selection)

    fun editBottom(
        state: UnitConverterState,
        value: String,
        selection: TextSelection = TextSelection(value.length),
    ) = edit(state, ConverterSource.BOTTOM, value, selection)

    private fun edit(
        state: UnitConverterState,
        source: ConverterSource,
        value: String,
        selection: TextSelection,
    ): UnitConverterState {
        if (value.length > MAX_NUMERIC_INPUT_LENGTH) return state.withOutput("", ConverterError.INVALID_NUMBER)
        val active = selectSource(state, source)
        if (value == active.inputValue) {
            return active.copy(input = active.input.copy(selection = selection.clamp(value.length)))
        }
        return recalculate(state.copy(source = source, input = editor.initialStateWithoutPreview(value, selection)))
    }

    fun selectSource(state: UnitConverterState, source: ConverterSource): UnitConverterState {
        if (source == state.source) return state
        val next = state.copy(source = source, input = state.other, other = state.input)
        if (state.error != null) return recalculate(next)
        return if (state.inputValue.isEmpty() && state.input.preview != null) next.withOutput("0") else next
    }

    fun selectTopUnit(state: UnitConverterState, unit: Converter.Unit): UnitConverterState {
        if (unit == state.bottomUnit) return swap(state)
        return recalculate(state.copy(topUnit = unit))
    }

    fun selectBottomUnit(state: UnitConverterState, unit: Converter.Unit): UnitConverterState {
        if (unit == state.topUnit) return swap(state)
        return recalculate(state.copy(bottomUnit = unit))
    }

    fun swap(state: UnitConverterState): UnitConverterState =
        recalculate(state.copy(topUnit = state.bottomUnit, bottomUnit = state.topUnit))

    fun key(state: UnitConverterState, action: CalculatorAction): UnitConverterState {
        val edited = editor.reduceWithoutPreview(state.input, action)
        if (edited.error != null) return state.withOutput("", edited.error.converterError())
        return recalculate(state.copy(input = edited.copy(expression = edited.expression.replace('−', '-'))))
    }

    fun evaluate(state: UnitConverterState): UnitConverterState =
        convert(state, ExpressionEngine.evaluate(state.inputValue.withoutTrailingOperator().completedForEvaluation()))

    private fun recalculate(state: UnitConverterState): UnitConverterState {
        state.input.preview?.let { return convert(state, it) }
        val input = state.inputValue.ifEmpty { "0" }.withoutTrailingOperator()
        val decimal = input.toBigDecimalOrNull() ?: return state.withOutput("")
        return try {
            convert(state, EvaluationResult.Success(decimal.checkedMagnitude(), input, null))
        } catch (_: ArithmeticException) {
            state.withOutput("", ConverterError.INVALID_NUMBER)
        }
    }

    private fun convert(state: UnitConverterState, result: EvaluationResult): UnitConverterState {
        val fromTop = state.source == ConverterSource.TOP
        val from = if (fromTop) state.topUnit else state.bottomUnit
        val to = if (fromTop) state.bottomUnit else state.topUnit
        val value = when (result) {
            is EvaluationResult.Success -> result.value
            is EvaluationResult.Failure -> return state.withOutput("", result.error.converterError())
            EvaluationResult.Incomplete -> return state.withOutput("")
        }
        if (state.converter.isBelowAbsoluteZero(from, value)) {
            return state.withOutput("", ConverterError.BELOW_ABSOLUTE_ZERO)
        }
        return try {
            val converted = state.converter.convert(value, from, to).stripTrailingZeros()
            state.copy(input = state.input.copy(preview = result), other = convertedField(converted), error = null)
        } catch (_: ArithmeticException) {
            state.withOutput("", ConverterError.INVALID_NUMBER)
        }
    }

    private fun convertedField(value: BigDecimal): CalculatorState {
        val exact = value.toCanonicalNumber()
        val text = value.displayNumber(minDigits = value.precision() - value.scale())
        val continuation = exact.takeIf { it != text }
        return CalculatorState(
            expression = text,
            selection = TextSelection(text.length),
            preview = EvaluationResult.Success(value, exact, continuation),
            resultText = exact,
            continuationExpression = continuation,
        )
    }

    private fun UnitConverterState.withOutput(output: String, error: ConverterError? = null) =
        copy(other = editor.initialStateWithoutPreview(output), error = error)
}

private fun Converter.isBelowAbsoluteZero(unit: Converter.Unit, value: BigDecimal): Boolean {
    return this == TemperatureConverter && unit.toBase(value) < BigDecimal.ZERO
}

private fun EvaluationError.converterError() = when (this) {
    EvaluationError.DIVISION_BY_ZERO -> ConverterError.DIVISION_BY_ZERO
    else -> ConverterError.INVALID_NUMBER
}

fun canonicalizeConverterEditorInput(value: String, format: CalculatorNumberFormatter = dotDecimalFormat): String =
    canonicalizeExternalExpression(value, format).replace('−', '-')
