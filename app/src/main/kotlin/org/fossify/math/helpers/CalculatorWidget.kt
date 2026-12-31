package org.fossify.math.helpers

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.widget.RemoteViews
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.helpers.isSPlus
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.math.R
import org.fossify.math.activities.MainActivity
import org.fossify.math.di.appContainer
import org.fossify.math.domain.CalculatorNumberFormatter
import org.fossify.math.domain.CalculatorState
import org.fossify.math.domain.displayText
import org.fossify.math.ui.calculator.displayExpression
import org.fossify.math.ui.widget.WidgetAppearanceState
import java.util.Locale

internal val CalculatorState.widgetFormula: String
    get() = lastEquation ?: expression

internal object CalculatorWidget {
    fun update(context: Context, state: CalculatorState, displayOnly: Boolean = false) {
        val manager = context.getSystemService(AppWidgetManager::class.java) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, MyWidgetProvider::class.java))
        if (ids.isEmpty()) return
        if (displayOnly) {
            manager.partiallyUpdateAppWidget(ids, display(context, state, interactive = true))
            return
        }
        val config = context.appContainer.config
        val appearance = WidgetAppearanceState(config.widgetBgColor, config.widgetTextColor)
        manager.updateAppWidget(ids, create(context, state, appearance, interactive = true))
    }

    fun create(
        context: Context,
        state: CalculatorState,
        appearance: WidgetAppearanceState,
        interactive: Boolean = false,
    ): RemoteViews {
        val views = display(context, state, interactive)
        if (interactive) {
            WidgetButton.entries.forEach { button ->
                views.setOnClickPendingIntent(button.viewId, buttonPendingIntent(context, button))
            }
            val openApp = openAppPendingIntent(context)
            views.setOnClickPendingIntent(R.id.formula, openApp)
            views.setOnClickPendingIntent(R.id.result, openApp)
        }
        views.applyColorFilter(R.id.widget_background, appearance.backgroundColor)
        views.setTextColor(R.id.formula, appearance.textColor)
        views.setTextColor(R.id.result, appearance.textColor)
        views.applyKeyColors(appearance)
        return views
    }

    private fun display(context: Context, state: CalculatorState, interactive: Boolean): RemoteViews {
        val useEnglish = !isTiramisuPlus() && context.appContainer.config.useEnglish
        val locale = if (useEnglish) Locale.ENGLISH else context.resources.configuration.locales[0]
        val formatter = CalculatorNumberFormatter(locale)
        val views = RemoteViews(context.packageName, R.layout.widget)
        views.setTextViewText(R.id.btn_decimal, formatter.decimalSeparator.toString())
        val formula = formatter.displayExpression(state.widgetFormula)
        val result = when {
            state.error != null -> "—"
            state.expression.isBlank() -> "0"
            interactive && !state.justEvaluated && !context.appContainer.config.showLiveResult -> ""
            state.preview != null -> formatter.displayExpression(state.preview.displayText)
            else -> ""
        }
        views.setTextViewText(R.id.formula, formula.takeUnless { it == result })
        views.setTextViewText(R.id.result, result)
        return views
    }

    private fun RemoteViews.applyKeyColors(appearance: WidgetAppearanceState) {
        val surface = ColorUtils.setAlphaComponent(appearance.backgroundColor, 255)
        WidgetButton.entries.forEach { button ->
            val inverted = isSPlus() && button == WidgetButton.EQUALS
            setTextColor(button.viewId, if (inverted) surface else appearance.textColor)
            if (isSPlus()) {
                val alpha = when (button) {
                    WidgetButton.EQUALS -> 255
                    WidgetButton.PLUS, WidgetButton.MINUS, WidgetButton.MULTIPLY, WidgetButton.DIVIDE -> 80
                    WidgetButton.ALL_CLEAR, WidgetButton.PARENTHESES, WidgetButton.PERCENT,
                    WidgetButton.BACKSPACE, WidgetButton.DECIMAL -> 46

                    else -> 20
                }
                val tint = ColorUtils.setAlphaComponent(appearance.textColor, alpha)
                setColorStateList(button.viewId, "setBackgroundTintList", ColorStateList.valueOf(tint))
            }
        }
    }

    private fun buttonPendingIntent(
        context: Context,
        button: WidgetButton,
    ): PendingIntent {
        val intent = Intent(context, WidgetButtonReceiver::class.java).apply {
            action = ACTION_WIDGET_BUTTON
            putExtra(EXTRA_WIDGET_BUTTON, button.name)
        }
        return PendingIntent.getBroadcast(
            context,
            button.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
