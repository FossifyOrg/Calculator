package org.fossify.math.domain

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.fossify.math.helpers.converters.AreaConverter
import org.fossify.math.helpers.converters.DataConverter
import org.fossify.math.helpers.converters.EnergyConverter
import org.fossify.math.helpers.converters.Converter
import org.fossify.math.helpers.converters.LengthConverter
import org.fossify.math.helpers.converters.MassConverter
import org.fossify.math.helpers.converters.PressureConverter
import org.fossify.math.helpers.converters.SpeedConverter
import org.fossify.math.helpers.converters.TemperatureConverter
import org.fossify.math.helpers.converters.TimeConverter
import org.fossify.math.helpers.converters.VolumeConverter

class UnitConverterReducerTest {
    private val reducer = UnitConverterReducer()

    @Test
    fun initialBottomInputKeepsTypedZerosAndSelection() {
        val state = reducer.initialState(
            value = "12.00",
            source = ConverterSource.BOTTOM,
            selection = TextSelection(1, 4),
        )
        assertEquals("12.00", state.bottomValue)
        assertEquals(TextSelection(1, 4), state.bottomSelection)
        assertEquals(ConverterSource.BOTTOM, state.source)
        assertEquals("0.012", state.topValue)
    }

    @Test
    fun oversizedPastePreservesTheInputAndCanBeCorrected() {
        val initial = reducer.initialState(
            LengthConverter, LengthConverter.Unit.Meter, LengthConverter.Unit.Centimeter, "12",
        )
        val rejected = reducer.editTop(initial, "9".repeat(MAX_NUMERIC_INPUT_LENGTH + 1))
        assertEquals("12", rejected.topValue)
        assertEquals(ConverterError.INVALID_NUMBER, rejected.error)

        val corrected = reducer.editTop(rejected, "24")
        assertNull(corrected.error)
        assertEquals("24", corrected.topValue)
        assertEquals("2400", corrected.bottomValue)
    }

    @Test
    fun converterAcceptsLocalizedAndForeignDecimals() {
        fun german(input: String) = canonicalizeConverterEditorInput(input, CalculatorNumberFormatter(',', '.'))

        assertEquals("1234.56", canonicalizeConverterEditorInput("1.234,56"))
        assertEquals("1234.56", german("1,234.56"))
        assertEquals("1.56", german("1,56"))
        assertEquals("1234.5", german("1.234,5"))
        assertEquals("1234.5", german("1234.5"))
        assertEquals("0.123", german("0.123"))
        assertEquals("1234.567", german("1234.567"))
        assertEquals("1234567.89", german("12,34,567.89"))
        val french = CalculatorNumberFormatter(',', '\u202F')
        assertEquals("-1234.5", canonicalizeConverterEditorInput("\u061C-1\u202F234,5", french))
        assertEquals("2×3÷4×5", canonicalizeConverterEditorInput("2*3/4x5"))
        val mixed = reducer.initialState(value = canonicalizeConverterEditorInput("1 1/2"))
        assertEquals("1500", reducer.evaluate(mixed).output)
    }

    @Test
    fun convertsInEitherDirectionAndSwapKeepsTheInputInPlace() {
        var state = reducer.initialState(LengthConverter, LengthConverter.Unit.Meter, LengthConverter.Unit.Foot, "1")
        assertEquals("3.28083989501312", state.bottomValue)
        val feet = reducer.selectSource(state, ConverterSource.BOTTOM)
        val divide = reducer.key(feet, CalculatorAction.Operator("÷"))
        val half = reducer.key(divide, CalculatorAction.Digit(2))
        assertEquals("0.5", reducer.key(half, CalculatorAction.Equals).topValue)
        val cm = reducer.selectTopUnit(feet, LengthConverter.Unit.Centimeter)
        assertEquals("100", cm.topValue)
        assertEquals("100", reducer.key(cm, CalculatorAction.Equals).topValue)

        state = reducer.key(state, CalculatorAction.Operator("+"))
        state = reducer.evaluate(reducer.key(state, CalculatorAction.Digit(2)))
        assertEquals("9.84251968503937", state.bottomValue)
        state = reducer.selectSource(state, ConverterSource.BOTTOM)
        assertEquals("1+2", state.topValue)
        assertEquals("1+2", reducer.selectSource(state, ConverterSource.TOP).inputValue)

        state = reducer.editBottom(state, "6.561679790026247")
        assertTrue(state.topValue.toBigDecimal().subtract(BigDecimal("2")).abs() < BigDecimal("1E-14"))

        val swapped = reducer.swap(state)
        assertEquals(state.bottomValue, swapped.bottomValue)
        assertEquals(ConverterSource.BOTTOM, swapped.source)
        assertEquals("21.5278208334194", swapped.topValue)
    }

