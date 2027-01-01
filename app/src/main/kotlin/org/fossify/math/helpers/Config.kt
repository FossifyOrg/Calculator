package org.fossify.math.helpers

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.Flow
import org.fossify.commons.helpers.BaseConfig
import org.fossify.math.domain.ConverterSource
import org.fossify.math.domain.UnitConverterState
import org.fossify.math.helpers.converters.Converter
import org.fossify.math.models.ConverterUnitsState

class Config(context: Context) : BaseConfig(context) {
    companion object {
        private const val SHOW_LIVE_RESULT = "show_live_result"
        private const val LAST_CONVERTER = "last_converter"
        private const val CONVERTER_VALUE = "converter_value"
        private const val CONVERTER_EQUATION = "converter_equation"
        private const val CONVERTER_CONTINUATION = "converter_continuation"
        private const val CONVERTER_FROM_BOTTOM = "converter_from_bottom"
    }

    fun getLastConverterUnits(converter: Converter): ConverterUnitsState? {
        val stored = prefs.getString("$CONVERTER_UNITS_PREFIX.${converter.key}", null) ?: return null
        val units = stored.split(',').map { key ->
            val name = if (key == "CaratMetric") "Carat" else key
            converter.units.firstOrNull { it.name == name } ?: return null
        }
        if (units.size != 2 || units[0] == units[1]) return null
        return ConverterUnitsState(units[0], units[1])
    }

    fun saveConverterState(state: UnitConverterState) {
        prefs.edit {
            putString(LAST_CONVERTER, state.converter.key)
            putString(CONVERTER_VALUE, if (state.input.justEvaluated) state.input.resultText else state.inputValue)
            putString(CONVERTER_EQUATION, state.input.lastEquation)
            putString(CONVERTER_CONTINUATION, state.input.continuationExpression)
            putBoolean(CONVERTER_FROM_BOTTOM, state.source == ConverterSource.BOTTOM)
            putString(
                "$CONVERTER_UNITS_PREFIX.${state.converter.key}",
                "${state.topUnit.name},${state.bottomUnit.name}",
            )
        }
    }

    val preventPhoneFromSleepingFlow: Flow<Boolean> =
        ::preventPhoneFromSleeping.asFlowNonNull(emitOnCollect = true)
    val vibrateOnButtonPressFlow: Flow<Boolean> =
        ::vibrateOnButtonPress.asFlowNonNull(emitOnCollect = true)

    var showLiveResult: Boolean
        get() = prefs.getBoolean(SHOW_LIVE_RESULT, true)
        set(value) = prefs.edit { putBoolean(SHOW_LIVE_RESULT, value) }

    val showLiveResultFlow: Flow<Boolean> =
        ::showLiveResult.asFlowNonNull(emitOnCollect = true)

    val lastConverter: String
        get() = prefs.getString(LAST_CONVERTER, "LengthConverter").orEmpty()

    val converterValue: String
        get() = prefs.getString(CONVERTER_VALUE, null).orEmpty()

    val converterEquation: String?
        get() = prefs.getString(CONVERTER_EQUATION, null)

    val converterContinuation: String?
        get() = prefs.getString(CONVERTER_CONTINUATION, null)

    val converterSource: ConverterSource
        get() = if (prefs.getBoolean(CONVERTER_FROM_BOTTOM, false)) ConverterSource.BOTTOM else ConverterSource.TOP
}
