package org.fossify.math.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.fossify.math.App
import org.fossify.math.data.CalculatorSession
import org.fossify.math.data.CalculatorSessionStore
import org.fossify.math.data.HistoryRepository
import org.fossify.math.databases.CalculatorDatabase
import org.fossify.math.domain.CalculatorReducer
import org.fossify.math.helpers.CalculatorWidget
import org.fossify.math.helpers.Config
import org.fossify.math.helpers.widgetFormula

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val config = Config(appContext)

    val calculator by lazy {
        val database = Room.databaseBuilder(appContext, CalculatorDatabase::class.java, "calculator.db")
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .build()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        CalculatorSession(
            scope,
            CalculatorReducer(),
            CalculatorSessionStore(database.calculatorSessionDao()),
            HistoryRepository(database.calculatorDao()),
        ).also { session ->
            scope.launch {
                session.awaitWidgetState()
                session.state.distinctUntilChanged { old, new ->
                    old.widgetFormula == new.widgetFormula && old.justEvaluated == new.justEvaluated &&
                            old.preview?.value == new.preview?.value && old.error == new.error
                }.collect { CalculatorWidget.updateDisplay(appContext, it) }
            }
        }
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as App).container
