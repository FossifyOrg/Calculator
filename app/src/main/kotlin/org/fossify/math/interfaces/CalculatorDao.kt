package org.fossify.math.interfaces

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.fossify.math.models.History

@Dao
interface CalculatorDao {
    @Query("SELECT * FROM history ORDER BY timestamp DESC")
    fun observeHistory(): Flow<List<History>>

    @Insert
    suspend fun insert(history: History)

    @Query("DELETE FROM history")
    suspend fun deleteHistory()
}
