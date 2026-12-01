package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar

enum class ThemeMode(val label: String) {
    LIGHT("Claro"),
    DARK("Oscuro"),
    AUTO("Automático")
}

enum class EntryCategory(val firestoreValue: String, val label: String) {
    TRABAJO("TRABAJO", "Eventos de Trabajo"),
    PERSONAL("PERSONAL", "Eventos personales");

    companion object {
        fun fromRaw(raw: String?): EntryCategory =
            entries.firstOrNull { it.firestoreValue == raw || it.name == raw } ?: TRABAJO
    }
}

enum class EntryType(val firestoreValue: String, val label: String) {
    TAREA("TAREA", "Tarea"),
    EXPEDIENTE("EXPEDIENTE", "Expediente"),
    PLAZO_LEGAL("PLAZO_LEGAL", "Plazo Legal"),
    AUDIENCIA("AUDIENCIA", "Audiencia"),
    REUNION("REUNION", "Reunión");

    companion object {
        fun fromRaw(raw: String?): EntryType =
            entries.firstOrNull { it.firestoreValue == raw || it.name == raw } ?: TAREA
    }
}

enum class DrawerFilter(val label: String) {
    SELECTED_DAY("Vista de Calendario"),
    ALL_PENDING("Todas las pendientes"),
    WORK("Eventos de Trabajo"),
    PERSONAL("Eventos personales"),
    HEARINGS("Audiencias y Actos Judiciales"),
    DEADLINES("Plazos Legales"),
    CASE_FILES("Expedientes"),
    MEETINGS("Reuniones"),
    COMPLETED("Completadas")
}

/**
 * Timezone-safe civil calendar date compatible with minSdk 24.
 * Uses Howard Hinnant's civil-from-days / days-from-civil algorithm.
 */
data class AgendaDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<AgendaDate> {

    val epochDay: Long by lazy { toEpochDay(year, month, day) }

    override fun compareTo(other: AgendaDate): Int = epochDay.compareTo(other.epochDay)

    fun plusDays(days: Long): AgendaDate = fromEpochDay(epochDay + days)

    fun plusMonths(monthsToAdd: Int): AgendaDate {
        val totalMonths = (year * 12 + (month - 1)) + monthsToAdd
        val newYear = Math.floorDiv(totalMonths, 12)
        val newMonth = Math.floorMod(totalMonths, 12) + 1
        val maxDay = daysInMonth(newYear, newMonth)
        return AgendaDate(newYear, newMonth, day.coerceAtMost(maxDay))
    }

    /** Returns 1 = Monday .. 7 = Sunday */
    fun dayOfWeekMondayFirst(): Int {
        // 1970-01-01 (epochDay 0) was Thursday (4)
        return (Math.floorMod(epochDay + 3L, 7L) + 1L).toInt()
    }

    /** By default, Friday (5), Saturday (6), and Sunday (7) are non-working (inhábiles). */
    fun isNonWorkingDay(fridayIsNonWorking: Boolean = true): Boolean {
        val dow = dayOfWeekMondayFirst()
        return if (fridayIsNonWorking) dow >= 5 else dow >= 6
    }

    fun formatSpanishShort(): String {
        val monthShort = SPANISH_MONTHS_SHORT.getOrElse(month - 1) { "" }
        return "$day $monthShort"
    }

    fun formatSpanishFull(): String {
        val weekday = SPANISH_WEEKDAYS_FULL.getOrElse(dayOfWeekMondayFirst() - 1) { "" }
        val monthName = SPANISH_MONTHS_FULL.getOrElse(month - 1) { "" }.lowercase()
        return "$weekday, $day de $monthName de $year"
    }

    fun monthYearLabel(): String {
        val monthName = SPANISH_MONTHS_FULL.getOrElse(month - 1) { "" }
        return "$monthName $year"
    }

