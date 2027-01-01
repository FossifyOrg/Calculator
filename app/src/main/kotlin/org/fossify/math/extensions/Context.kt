package org.fossify.math.extensions

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import org.fossify.math.helpers.MyWidgetProvider

fun Context.updateWidgets() {
    val manager = getSystemService(AppWidgetManager::class.java) ?: return
    val widgetIds = manager.getAppWidgetIds(ComponentName(this, MyWidgetProvider::class.java))
    if (widgetIds.isEmpty()) return
    sendBroadcast(
        Intent(applicationContext, MyWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, widgetIds)
        }
    )
}
