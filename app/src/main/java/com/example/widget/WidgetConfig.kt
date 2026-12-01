package com.example.widget

import android.content.Context
import android.content.SharedPreferences
import com.example.data.local.AgendaDatabase
import com.example.model.AgendaDate
import com.example.model.AgendaEntry
import com.example.model.EntryCategory
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

enum class WidgetContentFilter(
    val label: String,
    val subtitle: String,
    val helperText: String
) {
    TODAY(
        label = "Agenda de hoy",
        subtitle = "Solo para hoy",
        helperText = "Compromisos, audiencias y plazos programados para hoy"
    ),
    UPCOMING(
        label = "Próximas citas",
        subtitle = "Hoy y próximos días",
        helperText = "Todo lo programado desde hoy en adelante"
    ),
    WORK(
        label = "Eventos de Trabajo",
        subtitle = "Laboral y jurídico",
        helperText = "Audiencias, plazos legales, expedientes y tareas de trabajo"
    ),
    PERSONAL(
        label = "Eventos personales",
        subtitle = "Agenda personal",
        helperText = "Actividades, citas y recordatorios personales"
    );

    companion object {
        fun fromRaw(raw: String?): WidgetContentFilter =
            entries.firstOrNull { it.name == raw } ?: UPCOMING
    }
}

enum class WidgetSizeMode(val label: String) {
    COMPACT("Compacto"),
    NORMAL("Normal"),
    LARGE("Grande");