    fun toCalendarMillis(timeMinutes: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, day)
        val safeMinutes = if (timeMinutes in 0..1439) timeMinutes else 9 * 60
        cal.set(Calendar.HOUR_OF_DAY, safeMinutes / 60)
        cal.set(Calendar.MINUTE, safeMinutes % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    companion object {
        private val SPANISH_MONTHS_FULL = listOf(
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
        )
        private val SPANISH_MONTHS_SHORT = listOf(
            "ene", "feb", "mar", "abr", "may", "jun",
            "jul", "ago", "sep", "oct", "nov", "dic"
        )
        private val SPANISH_WEEKDAYS_FULL = listOf(
            "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"
        )

        fun today(): AgendaDate {
            val cal = Calendar.getInstance()
            return AgendaDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }

        private fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun toEpochDay(year: Int, month: Int, day: Int): Long {
            val y = year.toLong() - if (month <= 2) 1L else 0L
            val era = (if (y >= 0) y else y - 399) / 400
            val yoe = y - era * 400
            val m = month.toLong()
            val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + day - 1
            val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
            return era * 146097 + doe - 719468
        }

        fun fromEpochDay(epochDay: Long): AgendaDate {
            val z = epochDay + 719468
            val era = (if (z >= 0) z else z - 146096) / 146097
            val doe = z - era * 146097
            val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            val y = yoe + era * 400
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = doy - (153 * mp + 2) / 5 + 1
            val m = mp + if (mp < 10) 3 else -9
            val finalYear = y + if (m <= 2) 1 else 0
            return AgendaDate(finalYear.toInt(), m.toInt(), d.toInt())
        }
    }
}

data class BusinessDayTermResult(
    val dueDate: AgendaDate,
    val businessDaysRequested: Int,
    val calendarDaysElapsed: Int,
    val nonWorkingDaysSkipped: Int
)

data class BusinessDayCountResult(
    val totalCalendarDays: Int,
    val businessDays: Int,
    val nonWorkingDays: Int
)

fun calculateBusinessDeadline(
    startDate: AgendaDate,
    businessDays: Int,
    countFromNextDay: Boolean = true,
    fridayIsNonWorking: Boolean = true
): BusinessDayTermResult {
    val safeDays = businessDays.coerceIn(0, 1000)
    if (safeDays == 0) {
        var cursor = startDate
        while (cursor.isNonWorkingDay(fridayIsNonWorking)) {
            cursor = cursor.plusDays(1)
        }
        val elapsed = (cursor.epochDay - startDate.epochDay).toInt()
        return BusinessDayTermResult(
            dueDate = cursor,
            businessDaysRequested = 0,
            calendarDaysElapsed = elapsed,
            nonWorkingDaysSkipped = elapsed
        )
    }

    var cursor = if (countFromNextDay) startDate else startDate.plusDays(-1)
    var countedBusiness = 0
    var skippedNonWorking = 0
    while (countedBusiness < safeDays) {
        cursor = cursor.plusDays(1)
        if (cursor.isNonWorkingDay(fridayIsNonWorking)) {
            skippedNonWorking++
        } else {
            countedBusiness++
        }
    }
    val elapsed = (cursor.epochDay - startDate.epochDay).toInt().coerceAtLeast(0)
    return BusinessDayTermResult(
        dueDate = cursor,
        businessDaysRequested = safeDays,
        calendarDaysElapsed = elapsed,
        nonWorkingDaysSkipped = skippedNonWorking
    )
}

fun countBusinessDaysBetween(
    startDate: AgendaDate,
    endDate: AgendaDate,
    fridayIsNonWorking: Boolean = true
): BusinessDayCountResult {
    val (from, to) = if (startDate <= endDate) startDate to endDate else endDate to startDate
    val totalDays = (to.epochDay - from.epochDay).toInt()
    var business = 0
    var nonWorking = 0
    for (offset in 1L..totalDays.toLong()) {
        val d = from.plusDays(offset)
        if (d.isNonWorkingDay(fridayIsNonWorking)) nonWorking++ else business++
    }
    return BusinessDayCountResult(
        totalCalendarDays = totalDays,
        businessDays = business,
        nonWorkingDays = nonWorking
    )
}

fun formatTimeMinutes(timeMinutes: Int): String {
    if (timeMinutes < 0) return "Todo el día"
    val h = (timeMinutes / 60).coerceIn(0, 23)
    val m = (timeMinutes % 60).coerceIn(0, 59)
    return "%02d:%02d".format(h, m)
}

fun formatReminderLabel(minutesBefore: Int): String = when {
    minutesBefore < 0 -> "Sin alerta"
    minutesBefore == 0 -> "A la hora exacta"
    minutesBefore < 60 -> "$minutesBefore min antes"
    minutesBefore == 60 -> "1 hora antes"
    minutesBefore < 1440 && minutesBefore % 60 == 0 -> "${minutesBefore / 60} horas antes"
    minutesBefore < 1440 -> "${minutesBefore / 60} h ${minutesBefore % 60} m antes"
    minutesBefore == 1440 -> "1 día antes"
    minutesBefore % 1440 == 0 -> "${minutesBefore / 1440} días antes"
    else -> {
        val days = minutesBefore / 1440
        val hours = (minutesBefore % 1440) / 60
        if (hours > 0) "$days d $hours h antes" else "$days días antes"
    }
}

data class AgendaEntry(
    val id: String,
    val userId: String,
    val title: String,
    val description: String = "",
    val category: EntryCategory = EntryCategory.TRABAJO,
    val entryType: EntryType = EntryType.TAREA,
    val caseNumber: String = "",
    val legalSubject: String = "",
    val courtOrLocation: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val dateEpochDay: Long = AgendaDate.today().epochDay,
    val timeMinutes: Int = 540, // 09:00
    val reminderMinutesBefore: Int = 60,
    val completed: Boolean = false,
    val urgent: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = false
) {
    val date: AgendaDate get() = AgendaDate.fromEpochDay(dateEpochDay)
    val isJudicialPriority: Boolean
        get() = !completed && (entryType == EntryType.AUDIENCIA || entryType == EntryType.PLAZO_LEGAL || urgent)
}

@Keep
@IgnoreExtraProperties
data class FirestoreAgendaEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = EntryCategory.TRABAJO.firestoreValue,
    val entryType: String = EntryType.TAREA.firestoreValue,
    val caseNumber: String = "",
    val legalSubject: String = "",
    val courtOrLocation: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val dateEpochDay: Long = 0L,
    val timeMinutes: Long = -1L,
    val reminderMinutesBefore: Long = -1L,
    val completed: Boolean = false,
    val urgent: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): AgendaEntry = AgendaEntry(
        id = id,
        userId = userId,
        title = title,
        description = description,
        category = EntryCategory.fromRaw(category),
        entryType = EntryType.fromRaw(entryType),
        caseNumber = caseNumber,
        legalSubject = legalSubject,
        courtOrLocation = courtOrLocation,
        clientName = clientName,
        clientPhone = clientPhone,
        dateEpochDay = dateEpochDay,
        timeMinutes = timeMinutes.toInt(),
        reminderMinutesBefore = reminderMinutesBefore.toInt(),
        completed = completed,
        urgent = urgent,
        createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
        pendingSync = false
    )
}
