package org.fossify.math.ui.widget

import android.graphics.Color

data class WidgetAppearanceState(
    val backgroundColor: Int,
    val textColor: Int,
) {
    val opacity: Float get() = Color.alpha(backgroundColor) / MAX_COLOR_ALPHA
}

private const val MAX_COLOR_ALPHA = 255f
