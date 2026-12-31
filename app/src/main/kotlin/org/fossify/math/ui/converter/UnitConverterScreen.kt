package org.fossify.math.ui.converter

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.toImmutableList
import org.fossify.commons.compose.alert_dialog.rememberAlertDialogState
import org.fossify.commons.dialogs.RadioGroupAlertDialog
import org.fossify.commons.models.RadioItem
import org.fossify.math.R
import org.fossify.math.domain.CalculatorAction
import org.fossify.math.domain.CalculatorNumberFormatter
import org.fossify.math.domain.ConverterError
import org.fossify.math.domain.ConverterSource
import org.fossify.math.domain.TextSelection
import org.fossify.math.domain.UnitConverterState
import org.fossify.math.domain.canonicalizeConverterEditorInput
import org.fossify.math.helpers.converters.Converter
import org.fossify.math.ui.WithoutSoftwareKeyboard
import org.fossify.math.ui.calculator.BasicRows
import org.fossify.math.ui.calculator.displayExpression
import org.fossify.math.ui.calculator.expressionVisualTransformation
import org.fossify.math.ui.calculator.fittedTextStyle
import org.fossify.math.ui.calculator.handleCalculatorKey
import org.fossify.math.ui.calculator.rememberCalculatorEditor
import org.fossify.math.ui.canonicalized

@Composable
fun UnitConverterScreen(
    state: UnitConverterState,
    formatter: CalculatorNumberFormatter,
    vibrateOnButtonPress: Boolean,
    onBack: () -> Unit,
    onSelectSource: (ConverterSource) -> Unit,
    onEditTop: (String, TextSelection) -> Unit,
    onEditBottom: (String, TextSelection) -> Unit,
    onSelectTopUnit: (Converter.Unit) -> Unit,
    onSelectBottomUnit: (Converter.Unit) -> Unit,
    onSwap: () -> Unit,
    onKey: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wideLayout = maxWidth >= 600.dp || maxWidth > maxHeight || maxHeight < 480.dp
        val editor = rememberCalculatorEditor(onKey)
        val view = LocalView.current
        val swapWithHaptic = {
            if (vibrateOnButtonPress) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
            onSwap()
        }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(state.converter.nameResId),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(
                                    org.fossify.commons.R.string.back
                                ),
                            )
                        }
                    },
                    actions = {
                        if (wideLayout) {
                            IconButton(onClick = swapWithHaptic) {
                                Icon(
                                    Icons.Default.SwapVert,
                                    contentDescription = stringResource(R.string.swap_units),
                                )
                            }
                        }
                    },
                )
            },
        ) { padding ->
            ConverterDetail(
                state = state,
                editor = editor,
                formatter = formatter,
                wideLayout = wideLayout,
                vibrateOnButtonPress = vibrateOnButtonPress,
                onSelectSource = onSelectSource,
                onEditTop = onEditTop,
                onEditBottom = onEditBottom,
                onSelectTopUnit = onSelectTopUnit,
                onSelectBottomUnit = onSelectBottomUnit,
                onSwap = swapWithHaptic,
                onKey = onKey,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
        }
    }
}

