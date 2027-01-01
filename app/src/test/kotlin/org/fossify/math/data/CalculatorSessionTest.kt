package org.fossify.math.data

import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.fossify.math.domain.CalculatorAction.Digit
import org.fossify.math.domain.CalculatorAction.Equals
import org.fossify.math.domain.CalculatorAction.Operator
import org.fossify.math.domain.CalculatorReducer
import org.fossify.math.interfaces.CalculatorDao
import org.fossify.math.interfaces.CalculatorSessionDao
import org.fossify.math.models.CalculatorSessionEntity
import org.fossify.math.models.History
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculatorSessionTest {
    private val entries = mutableListOf<String>()
    private val dao = object : CalculatorDao, CalculatorSessionDao {
        override fun observeHistory() = emptyFlow<List<History>>()
        override suspend fun deleteHistory() = entries.clear()
        override suspend fun insert(history: History) {
            entries.add("${history.formula}=${history.result}")
        }
        override suspend fun getSession(): CalculatorSessionEntity? = null
        override suspend fun upsertSession(session: CalculatorSessionEntity) = Unit
    }

    @Test
    fun rapidKeysContinueFromEqualsThenStartFresh() {
        val session = runBlocking {
            val calculator = CalculatorSession(
                this, CalculatorReducer(), CalculatorSessionStore(dao), HistoryRepository(dao),
            )
            listOf(Digit(2), Operator("+"), Digit(3), Equals, Operator("×"), Digit(4), Equals, Digit(7))
                .forEach(calculator::dispatch)
            calculator
        }
        assertEquals(listOf("2+3=5", "5×4=20"), entries)
        assertEquals("7", session.state.value.expression)
    }
}
