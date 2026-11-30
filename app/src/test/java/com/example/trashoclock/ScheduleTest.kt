package com.example.trashoclock

import com.example.trashoclock.ui.home.PickUpSchedule
import com.example.trashoclock.ui.home.dayName
import com.example.trashoclock.ui.home.joinedDays
import com.example.trashoclock.ui.home.fullDate
import com.example.trashoclock.ui.home.hourLabel
import com.example.trashoclock.ui.home.nextPickUp
import com.example.trashoclock.ui.home.scheduleHours
import com.example.trashoclock.ui.home.shortDayName
import com.example.trashoclock.ui.home.weekOf
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class ScheduleTest {
    private fun labels(today: LocalDate) = weekOf(today).map { "${shortDayName(it)} ${it.dayOfMonth}" }

    @Test
    fun wednesdayShowsItsSundayToSaturdayWeek() {
        assertEquals(
            listOf("Sun 11", "Mon 12", "Tue 13", "Wed 14", "Thu 15", "Fri 16", "Sat 17"),
            labels(LocalDate.of(2026, 10, 14)),
        )
    }

    @Test
    fun sundayStartsItsOwnWeek() {
        assertEquals(LocalDate.of(2026, 10, 11), weekOf(LocalDate.of(2026, 10, 11)).first())
    }

    @Test
    fun saturdayEndsTheWeek() {
        assertEquals(LocalDate.of(2026, 10, 17), weekOf(LocalDate.of(2026, 10, 17)).last())
    }

    @Test
    fun weekCanSpanMonthAndYear() {
        assertEquals(
            listOf("Sun 27", "Mon 28", "Tue 29", "Wed 30", "Thu 31", "Fri 1", "Sat 2"),
            labels(LocalDate.of(2026, 12, 31)),
        )
    }

    @Test
    fun fullDateFormat() {
        assertEquals("Oct 14, 2026", fullDate(LocalDate.of(2026, 10, 14)))
    }

    // Barangay A: Monday & Thursday, 11:30 AM. Oct 12, 2026 is a Monday.
    private val barangayA = PickUpSchedule.fromFirestore(listOf("Monday", "Thursday"), "11:30 AM")
    private val morning = LocalTime.of(9, 0)

    @Test
    fun pickUpDayBeforeItsTimeIsToday() {
        assertEquals(LocalDate.of(2026, 10, 12), nextPickUp(barangayA, LocalDate.of(2026, 10, 12), morning))
    }

    @Test
    fun pickUpDayAfterItsTimeMovesOn() {
        // Monday afternoon: the next one is Thursday
        assertEquals(LocalDate.of(2026, 10, 15), nextPickUp(barangayA, LocalDate.of(2026, 10, 12), LocalTime.of(13, 0)))
    }

    @Test
    fun dayBeforePickUpIsTomorrow() {
        assertEquals(LocalDate.of(2026, 10, 15), nextPickUp(barangayA, LocalDate.of(2026, 10, 14), morning))
    }

    @Test
    fun onlyPickUpDayAfterItsTimeIsNextWeek() {
        val mondays = PickUpSchedule.fromFirestore(listOf("Monday"), "11:30 AM")
        assertEquals(LocalDate.of(2026, 10, 19), nextPickUp(mondays, LocalDate.of(2026, 10, 12), LocalTime.of(13, 0)))
    }

    @Test
    fun dayNamesIgnoreCaseAndUnknownOnes() {
        val schedule = PickUpSchedule.fromFirestore(listOf(" tuesday", "FRIDAY", "Someday"), "11:30 am")
        assertEquals(listOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY), schedule.days)
        assertEquals(LocalTime.of(11, 30), schedule.time)
    }

    @Test
    fun emptyScheduleHasNoNextPickUp() {
        assertEquals(null, nextPickUp(PickUpSchedule.fromFirestore(emptyList(), ""), LocalDate.of(2026, 10, 12), morning))
    }

    @Test
    fun dayNamesFollowLocale() {
        assertEquals("Lunes", dayName(DayOfWeek.MONDAY, Locale.forLanguageTag("fil")))
    }

    @Test
    fun everyJoinsDaysWithAmpersand() {
        assertEquals("Monday & Thursday", joinedDays(barangayA))
    }

    @Test
    fun hourRowsPutPickUpFourth() {
        assertEquals(
            listOf("8:00 AM", "9:00 AM", "10:00 AM", "11:00 AM", "12:00 PM", "1:00 PM", "2:00 PM"),
            scheduleHours(barangayA.time).map(::hourLabel),
        )
    }
}
