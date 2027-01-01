package org.fossify.math.helpers.converters

import org.fossify.math.R
import java.math.BigDecimal

object MassConverter : Converter {
    override val nameResId: Int = R.string.unit_mass
    override val imageResId: Int = R.drawable.ic_scale_vector
    override val key: String = "MassConverter"

    enum class Unit(
        override val nameResId: Int,
        override val symbolResId: Int,
        override val factor: BigDecimal,
    ) : Converter.Unit {
        Gram(
            nameResId = R.string.unit_mass_gram,
            symbolResId = R.string.unit_mass_gram_symbol,
            factor = BigDecimal("0.001"),
        ),
        Kilogram(
            nameResId = R.string.unit_mass_kilogram,
            symbolResId = R.string.unit_mass_kilogram_symbol,
            factor = BigDecimal.ONE,
        ),
        Milligram(
            nameResId = R.string.unit_mass_milligram,
            symbolResId = R.string.unit_mass_milligram_symbol,
            factor = BigDecimal("0.000001"),
        ),
        Microgram(
            nameResId = R.string.unit_mass_microgram,
            symbolResId = R.string.unit_mass_microgram_symbol,
            factor = BigDecimal("0.000000001"),
        ),
        Tonne(
            nameResId = R.string.unit_mass_tonne,
            symbolResId = R.string.unit_mass_tonne_symbol,
            factor = BigDecimal("1000"),
        ),
        Pound(
            nameResId = R.string.unit_mass_pound,
            symbolResId = R.string.unit_mass_pound_symbol,
            factor = BigDecimal("0.45359237"),
        ),
        Ounce(
            nameResId = R.string.unit_mass_ounce,
            symbolResId = R.string.unit_mass_ounce_symbol,
            factor = BigDecimal("0.028349523125"),
        ),
        Grain(
            nameResId = R.string.unit_mass_grain,
            symbolResId = R.string.unit_mass_grain_symbol,
            factor = BigDecimal("0.00006479891"),
        ),
        Dram(
            nameResId = R.string.unit_mass_dram,
            symbolResId = R.string.unit_mass_dram_symbol,
            factor = BigDecimal("0.0017718451953125"),
        ),
        Stone(
            nameResId = R.string.unit_mass_stone,
            symbolResId = R.string.unit_mass_stone_symbol,
            factor = BigDecimal("6.35029318"),
        ),
        LongTon(
            nameResId = R.string.unit_mass_long_ton,
            symbolResId = R.string.unit_mass_long_ton_symbol,
            factor = BigDecimal("1016.0469088"),
        ),
        ShortTon(
            nameResId = R.string.unit_mass_short_ton,
            symbolResId = R.string.unit_mass_short_ton_symbol,
            factor = BigDecimal("907.18474"),
        ),
        Carat(
            nameResId = R.string.unit_mass_carat,
            symbolResId = R.string.unit_mass_carat_symbol,
            factor = BigDecimal("0.0002"),
        ),
    }

    override val units = Unit.entries
    override val defaultTopUnit: Unit = Unit.Pound
    override val defaultBottomUnit: Unit = Unit.Kilogram
}
