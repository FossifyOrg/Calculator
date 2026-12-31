package org.fossify.math.helpers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.fossify.math.di.appContainer

internal const val ACTION_WIDGET_BUTTON = "org.fossify.math.action.WIDGET_BUTTON"
internal const val EXTRA_WIDGET_BUTTON = "widget_button"

class WidgetButtonReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_WIDGET_BUTTON) return
        val name = intent.getStringExtra(EXTRA_WIDGET_BUTTON)
        val button = WidgetButton.entries.firstOrNull { it.name == name } ?: return

        runWidgetUpdate {
            context.appContainer.calculator.pressWidgetButton(button.action)
        }
    }
}
