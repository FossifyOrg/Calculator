package org.fossify.math.domain

import java.math.BigDecimal
import org.fossify.math.domain.CalculatorAction.ApplyFunction
import org.fossify.math.domain.CalculatorAction.Backspace
import org.fossify.math.domain.CalculatorAction.Constant
import org.fossify.math.domain.CalculatorAction.Decimal
import org.fossify.math.domain.CalculatorAction.Digit
import org.fossify.math.domain.CalculatorAction.Equals
import org.fossify.math.domain.CalculatorAction.Operator
import org.fossify.math.domain.CalculatorAction.ToggleParentheses
import org.fossify.math.domain.CalculatorAction.ToggleSign
import org.fossify.math.ui.calculator.toCalculatorAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun CalculatorReducer.initialState(
    expression: String = "",
    selection: TextSelection = TextSelection(expression.length),
    angleUnit: AngleUnit = AngleUnit.DEGREES,
    memory: StoredCalculation? = null,
) = refreshPreview(initialStateWithoutPreview(expression, selection, angleUnit, memory = memory))

class CalculatorValueReuseTest {
    @Test
    fun memoryAddsAndSubtractsTheValueOfAnEvaluatedPercentage() {
        val reducer = CalculatorReducer()
        val state = reducer.initialState("(1÷3)%", memory = StoredCalculation("200", AngleUnit.DEGREES, "200"))
        val added = reducer.reduce(state, CalculatorAction.MemoryAdd).state
        assertEquals("200.0033333333333333333333333333333", added.memory?.decimalText)
        val restored = reducer.reduce(added, CalculatorAction.MemorySubtract).state
        assertEquals("200", restored.memory?.decimalText)
    }

    @Test
    fun repeatedRecallAndAddKeepsExactMemoryCompact() {
        val reducer = CalculatorReducer()
        var state = reducer.reduce(reducer.initialState("1÷3"), CalculatorAction.MemoryStore).state
        repeat(18) {
            state = reducer.reduce(state, CalculatorAction.Clear).state
            state = reducer.reduce(state, CalculatorAction.MemoryRecall).state
            state = reducer.reduce(state, CalculatorAction.MemoryAdd).state
        }
        val memory = requireNotNull(state.memory)
        assertEquals("262144", reducer.initialState("(${memory.expression})×3").resultText)
    }

    @Test
    fun fractionValuesSurviveMemoryAndHistoryReuse() {
        val reducer = CalculatorReducer()
        val evaluated = reducer.reduce(reducer.initialState("1÷7"), Equals).state
        val stored = reducer.reduce(evaluated, CalculatorAction.MemoryStore).state
        val cleared = reducer.reduce(stored, CalculatorAction.Clear).state
        val recalled = reducer.reduce(cleared, CalculatorAction.MemoryRecall).state
        val fromHistory = reducer.reduce(reducer.initialState(), CalculatorAction.InsertHistoryResult(
            evaluated.resultText!!, "1÷7", AngleUnit.DEGREES,
        )).state
        for (initial in listOf(evaluated, recalled, fromHistory)) {
            var state = initial
            for (action in listOf(Operator("×"), Digit(7),
                Operator("−"), Digit(1), Equals)) {
                state = reducer.reduce(state, action).state
            }
            assertEquals("0", state.resultText)
        }
    }

