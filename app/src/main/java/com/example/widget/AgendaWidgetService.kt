package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.R
import com.example.model.AgendaDate
import com.example.model.AgendaEntry
import com.example.model.EntryCategory
import com.example.model.EntryType
import com.example.model.formatTimeMinutes
import kotlinx.coroutines.runBlocking

class AgendaWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return AgendaRemoteViewsFactory(applicationContext, intent)
    }
}

private class AgendaRemoteViewsFactory(
    private val context: Context,
    intent: Intent
) : RemoteViewsService.RemoteViewsFactory {

    private val appWidgetId: Int = intent.getIntExtra(
        AppWidgetManager.EXTRA_APPWIDGET_ID,
        AppWidgetManager.INVALID_APPWIDGET_ID
    )

    private var config: WidgetConfig = WidgetConfigStore.getConfig(context, appWidgetId)
    private var items: List<AgendaEntry> = emptyList()

    override fun onCreate() {
        reloadData()
    }

    override fun onDataSetChanged() {
        reloadData()
    }

    private fun reloadData() {
        config = WidgetConfigStore.getConfig(context, appWidgetId)
        items = runBlocking {
            WidgetDataQuery.loadEntriesForWidget(context, config.contentFilter)
        }
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val layoutId = when (config.sizeMode) {
            WidgetSizeMode.COMPACT -> R.layout.widget_agenda_item_compact
            WidgetSizeMode.NORMAL -> R.layout.widget_agenda_item_normal
            WidgetSizeMode.LARGE -> R.layout.widget_agenda_item_large
        }
        val views = RemoteViews(context.packageName, layoutId)
        if (position !in items.indices) return views

        val entry = items[position]
        val todayEpoch = AgendaDate.today().epochDay

        val itemBgRes = when (config.bgTheme) {
            WidgetBgTheme.WHITE -> R.drawable.widget_item_bg_white
            WidgetBgTheme.BLACK -> R.drawable.widget_item_bg_dark
            WidgetBgTheme.BLUE -> R.drawable.widget_item_bg_blue
        }
        val titleColor = if (config.bgTheme == WidgetBgTheme.WHITE) {
            Color.rgb(16, 24, 40)
        } else {
            Color.WHITE
        }
        val subtitleColor = when (config.bgTheme) {
            WidgetBgTheme.WHITE -> Color.rgb(102, 112, 133)
            WidgetBgTheme.BLACK -> Color.rgb(203, 213, 225)
            WidgetBgTheme.BLUE -> Color.rgb(214, 230, 252)
        }
        val badgeBgRes = if (entry.entryType == EntryType.AUDIENCIA || entry.urgent) {
            R.drawable.widget_badge_alert
        } else {
            R.drawable.widget_badge_blue
        }

        val relativeDate = WidgetDataQuery.formatRelativeDate(entry.date, todayEpoch)
        val typeOrCase = when {
            entry.caseNumber.isNotBlank() -> "Exp. ${entry.caseNumber}"
            entry.entryType == EntryType.AUDIENCIA -> "Audiencia"
            entry.entryType == EntryType.PLAZO_LEGAL -> "Plazo legal"
            entry.entryType == EntryType.REUNION -> "Reunión"
            entry.category == EntryCategory.TRABAJO -> "Trabajo"
            else -> "Personal"
        }

        views.setInt(R.id.widget_item_root, "setBackgroundResource", itemBgRes)
        views.setInt(R.id.widget_item_time, "setBackgroundResource", badgeBgRes)
        views.setTextViewText(R.id.widget_item_time, formatTimeMinutes(entry.timeMinutes))
        views.setTextViewText(R.id.widget_item_title, entry.title)
        views.setTextColor(R.id.widget_item_title, titleColor)
        views.setTextViewText(
            R.id.widget_item_subtitle,
            "$relativeDate · Pendiente · $typeOrCase"
        )
        views.setTextColor(R.id.widget_item_subtitle, subtitleColor)

        val fillInIntent = Intent().apply {
            putExtra(AgendaWidgetProvider.EXTRA_SELECT_EPOCH_DAY, entry.dateEpochDay)
        }
        views.setOnClickFillInIntent(R.id.widget_item_root, fillInIntent)
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 3

    override fun getItemId(position: Int): Long {
        return items.getOrNull(position)?.id?.hashCode()?.toLong() ?: position.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
