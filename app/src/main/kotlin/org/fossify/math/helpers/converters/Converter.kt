package org.fossify.math.helpers.converters

import org.fossify.math.helpers.MATH_CONTEXT
import java.math.BigDecimal

interface Converter {
    companion object {
        val ALL: List<Converter> by lazy {
            listOf(
                LengthConverter,
                AreaConverter,
                VolumeConverter,
                MassConverter,
                TemperatureConverter,
                TimeConverter,
                SpeedConverter,
                PressureConverter,
                EnergyConverter,
                DataConverter,
            )
        }
    }

    val nameResId: Int
    val imageResId: Int
    val units: List<Unit>
    val defaultTopUnit: Unit
    val defaultBottomUnit: Unit

    val key: String

    fun convert(value: BigDecimal, from: Unit, to: Unit): BigDecimal = to.fromBase(from.toBase(value))

    interface Unit {
        val nameResId: Int
        val symbolResId: Int
        val factor: BigDecimal
        val name: String

        fun toBase(value: BigDecimal): BigDecimal = value.multiply(factor, MATH_CONTEXT)

        fun fromBase(value: BigDecimal): BigDecimal = value.divide(factor, MATH_CONTEXT)
    }
}
