package org.fossify.math.databases

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import org.fossify.math.interfaces.CalculatorDao
import org.fossify.math.interfaces.CalculatorSessionDao
import org.fossify.math.models.CalculatorSessionEntity
import org.fossify.math.models.History

@Database(
    entities = [History::class, CalculatorSessionEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
abstract class CalculatorDatabase : RoomDatabase() {

    abstract fun calculatorDao(): CalculatorDao

    abstract fun calculatorSessionDao(): CalculatorSessionDao
}
