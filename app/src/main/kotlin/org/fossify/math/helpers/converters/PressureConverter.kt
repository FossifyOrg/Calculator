package org.fossify.math.helpers.converters

import org.fossify.math.R
import org.fossify.math.helpers.MATH_CONTEXT
import java.math.BigDecimal

/**
 * Base unit: pascal.
 *
 * Main references:
 * - https://en.wikipedia.org/wiki/Pascal_(unit)
 * - https://en.wikipedia.org/wiki/Bar_(unit)
 * - https://en.wikipedia.org/wiki/Atmosphere_(unit)
 * - https://en.wikipedia.org/wiki/Pounds_per_square_inch
 * - https://en.wikipedia.org/wiki/Torr
 * - https://en.wikipedia.org/wiki/Millimetre_of_mercury
 */
object PressureConverter : Converter {
    override val nameResId: Int = R.string.unit_pressure
    override val imageResId: Int = R.drawable.ic_pressure_vector
    override val key: String = "PressureConverter"

    enum class Unit(
        override val nameResId: Int,
        override val symbolResId: Int,
        override val factor: BigDecimal,
    ) : Converter.Unit {
        Pascal(
            nameResId = R.string.unit_pressure_pascal,
            symbolResId = R.string.unit_pressure_pascal_symbol,
            factor = BigDecimal.ONE,
        ),
        Kilopascal(
            nameResId = R.string.unit_pressure_kilopascal,
            symbolResId = R.string.unit_pressure_kilopascal_symbol,
            factor = BigDecimal("1000"),
        ),
        Megapascal(
            nameResId = R.string.unit_pressure_megapascal,
            symbolResId = R.string.unit_pressure_megapascal_symbol,
            factor = BigDecimal("1000000"),
        ),
        Bar(
            nameResId = R.string.unit_pressure_bar,
            symbolResId = R.string.unit_pressure_bar_symbol,
            factor = BigDecimal("100000"),
        ),
        Millibar(
            nameResId = R.string.unit_pressure_millibar,
            symbolResId = R.string.unit_pressure_millibar_symbol,
            factor = BigDecimal("100"),
        ),
        Atmosphere(
            nameResId = R.string.unit_pressure_atmosphere,
            symbolResId = R.string.unit_pressure_atmosphere_symbol,
            factor = BigDecimal("101325"),
        ),
        Psi(
            nameResId = R.string.unit_pressure_psi,
            symbolResId = R.string.unit_pressure_psi_symbol,
            factor = BigDecimal("6894.757293168"),
        ),
        Torr(
            nameResId = R.string.unit_pressure_torr,
            symbolResId = R.string.unit_pressure_torr_symbol,
            factor = Atmosphere.factor.divide(BigDecimal("760"), MATH_CONTEXT),
        ),
        MillimeterOfMercury(
            nameResId = R.string.unit_pressure_mmhg,
            symbolResId = R.string.unit_pressure_mmhg_symbol,
            factor = BigDecimal("133.322387415"),
        ),
        InchOfMercury(
            nameResId = R.string.unit_pressure_inhg,
            symbolResId = R.string.unit_pressure_inhg_symbol,
            factor = BigDecimal("3386.389"),
        ),
    }

    override val units = Unit.entries
    override val defaultTopUnit: Unit = Unit.Bar
    override val defaultBottomUnit: Unit = Unit.Psi
}
