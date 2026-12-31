package org.fossify.math.ui.calculator

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import kotlinx.coroutines.launch
import org.fossify.commons.compose.alert_dialog.rememberAlertDialogState
import org.fossify.commons.dialogs.ConfirmationAdvancedAlertDialog
import org.fossify.math.R
import org.fossify.math.domain.CalculatorAction
import org.fossify.math.domain.CalculatorMode
import org.fossify.math.domain.CalculatorNumberFormatter
import org.fossify.math.domain.CalculatorState
import org.fossify.math.models.History as HistoryItem

@Composable
fun CalculatorScreen(
    calculatorState: CalculatorState,
    history: List<HistoryItem>,
    showLiveResult: Boolean,
    vibrateOnButtonPress: Boolean,
    showHistory: Boolean,
    showMoreApps: Boolean,
    formatter: CalculatorNumberFormatter,
    onCalculatorAction: (CalculatorAction) -> Unit,
    onShowHistory: () -> Unit,
    onDismissHistory: () -> Unit,
    onClearHistory: () -> Unit,
    onUseHistoryExpression: (HistoryItem) -> Unit,
    onInsertHistoryResult: (HistoryItem) -> Unit,
    onOpenConverter: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onMoreApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowSize = LocalWindowInfo.current.containerSize
    val landscape = windowSize.width > windowSize.height
    var landscapeScientific by rememberSaveable { mutableStateOf(true) }
    val scientific = if (landscape) landscapeScientific else calculatorState.mode == CalculatorMode.SCIENTIFIC
    val clearHistoryDialogState = rememberAlertDialogState()
    val editor = rememberCalculatorEditor(onCalculatorAction)
    BackHandler(enabled = showHistory, onBack = onDismissHistory)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CalculatorTopBar(
                scientific = scientific,
                onToggleScientific = { enabled ->
                    if (landscape) {
                        landscapeScientific = enabled
                    } else {
                        val mode = if (enabled) CalculatorMode.SCIENTIFIC else CalculatorMode.BASIC
                        onCalculatorAction(CalculatorAction.SetMode(mode))
                    }
                },
                onOpenConverter = onOpenConverter,
                memory = { MemoryMenu(calculatorState, formatter, onCalculatorAction) },
                showHistory = showHistory,
                hasHistory = history.isNotEmpty(),
                showMoreApps = showMoreApps,
                onShowHistory = onShowHistory,
                onDismissHistory = onDismissHistory,
                onClearHistory = clearHistoryDialogState::show,
                onSettings = onSettings,
                onAbout = onAbout,
                onMoreApps = onMoreApps,
            )
        },
    ) { padding ->
        CalculatorContent(
            state = calculatorState,
            scientific = scientific,
            onDismissHistory = onDismissHistory,
            history = history,
            showHistory = showHistory,
            formatter = formatter,
            display = { area, compact ->
                CalculatorDisplay(
                    state = calculatorState,
                    formatter = formatter,
                    showLiveResult = showLiveResult,
                    onAction = onCalculatorAction,
                    compact = compact,
                    modifier = area.focusRequester(editor),
                )
            },
            vibrateOnButtonPress = vibrateOnButtonPress,
            onAction = onCalculatorAction,
            onUseHistoryExpression = onUseHistoryExpression,
            onInsertHistoryResult = onInsertHistoryResult,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        )
    }

    if (clearHistoryDialogState.isShown) {
        ConfirmationAdvancedAlertDialog(
            alertDialogState = clearHistoryDialogState,
            messageId = R.string.clear_history_confirmation,
            positive = R.string.clear_history,
            negative = android.R.string.cancel,
            callback = { confirmed ->
                if (confirmed) onClearHistory()
            },
        )
    }
}

