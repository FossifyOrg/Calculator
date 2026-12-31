package org.fossify.math.helpers.converters

import org.fossify.math.R
import java.math.BigDecimal

object VolumeConverter : Converter {
    override val nameResId: Int = R.string.unit_volume
    override val imageResId: Int = R.drawable.ic_drop_vector
    override val key: String = "VolumeConverter"

    enum class Unit(
        override val nameResId: Int,
        override val symbolResId: Int,
        override val factor: BigDecimal,
    ) : Converter.Unit {
        CubicMeter(
            nameResId = R.string.unit_volume_cubic_meter,
            symbolResId = R.string.unit_volume_cubic_meter_symbol,
            factor = BigDecimal.ONE,
        ),
        CubicDecimeter(
            nameResId = R.string.unit_volume_cubic_decimeter,
            symbolResId = R.string.unit_volume_cubic_decimeter_symbol,
            factor = BigDecimal("0.001"),
        ),
        CubicCentimeter(
            nameResId = R.string.unit_volume_cubic_centimeter,
            symbolResId = R.string.unit_volume_cubic_centimeter_symbol,
            factor = BigDecimal("0.000001"),
        ),
        CubicMillimeter(
            nameResId = R.string.unit_volume_cubic_millimeter,
            symbolResId = R.string.unit_volume_cubic_millimeter_symbol,
            factor = BigDecimal("0.000000001"),
        ),
        Liter(
            nameResId = R.string.unit_volume_liter,
            symbolResId = R.string.unit_volume_liter_symbol,
            factor = BigDecimal("0.001"),
        ),
        Deciliter(
            nameResId = R.string.unit_volume_deciliter,
            symbolResId = R.string.unit_volume_deciliter_symbol,
            factor = BigDecimal("0.0001"),
        ),
        Centiliter(
            nameResId = R.string.unit_volume_centiliter,
            symbolResId = R.string.unit_volume_centiliter_symbol,
            factor = BigDecimal("0.00001"),
        ),
        Milliliter(
            nameResId = R.string.unit_volume_milliliter,
            symbolResId = R.string.unit_volume_milliliter_symbol,
            factor = BigDecimal("0.000001"),
        ),
        AcreFoot(
            nameResId = R.string.unit_volume_acre_foot,
            symbolResId = R.string.unit_volume_acre_foot_symbol,
            factor = BigDecimal("1233.48183754752"),
        ),
        CubicFoot(
            nameResId = R.string.unit_volume_cubic_foot,
            symbolResId = R.string.unit_volume_cubic_foot_symbol,
            factor = BigDecimal("0.028316846592"),
        ),
        CubicInch(
            nameResId = R.string.unit_volume_cubic_inch,
            symbolResId = R.string.unit_volume_cubic_inch_symbol,
            factor = BigDecimal("0.000016387064"),
        ),
        BarrelUS(
            nameResId = R.string.unit_volume_barrel_us,
            symbolResId = R.string.unit_volume_barrel_us_symbol,
            factor = BigDecimal("0.119240471196"),
        ),
        GallonUS(
            nameResId = R.string.unit_volume_gallon_us,
            symbolResId = R.string.unit_volume_gallon_us_symbol,
            factor = BigDecimal("0.003785411784"),
        ),
        QuartUS(
            nameResId = R.string.unit_volume_quart_us,
            symbolResId = R.string.unit_volume_quart_us_symbol,
            factor = BigDecimal("0.000946352946"),
        ),
        PintUS(
            nameResId = R.string.unit_volume_pint_us,
            symbolResId = R.string.unit_volume_pint_us_symbol,
            factor = BigDecimal("0.000473176473"),
        ),
        LegalCupUS(
            nameResId = R.string.unit_volume_legal_cup_us,
            symbolResId = R.string.unit_volume_legal_cup_us_symbol,
            factor = BigDecimal("0.00024"),
        ),
        CustomaryCupUS(
            nameResId = R.string.unit_volume_customary_cup_us,
            symbolResId = R.string.unit_volume_customary_cup_us_symbol,
            factor = BigDecimal("0.0002365882365"),
        ),
        GillUS(
            nameResId = R.string.unit_volume_gill_us,
            symbolResId = R.string.unit_volume_gill_us_symbol,
            factor = BigDecimal("0.00011829411825"),
        ),
        FluidOunceUS(
            nameResId = R.string.unit_volume_fluid_ounce_us,
            symbolResId = R.string.unit_volume_fluid_ounce_us_symbol,
            factor = BigDecimal("0.0000295735295625"),
        ),
        BarrelImperial(
            nameResId = R.string.unit_volume_barrel_imperial,
            symbolResId = R.string.unit_volume_barrel_imperial_symbol,
            factor = BigDecimal("0.16365924"),
        ),
        GallonImperial(
            nameResId = R.string.unit_volume_gallon_imperial,
            symbolResId = R.string.unit_volume_gallon_imperial_symbol,
            factor = BigDecimal("0.00454609"),
        ),
        QuartImperial(
            nameResId = R.string.unit_volume_quart_imperial,
            symbolResId = R.string.unit_volume_quart_imperial_symbol,
            factor = BigDecimal("0.0011365225"),
        ),
        PintImperial(
            nameResId = R.string.unit_volume_pint_imperial,
            symbolResId = R.string.unit_volume_pint_imperial_symbol,
            factor = BigDecimal("0.00056826125"),
        ),
        GillImperial(
            nameResId = R.string.unit_volume_gill_imperial,
            symbolResId = R.string.unit_volume_gill_imperial_symbol,
            factor = BigDecimal("0.0001420653125"),
        ),
        FluidOunceImperial(
            nameResId = R.string.unit_volume_fluid_ounce_imperial,
            symbolResId = R.string.unit_volume_fluid_ounce_imperial_symbol,
            factor = BigDecimal("0.0000284130625"),
        ),
    }

    override val units = Unit.entries
    override val defaultTopUnit: Unit = Unit.Liter
    override val defaultBottomUnit: Unit = Unit.CubicMeter
}
