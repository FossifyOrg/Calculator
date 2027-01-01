package org.fossify.math.ui.calculator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import org.fossify.math.domain.CalculatorAction
import android.view.KeyEvent as AndroidKeyEvent

@Composable
internal fun rememberCalculatorEditor(onAction: (CalculatorAction) -> Unit): FocusRequester {
    val editor = remember { FocusRequester() }
    val view = LocalView.current
    DisposableEffect(view, onAction) {
        val listener = ViewCompat.OnUnhandledKeyEventListenerCompat { _, event ->
            KeyEvent(event).handleCalculatorKey {
                editor.requestFocus()
                onAction(it)
            }
        }
        ViewCompat.addOnUnhandledKeyEventListener(view, listener)
        onDispose { ViewCompat.removeOnUnhandledKeyEventListener(view, listener) }
    }
    return editor
}

internal fun KeyEvent.handleCalculatorKey(onAction: (CalculatorAction) -> Unit): Boolean {
    if (type != KeyEventType.KeyDown) return false
    val action = toCalculatorAction() ?: return false
    onAction(action)
    return true
}

private fun KeyEvent.toCalculatorAction(): CalculatorAction? {
    if (nativeKeyEvent.isCtrlPressed || nativeKeyEvent.isMetaPressed) return null
    nativeKeyEvent.keyCode.toNumpadAction()?.let { return it }
    return when (key) {
        Key.Enter, Key.NumPadEnter -> CalculatorAction.Equals
        Key.Escape -> CalculatorAction.Clear
        Key.Backspace -> CalculatorAction.Backspace
        else -> nativeKeyEvent.unicodeChar.takeIf { it > 0 }?.toChar()?.toCalculatorAction()
    }
}

internal fun Char.toCalculatorAction(): CalculatorAction? {
    if (isDigit()) return CalculatorAction.Digit(digitToInt())
    if (isLetter() || this in "();,") return CalculatorAction.InsertExpression(toString())
    return when (this) {
        '+', '^' -> CalculatorAction.Operator(toString())
        '-', '−' -> CalculatorAction.Operator("−")
        '*', '×' -> CalculatorAction.Operator("×")
        '/', '÷' -> CalculatorAction.Operator("÷")
        '%' -> CalculatorAction.Percent
        '!' -> CalculatorAction.Factorial
        '.' -> CalculatorAction.Decimal
        '=' -> CalculatorAction.Equals
        else -> null
    }
}

private fun Int.toNumpadAction(): CalculatorAction? = when (this) {
    in AndroidKeyEvent.KEYCODE_NUMPAD_0..AndroidKeyEvent.KEYCODE_NUMPAD_9 ->
        CalculatorAction.Digit(this - AndroidKeyEvent.KEYCODE_NUMPAD_0)

    AndroidKeyEvent.KEYCODE_NUMPAD_DOT, AndroidKeyEvent.KEYCODE_NUMPAD_COMMA -> CalculatorAction.Decimal
    AndroidKeyEvent.KEYCODE_NUMPAD_ADD -> CalculatorAction.Operator("+")
    AndroidKeyEvent.KEYCODE_NUMPAD_SUBTRACT -> CalculatorAction.Operator("−")
    AndroidKeyEvent.KEYCODE_NUMPAD_MULTIPLY -> CalculatorAction.Operator("×")
    AndroidKeyEvent.KEYCODE_NUMPAD_DIVIDE -> CalculatorAction.Operator("÷")
    AndroidKeyEvent.KEYCODE_NUMPAD_EQUALS -> CalculatorAction.Equals
    AndroidKeyEvent.KEYCODE_NUMPAD_LEFT_PAREN -> CalculatorAction.InsertExpression("(")
    AndroidKeyEvent.KEYCODE_NUMPAD_RIGHT_PAREN -> CalculatorAction.InsertExpression(")")
    else -> null
}