    @Test
    fun storedScientificValuesKeepTheirAngleContext() {
        val reducer = CalculatorReducer()
        for (source in AngleUnit.entries) {
            val target = if (source == AngleUnit.DEGREES) AngleUnit.RADIANS else AngleUnit.DEGREES
            for (expression in listOf("sin(1)", "asin(0.3)", "tan(atan(1E20))")) {
                val evaluated = reducer.reduce(
                    reducer.initialState(expression, angleUnit = source), Equals,
                ).state
                var memory = reducer.reduce(evaluated, CalculatorAction.MemoryStore).state
                memory = reducer.reduce(memory, CalculatorAction.Clear).state
                memory = reducer.reduce(memory, CalculatorAction.SetAngleUnit(target)).state
                memory = reducer.reduce(memory, CalculatorAction.MemoryRecall).state
                memory = reducer.reduce(memory, Equals).state
                assertEquals("$expression ($source -> $target)", evaluated.resultText, memory.resultText)
                var continued = reducer.reduce(evaluated, CalculatorAction.SetAngleUnit(target)).state
                continued = reducer.reduce(continued, Operator("×")).state
                continued = reducer.reduce(continued, Digit(1)).state
                continued = reducer.reduce(continued, Equals).state
                assertEquals(evaluated.resultText, continued.resultText)
                val history = reducer.reduce(
                    reducer.initialState(angleUnit = target),
                    CalculatorAction.InsertHistoryResult(requireNotNull(evaluated.resultText), expression, source),
                ).state
                assertEquals(evaluated.resultText, reducer.reduce(history, Equals).state.resultText)
            }
        }
    }

}

class CalculatorReducerTest {
    private val reducer = CalculatorReducer()

    @Test
    fun functionsAndSignTreatScientificNotationAsOneOperand() {
        for (expression in listOf("10^40", "10^(-40)")) {
            val evaluated = reducer.reduce(reducer.initialState(expression), Equals).state
            val rooted = reducer.reduce(evaluated, ApplyFunction(CalculatorFunction.SQRT)).state
            val expected = if (expression == "10^40") "1E20" else "1E-20"
            assertEquals(0, BigDecimal(expected).compareTo(BigDecimal(requireNotNull(rooted.resultText))))
            val signed = reducer.reduce(evaluated, ToggleSign).state
            assertEquals(
                0,
                BigDecimal(requireNotNull(evaluated.resultText)).negate()
                    .compareTo(BigDecimal(requireNotNull(signed.resultText))),
            )
        }
        val typed = reducer.initialState("2+1E+40")
        val rooted = reducer.reduce(typed, ApplyFunction(CalculatorFunction.SQRT)).state
        assertEquals("2+√(1E+40)", rooted.expression)
    }

    @Test
    fun decimalReplacesASelectedNumberOrSelectedDecimalPoint() {
        val selectedNumber = reducer.initialState("12.3", selection = TextSelection(0, 4))
        assertEquals("0.", reducer.reduce(selectedNumber, Decimal).state.expression)
        val selectedPoint = reducer.initialState("12.3", selection = TextSelection(2, 3))
        assertEquals("12.3", reducer.reduce(selectedPoint, Decimal).state.expression)
        val selectedDigit = reducer.initialState("12.3", selection = TextSelection(1, 2))
        assertEquals("12.3", reducer.reduce(selectedDigit, Decimal).state.expression)
    }

    @Test
    fun oversizedPasteLeavesTheExistingCalculationIntact() {
        val state = reducer.initialState("12+3")
        val rejected = reducer.reduceWithoutPreview(
            state,
            CalculatorAction.ReplaceExpression("9".repeat(MAX_NUMERIC_INPUT_LENGTH + 1), TextSelection(0)),
        )
        assertEquals("12+3", rejected.expression)
        assertEquals(EvaluationError.RESULT_TOO_LARGE, rejected.error)
        assertEquals("", reducer.reduce(rejected, CalculatorAction.Clear).state.expression)
    }

    @Test
    fun decimalAndMultiDigitInputRemainOneNumber() {
        val state = actions(Digit(1), Digit(2), Decimal, Digit(3), Decimal, Digit(4))

        assertEquals("12.34", state.expression)
        assertEquals("12.34", state.resultText)
        val beforeZero = reducer.initialState("5+0", TextSelection(2))
        assertEquals("5+10", reducer.reduce(beforeZero, Digit(1)).state.expression)
    }

