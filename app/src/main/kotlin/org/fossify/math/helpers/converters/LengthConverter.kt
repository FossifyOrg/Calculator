package org.fossify.math.helpers.converters

import org.fossify.math.R
import java.math.BigDecimal

object LengthConverter : Converter {
    override val nameResId: Int = R.string.unit_length
    override val imageResId: Int = R.drawable.ic_height_vector
    override val key: String = "LengthConverter"

    enum class Unit(
        override val nameResId: Int,
        override val symbolResId: Int,
        override val factor: BigDecimal,
    ) : Converter.Unit {
        Kilometer(
            nameResId = R.string.unit_length_kilometer,
            symbolResId = R.string.unit_length_kilometer_symbol,
            factor = BigDecimal("1000"),
        ),
        Meter(
            nameResId = R.string.unit_length_meter,
            symbolResId = R.string.unit_length_meter_symbol,
            factor = BigDecimal.ONE,
        ),
        Centimeter(
            nameResId = R.string.unit_length_centimeter,
            symbolResId = R.string.unit_length_centimeter_symbol,
            factor = BigDecimal("0.01"),
        ),
        Millimeter(
            nameResId = R.string.unit_length_millimeter,
            symbolResId = R.string.unit_length_millimeter_symbol,
            factor = BigDecimal("0.001"),
        ),
        Micrometer(
            nameResId = R.string.unit_length_micrometer,
            symbolResId = R.string.unit_length_micrometer_symbol,
            factor = BigDecimal("0.000001"),
        ),
        Nanometer(
            nameResId = R.string.unit_length_nanometer,
            symbolResId = R.string.unit_length_nanometer_symbol,
            factor = BigDecimal("0.000000001"),
        ),
        Angstrom(
            nameResId = R.string.unit_length_angstrom,
            symbolResId = R.string.unit_length_angstrom_symbol,
            factor = BigDecimal("0.0000000001"),
        ),
        Mile(
            nameResId = R.string.unit_length_mile,
            symbolResId = R.string.unit_length_mile_symbol,
            factor = BigDecimal("1609.344"),
        ),
        Yard(
            nameResId = R.string.unit_length_yard,
            symbolResId = R.string.unit_length_yard_symbol,
            factor = BigDecimal("0.9144"),
        ),
        Foot(
            nameResId = R.string.unit_length_foot,
            symbolResId = R.string.unit_length_foot_symbol,
            factor = BigDecimal("0.3048"),
        ),
        Inch(
            nameResId = R.string.unit_length_inch,
            symbolResId = R.string.unit_length_inch_symbol,
            factor = BigDecimal("0.0254"),
        ),
        Fathom(
            nameResId = R.string.unit_length_fathom,
            symbolResId = R.string.unit_length_fathom_symbol,
            factor = BigDecimal("1.8288"),
        ),
        NauticalMile(
            nameResId = R.string.unit_length_nautical_mile,
            symbolResId = R.string.unit_length_nautical_mile_symbol,
            factor = BigDecimal("1852"),
        ),
        AstronomicalUnit(
            nameResId = R.string.unit_length_astronomical_unit,
            symbolResId = R.string.unit_length_astronomical_unit_symbol,
            factor = BigDecimal("149597870700"),
        ),
        Parsec(
            nameResId = R.string.unit_length_parsec,
            symbolResId = R.string.unit_length_parsec_symbol,
            factor = BigDecimal("30856775814913673"),
        ),
        LightYear(
            nameResId = R.string.unit_length_light_year,
            symbolResId = R.string.unit_length_light_year_symbol,
            factor = BigDecimal("9460730472580800"),
        ),
    }

    override val units = Unit.entries
    override val defaultTopUnit: Unit = Unit.Kilometer
    override val defaultBottomUnit: Unit = Unit.Meter
}
