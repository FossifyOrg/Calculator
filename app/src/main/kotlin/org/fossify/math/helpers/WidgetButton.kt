package org.fossify.math.helpers

import org.fossify.math.R
import org.fossify.math.domain.CalculatorAction

internal enum class WidgetButton(val viewId: Int, val action: CalculatorAction) {
    DECIMAL(R.id.btn_decimal, CalculatorAction.Decimal),
    ZERO(R.id.btn_0, CalculatorAction.Digit(0)),
    ONE(R.id.btn_1, CalculatorAction.Digit(1)),
    TWO(R.id.btn_2, CalculatorAction.Digit(2)),
    THREE(R.id.btn_3, CalculatorAction.Digit(3)),
    FOUR(R.id.btn_4, CalculatorAction.Digit(4)),
    FIVE(R.id.btn_5, CalculatorAction.Digit(5)),
    SIX(R.id.btn_6, CalculatorAction.Digit(6)),
    SEVEN(R.id.btn_7, CalculatorAction.Digit(7)),
    EIGHT(R.id.btn_8, CalculatorAction.Digit(8)),
    NINE(R.id.btn_9, CalculatorAction.Digit(9)),
    EQUALS(R.id.btn_equals, CalculatorAction.Equals),
    PLUS(R.id.btn_plus, CalculatorAction.Operator("+")),
    MINUS(R.id.btn_minus, CalculatorAction.Operator("−")),
    MULTIPLY(R.id.btn_multiply, CalculatorAction.Operator("×")),
    DIVIDE(R.id.btn_divide, CalculatorAction.Operator("÷")),
    PERCENT(R.id.btn_percent, CalculatorAction.Percent),
    PARENTHESES(R.id.btn_parentheses, CalculatorAction.ToggleParentheses),
    BACKSPACE(R.id.btn_clear, CalculatorAction.Backspace),
    ALL_CLEAR(R.id.btn_reset, CalculatorAction.Clear),
}
