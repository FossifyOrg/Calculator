package org.fossify.math.data

import android.database.sqlite.SQLiteException
import android.util.Log
import org.fossify.math.domain.CalculatorReducer
import org.fossify.math.domain.CalculatorState
import org.fossify.math.domain.restoreResult
import org.fossify.math.interfaces.CalculatorSessionDao
import org.fossify.math.models.CalculatorSessionEntity

class CalculatorSessionStore(private val dao: CalculatorSessionDao) {
    suspend fun save(state: CalculatorState) {
        try {
            dao.upsertSession(state.toSession())
        } catch (exception: SQLiteException) {
            Log.e("CalculatorSessionStore", "Could not save calculator state", exception)
        }
    }

    suspend fun load(reducer: CalculatorReducer): CalculatorState {
        val session = dao.getSession() ?: return reducer.initialStateWithoutPreview()
        return reducer.initialStateWithoutPreview(
            expression = session.expression,
            angleUnit = session.angleUnit,
            mode = session.mode,
            memory = session.memory,
        ).restoreResult(
            equation = session.lastEquation,
            continuation = session.continuationExpression,
            continuationUnit = session.continuationAngleUnit,
        )
    }
}

private fun CalculatorState.toSession() = CalculatorSessionEntity(
    expression = if (justEvaluated) resultText ?: expression else expression,
    angleUnit = angleUnit,
    mode = mode,
    lastEquation = lastEquation,
    continuationExpression = continuationExpression,
    continuationAngleUnit = continuationAngleUnit,
    memory = memory,
)
