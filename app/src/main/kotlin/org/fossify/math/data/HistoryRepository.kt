package org.fossify.math.data

import android.database.sqlite.SQLiteException
import android.util.Log
import kotlinx.coroutines.flow.Flow
import org.fossify.math.domain.HistoryEntry
import org.fossify.math.interfaces.CalculatorDao
import org.fossify.math.models.History

class HistoryRepository internal constructor(private val dao: CalculatorDao) {
    val history: Flow<List<History>> = dao.observeHistory()

    suspend fun add(entry: HistoryEntry) {
        val row = History(
            id = null,
            formula = entry.expression,
            result = entry.resultText,
            timestamp = System.currentTimeMillis(),
            angleUnit = entry.angleUnit,
        )
        try {
            dao.insert(row)
        } catch (exception: SQLiteException) {
            Log.e("HistoryRepository", "Could not save history", exception)
        }
    }

    suspend fun clear() = dao.deleteHistory()
}