@Composable
private fun CalculatorTopBar(
    scientific: Boolean,
    memory: @Composable () -> Unit,
    showHistory: Boolean,
    hasHistory: Boolean,
    showMoreApps: Boolean,
    onShowHistory: () -> Unit,
    onDismissHistory: () -> Unit,
    onClearHistory: () -> Unit,
    onToggleScientific: (Boolean) -> Unit,
    onOpenConverter: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onMoreApps: () -> Unit,
) {
    val scientificDescription = stringResource(R.string.scientific_calculator)
    TopAppBar(
        title = memory,
        navigationIcon = {
            IconToggleButton(
                checked = showHistory,
                onCheckedChange = { selected ->
                    if (selected) onShowHistory() else onDismissHistory()
                },
            ) {
                Icon(
                    Icons.Default.History,
                    contentDescription = stringResource(R.string.history),
                    tint = if (showHistory) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        },
        actions = {
            IconToggleButton(
                checked = scientific,
                onCheckedChange = onToggleScientific,
            ) {
                Text(
                    text = "ƒx",
                    modifier = Modifier.semantics {
                        contentDescription = scientificDescription
                    },
                    color = if (scientific) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
            IconButton(onClick = onOpenConverter) {
                Icon(
                    painter = painterResource(R.drawable.ic_square_foot_vector),
                    contentDescription = stringResource(R.string.unit_converter),
                )
            }
            CalculatorOverflowMenu(
                showMoreApps = showMoreApps,
                onClearHistory = onClearHistory.takeIf { showHistory && hasHistory },
                onSettings = onSettings,
                onAbout = onAbout,
                onMoreApps = onMoreApps,
            )
        },
    )
}

@Composable
private fun CalculatorOverflowMenu(
    showMoreApps: Boolean,
    onClearHistory: (() -> Unit)?,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onMoreApps: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    Box {
        IconButton(
            onClick = {
                focusManager.clearFocus()
                expanded = true
            },
        ) {
            Icon(
                Icons.Default.MoreVert,
                contentDescription = stringResource(org.fossify.commons.R.string.more_options),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(min = 180.dp),
            offset = DpOffset(x = (-8).dp, y = 0.dp),
        ) {
            onClearHistory?.let { clearHistory ->
                CalculatorMenuItem(R.string.clear_history) {
                    expanded = false
                    clearHistory()
                }
            }
            CalculatorMenuItem(org.fossify.commons.R.string.settings) {
                expanded = false
                onSettings()
            }
            CalculatorMenuItem(org.fossify.commons.R.string.about) {
                expanded = false
                onAbout()
            }
            if (showMoreApps) {
                CalculatorMenuItem(org.fossify.commons.R.string.more_fossify_apps) {
                    expanded = false
                    onMoreApps()
                }
            }
        }
    }
}

@Composable
private fun CalculatorMenuItem(
    textRes: Int,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(stringResource(textRes)) },
        onClick = onClick,
    )
}

@Composable
private fun CalculatorContent(
    scientific: Boolean,
    onDismissHistory: () -> Unit,
    state: CalculatorState,
    history: List<HistoryItem>,
    showHistory: Boolean,
    formatter: CalculatorNumberFormatter,
    display: @Composable (Modifier, Boolean) -> Unit,
    vibrateOnButtonPress: Boolean,
    onAction: (CalculatorAction) -> Unit,
    onUseHistoryExpression: (HistoryItem) -> Unit,
    onInsertHistoryResult: (HistoryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val keyFeedback = {
        if (vibrateOnButtonPress) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
    val dispatch: (CalculatorAction) -> Unit = { action ->
        keyFeedback()
        onAction(action)
    }
    BoxWithConstraints(modifier = modifier) {
        if (maxWidth >= 600.dp || maxWidth >= 480.dp && maxWidth > maxHeight) {
            WideCalculatorContent(
                state = state,
                history = history,
                showHistory = showHistory,
                formatter = formatter,
                display = display,
                scientific = scientific,
                dispatch = dispatch,
                onLocalKey = keyFeedback,
                onUseHistoryExpression = onUseHistoryExpression,
                onInsertHistoryResult = onInsertHistoryResult,
                compactDisplay = maxHeight < 560.dp,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            StackedCalculatorContent(
                onDismissHistory = onDismissHistory,
                state = state,
                history = history,
                showHistory = showHistory,
                formatter = formatter,
                display = display,
                scientific = scientific,
                dispatch = dispatch,
                onLocalKey = keyFeedback,
                availableHeight = maxHeight,
                availableWidth = maxWidth,
                onUseHistoryExpression = onUseHistoryExpression,
                onInsertHistoryResult = onInsertHistoryResult,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private enum class HistoryPosition { Closed, Peek, Expanded }

@Composable
private fun StackedCalculatorContent(
    onDismissHistory: () -> Unit,
    state: CalculatorState,
    history: List<HistoryItem>,
    showHistory: Boolean,
    formatter: CalculatorNumberFormatter,
    display: @Composable (Modifier, Boolean) -> Unit,
    scientific: Boolean,
    dispatch: (CalculatorAction) -> Unit,
    onLocalKey: () -> Unit,
    availableHeight: Dp,
    availableWidth: Dp,
    onUseHistoryExpression: (HistoryItem) -> Unit,
    onInsertHistoryResult: (HistoryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val compactDisplay = availableHeight < 680.dp
    val innerHeight = (availableHeight - 12.dp).coerceAtLeast(0.dp)
    val keypadWidth = (availableWidth - 20.dp).coerceAtLeast(0.dp)
    val preferredKeypadHeight = maxOf(basicGridHeight(keypadWidth), gridSize(8, 48.dp))
    val minimumDisplayHeight = if (compactDisplay) 128.dp else 182.dp
    val maximumDisplayHeight = if (compactDisplay) 210.dp else 320.dp
    val displayHeight = (innerHeight - preferredKeypadHeight)
        .coerceIn(minimumDisplayHeight, maximumDisplayHeight)
        .coerceAtMost(innerHeight)
    val minimumKeypadHeight = gridSize(5, 48.dp)
    val handleHeight = 32.dp
    val openDisplayHeight = displayHeight.coerceAtMost(if (compactDisplay) 104.dp else 180.dp)
    val expandedHeight = innerHeight - openDisplayHeight
    val peekHeight = (expandedHeight - minimumKeypadHeight).coerceIn(112.dp, 176.dp)
        .coerceAtMost(expandedHeight * 0.65f)
    val density = LocalDensity.current
    val drag = remember {
        AnchoredDraggableState(if (showHistory) HistoryPosition.Peek else HistoryPosition.Closed)
    }
    val anchors = remember(density, peekHeight, expandedHeight) {
        with(density) {
            DraggableAnchors {
                HistoryPosition.Closed at 0f
                HistoryPosition.Peek at peekHeight.toPx()
                HistoryPosition.Expanded at expandedHeight.toPx()
            }
        }
    }
    SideEffect { drag.updateAnchors(anchors) }
    val animation = tween<Float>(durationMillis = 220, easing = FastOutSlowInEasing)
    val fling = AnchoredDraggableDefaults.flingBehavior(state = drag, animationSpec = animation)
    val scope = rememberCoroutineScope()
    LaunchedEffect(showHistory) {
        drag.animateTo(if (showHistory) HistoryPosition.Peek else HistoryPosition.Closed, animation)
    }
    val dismissHistory by rememberUpdatedState(onDismissHistory)
    LaunchedEffect(drag.settledValue) {
        if (drag.settledValue == HistoryPosition.Closed && showHistory) dismissHistory()
    }
    val historyHeight = with(density) { drag.offset.takeUnless { it.isNaN() }?.toDp() ?: 0.dp }
    val progress = if (peekHeight > 0.dp) (historyHeight / peekHeight).coerceIn(0f, 1f) else 0f
    val fieldHeight = lerp(displayHeight, openDisplayHeight, progress)
    val keypadHeight = innerHeight - historyHeight - fieldHeight
    Column(modifier = modifier.padding(vertical = 6.dp)) {
        if (showHistory || historyHeight > 0.dp) {
            CalculatorHistory(
                history = history,
                formatter = formatter,
                onUseExpression = onUseHistoryExpression,
                onInsertResult = onInsertHistoryResult,
                modifier = Modifier
                    .fillMaxWidth()
                    .height((historyHeight - handleHeight).coerceAtLeast(0.dp))
                    .clipToBounds()
                    .wrapContentHeight(Alignment.Bottom, unbounded = true)
                    .height((maxOf(historyHeight, peekHeight) - handleHeight).coerceAtLeast(0.dp)),
            )
            val expanded = drag.targetValue == HistoryPosition.Expanded
            HistoryHandle(
                expanded = expanded,
                onClick = {
                    val target = if (expanded) HistoryPosition.Peek else HistoryPosition.Expanded
                    scope.launch { drag.animateTo(target, animation) }
                },
                modifier = Modifier
                    .height(minOf(historyHeight, handleHeight))
                    .anchoredDraggable(drag, Orientation.Vertical, flingBehavior = fling),
            )
        }
        display(Modifier
            .height(fieldHeight)
            .padding(horizontal = 10.dp, vertical = 6.dp), compactDisplay)
        LeftToRight {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(keypadHeight.coerceAtLeast(0.dp))
                    .padding(horizontal = 10.dp)
                    .clipToBounds()
                    .verticalScroll(rememberScrollState()),
            ) {
                CalculatorKeypad(
                    state = state,
                    scientific = scientific,
                    decimalSeparator = formatter.decimalSeparator,
                    onAction = dispatch,
                    onLocalKey = onLocalKey,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxOf(keypadHeight, minimumKeypadHeight))
                        .clipToBounds(),
                )
            }
        }
    }
}

@Composable
private fun WideCalculatorContent(
    state: CalculatorState,
    history: List<HistoryItem>,
    showHistory: Boolean,
    formatter: CalculatorNumberFormatter,
    display: @Composable (Modifier, Boolean) -> Unit,
    scientific: Boolean,
    dispatch: (CalculatorAction) -> Unit,
    onLocalKey: () -> Unit,
    onUseHistoryExpression: (HistoryItem) -> Unit,
    onInsertHistoryResult: (HistoryItem) -> Unit,
    compactDisplay: Boolean,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val contentWidth = (maxWidth - 30.dp).coerceAtLeast(1.dp)
        val keypadFraction = if (compactDisplay) {
            (440f / contentWidth.value).coerceIn(0.6f, 0.76f)
        } else {
            0.5f
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Absolute.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f - keypadFraction)
                    .fillMaxHeight(),
            ) {
                if (showHistory) {
                    CalculatorHistory(
                        history = history,
                        formatter = formatter,
                        onUseExpression = onUseHistoryExpression,
                        onInsertResult = onInsertHistoryResult,
                        modifier = Modifier
                            .weight(0.52f)
                            .padding(bottom = 6.dp),
                    )
                }
                display(Modifier.weight(if (showHistory) 0.48f else 1f), compactDisplay)
            }
            LeftToRight {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(keypadFraction)
                        .fillMaxHeight(),
                ) {
                    val rowCount = if (compactDisplay) 4 else if (scientific) 8 else 5
                    val keypadHeight = maxOf(maxHeight, gridSize(rowCount, 48.dp))
                    Box(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        CalculatorKeypad(
                            state = state,
                            scientific = scientific,
                            decimalSeparator = formatter.decimalSeparator,
                            onAction = dispatch,
                            onLocalKey = onLocalKey,
                            horizontalScientificLayout = compactDisplay,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(keypadHeight),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeftToRight(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)
}
