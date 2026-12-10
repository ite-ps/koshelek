package com.koshelek.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.koshelek.app.MainActivity
import com.koshelek.app.R
import com.koshelek.app.data.AppData
import com.koshelek.app.data.Formats
import com.koshelek.app.ui.expenseOfMonth
import com.koshelek.app.ui.totalBalance
import kotlinx.serialization.json.Json
import java.io.File
import java.time.YearMonth

class WalletWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val data = WidgetUpdater.readData(context)
        WidgetUpdater.update(context, appWidgetManager, appWidgetIds, data)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdater.updateAll(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        WidgetUpdater.updateAll(context)
    }
}

object WidgetUpdater {

    private val json = Json { ignoreUnknownKeys = true }

    fun readData(context: Context): AppData? = runCatching {
        val file = File(context.filesDir, "koshelek.json")
        if (file.exists()) json.decodeFromString<AppData>(file.readText()) else null
    }.getOrNull()

    fun updateAll(context: Context, data: AppData? = readData(context)) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, WalletWidgetProvider::class.java)
        )
        if (ids.isNotEmpty()) update(context, manager, ids, data)
    }

    fun update(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        data: AppData?,
    ) {
        ids.forEach { id ->
            runCatching { manager.updateAppWidget(id, buildViews(context, data)) }
        }
    }

    private fun buildViews(context: Context, data: AppData?): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_wallet)
        val month = YearMonth.now()
        views.setTextViewText(R.id.widget_month, Formats.monthName(month))

        if (data != null) {
            views.setTextViewText(R.id.widget_balance, Formats.money(totalBalance(data)))
            views.setTextViewText(R.id.widget_expense, Formats.money(expenseOfMonth(data, month)))
        } else {
            views.setTextViewText(R.id.widget_balance, "\u2014 \u20BD")
            views.setTextViewText(R.id.widget_expense, "\u2014")
        }

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val openIntent = Intent(context, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        views.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(context, 10, openIntent, flags),
        )

        val addIntent = Intent(context, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_ADD, true)
        }
        views.setOnClickPendingIntent(
            R.id.widget_add,
            PendingIntent.getActivity(context, 11, addIntent, flags),
        )

        return views
    }
}
