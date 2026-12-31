package org.fossify.math.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.fossify.math.di.appContainer
import org.fossify.math.domain.CalculatorAction
import org.fossify.math.domain.ConverterSource
import org.fossify.math.domain.TextSelection
import org.fossify.math.domain.UnitConverterReducer
import org.fossify.math.domain.UnitConverterState
import org.fossify.math.helpers.EXTRA_CONVERTER_KEY
import org.fossify.math.helpers.converters.Converter

private const val KEY_SELECTION = "converter.selection"

class UnitConverterViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {
    private val config = application.appContainer.config
    private val reducer = UnitConverterReducer()

    private val mutableState = MutableStateFlow(loadState())
    val state: StateFlow<UnitConverterState> = mutableState.asStateFlow()
    private val inputOrder = Mutex()
    private var previewJob: Job? = null

    init {
        previewIfNeeded(state.value)
    }

    private fun loadState(): UnitConverterState {
        val key = savedStateHandle.get<String>(EXTRA_CONVERTER_KEY)
        val converter = Converter.ALL.firstOrNull { it.key == key } ?: Converter.ALL.first()
        val units = config.getLastConverterUnits(converter)
        val top = units?.topUnit ?: converter.defaultTopUnit
        val bottom = units?.bottomUnit ?: converter.defaultBottomUnit
        if (converter.key != config.lastConverter) {
            return reducer.initialState(converter, top, bottom).also(::save)
        }

        val value = config.converterValue
        return reducer.initialState(
            converter, top, bottom, value,
            equation = config.converterEquation,
            continuation = config.converterContinuation,
            source = config.converterSource,
            selection = savedStateHandle.get<IntArray>(KEY_SELECTION)?.let { TextSelection(it[0], it[1]) }
                ?: TextSelection(value.length),
        )
    }

    fun editTop(value: String, selection: TextSelection) {
        update(persist = value != state.value.topValue) { reducer.editTop(it, value, selection) }
    }

    fun editBottom(value: String, selection: TextSelection) {
        update(persist = value != state.value.bottomValue) { reducer.editBottom(it, value, selection) }
    }

    fun selectSource(source: ConverterSource) = update(persist = false) { reducer.selectSource(it, source) }

    fun selectTopUnit(unit: Converter.Unit) = update { reducer.selectTopUnit(it, unit) }

    fun selectBottomUnit(unit: Converter.Unit) = update { reducer.selectBottomUnit(it, unit) }

    fun swap() = update { reducer.swap(it) }

    fun key(action: CalculatorAction) = update { current ->
        if (action == CalculatorAction.Equals) {
            runInterruptible(Dispatchers.Default) { reducer.key(current, action) }
        } else {
            reducer.key(current, action)
        }
    }

    private fun update(persist: Boolean = true, change: suspend (UnitConverterState) -> UnitConverterState) {
        viewModelScope.launch {
            inputOrder.withLock {
                previewJob?.cancel()
                val value = change(state.value)
                mutableState.value = value
                if (persist) save(value)
                previewIfNeeded(value)
            }
        }
    }

    private fun previewIfNeeded(value: UnitConverterState) {
        if (value.output.isEmpty() && value.error == null && value.inputValue.isNotEmpty()) {
            previewJob = viewModelScope.launch {
                mutableState.value = runInterruptible(Dispatchers.Default) { reducer.evaluate(value) }
            }
        }
    }

    private fun save(value: UnitConverterState) {
        config.saveConverterState(value)
        val selection = value.input.selection
        savedStateHandle[KEY_SELECTION] = intArrayOf(selection.start, selection.end)
    }
}
