package org.fossify.math.ui.calculator

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.foundation.text.contextmenu.modifier.appendTextContextMenuComponents
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import org.fossify.math.R
import org.fossify.math.domain.AngleUnit
import org.fossify.math.domain.CalculatorAction
import org.fossify.math.domain.CalculatorNumberFormatter
import org.fossify.math.domain.CalculatorState
import org.fossify.math.domain.EvaluationError
import org.fossify.math.domain.EvaluationResult
import org.fossify.math.domain.ExpressionEngine
import org.fossify.math.domain.TextSelection
import org.fossify.math.domain.canonicalizeExternalExpression
import org.fossify.math.domain.displayNumber
import org.fossify.math.domain.displayText
import org.fossify.math.domain.isPlainCalculatorNumber
import org.fossify.math.ui.WithoutSoftwareKeyboard
import org.fossify.math.ui.canonicalized
import org.fossify.math.ui.copyAction
import org.fossify.math.ui.quickCopy
import org.fossify.math.ui.theme.resultColor

@Composable
internal fun MemoryMenu(
    state: CalculatorState,
    formatter: CalculatorNumberFormatter,
    onAction: (CalculatorAction) -> Unit,
) {
    val memory = state.memory ?: return
    val text = if (memory.expression == memory.decimalText) {
        memory.decimalText
    } else {
        memory.decimalText.toBigDecimal().displayNumber()
    }
    val value = formatter.displayExpression(text)
    val description = stringResource(R.string.memory_value, value)
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier.semantics { contentDescription = description },
        ) {
            Text("M", fontWeight = FontWeight.Bold)
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            @Composable
            fun Option(label: Int, action: CalculatorAction) {
                DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = {
                    expanded = false
                    onAction(action)
                })
            }
            Text(value, Modifier.padding(16.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Option(R.string.memory_recall, CalculatorAction.MemoryRecall)
            Option(R.string.memory_clear, CalculatorAction.MemoryClear)
        }
    }
}

