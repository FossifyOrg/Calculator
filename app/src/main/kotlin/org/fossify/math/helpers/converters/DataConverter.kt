package org.fossify.math.helpers.converters

import org.fossify.math.R
import java.math.BigDecimal

object DataConverter : Converter {
    override val nameResId = R.string.unit_data
    override val imageResId = R.drawable.ic_storage_vector
    override val key = "DataConverter"

    enum class Unit(
        override val nameResId: Int,
        override val symbolResId: Int,
        override val factor: BigDecimal,
    ) : Converter.Unit {
        Bit(
            nameResId = R.string.unit_data_bit,
            symbolResId = R.string.unit_data_bit_symbol,
            factor = BigDecimal("0.125"),
        ),
        Byte(
            nameResId = R.string.unit_data_byte,
            symbolResId = R.string.unit_data_byte_symbol,
            factor = BigDecimal.ONE,
        ),
        Kilobit(
            nameResId = R.string.unit_data_kilobit,
            symbolResId = R.string.unit_data_kilobit_symbol,
            factor = BigDecimal("125"),
        ),
        Kilobyte(
            nameResId = R.string.unit_data_kilobyte,
            symbolResId = R.string.unit_data_kilobyte_symbol,
            factor = BigDecimal("1000"),
        ),
        Megabit(
            nameResId = R.string.unit_data_megabit,
            symbolResId = R.string.unit_data_megabit_symbol,
            factor = BigDecimal("125000"),
        ),
        Megabyte(
            nameResId = R.string.unit_data_megabyte,
            symbolResId = R.string.unit_data_megabyte_symbol,
            factor = BigDecimal("1000000"),
        ),
        Gigabit(
            nameResId = R.string.unit_data_gigabit,
            symbolResId = R.string.unit_data_gigabit_symbol,
            factor = BigDecimal("125000000"),
        ),
        Gigabyte(
            nameResId = R.string.unit_data_gigabyte,
            symbolResId = R.string.unit_data_gigabyte_symbol,
            factor = BigDecimal("1000000000"),
        ),
        Terabit(
            nameResId = R.string.unit_data_terabit,
            symbolResId = R.string.unit_data_terabit_symbol,
            factor = BigDecimal("125000000000"),
        ),
        Terabyte(
            nameResId = R.string.unit_data_terabyte,
            symbolResId = R.string.unit_data_terabyte_symbol,
            factor = BigDecimal("1000000000000"),
        ),
        Petabit(
            nameResId = R.string.unit_data_petabit,
            symbolResId = R.string.unit_data_petabit_symbol,
            factor = BigDecimal("125000000000000"),
        ),
        Petabyte(
            nameResId = R.string.unit_data_petabyte,
            symbolResId = R.string.unit_data_petabyte_symbol,
            factor = BigDecimal("1000000000000000"),
        ),
        Kibibit(
            nameResId = R.string.unit_data_kibibit,
            symbolResId = R.string.unit_data_kibibit_symbol,
            factor = BigDecimal("128"),
        ),
        Kibibyte(
            nameResId = R.string.unit_data_kibibyte,
            symbolResId = R.string.unit_data_kibibyte_symbol,
            factor = BigDecimal("1024"),
        ),
        Mebibit(
            nameResId = R.string.unit_data_mebibit,
            symbolResId = R.string.unit_data_mebibit_symbol,
            factor = BigDecimal("131072"),
        ),
        Mebibyte(
            nameResId = R.string.unit_data_mebibyte,
            symbolResId = R.string.unit_data_mebibyte_symbol,
            factor = BigDecimal("1048576"),
        ),
        Gibibit(
            nameResId = R.string.unit_data_gibibit,
            symbolResId = R.string.unit_data_gibibit_symbol,
            factor = BigDecimal("134217728"),
        ),
        Gibibyte(
            nameResId = R.string.unit_data_gibibyte,
            symbolResId = R.string.unit_data_gibibyte_symbol,
            factor = BigDecimal("1073741824"),
        ),
        Tebibit(
            nameResId = R.string.unit_data_tebibit,
            symbolResId = R.string.unit_data_tebibit_symbol,
            factor = BigDecimal("137438953472"),
        ),
        Tebibyte(
            nameResId = R.string.unit_data_tebibyte,
            symbolResId = R.string.unit_data_tebibyte_symbol,
            factor = BigDecimal("1099511627776"),
        ),
        Pebibit(
            nameResId = R.string.unit_data_pebibit,
            symbolResId = R.string.unit_data_pebibit_symbol,
            factor = BigDecimal("140737488355328"),
        ),
        Pebibyte(
            nameResId = R.string.unit_data_pebibyte,
            symbolResId = R.string.unit_data_pebibyte_symbol,
            factor = BigDecimal("1125899906842624"),
        ),
    }

    override val units = Unit.entries
    override val defaultTopUnit = Unit.Megabyte
    override val defaultBottomUnit = Unit.Mebibyte
}