    @Test
    fun convertsKnownQuantitiesAcrossUnitTypes() {
        assertConversion(LengthConverter, LengthConverter.Unit.Fathom, LengthConverter.Unit.Meter, "1.8288")
        assertConversion(
            VolumeConverter, VolumeConverter.Unit.FluidOunceUS, VolumeConverter.Unit.Milliliter, "29.5735295625",
        )
        assertConversion(MassConverter, MassConverter.Unit.Carat, MassConverter.Unit.Gram, "0.2")
        assertConversion(AreaConverter, AreaConverter.Unit.Acre, AreaConverter.Unit.SquareMeter, "4046.8564224")
        assertConversion(
            TemperatureConverter, TemperatureConverter.Unit.Fahrenheit, TemperatureConverter.Unit.Celsius,
            expected = "0", input = "32",
        )
        assertConversion(
            TemperatureConverter, TemperatureConverter.Unit.Rankine, TemperatureConverter.Unit.Fahrenheit,
            expected = "0", input = "459.67",
        )
        assertConversion(TimeConverter, TimeConverter.Unit.Day, TimeConverter.Unit.Second, "86400")
        assertConversion(SpeedConverter, SpeedConverter.Unit.MilePerHour, SpeedConverter.Unit.MeterPerSecond, "0.44704")
        assertConversion(PressureConverter, PressureConverter.Unit.Atmosphere, PressureConverter.Unit.Pascal, "101325")
        assertConversion(PressureConverter, PressureConverter.Unit.Atmosphere, PressureConverter.Unit.Torr, "760")
        assertConversion(EnergyConverter, EnergyConverter.Unit.KilowattHour, EnergyConverter.Unit.Joule, "3600000")
    }

    @Test
    fun distinguishesDecimalAndBinaryDataUnits() {
        assertConversion(DataConverter, DataConverter.Unit.Megabyte, DataConverter.Unit.Byte, "1000000")
        assertConversion(DataConverter, DataConverter.Unit.Mebibyte, DataConverter.Unit.Byte, "1048576")
        assertConversion(DataConverter, DataConverter.Unit.Byte, DataConverter.Unit.Bit, "8")
        assertConversion(DataConverter, DataConverter.Unit.Pebibyte, DataConverter.Unit.Byte, "1125899906842624")
        assertConversion(DataConverter, DataConverter.Unit.Gibibit, DataConverter.Unit.Gigabit, "1.073741824")

        val data = reducer.initialState(DataConverter, DataConverter.Unit.Pebibyte, DataConverter.Unit.Kilobyte, "1")
        val kilobytes = reducer.selectSource(data, ConverterSource.BOTTOM)
        assertEquals("1125899906842624", reducer.selectTopUnit(kilobytes, DataConverter.Unit.Byte).topValue)
    }

    private fun assertConversion(
        converter: Converter,
        from: Converter.Unit,
        to: Converter.Unit,
        expected: String,
        input: String = "1",
    ) {
        val state = reducer.initialState(converter, from, to, input)
        assertEquals("$input ${from.name} to ${to.name}", expected, state.bottomValue)
    }

    @Test
    fun reportsBelowAbsoluteZeroInsteadOfSilentlyClampingInput() {
        var state = reducer.initialState(
            TemperatureConverter,
            TemperatureConverter.Unit.Celsius,
            TemperatureConverter.Unit.Kelvin,
        )
        state = reducer.editTop(state, "-273.16")
        assertEquals(ConverterError.BELOW_ABSOLUTE_ZERO, state.error)
        assertEquals("", state.bottomValue)
        val switched = reducer.selectSource(state, ConverterSource.BOTTOM)
        assertNull(switched.error)
        assertEquals("-273.15", switched.topValue)

        state = reducer.editTop(state, "-273.15")
        assertNull(state.error)
        assertEquals("0", state.bottomValue)
    }

    @Test
    fun freshInputReplacesZeroAndSwapReversesTheRate() {
        val initial = reducer.initialState()
        val five = reducer.key(initial, CalculatorAction.Digit(5))
        assertEquals("5", five.topValue)
        assertEquals("5000", five.bottomValue)
        val swapped = reducer.swap(five)
        assertEquals("5", swapped.topValue)
        assertEquals("0.005", swapped.bottomValue)
    }

