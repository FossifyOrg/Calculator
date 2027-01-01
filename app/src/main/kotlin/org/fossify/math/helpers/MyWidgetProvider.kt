package org.fossify.math.helpers

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.fossify.math.di.appContainer
import org.fossify.math.ui.widget.WidgetAppearanceState

class MyWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        runWidgetUpdate {
            val container = context.appContainer
            val state = container.calculator.awaitWidgetState()
            val config = container.config
            val appearance = WidgetAppearanceState(config.widgetBgColor, config.widgetTextColor)
            val views = CalculatorWidget.create(context, state, appearance, interactive = true)
            appWidgetManager.updateAppWidget(appWidgetIds, views)
        }
    }
}

private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

internal fun BroadcastReceiver.runWidgetUpdate(block: suspend () -> Unit) {
    val pending = goAsync()
    widgetScope.launch {
        try {
            block()
        } catch (exception: IllegalArgumentException) {
            Log.e("CalculatorWidget", "Invalid widget update", exception)
        } catch (exception: IllegalStateException) {
            if (exception is CancellationException) throw exception
            Log.e("CalculatorWidget", "Could not process widget update", exception)
        } catch (exception: SecurityException) {
            Log.e("CalculatorWidget", "Could not refresh widget", exception)
        } finally {
            pending.finish()
        }
    }
}
