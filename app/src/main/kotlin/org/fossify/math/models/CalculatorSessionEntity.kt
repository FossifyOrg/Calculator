package org.fossify.math.models

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import org.fossify.math.domain.AngleUnit
import org.fossify.math.domain.CalculatorMode
import org.fossify.math.domain.StoredCalculation

@Entity(tableName = "calculator_sessions")
data class CalculatorSessionEntity(
    @PrimaryKey val id: Int = 0,
    val expression: String,
    val angleUnit: AngleUnit,
    val mode: CalculatorMode,
    val lastEquation: String?,
    val continuationExpression: String?,
    val continuationAngleUnit: AngleUnit?,
    @Embedded(prefix = "memory_") val memory: StoredCalculation?,
)