    @Test
    fun operatorKeysReplaceTrailingOperatorsWithoutRestrictingUnaryExpressions() {
        assertEquals("8÷", actions(Digit(8), Operator("+"), Operator("÷")).expression)
        assertEquals("8×−2", actions(Digit(8), Operator("×"), Operator("−"), Digit(2)).expression)
        assertEquals("8+2", actions(Digit(8), Operator("×"), Operator("−"), Operator("+"), Digit(2)).expression)
        assertEquals("2", actions(Operator("−"), Operator("+"), Digit(2)).expression)

        for (input in listOf("2 * 3", "2 * -3", "2 / -3", "2 - -3")) {
            val pasted = reducer.initialState(canonicalizeExternalExpression(input))
            val edited = reducer.reduce(reducer.reduce(pasted, Backspace).state, Operator("+")).state
            assertEquals("5", reducer.reduce(edited, Digit(3)).state.resultText)
        }

        val directlyEdited = reducer.initialState("6+−6")
        assertEquals("6+−6", directlyEdited.expression)
        assertEquals("0", directlyEdited.resultText)

        val negativeExponent = actions(Digit(2), Operator("^"), Operator("−"), Digit(3))
        assertEquals("2^−3", negativeExponent.expression)
        assertEquals("0.125", negativeExponent.resultText)
    }

    @Test
    fun trailingBinaryOperatorPreviewsItsCompletedPrefixWithoutMakingItExact() {
        val simple = reducer.initialState("5+")
        assertEquals("5", simple.preview?.decimalText)
        assertNull(simple.resultText)

        val chained = reducer.initialState("5+3×")
        assertEquals("8", chained.preview?.decimalText)
        assertNull(chained.resultText)
        assertEquals(chained, reducer.reduceWithoutPreview(chained, Operator("×")))

        val unaryMinus = reducer.initialState("5+−")
        assertNull(unaryMinus.preview)
        assertNull(unaryMinus.resultText)

        val parenthesis = reducer.initialState("5+(")
        assertNull(parenthesis.preview)
        assertNull(parenthesis.resultText)
    }

    @Test
    fun equalsRecordsAndRepeatsTheOperation() {
        val evaluation = reducer.reduce(actions(Digit(4), Operator("+"), Digit(5)), Equals)
        val state = evaluation.state
        assertEquals("9", state.expression)
        assertEquals("9", state.resultText)
        assertTrue(state.justEvaluated)
        assertEquals(HistoryEntry("4+5", "9", AngleUnit.DEGREES), evaluation.historyEntry)

        val repeated = reducer.reduce(state, Equals)
        assertEquals("14", repeated.state.expression)
        assertEquals("9+5", repeated.historyEntry?.expression)
        assertEquals("19", reducer.reduce(repeated.state, Equals).state.expression)
    }

    @Test
    fun repeatedEqualsUsesTheParsedRightOperand() {
        val cases = listOf(
            "2+3×4" to "26", "12÷(1+1)" to "3", "100+10%" to "121", "2+√9" to "8", "5" to "5",
            "1+(2e + 3)" to "17.8731273138362", "1+(2e+3)" to "4001",
        )
        for ((input, expected) in cases) {
            val first = reducer.reduce(reducer.initialState(input), Equals)
            assertEquals(input, expected, reducer.reduce(first.state, Equals).state.expression)
        }
    }

    @Test
    fun digitsDecimalsAndConstantsStartFreshAfterEquals() {
        val result = actions(Digit(4), Operator("+"), Digit(5), Equals)
        val digit = reducer.reduce(result, Digit(7)).state
        assertEquals("7", digit.expression)
        assertEquals("7", digit.resultText)

        val decimal = actions(Digit(8), Operator("÷"), Digit(2), Equals, Decimal)
        assertEquals("0.", decimal.expression)
        val zero = reducer.reduce(decimal, Equals).state
        assertEquals("π", reducer.reduce(zero, Constant("π")).state.expression)
    }

