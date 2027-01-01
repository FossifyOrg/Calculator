package org.fossify.math.helpers.converters

import org.fossify.math.R
import java.math.BigDecimal

private val MINUTE = BigDecimal("60")
private val HOUR = MINUTE.multiply(BigDecimal("60"))
private val DAY = HOUR.multiply(BigDecimal("24"))
private val GREGORIAN_YEAR = DAY.multiply(BigDecimal("365.2425"))

object TimeConverter : Converter {
    override val nameResId: Int = R.string.unit_time
    override val imageResId: Int = org.fossify.commons.R.drawable.ic_clock_vector
    override val key: String = "TimeConverter"

    enum class Unit(
        override val nameResId: Int,
        override val symbolResId: Int,
        override val factor: BigDecimal,
    ) : Converter.Unit {
        Hour(
            nameResId = R.string.unit_time_hour,
            symbolResId = R.string.unit_time_hour_symbol,
            factor = HOUR,
        ),
        Minute(
            nameResId = R.string.unit_time_minute,
            symbolResId = R.string.unit_time_minute_symbol,
            factor = MINUTE,
        ),
        Second(
            nameResId = R.string.unit_time_second,
            symbolResId = R.string.unit_time_second_symbol,
            factor = BigDecimal.ONE,
        ),
        Millisecond(
            nameResId = R.string.unit_time_millisecond,
            symbolResId = R.string.unit_time_millisecond_symbol,
            factor = BigDecimal("0.001"),
        ),
        Day(
            nameResId = R.string.unit_time_day,
            symbolResId = R.string.unit_time_day_symbol,
            factor = DAY,
        ),
        Week(
            nameResId = R.string.unit_time_week,
            symbolResId = R.string.unit_time_week_symbol,
            factor = BigDecimal("604800"),
        ),
        Year(
            nameResId = R.string.unit_time_year,
            symbolResId = R.string.unit_time_year_symbol,
            factor = GREGORIAN_YEAR,
        ),
    }

    override val units = Unit.entries
    override val defaultTopUnit: Unit = Unit.Hour
    override val defaultBottomUnit: Unit = Unit.Second
}
