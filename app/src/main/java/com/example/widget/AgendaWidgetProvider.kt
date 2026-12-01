package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AgendaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                for (appWidgetId in appWidgetIds) {
                    updateAppWidgetNow(context, appWidgetManager, appWidgetId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH_WIDGET -> {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val manager = AppWidgetManager.getInstance(context)
                        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            updateAppWidgetNow(context, manager, appWidgetId)
                            manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_list)
                        } else {
                            val ids = manager.getAppWidgetIds(
                                ComponentName(context, AgendaWidgetProvider::class.java)
                            )
                            ids.forEach { updateAppWidgetNow(context, manager, it) }
                            manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_WIDGET_PINNED -> {
                val newWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (newWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val pendingConfig = WidgetConfigStore.consumePendingPinConfig(context, newWidgetId)
                    if (pendingConfig != null) {
                        WidgetConfigStore.saveConfig(context, pendingConfig)
                    }
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val manager = AppWidgetManager.getInstance(context)
                            updateAppWidgetNow(context, manager, newWidgetId)
                            manager.notifyAppWidgetViewDataChanged(newWidgetId, R.id.widget_list)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetConfigStore.deleteConfig(context, it) }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"
        const val ACTION_WIDGET_PINNED = "com.example.widget.ACTION_WIDGET_PINNED"
        const val EXTRA_OPEN_QUICK_ADD = "com.example.OPEN_QUICK_ADD"
        const val EXTRA_SELECT_EPOCH_DAY = "com.example.SELECT_EPOCH_DAY"

        fun notifyAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, AgendaWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return

            CoroutineScope(Dispatchers.IO).launch {
                ids.forEach { id ->
                    updateAppWidgetNow(appContext, manager, id)
                }
                manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
            }
        }

        suspend fun updateAppWidgetNow(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val config = WidgetConfigStore.getConfig(context, appWidgetId)
            val entries = WidgetDataQuery.loadEntriesForWidget(context, config.contentFilter)
            val isSignedIn = Firebase.auth.currentUser != null

            val views = RemoteViews(context.packageName, R.layout.widget_agenda_layout)

            // Background color & transparency (0% Opaco -> 100% Transparente)
            val bgRgb = when (config.bgTheme) {
                WidgetBgTheme.WHITE -> Color.rgb(255, 255, 255)
                WidgetBgTheme.BLACK -> Color.rgb(16, 24, 40)
                WidgetBgTheme.BLUE -> Color.rgb(13, 57, 125)
            }
            val alphaInt = ((100 - config.transparencyPercent.coerceIn(0, 100)) * 255 / 100)
                .coerceIn(0, 255)
            views.setInt(R.id.widget_bg_image, "setColorFilter", bgRgb)
            views.setInt(R.id.widget_bg_image, "setImageAlpha", alphaInt)

            // Foreground colors matching app palette
            val isDarkBg = config.bgTheme != WidgetBgTheme.WHITE
            val titleColor = if (isDarkBg) Color.WHITE else Color.rgb(16, 24, 40)
            val subtitleColor = when (config.bgTheme) {
                WidgetBgTheme.WHITE -> Color.rgb(102, 112, 133)
                WidgetBgTheme.BLACK -> Color.rgb(148, 163, 184)
                WidgetBgTheme.BLUE -> Color.rgb(214, 230, 252)
            }
            val btnCircleRes = when (config.bgTheme) {
                WidgetBgTheme.WHITE -> R.drawable.widget_btn_circle_light
                WidgetBgTheme.BLACK -> R.drawable.widget_btn_circle_dark
                WidgetBgTheme.BLUE -> R.drawable.widget_btn_circle_blue
            }
            val btnIconTint = if (isDarkBg) Color.WHITE else Color.rgb(16, 24, 40)

            val titleSp = when (config.sizeMode) {
                WidgetSizeMode.COMPACT -> 15f
                WidgetSizeMode.NORMAL -> 17f
                WidgetSizeMode.LARGE -> 19f
            }
            val subtitleSp = when (config.sizeMode) {
                WidgetSizeMode.COMPACT -> 11f
                WidgetSizeMode.NORMAL -> 12f
                WidgetSizeMode.LARGE -> 13f
            }

            views.setTextViewText(R.id.widget_title, config.contentFilter.label)
            views.setTextColor(R.id.widget_title, titleColor)
            views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, titleSp)

            val subtitleText = if (!isSignedIn) {
                "Inicia sesión con Google"
            } else {
                "${config.contentFilter.subtitle} · ${entries.size}"
            }
            views.setTextViewText(R.id.widget_subtitle, subtitleText)
            views.setTextColor(R.id.widget_subtitle, subtitleColor)
            views.setTextViewTextSize(R.id.widget_subtitle, TypedValue.COMPLEX_UNIT_SP, subtitleSp)

            views.setTextViewText(
                R.id.widget_empty_text,
                if (!isSignedIn) "Abre Agenda para iniciar sesión" else "Sin compromisos pendientes"
            )
            views.setTextColor(R.id.widget_empty_text, subtitleColor)

            views.setInt(R.id.widget_btn_refresh, "setBackgroundResource", btnCircleRes)
            views.setInt(R.id.widget_btn_refresh, "setColorFilter", btnIconTint)
            views.setInt(R.id.widget_btn_settings, "setBackgroundResource", btnCircleRes)
            views.setInt(R.id.widget_btn_settings, "setColorFilter", btnIconTint)
            views.setInt(R.id.widget_btn_add, "setColorFilter", Color.WHITE)
            views.setViewVisibility(
                R.id.widget_btn_add,
                if (config.showQuickAddButton) View.VISIBLE else View.GONE
            )

            // Click handlers
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 1,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_header, openAppPending)

            val refreshIntent = Intent(context, AgendaWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse("agenda://refresh/$appWidgetId")
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 2,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPending)

            val configIntent = Intent(context, WidgetConfigActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                data = Uri.parse("agenda://config/$appWidgetId")
            }
            val configPending = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 3,
                configIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_settings, configPending)

            val quickAddIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN_QUICK_ADD, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                data = Uri.parse("agenda://quickadd/$appWidgetId")
            }
            val quickAddPending = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 4,
                quickAddIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_add, quickAddPending)

            // RemoteViewsService collection adapter
            val serviceIntent = Intent(context, AgendaWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse("agenda://widget/$appWidgetId?sig=${config.signature()}")
            }
            views.setRemoteAdapter(R.id.widget_list, serviceIntent)
            views.setEmptyView(R.id.widget_list, R.id.widget_empty_text)

            val itemClickTemplateIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val itemTemplatePending = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 5,
                itemClickTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_list, itemTemplatePending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