    @Test
    fun operatorsContinueFromEvaluatedNumbersAndExactFractions() {
        for ((expression, result) in listOf("2+3×4" to "14", "sqrt(9)" to "3")) {
            var state = reducer.reduce(reducer.initialState(expression), Equals).state
            state = reducer.reduce(state, Operator("×")).state
            state = reducer.reduce(state, Digit(2)).state
            assertEquals("$result×2", state.expression)
            state = reducer.reduce(state, Equals).state
            assertEquals((result.toInt() * 2).toString(), state.expression)
        }
        val fraction = actions(Digit(1), Operator("÷"), Digit(3), Equals)
        requireNotNull(fraction.resultText)
        val product = reducer.reduce(fraction, Operator("×")).state
        val state = reducer.reduce(product, Digit(3)).state
        assertEquals("(1÷3)×3", state.expression)
        assertEquals("1", state.resultText)
    }

    @Test
    fun reciprocalStaysOneOperandAfterDivisionAndPower() {
        for ((input, expected) in listOf("8÷2" to "16", "9^2" to "3")) {
            val state = reducer.reduce(reducer.initialState(input), CalculatorAction.Reciprocal).state
            assertEquals(expected, state.resultText)
        }
        val reciprocal = actions(CalculatorAction.Reciprocal, Digit(4), Equals)
        assertEquals("0.25", reciprocal.resultText)
    }

    @Test
    fun historyPercentIsAnAbsoluteValueButTypedPercentIsRelative() {
        val saved = CalculatorAction.InsertHistoryResult("0.1", "10%", AngleUnit.DEGREES)
        assertEquals("200.1", reducer.reduce(reducer.initialState("200+"), saved).state.resultText)
        assertEquals("220", reducer.initialState("200+10%").resultText)
    }

    @Test
    fun signAppliesToTheEntireSelection() {
        val selected = reducer.initialState("2+3", TextSelection(0, 3))
        assertEquals("-5", reducer.reduce(selected, ToggleSign).state.resultText)
        val term = reducer.initialState("8−3", TextSelection(1, 3))
        assertEquals("8+3", reducer.reduce(term, ToggleSign).state.expression)
    }

    @Test
    fun selectingANegativeResultKeepsExactMemory() {
        val result = reducer.reduce(reducer.initialState("−1÷3"), Equals).state
        val all = TextSelection(0, result.expression.length)
        val selectAll = CalculatorAction.ReplaceExpression(result.expression, all)
        val selected = reducer.reduce(result, selectAll).state
        assertEquals(result.copy(selection = all), selected)
        assertEquals("−1÷3", reducer.reduce(selected, CalculatorAction.MemoryStore).state.memory?.expression)
        assertEquals(reducer.reduce(result, ToggleSign), reducer.reduce(selected, ToggleSign))
    }

    @Test
    fun keyboardCharactersSupportExponentsAndMultiplication() {
        fun type(text: String) = text.fold(reducer.initialState()) { state, char ->
            reducer.reduce(state, requireNotNull(char.toCalculatorAction())).state
        }

        val typed = type("2e3")
        assertEquals("2e3", typed.expression)
        assertEquals("2000", typed.resultText)
        assertEquals("e×3", type("e3").expression)
        val product = type("2x3")
        assertEquals("2×3", product.expression)
        assertEquals("6", product.resultText)
        assertEquals("15", type("2+3=x3=").resultText)
        assertEquals("exp(2)", type("exp(2)").expression)
        assertEquals("3", type("root(81,4)").resultText)
        assertEquals("1.5", type("1,5").resultText)
    }

    @Test
    fun powersAndFactorialUseTheWholeNegativeResultAfterEquals() {
        val negative = reducer.reduce(reducer.initialState("2−5"), Equals).state
        assertEquals("9", reducer.reduce(negative, CalculatorAction.Square).state.resultText)
        val power = reducer.reduce(negative, Operator("^")).state
        assertEquals("9", reducer.reduce(power, Digit(2)).state.resultText)
        assertNotNull(reducer.reduce(negative, CalculatorAction.Factorial).state.error)
        assertEquals("-9", reducer.initialState("−3²").resultText)
    }