@Composable
internal fun CalculatorDisplay(
    state: CalculatorState,
    formatter: CalculatorNumberFormatter,
    showLiveResult: Boolean,
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val display = calculatorDisplayModel(state, formatter, showLiveResult)
    val focus = LocalFocusManager.current
    val editorValue = TextFieldValue(
        text = formatter.localizeExpression(state.expression),
        selection = TextRange(state.selection.start, state.selection.end),
    )
    val visualTransformation = remember(formatter) { formatter.expressionVisualTransformation() }
    val primaryMaximum = if (compact) 52.sp else 76.sp
    val primaryMinimum = if (compact) 15.sp else 18.sp
    val supportingMaximum = if (compact) 28.sp else 34.sp
    val supportingMinimum = if (compact) 15.sp else 17.sp
    val storeMemoryLabel = stringResource(R.string.memory_store)
    val addMemoryLabel = stringResource(R.string.memory_add)
    val subtractMemoryLabel = stringResource(R.string.memory_subtract)
    val toggleSignLabel = stringResource(R.string.toggle_sign)
    val canUseNumericContextAction = !state.selection.isCollapsed || state.resultText != null
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        val fieldGap = if (compact) 2.dp else 6.dp
        val availableFieldHeight = (maxHeight - fieldGap).coerceAtLeast(0.dp)
        val primaryHeight = availableFieldHeight * 0.52f
        val supportingHeight = availableFieldHeight - primaryHeight
        val fieldWidth = maxWidth
        val detailsMaxWidth = fieldWidth * 0.7f
        val primaryColor = if (state.justEvaluated) {
            MaterialTheme.colorScheme.resultColor
        } else {
            MaterialTheme.colorScheme.onSurface
        }
        val supportingStyle = (if (compact) {
            MaterialTheme.typography.titleLarge
        } else {
            MaterialTheme.typography.headlineMedium
        }).copy(
            fontSize = supportingMaximum,
            color = MaterialTheme.colorScheme.resultColor,
            textAlign = TextAlign.End,
        )
        val supportingAutoSize = remember(supportingMinimum, supportingMaximum) {
            TextAutoSize.StepBased(
                minFontSize = supportingMinimum,
                maxFontSize = supportingMaximum,
            )
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize()) {
                val primaryStyle = fittedTextStyle(
                    text = display.primaryText,
                    baseStyle = if (compact) {
                        MaterialTheme.typography.displayMedium
                    } else {
                        MaterialTheme.typography.displayLarge
                    },
                    minimum = primaryMinimum,
                    maximum = primaryMaximum,
                    availableWidth = fieldWidth,
                    availableHeight = primaryHeight,
                    allowWrap = state.justEvaluated,
                ).copy(
                    color = primaryColor,
                    textAlign = TextAlign.End,
                )
                // editing scrolls horizontally. wrapped results cannot reuse that scroll state.
                CompositionLocalProvider(LocalSaveableStateRegistry provides null) {
                    WithoutSoftwareKeyboard {
                        BasicTextField(
                            value = editorValue,
                            onValueChange = { proposed ->
                                val text = if (proposed.text == editorValue.text) state.expression else {
                                    canonicalizeExternalExpression(
                                        proposed.text, formatter.decimalSeparator, formatter.groupingSeparator,
                                    )
                                }
                                val canonical = proposed.canonicalized(text, formatter.decimalSeparator)
                                onAction(
                                    CalculatorAction.ReplaceExpression(
                                        expression = canonical.text,
                                        selection = TextSelection(
                                            canonical.selection.start,
                                            canonical.selection.end,
                                        ),
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(primaryHeight)
                                .onPreviewKeyEvent {
                                    if (it.type == KeyEventType.KeyDown && it.key == Key.Tab) {
                                        val direction = if (it.isShiftPressed) {
                                            FocusDirection.Previous
                                        } else FocusDirection.Next
                                        focus.moveFocus(direction)
                                    } else it.handleCalculatorKey(onAction)
                                }
                                .onFocusChanged { focus ->
                                    val end = TextSelection(state.expression.length)
                                    if (!focus.isFocused && state.selection != end) {
                                        onAction(CalculatorAction.ReplaceExpression(state.expression, end))
                                    }
                                }
                                .appendTextContextMenuComponents {
                                    if (canUseNumericContextAction) {
                                        fun actionItem(action: CalculatorAction, label: String) {
                                            item(action, label) {
                                                onAction(action)
                                                close()
                                            }
                                        }
                                        separator()
                                        actionItem(CalculatorAction.MemoryStore, storeMemoryLabel)
                                        actionItem(CalculatorAction.MemoryAdd, addMemoryLabel)
                                        actionItem(CalculatorAction.MemorySubtract, subtractMemoryLabel)
                                        actionItem(CalculatorAction.ToggleSign, toggleSignLabel)
                                    }
                                },
                            textStyle = primaryStyle,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.None,
                                showKeyboardOnFocus = false,
                            ),
                            singleLine = !state.justEvaluated,
                            visualTransformation = visualTransformation,
                            decorationBox = { inner ->
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    if (state.expression.isEmpty()) {
                                        Text(
                                            text = "0",
                                            style = primaryStyle,
                                            color = MaterialTheme.colorScheme.onSurface.copy(
                                                alpha = 0.38f
                                            ),
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                }
                Spacer(Modifier.height(fieldGap))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(supportingHeight),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    if (state.justEvaluated && state.continuationExpression != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val fraction = state.preview?.fraction
                            if (fraction != null) {
                                Text(
                                    fraction.replace('-', '−'),
                                    modifier = Modifier.weight(1f, fill = false),
                                    style = supportingStyle,
                                    autoSize = supportingAutoSize,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            ResultDetails(
                                state.continuationExpression,
                                state.continuationAngleUnit ?: state.angleUnit,
                                formatter,
                                modifier = if (fraction == null) Modifier else Modifier.widthIn(max = detailsMaxWidth),
                            )
                        }
                    }
                    display.supportingResult?.let { result ->
                        Text(
                            text = result,
                            modifier = Modifier
                                .fillMaxWidth()
                                .quickCopy(result.replace(formatter.groupingSeparator.toString(), "")),
                            style = supportingStyle,
                            autoSize = supportingAutoSize,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.End,
                        )
                    }
                    display.error?.let { error ->
                        Text(
                            text = stringResource(error.stringResource),
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultDetails(
    source: String,
    unit: AngleUnit,
    formatter: CalculatorNumberFormatter,
    modifier: Modifier = Modifier,
) {
    var open by remember(source, unit) { mutableStateOf(false) }
    val title = stringResource(R.string.more_digits)
    TextButton(
        onClick = { open = true },
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 6.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.resultColor),
    ) {
        Text(title, textAlign = TextAlign.Center)
    }
    if (!open) return
    val result by produceState<EvaluationResult?>(null, source, unit) {
        value = runInterruptible(Dispatchers.Default) {
            ExpressionEngine.expandedResult(source, unit)
        }
    }
    val text = (result as? EvaluationResult.Success)?.decimalText?.let(formatter::localizeExpression)
    val copy = copyAction(text.orEmpty())
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(title) },
        text = {
            SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
                when {
                    text != null -> Text(text, style = MaterialTheme.typography.titleLarge)
                    result == null -> CircularProgressIndicator()
                    else -> Text(stringResource(R.string.more_digits_unavailable))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = text != null, onClick = {
                copy()
                open = false
            }) { Text(stringResource(android.R.string.copy)) }
        },
        dismissButton = {
            TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

internal data class CalculatorDisplayModel(
    val primaryText: String,
    val supportingResult: String?,
    val error: EvaluationError?,
)

internal fun calculatorDisplayModel(
    state: CalculatorState,
    formatter: CalculatorNumberFormatter,
    showLiveResult: Boolean,
): CalculatorDisplayModel {
    val primaryText = state.expression
        .takeIf(String::isNotEmpty)
        ?.let(formatter::displayExpression)
        ?: "0"
    val supportingResult = state.preview
        ?.takeIf {
            state.error == null && showLiveResult && !state.justEvaluated && !state.expression.isPlainCalculatorNumber()
        }
        ?.let { formatter.displayExpression(it.displayText) }
    return CalculatorDisplayModel(
        primaryText = primaryText,
        supportingResult = supportingResult,
        error = state.error,
    )
}

@Composable
internal fun fittedTextStyle(
    text: String,
    baseStyle: TextStyle,
    minimum: TextUnit,
    maximum: TextUnit,
    availableWidth: Dp,
    availableHeight: Dp,
    allowWrap: Boolean = false,
): TextStyle {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val width = with(density) {
        (availableWidth - 8.dp).roundToPx().coerceAtLeast(1)
    }
    val height = with(density) {
        (availableHeight - 4.dp).roundToPx().coerceAtLeast(1)
    }
    val fittedSize = remember(
        text,
        baseStyle,
        minimum,
        maximum,
        width,
        height,
        density.density,
        density.fontScale,
        textMeasurer,
        allowWrap,
    ) {
        val wrap = allowWrap && textMeasurer.measure(
            text, baseStyle.copy(fontSize = minimum), softWrap = false,
        ).size.width > width
        var lower = minimum.value
        var upper = maximum.value
        var fitted = lower
        repeat(9) {
            val candidate = (lower + upper) / 2f
            val result = textMeasurer.measure(
                text = text,
                style = baseStyle.copy(
                    fontSize = candidate.sp,
                    lineHeight = TextUnit.Unspecified,
                ),
                softWrap = wrap,
                maxLines = if (wrap) Int.MAX_VALUE else 1,
                constraints = Constraints(maxWidth = width, maxHeight = height),
            )
            if (result.hasVisualOverflow) {
                upper = candidate
            } else {
                fitted = candidate
                lower = candidate
            }
        }
        fitted.sp
    }
    val animatedSize by key(width, height) {
        animateFloatAsState(fittedSize.value, tween(120), label = "expressionSize")
    }
    return baseStyle.copy(
        fontSize = animatedSize.sp,
        lineHeight = TextUnit.Unspecified,
    )
}

private val EvaluationError.stringResource: Int
    get() = when (this) {
        EvaluationError.SYNTAX -> R.string.invalid_expression
        EvaluationError.DIVISION_BY_ZERO -> R.string.formula_divide_by_zero_error
        EvaluationError.NEGATIVE_EVEN_ROOT -> R.string.negative_even_root
        EvaluationError.INVALID_ROOT_DEGREE -> R.string.invalid_root_degree
        EvaluationError.INVALID_FACTORIAL -> R.string.invalid_factorial
        EvaluationError.NONPOSITIVE_LOG -> R.string.nonpositive_log
        EvaluationError.DOMAIN -> R.string.undefined_result
        EvaluationError.RESULT_TOO_LARGE -> R.string.result_too_large
        EvaluationError.TIMEOUT -> R.string.calculation_timed_out
    }