    @Test
    fun keypadContinuesAnExactResultUntilANewNumberStarts() {
        var state = reducer.initialState(value = "1÷3")
        state = reducer.key(state, CalculatorAction.Equals)
        state = reducer.selectSource(state, ConverterSource.BOTTOM)
        state = reducer.selectSource(state, ConverterSource.TOP)
        state = reducer.key(state, CalculatorAction.Operator("×"))
        state = reducer.key(state, CalculatorAction.Digit(3))
        state = reducer.key(state, CalculatorAction.Equals)
        assertEquals("1", state.topValue)
        assertEquals("2", reducer.key(state, CalculatorAction.Digit(2)).topValue)
    }

    @Test
    fun clearingTemperatureConvertsZeroInTheActiveUnit() {
        val state = reducer.initialState(TemperatureConverter, value = "25")
        val cleared = reducer.key(state, CalculatorAction.Clear)
        assertEquals("273.15", cleared.bottomValue)
        assertEquals("0", reducer.selectSource(cleared, ConverterSource.BOTTOM).topValue)
        val bottom = reducer.editBottom(state, "300")
        assertEquals("-273.15", reducer.key(bottom, CalculatorAction.Clear).topValue)
    }

    @Test
    fun partialInputDoesNotFlashAnError() {
        val partial = reducer.editTop(reducer.initialState(), "-")
        assertNull(partial.error)
        var state = reducer.evaluate(partial)
        assertNull(state.error)
        assertEquals("", state.bottomValue)

        val other = reducer.selectSource(state, ConverterSource.BOTTOM)
        assertEquals("", reducer.selectSource(other, ConverterSource.TOP).bottomValue)

        state = reducer.evaluate(reducer.editTop(state, "2^3"))
        assertEquals("8000", state.bottomValue)
        assertEquals(state.bottomValue, reducer.key(state, CalculatorAction.Equals).bottomValue)
        state = reducer.evaluate(reducer.editTop(state, "not a number"))
        assertEquals(ConverterError.INVALID_NUMBER, state.error)
    }

    @Test
    fun converterKeysAreUniqueAndDefaultsAreAvailable() {
        assertEquals(Converter.ALL.size, Converter.ALL.map { it.key }.toSet().size)
        Converter.ALL.forEach { converter ->
            assertTrue(converter.defaultTopUnit in converter.units)
            assertTrue(converter.defaultBottomUnit in converter.units)
            assertTrue(converter.defaultTopUnit != converter.defaultBottomUnit)
        }
    }

    @Test
    fun selectingTheOtherSideUnitSwapsInsteadOfCreatingADuplicatePair() {
        val state = reducer.initialState(LengthConverter, LengthConverter.Unit.Meter, LengthConverter.Unit.Foot, "2")
        val selected = reducer.selectTopUnit(state, LengthConverter.Unit.Foot)

        assertEquals(LengthConverter.Unit.Foot, selected.topUnit)
        assertEquals(LengthConverter.Unit.Meter, selected.bottomUnit)
        assertEquals("2", selected.topValue)
        assertEquals("0.6096", selected.bottomValue)
    }

    @Test
    fun keypadReplacesAndDeletesSelectedDigits() {
        var state = reducer.initialState(value = "12345")
        state = reducer.editTop(state, "12345", TextSelection(1, 4))

        state = reducer.key(state, CalculatorAction.Digit(9))

        assertEquals("195", state.topValue)
        assertEquals(TextSelection(2), state.topSelection)
        assertEquals(ConverterSource.TOP, state.source)

        state = reducer.editTop(state, state.topValue, TextSelection(2, 1))
        state = reducer.key(state, CalculatorAction.Backspace)

        assertEquals("15", state.topValue)
        assertEquals(TextSelection(1), state.topSelection)
    }

    @Test
    fun keypadFollowsTheBottomFieldAfterItBecomesTheActiveSource() {
        var state = reducer.initialState(value = "1")
        state = reducer.editBottom(state, "12", TextSelection(1))

        state = reducer.key(state, CalculatorAction.Decimal)
        state = reducer.key(state, CalculatorAction.Digit(5))
        state = reducer.key(state, CalculatorAction.ToggleSign)

        assertEquals("-1.52", state.bottomValue)
        assertEquals(TextSelection(4), state.bottomSelection)
        assertEquals(ConverterSource.BOTTOM, state.source)
    }
}