    @Test
    fun aFunctionAndSignAfterEqualsOperateOnTheResult() {
        val state = actions(Digit(8), Operator("+"), Digit(1), Equals, ApplyFunction(CalculatorFunction.SQRT))
        assertEquals("√(9)", state.expression)
        assertEquals("3", state.resultText)

        val signed = reducer.reduce(reducer.reduce(state, Equals).state, ToggleSign).state
        assertEquals("−3", signed.expression)
        assertEquals("-3", signed.resultText)
    }

    @Test
    fun backspaceAndNativeEditsRecalculateTheExpression() {
        var state = reducer.initialState("123+45", TextSelection(2, 5))
        state = reducer.reduce(state, Backspace).state
        assertEquals("125", state.expression)
        assertEquals("125", state.resultText)

        state = reducer.reduce(
            state,
            CalculatorAction.ReplaceExpression("12×5", TextSelection(2)),
        ).state
        assertEquals("60", state.resultText)
    }

    @Test
    fun keypadAndNativeEditsRespectASelectionInAnEvaluatedResult() {
        val evaluated = reducer.reduce(reducer.initialState("123"), Equals).state
        val selected = reducer.reduce(
            evaluated,
            CalculatorAction.ReplaceExpression("123", TextSelection(1, 2)),
        ).state
        val keypad = reducer.reduce(selected, Digit(9)).state
        val native = reducer.reduce(selected, CalculatorAction.ReplaceExpression("193", TextSelection(2))).state
        assertEquals("193", keypad.expression)
        assertEquals(native, keypad)
        assertEquals("13", reducer.reduce(selected, Backspace).state.expression)
        assertEquals("6", reducer.reduce(selected, ToggleParentheses).state.resultText)
        assertEquals(
            "1√(2)3",
            reducer.reduce(selected, ApplyFunction(CalculatorFunction.SQRT)).state.expression,
        )

        val cursor = reducer.reduce(
            evaluated,
            CalculatorAction.ReplaceExpression("123", TextSelection(1)),
        ).state
        assertEquals("1923", reducer.reduce(cursor, Digit(9)).state.expression)
        assertEquals("9", reducer.reduce(evaluated, Digit(9)).state.expression)
    }

    @Test
    fun deletingScientificExponentDigitsLeavesAnIncompleteExpression() {
        var state = reducer.initialState("1E+21")
        repeat(2) { state = reducer.reduce(state, Backspace).state }
        assertEquals("1E+", state.expression)
        assertNull(state.preview)
        state = reducer.reduce(state, Backspace).state
        assertEquals("1E", state.expression)
        assertNull(state.preview)
        assertNull(reducer.reduce(state, Equals).historyEntry)
        state = reducer.reduce(state, Digit(3)).state
        assertEquals("1000", state.resultText)
    }

    @Test
    fun backspaceAfterEqualsTurnsTheResultBackIntoAnEditableExpression() {
        val state = actions(Digit(1), Digit(2), Digit(3), Equals, Backspace)

        assertEquals("12", state.expression)
        assertEquals("12", state.resultText)
        assertTrue(!state.justEvaluated)
        assertNull(state.lastEquation)
    }