@Composable
private fun ConverterDetail(
    state: UnitConverterState,
    editor: FocusRequester,
    formatter: CalculatorNumberFormatter,
    wideLayout: Boolean,
    vibrateOnButtonPress: Boolean,
    onSelectSource: (ConverterSource) -> Unit,
    onEditTop: (String, TextSelection) -> Unit,
    onEditBottom: (String, TextSelection) -> Unit,
    onSelectTopUnit: (Converter.Unit) -> Unit,
    onSelectBottomUnit: (Converter.Unit) -> Unit,
    onSwap: () -> Unit,
    onKey: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val runKeyAction: (CalculatorAction) -> Unit = { action ->
        if (vibrateOnButtonPress) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        onKey(action)
    }
    val content: @Composable (Modifier, Modifier) -> Unit = { values, keypad ->
        ConverterValues(
            state = state,
            editor = editor,
            formatter = formatter,
            showSwap = !wideLayout,
            onSelectSource = onSelectSource,
            onEditTop = onEditTop,
            onEditBottom = onEditBottom,
            onSelectTopUnit = onSelectTopUnit,
            onSelectBottomUnit = onSelectBottomUnit,
            onSwap = onSwap,
            onToggleSign = { runKeyAction(CalculatorAction.ToggleSign) },
            onKey = onKey,
            modifier = values,
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BasicRows(
                copyValue = state.output,
                decimalSeparator = formatter.decimalSeparator,
                onAction = runKeyAction,
                keyScale = 0f,
                wideLayout = wideLayout,
                modifier = keypad.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
    if (wideLayout) {
        Row(modifier) {
            content(
                Modifier
                    .weight(1.15f)
                    .fillMaxHeight(), Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    } else {
        Column(modifier) {
            content(Modifier.weight(1.1f), Modifier.weight(0.9f))
        }
    }
}

@Composable
private fun ConverterValues(
    state: UnitConverterState,
    editor: FocusRequester,
    formatter: CalculatorNumberFormatter,
    showSwap: Boolean,
    onSelectSource: (ConverterSource) -> Unit,
    onEditTop: (String, TextSelection) -> Unit,
    onEditBottom: (String, TextSelection) -> Unit,
    onSelectTopUnit: (Converter.Unit) -> Unit,
    onSelectBottomUnit: (Converter.Unit) -> Unit,
    onSwap: () -> Unit,
    onToggleSign: () -> Unit,
    onKey: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ConverterValuePanel(
            value = state.topValue,
            selection = state.topSelection,
            formatter = formatter,
            unit = state.topUnit,
            units = state.converter.units,
            error = state.error,
            active = state.source == ConverterSource.TOP,
            onActivate = { onSelectSource(ConverterSource.TOP) },
            onValueChange = onEditTop,
            editor = editor,
            onKey = onKey,
            onUnitSelect = onSelectTopUnit,
            modifier = Modifier.weight(1f),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleSign) {
                Text("±", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (showSwap) {
                IconButton(onClick = onSwap) {
                    Icon(
                        tint = MaterialTheme.colorScheme.primary,
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = stringResource(R.string.swap_units),
                    )
                }
            }
        }
        ConverterValuePanel(
            value = state.bottomValue,
            selection = state.bottomSelection,
            formatter = formatter,
            unit = state.bottomUnit,
            units = state.converter.units,
            error = state.error,
            active = state.source == ConverterSource.BOTTOM,
            onActivate = { onSelectSource(ConverterSource.BOTTOM) },
            onValueChange = onEditBottom,
            editor = editor,
            onKey = onKey,
            onUnitSelect = onSelectBottomUnit,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ConverterValuePanel(
    value: String,
    selection: TextSelection,
    formatter: CalculatorNumberFormatter,
    unit: Converter.Unit,
    units: List<Converter.Unit>,
    active: Boolean,
    error: ConverterError?,
    onActivate: () -> Unit,
    editor: FocusRequester,
    onKey: (CalculatorAction) -> Unit,
    onValueChange: (String, TextSelection) -> Unit,
    onUnitSelect: (Converter.Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val unitPickerState = rememberAlertDialogState()
    LaunchedEffect(active) {
        if (active) editor.requestFocus()
    }
    val editorValue = TextFieldValue(
        text = formatter.localizeExpression(value),
        selection = TextRange(selection.start, selection.end),
    )
    val visualTransformation = remember(formatter) { formatter.expressionVisualTransformation() }
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (active) colors.primary.copy(alpha = 0.1f) else colors.surface)
            .padding(horizontal = 20.dp),
    ) {
        TextButton(
            onClick = unitPickerState::show,
            contentPadding = PaddingValues(horizontal = 4.dp),
        ) {
            Text(
                text = stringResource(unit.nameResId),
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BoxWithConstraints(Modifier.weight(1f)) {
                    val style = fittedTextStyle(
                        formatter.displayExpression(value), MaterialTheme.typography.displaySmall,
                        16.sp, 40.sp, maxWidth - 4.dp, maxHeight,
                    )
                    WithoutSoftwareKeyboard {
                        BasicTextField(
                            value = editorValue,
                            onValueChange = { proposed ->
                                val text = canonicalizeConverterEditorInput(
                                    proposed.text, formatter.decimalSeparator, formatter.groupingSeparator,
                                )
                                val canonical = proposed.canonicalized(text, formatter.decimalSeparator)
                                onValueChange(
                                    canonical.text,
                                    TextSelection(canonical.selection.start, canonical.selection.end),
                                )
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (active) Modifier.focusRequester(editor) else Modifier)
                                .onPreviewKeyEvent { it.handleCalculatorKey(onKey) }
                                .onFocusChanged { if (it.isFocused) onActivate() },
                            textStyle = style.copy(
                                color = colors.onSurface,
                                textAlign = TextAlign.End,
                            ),
                            cursorBrush = SolidColor(colors.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                showKeyboardOnFocus = false,
                            ),
                            singleLine = true,
                            visualTransformation = visualTransformation,
                            decorationBox = { inner ->
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
                                    if (!active && error != null) {
                                        Text(
                                            stringResource(error.stringResource),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.error,
                                            textAlign = TextAlign.End,
                                        )
                                    } else if (active && value.isEmpty()) {
                                        Text(
                                            "0",
                                            style = style,
                                            color = colors.onSurface.copy(alpha = 0.38f),
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                }
                if (active || error == null) {
                    Text(
                        text = stringResource(unit.symbolResId),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (active) colors.primary else colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
    unitPickerState.DialogMember {
        val items = units.mapIndexed { index, item ->
            RadioItem(
                id = index,
                title = stringResource(
                    R.string.unit_name_with_symbol_format,
                    stringResource(item.nameResId),
                    stringResource(item.symbolResId),
                ),
                value = item,
            )
        }.toImmutableList()
        RadioGroupAlertDialog(
            alertDialogState = unitPickerState,
            items = items,
            selectedItemId = units.indexOf(unit),
            titleId = R.string.select_unit,
            callback = { selected -> onUnitSelect(selected as Converter.Unit) },
        )
    }
}

private val ConverterError.stringResource: Int
    get() = when (this) {
        ConverterError.DIVISION_BY_ZERO -> R.string.formula_divide_by_zero_error
        ConverterError.INVALID_NUMBER -> R.string.invalid_number
        ConverterError.BELOW_ABSOLUTE_ZERO -> R.string.below_absolute_zero
    }
