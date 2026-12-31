package org.fossify.math.helpers.converters

import org.fossify.math.R
import org.fossify.math.helpers.MATH_CONTEXT
import java.math.BigDecimal

object TemperatureConverter : Converter {
    override val nameResId: Int = R.string.unit_temperature
    override val imageResId: Int = R.drawable.ic_thermostat_vector
    override val key: String = "TemperatureConverter"

    enum class Unit(
        override val nameResId: Int,
        override val symbolResId: Int,
        override val factor: BigDecimal,
    ) : Converter.Unit {
        Celsius(
            nameResId = R.string.unit_temperature_celsius,
            symbolResId = R.string.unit_temperature_celsius_symbol,
            factor = BigDecimal.ONE,
        ) {
            private val KELVIN_OFFSET = BigDecimal("273.15")

            override fun toBase(value: BigDecimal): BigDecimal =
                value.add(KELVIN_OFFSET, MATH_CONTEXT)

            override fun fromBase(value: BigDecimal): BigDecimal =
                value.subtract(KELVIN_OFFSET, MATH_CONTEXT)
        },
        Fahrenheit(
            nameResId = R.string.unit_temperature_fahrenheit,
            symbolResId = R.string.unit_temperature_fahrenheit_symbol,
            factor = BigDecimal("1.8"),
        ) {
            private val RANKINE_OFFSET = BigDecimal("459.67")

            override fun toBase(value: BigDecimal): BigDecimal =
                value.add(RANKINE_OFFSET, MATH_CONTEXT).divide(factor, MATH_CONTEXT)

            override fun fromBase(value: BigDecimal): BigDecimal =
                value.multiply(factor, MATH_CONTEXT).subtract(RANKINE_OFFSET, MATH_CONTEXT)
        },
        Rankine(
            nameResId = R.string.unit_temperature_rankine,
            symbolResId = R.string.unit_temperature_rankine_symbol,
            factor = BigDecimal("5").divide(BigDecimal("9"), MATH_CONTEXT),
        ),
        Kelvin(
            nameResId = R.string.unit_temperature_kelvin,
            symbolResId = R.string.unit_temperature_kelvin_symbol,
            factor = BigDecimal.ONE,
        ),
    }

    override val units = Unit.entries
    override val defaultTopUnit: Unit = Unit.Celsius
    override val defaultBottomUnit: Unit = Unit.Kelvin
}