    @Test
    fun parenthesesFunctionsAndSignsOperateOnTheCurrentOperand() {
        val negativeSine = actions(Operator("−"), ApplyFunction(CalculatorFunction.SIN), Digit(3), Digit(0), Equals)
        assertEquals("-0.5", negativeSine.resultText)

        val root = actions(Digit(2), Operator("+"), Digit(9), ApplyFunction(CalculatorFunction.SQRT))
        assertEquals("2+√(9)", root.expression)
        assertEquals("5", root.resultText)

        val signed = reducer.reduce(root, ToggleSign).state
        assertEquals("2+−√(9)", signed.expression)
        assertEquals("-1", signed.resultText)

        val product = actions(
            ToggleParentheses, Digit(2), Operator("+"), Digit(3), ToggleParentheses, Operator("×"), Digit(4),
        )
        assertEquals("(2+3)×4", product.expression)
        assertEquals("20", product.resultText)
    }

    @Test
    fun rootDegreeDefaultsToTwoAndCanBeReplacedOrNegated() {
        var state = reducer.initialState("81")

        state = reducer.reduce(state, CalculatorAction.Root).state
        assertEquals("root(81;2)", state.expression)
        assertEquals(TextSelection(8, 9), state.selection)
        assertEquals("root(81;2)+", reducer.reduce(state, Operator("+")).state.expression)
        assertEquals("", actions(CalculatorAction.Root, Backspace).expression)
        val prefix = actions(CalculatorAction.Root, Digit(8), ToggleParentheses, Digit(3))
        assertEquals("root(8;3)", prefix.expression)
        assertEquals("2", prefix.resultText)

        state = reducer.reduce(state, Digit(4)).state
        assertEquals("root(81;4)", state.expression)
        val plus = reducer.reduce(state, Operator("+")).state
        assertEquals("root(81;4)+", plus.expression)
        assertEquals("3", state.resultText)
        assertEquals("9", reducer.reduce(state, CalculatorAction.Square).state.resultText)
        val closed = reducer.reduce(state, ToggleParentheses).state
        assertEquals("root(81;4)", closed.expression)
        assertEquals(TextSelection(closed.expression.length), closed.selection)

        val root = reducer.initialState("root(81;2)", TextSelection(9))
        val negative = reducer.reduce(root, ToggleSign).state
        assertEquals("root(81;−2)", negative.expression)
        assertEquals(root.expression, reducer.reduce(negative, ToggleSign).state.expression)
    }

    @Test
    fun scientificFunctionButtonsProduceReadableEditableExpressions() {
        var state = reducer.initialState("2")
        state = reducer.reduce(state, ApplyFunction(CalculatorFunction.EXP)).state
        assertEquals("(e^(2))", state.expression)
        val power = actions(Digit(3), ApplyFunction(CalculatorFunction.POW10))
        assertEquals("1000000", reducer.reduce(power, CalculatorAction.Square).state.resultText)

        state = reducer.initialState("0.5")
        state = reducer.reduce(state, ApplyFunction(CalculatorFunction.ASIN)).state
        assertEquals("sin⁻¹(0.5)", state.expression)

        state = reducer.initialState("27")
        state = reducer.reduce(state, ApplyFunction(CalculatorFunction.CBRT)).state
        assertEquals("∛(27)", state.expression)
        assertEquals("3", state.resultText)
    }

    @Test
    fun memorySupportsAddSubtractRecallAndClear() {
        var state = reducer.initialState("12.5")
        var reduction = reducer.reduce(state, CalculatorAction.MemoryAdd)
        state = reduction.state
        assertEquals("12.5", state.memory?.decimalText)
        assertNull(reduction.historyEntry)

        state = reducer.reduce(state, CalculatorAction.Clear).state
        state = reducer.reduce(state, CalculatorAction.MemoryRecall).state
        assertEquals("12.5", state.expression)

        reduction = reducer.reduce(state, CalculatorAction.MemorySubtract)
        assertEquals("0", reduction.state.memory?.decimalText)

        state = reducer.reduce(reduction.state, CalculatorAction.Clear).state
        assertEquals("0", state.memory?.decimalText)
        state = reducer.reduce(state, CalculatorAction.MemoryClear).state
        assertNull(state.memory)
    }

