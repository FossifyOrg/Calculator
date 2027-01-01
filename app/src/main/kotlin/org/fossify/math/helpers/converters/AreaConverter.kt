package org.fossify.math.helpers.converters

import org.fossify.math.R
import java.math.BigDecimal

object AreaConverter : Converter {
    override val nameResId: Int = R.string.unit_area
    override val imageResId: Int = R.drawable.ic_box_vector
    override val key: String = "AreaConverter"

    enum class Unit(
        override val nameResId: Int,
        override val symbolResId: Int,
        override val factor: BigDecimal,
    ) : Converter.Unit {
        SquareKilometer(
            nameResId = R.string.unit_area_square_kilometer,
            symbolResId = R.string.unit_area_square_kilometer_symbol,
            factor = BigDecimal("1000000"),
        ),
        SquareMeter(
            nameResId = R.string.unit_area_square_meter,
            symbolResId = R.string.unit_area_square_meter_symbol,
            factor = BigDecimal.ONE,
        ),
        SquareCentimeter(
            nameResId = R.string.unit_area_square_centimeter,
            symbolResId = R.string.unit_area_square_centimeter_symbol,
            factor = BigDecimal("0.0001"),
        ),
        SquareMillimeter(
            nameResId = R.string.unit_area_square_millimeter,
            symbolResId = R.string.unit_area_square_millimeter_symbol,
            factor = BigDecimal("0.000001"),
        ),
        SquareMile(
            nameResId = R.string.unit_area_square_mile,
            symbolResId = R.string.unit_area_square_mile_symbol,
            factor = BigDecimal("2589988.110336"),
        ),
        SquareYard(
            nameResId = R.string.unit_area_square_yard,
            symbolResId = R.string.unit_area_square_yard_symbol,
            factor = BigDecimal("0.83612736"),
        ),
        SquareFoot(
            nameResId = R.string.unit_area_square_foot,
            symbolResId = R.string.unit_area_square_foot_symbol,
            factor = BigDecimal("0.09290304"),
        ),
        SquareInch(
            nameResId = R.string.unit_area_square_inch,
            symbolResId = R.string.unit_area_square_inch_symbol,
            factor = BigDecimal("0.00064516"),
        ),
        Acre(
            nameResId = R.string.unit_area_acre,
            symbolResId = R.string.unit_area_acre_symbol,
            factor = BigDecimal("4046.8564224"),
        ),
        Hectare(
            nameResId = R.string.unit_area_hectare,
            symbolResId = R.string.unit_area_hectare_symbol,
            factor = BigDecimal("10000"),
        ),
    }

    override val units = Unit.entries
    override val defaultTopUnit: Unit = Unit.SquareKilometer
    override val defaultBottomUnit: Unit = Unit.SquareMeter
}
