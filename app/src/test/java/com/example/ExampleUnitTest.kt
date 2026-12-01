package com.example

import com.example.model.AgendaDate
import com.example.model.EntryType
import com.example.model.calculateBusinessDeadline
import com.example.model.countBusinessDaysBetween
import com.example.model.formatReminderLabel
import com.example.model.formatTimeMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun agendaDate_epochRoundTrip_andWeekday_areExact() {
        // 2026-11-30 is Monday (1)
        val date = AgendaDate(2026, 11, 30)
        val roundTrip = AgendaDate.fromEpochDay(date.epochDay)
        assertEquals(date, roundTrip)
        assertEquals(1, date.dayOfWeekMondayFirst())
        assertEquals("Noviembre 2026", date.monthYearLabel())
    }

    @Test
    fun agendaDate_leapYear_februaryHas29Days() {
        assertEquals(29, AgendaDate.daysInMonth(2024, 2))
        assertEquals(28, AgendaDate.daysInMonth(2026, 2))
    }

    @Test
    fun agendaDate_nonWorkingDays_markFridaySaturdaySundayWhenEnabled() {
        // 2026-11-30 (Mon) through 2026-12-06 (Sun)
        val monday = AgendaDate(2026, 11, 30)
        val thursday = AgendaDate(2026, 12, 3)
        val friday = AgendaDate(2026, 12, 4)
        val saturday = AgendaDate(2026, 12, 5)
        val sunday = AgendaDate(2026, 12, 6)

        assertFalse(monday.isNonWorkingDay(fridayIsNonWorking = true))
        assertFalse(thursday.isNonWorkingDay(fridayIsNonWorking = true))
        assertTrue(friday.isNonWorkingDay(fridayIsNonWorking = true))
        assertTrue(saturday.isNonWorkingDay(fridayIsNonWorking = true))
        assertTrue(sunday.isNonWorkingDay(fridayIsNonWorking = true))

        assertFalse(friday.isNonWorkingDay(fridayIsNonWorking = false))
        assertTrue(saturday.isNonWorkingDay(fridayIsNonWorking = false))
        assertTrue(sunday.isNonWorkingDay(fridayIsNonWorking = false))
    }

    @Test
    fun calculateBusinessDeadline_skipsFridaySaturdaySunday() {
        // Start Monday 2026-11-30, count 5 business days starting next day:
        // Day 1: Tue Dec 1, Day 2: Wed Dec 2, Day 3: Thu Dec 3,
        // Skip Fri Dec 4, Sat Dec 5, Sun Dec 6,
        // Day 4: Mon Dec 7, Day 5: Tue Dec 8
        val start = AgendaDate(2026, 11, 30)
        val result = calculateBusinessDeadline(
            startDate = start,
            businessDays = 5,
            countFromNextDay = true,
            fridayIsNonWorking = true
        )
        assertEquals(AgendaDate(2026, 12, 8), result.dueDate)
        assertEquals(5, result.businessDaysRequested)
        assertEquals(8, result.calendarDaysElapsed)
        assertEquals(3, result.nonWorkingDaysSkipped)
    }

    @Test
    fun countBusinessDaysBetween_calculatesExactWorkingAndNonWorkingDays() {
        // Mon Nov 30 to Mon Dec 7 (7 calendar days: Dec 1..Dec 7 -> Tue, Wed, Thu, Mon = 4 business; Fri, Sat, Sun = 3 non-working)
        val result = countBusinessDaysBetween(
            startDate = AgendaDate(2026, 11, 30),
            endDate = AgendaDate(2026, 12, 7),
            fridayIsNonWorking = true
        )
        assertEquals(7, result.totalCalendarDays)
        assertEquals(4, result.businessDays)
        assertEquals(3, result.nonWorkingDays)
    }

    @Test
    fun formatHelpers_returnExpectedSpanishLabels() {
        assertEquals("09:00", formatTimeMinutes(540))
        assertEquals("Todo el día", formatTimeMinutes(-1))
        assertEquals("1 hora antes", formatReminderLabel(60))
        assertEquals("3 horas antes", formatReminderLabel(180))
        assertEquals("1 día antes", formatReminderLabel(1440))
        assertEquals("2 días antes", formatReminderLabel(2880))
        assertEquals("3 días antes", formatReminderLabel(4320))
        assertEquals("Sin alerta", formatReminderLabel(-1))
        assertEquals(EntryType.REUNION, EntryType.fromRaw("REUNION"))
    }
}