    @Test
    fun memoryContextActionsUseTheSelectedValue() {
        var state = reducer.initialState(
            expression = "12+30",
            selection = TextSelection(0, 2),
        )
        var reduction = reducer.reduce(state, CalculatorAction.MemoryStore)

        assertEquals("12", reduction.state.memory?.decimalText)
        assertNull(reduction.historyEntry)

        state = reduction.state.copy(selection = TextSelection(3, 5))
        reduction = reducer.reduce(state, CalculatorAction.MemoryAdd)
        assertEquals("42", reduction.state.memory?.decimalText)

        state = reduction.state.copy(selection = TextSelection(0, 5))
        reduction = reducer.reduce(state, CalculatorAction.MemorySubtract)
        assertEquals("0", reduction.state.memory?.decimalText)

        val selected = reducer.initialState("sin(30", TextSelection(0, 6))
        assertEquals("0.5", reducer.reduce(selected, CalculatorAction.MemoryStore).state.memory?.decimalText)
    }

    @Test
    fun historyCanRestoreAnEquationOrInsertAnExactResult() {
        var state = reducer.reduce(
            reducer.initialState(),
            CalculatorAction.UseHistoryExpression("2*3", AngleUnit.RADIANS),
        ).state
        assertEquals("2×3", state.expression)
        assertEquals("6", state.resultText)
        assertEquals(AngleUnit.RADIANS, state.angleUnit)

        state = reducer.reduce(state, CalculatorAction.InsertHistoryResult("4.5")).state
        assertEquals("2×3×4.5", state.expression)
        assertEquals("27", state.resultText)

        val five = actions(Digit(2), Operator("+"), Digit(3), Equals)
        val editing = reducer.reduce(five, CalculatorAction.UseHistoryExpression("5")).state
        assertEquals("54", reducer.reduce(editing, Digit(4)).state.expression)
    }

    @Test
    fun changingAngleUnitRecalculatesAnActiveExpressionButPreservesAnEvaluatedResult() {
        var state = reducer.initialState("sin(30)", angleUnit = AngleUnit.DEGREES)
        assertEquals("0.5", state.resultText)

        state = reducer.reduce(state, CalculatorAction.SetAngleUnit(AngleUnit.RADIANS)).state
        val radiansResult = requireNotNull(state.resultText).toBigDecimal()
        assertTrue(
            radiansResult.subtract(BigDecimal("-0.988031624092862")).abs() < BigDecimal("1E-14")
        )
        assertNull(state.error)

        state = reducer.reduce(state, Equals).state
        val equation = state.lastEquation
        val result = state.expression
        state = reducer.reduce(state, CalculatorAction.SetAngleUnit(AngleUnit.DEGREES)).state

        assertTrue(state.justEvaluated)
        assertEquals(equation, state.lastEquation)
        assertEquals(result, state.expression)

        val sum = reducer.reduce(reducer.initialState("1+sin(30)"), Equals).state
        val switched = reducer.reduce(sum, CalculatorAction.SetAngleUnit(AngleUnit.RADIANS)).state
        assertEquals("2", reducer.reduce(switched, Equals).state.resultText)
    }

    @Test
    fun incompleteEqualsNeverCreatesHistoryAndInvalidInputReportsAnError() {
        val incomplete = reducer.reduce(reducer.initialState("2+"), Equals)
        assertNull(incomplete.historyEntry)
        assertNull(incomplete.state.error)

        val invalid = reducer.reduce(reducer.initialState("2+)"), Equals)
        assertNull(invalid.historyEntry)
        assertEquals(EvaluationError.SYNTAX, invalid.state.error)
    }

