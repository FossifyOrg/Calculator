package org.fossify.math.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.fossify.math.domain.CalculatorAction
import org.fossify.math.domain.CalculatorReducer
import org.fossify.math.domain.CalculatorState
import org.fossify.math.domain.EvaluationResult
import org.fossify.math.domain.ExpressionEngine
import org.fossify.math.domain.TextSelection

class CalculatorSession internal constructor(
    private val scope: CoroutineScope,
    private val reducer: CalculatorReducer,
    private val sessions: CalculatorSessionStore,
    private val repository: HistoryRepository,
) {
    private val workerDispatcher = Dispatchers.Default.limitedParallelism(1)
    private val mutableState = MutableStateFlow(reducer.initialStateWithoutPreview())
    val state: StateFlow<CalculatorState> = mutableState.asStateFlow()
    private var previewJob: Job? = null
    private val inputOrder = Mutex()

    val history = repository.history

    private val restoration = scope.launch {
        val restored = sessions.load(reducer)
        mutableState.value = restored
        if (!restored.justEvaluated || restored.continuationExpression != null) {
            schedulePreview(restored)
        }
    }

    internal suspend fun widgetState(): CalculatorState {
        restoration.join()
        inputOrder.withLock { previewJob }?.join()
        return state.value
    }

    internal suspend fun pressWidgetButton(action: CalculatorAction) {
        processInput(action, fromWidget = true)
        previewJob?.join()
    }

    fun dispatch(action: CalculatorAction) {
        scope.launch { processInput(action) }
    }

    fun save() {
        scope.launch {
            inputOrder.withLock {
                restoration.join()
                sessions.save(state.value)
            }
        }
    }

    private suspend fun processInput(action: CalculatorAction, fromWidget: Boolean = false) {
        inputOrder.withLock {
            restoration.join()
            val current = if (fromWidget) {
                state.value.copy(selection = TextSelection(state.value.expression.length))
            } else state.value
            when (action) {
                CalculatorAction.Equals -> evaluateEquals(current)
                CalculatorAction.MemoryStore, CalculatorAction.MemoryAdd,
                CalculatorAction.MemorySubtract, CalculatorAction.MemoryClear -> {
                    val memory = runInterruptible(Dispatchers.Default) {
                        reducer.reduceWithoutPreview(current, action).memory
                    }
                    mutableState.value = state.value.copy(memory = memory)
                }

                else -> applyAction(current, action)
            }
            val finished = action == CalculatorAction.Equals || action == CalculatorAction.Clear
            if (fromWidget || finished || current.memory != state.value.memory) {
                sessions.save(state.value)
            }
        }
    }

    private suspend fun applyAction(previous: CalculatorState, action: CalculatorAction) {
        val next = if (action is CalculatorAction.InsertHistoryResult) {
            previewJob?.cancel()
            runInterruptible(workerDispatcher) { reducer.reduceWithoutPreview(previous, action) }
        } else {
            reducer.reduceWithoutPreview(previous, action)
        }
        if (action is CalculatorAction.Operator && previous.resultText != null &&
            next.expression == previous.expression + action.value
        ) {
            previewJob?.cancel()
            mutableState.value = next.copy(preview = previous.preview)
            return
        }
        mutableState.value = next
        if (previous.expression != next.expression || previous.angleUnit != next.angleUnit ||
            previous.justEvaluated != next.justEvaluated
        ) {
            schedulePreview(next)
        }
    }

    fun clearHistory() {
        scope.launch { repository.clear() }
    }

    private fun schedulePreview(snapshot: CalculatorState) {
        previewJob?.cancel()
        if (snapshot.expression.isEmpty()) return
        previewJob = scope.launch {
            val evaluated = runInterruptible(workerDispatcher) {
                val source = snapshot.continuationExpression
                if (source == null) reducer.refreshPreview(snapshot) else {
                    val unit = snapshot.continuationAngleUnit ?: snapshot.angleUnit
                    val result = ExpressionEngine.evaluate(source, unit)
                    if (result is EvaluationResult.Success) snapshot.copy(preview = result) else snapshot
                }
            }
            mutableState.value = state.value.withPreviewFrom(evaluated)
        }
    }

    private suspend fun evaluateEquals(current: CalculatorState) {
        previewJob?.cancel()
        val evaluated = runInterruptible(workerDispatcher) {
            reducer.reduce(current, CalculatorAction.Equals)
        }
        mutableState.value = evaluated.state
        evaluated.historyEntry?.let { repository.add(it) }
    }
}

private fun CalculatorState.withPreviewFrom(evaluated: CalculatorState): CalculatorState = copy(
    preview = evaluated.preview,
    error = evaluated.error,
    resultText = evaluated.resultText,
    continuationExpression = evaluated.continuationExpression,
    continuationAngleUnit = evaluated.continuationAngleUnit,
)