    companion object {
        fun fromRaw(raw: String?): WidgetSizeMode =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class WidgetBgTheme(val label: String) {
    WHITE("Blanco"),
    BLACK("Negro"),
    BLUE("Azul");

    companion object {
        fun fromRaw(raw: String?): WidgetBgTheme =
            entries.firstOrNull { it.name == raw } ?: WHITE
    }
}

data class WidgetConfig(
    val appWidgetId: Int,
    val contentFilter: WidgetContentFilter = WidgetContentFilter.UPCOMING,
    val sizeMode: WidgetSizeMode = WidgetSizeMode.NORMAL,
    val bgTheme: WidgetBgTheme = WidgetBgTheme.WHITE,
    val transparencyPercent: Int = 10,
    val showQuickAddButton: Boolean = true
) {
    fun signature(): String =
        "${contentFilter.name}_${sizeMode.name}_${bgTheme.name}_${transparencyPercent}_$showQuickAddButton"
}

object WidgetConfigStore {
    private const val PREFS_NAME = "agenda_widget_prefs"
    private const val KEY_PENDING_PIN = "pending_pin"
    private const val KEY_LAST_TEMPLATE = "last_template"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getConfig(context: Context, appWidgetId: Int): WidgetConfig {
        val p = prefs(context)
        val prefix = "w_${appWidgetId}_"
        if (!p.contains("${prefix}filter")) {
            return getTemplateConfig(context).copy(appWidgetId = appWidgetId)
        }
        return WidgetConfig(
            appWidgetId = appWidgetId,
            contentFilter = WidgetContentFilter.fromRaw(p.getString("${prefix}filter", null)),
            sizeMode = WidgetSizeMode.fromRaw(p.getString("${prefix}size", null)),
            bgTheme = WidgetBgTheme.fromRaw(p.getString("${prefix}bg", null)),
            transparencyPercent = p.getInt("${prefix}alpha", 10).coerceIn(0, 100),
            showQuickAddButton = p.getBoolean("${prefix}quick_add", true)
        )
    }

    fun saveConfig(context: Context, config: WidgetConfig) {
        val p = prefs(context).edit()
        val prefix = "w_${config.appWidgetId}_"
        p.putString("${prefix}filter", config.contentFilter.name)
        p.putString("${prefix}size", config.sizeMode.name)
        p.putString("${prefix}bg", config.bgTheme.name)
        p.putInt("${prefix}alpha", config.transparencyPercent.coerceIn(0, 100))
        p.putBoolean("${prefix}quick_add", config.showQuickAddButton)
        // Also persist as latest template for future widgets
        writeWithPrefix(p, "${KEY_LAST_TEMPLATE}_", config)
        p.apply()
    }

    fun deleteConfig(context: Context, appWidgetId: Int) {
        val p = prefs(context).edit()
        val prefix = "w_${appWidgetId}_"
        p.remove("${prefix}filter")
            .remove("${prefix}size")
            .remove("${prefix}bg")
            .remove("${prefix}alpha")
            .remove("${prefix}quick_add")
            .apply()
    }

    fun getTemplateConfig(context: Context): WidgetConfig {
        val p = prefs(context)
        val prefix = "${KEY_LAST_TEMPLATE}_"
        return WidgetConfig(
            appWidgetId = 0,
            contentFilter = WidgetContentFilter.fromRaw(p.getString("${prefix}filter", null)),
            sizeMode = WidgetSizeMode.fromRaw(p.getString("${prefix}size", null)),
            bgTheme = WidgetBgTheme.fromRaw(p.getString("${prefix}bg", null)),
            transparencyPercent = p.getInt("${prefix}alpha", 10).coerceIn(0, 100),
            showQuickAddButton = p.getBoolean("${prefix}quick_add", true)
        )
    }

    fun savePendingPinConfig(context: Context, config: WidgetConfig) {
        val p = prefs(context).edit()
        writeWithPrefix(p, "${KEY_PENDING_PIN}_", config)
        writeWithPrefix(p, "${KEY_LAST_TEMPLATE}_", config)
        p.putBoolean("${KEY_PENDING_PIN}_exists", true)
        p.apply()
    }

    fun consumePendingPinConfig(context: Context, newAppWidgetId: Int): WidgetConfig? {
        val p = prefs(context)
        val prefix = "${KEY_PENDING_PIN}_"
        if (!p.getBoolean("${prefix}exists", false)) return null
        val config = WidgetConfig(
            appWidgetId = newAppWidgetId,
            contentFilter = WidgetContentFilter.fromRaw(p.getString("${prefix}filter", null)),
            sizeMode = WidgetSizeMode.fromRaw(p.getString("${prefix}size", null)),
            bgTheme = WidgetBgTheme.fromRaw(p.getString("${prefix}bg", null)),
            transparencyPercent = p.getInt("${prefix}alpha", 10).coerceIn(0, 100),
            showQuickAddButton = p.getBoolean("${prefix}quick_add", true)
        )
        p.edit().putBoolean("${prefix}exists", false).apply()
        return config
    }

    private fun writeWithPrefix(
        editor: SharedPreferences.Editor,
        prefix: String,
        config: WidgetConfig
    ) {
        editor.putString("${prefix}filter", config.contentFilter.name)
            .putString("${prefix}size", config.sizeMode.name)
            .putString("${prefix}bg", config.bgTheme.name)
            .putInt("${prefix}alpha", config.transparencyPercent.coerceIn(0, 100))
            .putBoolean("${prefix}quick_add", config.showQuickAddButton)
    }
}

object WidgetDataQuery {
    private val WEEKDAYS_SHORT = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
    private val MONTHS_SHORT = listOf(
        "ene", "feb", "mar", "abr", "may", "jun",
        "jul", "ago", "sep", "oct", "nov", "dic"
    )

    suspend fun loadEntriesForWidget(
        context: Context,
        filter: WidgetContentFilter
    ): List<AgendaEntry> {
        val uid = Firebase.auth.currentUser?.uid ?: return emptyList()
        val dao = AgendaDatabase.getInstance(context.applicationContext).agendaDao()
        val todayEpoch = AgendaDate.today().epochDay

        return dao.getAllForUserOnce(uid)
            .asSequence()
            .filter { !it.deletedLocally && !it.completed }
            .map { it.toDomain() }
            .filter { entry ->
                when (filter) {
                    WidgetContentFilter.TODAY -> entry.dateEpochDay == todayEpoch
                    WidgetContentFilter.UPCOMING -> entry.dateEpochDay >= todayEpoch
                    WidgetContentFilter.WORK -> entry.category == EntryCategory.TRABAJO
                    WidgetContentFilter.PERSONAL -> entry.category == EntryCategory.PERSONAL
                }
            }
            .sortedWith(
                compareBy<AgendaEntry> { it.dateEpochDay }
                    .thenBy { if (it.timeMinutes < 0) Int.MAX_VALUE else it.timeMinutes }
                    .thenByDescending { it.isJudicialPriority }
            )
            .toList()
    }

    fun formatRelativeDate(date: AgendaDate, todayEpoch: Long = AgendaDate.today().epochDay): String {
        return when (date.epochDay - todayEpoch) {
            0L -> "Hoy"
            1L -> "Mañana"
            -1L -> "Ayer"
            else -> {
                val weekday = WEEKDAYS_SHORT.getOrElse(date.dayOfWeekMondayFirst() - 1) { "" }
                val month = MONTHS_SHORT.getOrElse(date.month - 1) { "" }
                "$weekday ${date.day} $month"
            }
        }
    }
}
