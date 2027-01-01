package org.fossify.math.interfaces

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import org.fossify.math.models.CalculatorSessionEntity

@Dao
interface CalculatorSessionDao {
    @Query("SELECT * FROM calculator_sessions WHERE id = 0")
    suspend fun getSession(): CalculatorSessionEntity?

    @Upsert
    suspend fun upsertSession(session: CalculatorSessionEntity)

}
