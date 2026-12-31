package org.fossify.math.activities

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.ColorUtils
import org.fossify.commons.compose.extensions.enableEdgeToEdgeSimple
import org.fossify.commons.compose.theme.AppTheme
import org.fossify.commons.dialogs.ColorPickerDialog
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.commons.extensions.isDynamicTheme
import org.fossify.commons.helpers.IS_CUSTOMIZING_COLORS
import org.fossify.commons.helpers.WIDGET_TEXT_COLOR
import org.fossify.math.di.appContainer
import org.fossify.math.extensions.updateWidgets
import org.fossify.math.ui.widget.WidgetAppearanceState
import org.fossify.math.ui.widget.WidgetConfigureScreen

class WidgetConfigureActivity : SimpleActivity() {
    private val preferences by lazy { appContainer.config }

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var appearance by mutableStateOf(
        WidgetAppearanceState(
            backgroundColor = Color.WHITE,
            textColor = Color.BLACK,
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        useDynamicTheme = false
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        enableEdgeToEdgeSimple()

        val customizingAll = intent.getBooleanExtra(IS_CUSTOMIZING_COLORS, false)
        widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID && !customizingAll) {
            finish()
            return
        }
        appearance = WidgetAppearanceState(
            backgroundColor = savedInstanceState?.getInt(KEY_BACKGROUND_COLOR) ?: preferences.widgetBgColor,
            textColor = savedInstanceState?.getInt(KEY_TEXT_COLOR) ?: initialTextColor(),
        )

        setContent {
            AppTheme {
                WidgetConfigureScreen(
                    state = appearance,
                    onBackgroundColor = ::pickBackgroundColor,
                    onTextColor = ::pickTextColor,
                    onOpacityChange = { opacity ->
                        appearance = appearance.copy(
                            backgroundColor = ColorUtils.setAlphaComponent(
                                appearance.backgroundColor,
                                (opacity.coerceIn(0f, 1f) * MAX_COLOR_ALPHA).toInt(),
                            )
                        )
                    },
                    onSave = ::save,
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(KEY_BACKGROUND_COLOR, appearance.backgroundColor)
        outState.putInt(KEY_TEXT_COLOR, appearance.textColor)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        window.decorView.setBackgroundColor(Color.TRANSPARENT)
    }

    private fun initialTextColor(): Int {
        return if (isDynamicTheme() && !getSharedPrefs().contains(WIDGET_TEXT_COLOR)) {
            getColor(org.fossify.commons.R.color.you_primary_color)
        } else {
            preferences.widgetTextColor
        }
    }

    private fun pickBackgroundColor() {
        val current = Color.rgb(
            Color.red(appearance.backgroundColor),
            Color.green(appearance.backgroundColor),
            Color.blue(appearance.backgroundColor),
        )
        ColorPickerDialog(this, current) { accepted, color ->
            if (accepted) {
                appearance = appearance.copy(
                    backgroundColor = ColorUtils.setAlphaComponent(
                        color,
                        Color.alpha(appearance.backgroundColor),
                    )
                )
            }
        }
    }

    private fun pickTextColor() {
        ColorPickerDialog(this, appearance.textColor) { accepted, color ->
            if (accepted) appearance = appearance.copy(textColor = color)
        }
    }

    private fun save() {
        preferences.widgetBgColor = appearance.backgroundColor
        preferences.widgetTextColor = appearance.textColor
        updateWidgets()
        setResult(
            RESULT_OK,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
        )
        finish()
    }

    private companion object {
        const val MAX_COLOR_ALPHA = 255
        const val KEY_BACKGROUND_COLOR = "widget.background_color"
        const val KEY_TEXT_COLOR = "widget.text_color"
    }
}