    @Test
    fun equalsCompletesOpenParenthesesWhenTheExpressionEndsInAValue() {
        assertEquals("0.5", reducer.initialState("sin(30").preview?.decimalText)
        assertEquals("", reducer.reduce(reducer.initialState("sin("), Backspace).state.expression)
        val completed = reducer.reduce(
            reducer.initialState("sin(30"),
            Equals,
        )

        assertEquals("0.5", completed.state.expression)
        assertEquals("sin(30)", completed.state.lastEquation)
        assertEquals(
            HistoryEntry("sin(30)", "0.5", AngleUnit.DEGREES),
            completed.historyEntry,
        )

        val domainError = reducer.reduce(
            reducer.initialState("tan(90"),
            Equals,
        )
        assertEquals("tan(90)", domainError.state.expression)
        assertEquals(EvaluationError.DOMAIN, domainError.state.error)
    }

    @Test
    fun clipboardNormalizationPreservesNumbersAndExpressionBoundaries() {
        fun german(input: String) = canonicalizeExternalExpression(input, CalculatorNumberFormatter(',', '.'))

        assertNull(reducer.initialState(canonicalizeExternalExpression("12\n34")).resultText)
        assertNull(reducer.initialState(canonicalizeExternalExpression("12\t34")).resultText)
        assertEquals("2.48828125", reducer.initialState(canonicalizeExternalExpression("2 125/256")).resultText)
        assertEquals("3", reducer.initialState(canonicalizeExternalExpression("2 × 1 1/2")).resultText)
        assertEquals("1234÷2", canonicalizeExternalExpression("1 234/2"))
        assertEquals("1000÷2", canonicalizeExternalExpression("1 000/2"))
        assertNull(reducer.initialState(canonicalizeExternalExpression("1,2,3")).resultText)
        assertEquals("−1.25", canonicalizeExternalExpression("\u061C-1٫25", CalculatorNumberFormatter('٫', '٬')))
        assertEquals("1234.56", canonicalizeExternalExpression("1.234,56"))
        assertEquals("1234.5", canonicalizeExternalExpression("1234,5"))
        assertEquals("1234.5×sin(30)", canonicalizeExternalExpression("1 234.5 x sin(30)"))
        assertEquals("root(1234;2)", canonicalizeExternalExpression("root(1,234; 2)"))
        assertEquals("root(81;4)", canonicalizeExternalExpression("root(81,4)"))
        assertEquals("root((80+1);4)", canonicalizeExternalExpression("root((80+1), 4)"))
        assertEquals("1234.56", german("1,234.56"))
        assertEquals("1234.5×2", german("1.234,5 x 2"))
        assertEquals("root(81.5;2)", german("root(81,5; 2)"))
        val french = CalculatorNumberFormatter(',', '\u202F')
        assertEquals("1234.56", canonicalizeExternalExpression("1,234.56", french))
        assertEquals("1234.56", canonicalizeExternalExpression("1.234,56", french))
        val pairs = CalculatorNumberFormatter('.', '\u00A0', primaryGrouping = 2)
        assertEquals("123456.7", canonicalizeExternalExpression("12\u00A034\u00A056.7", pairs))
        assertEquals("1234.5 + 0.25", german("1234.5 + 0,25"))
        assertEquals("0.123", german("0.123"))
        assertEquals("1234.567", german("1234.567"))

        val expression = canonicalizeExternalExpression("1e-3 + 2E−4")
        assertEquals("1e-3 + 2E-4", expression)
        assertEquals("0.0012", reducer.initialState(expression).resultText)
    }

    @Test
    fun canonicalizationDoesNotMistakeFunctionNamesForMultiplication() {
        assertEquals("exp(2)", canonicalizeExternalExpression("exp(2)"))
        assertEquals("2×exp(3)", canonicalizeExternalExpression("2 x exp(3)"))
        assertEquals("2×", canonicalizeExternalExpression("2x"))
        assertEquals("2×−3", canonicalizeExternalExpression("2 x -3"))
        assertEquals("2×√9", canonicalizeExternalExpression("2x√9"))
    }

    private fun actions(vararg actions: CalculatorAction): CalculatorState {
        return actions.fold(reducer.initialState()) { state, action ->
            reducer.reduce(state, action).state
        }
    }
}
