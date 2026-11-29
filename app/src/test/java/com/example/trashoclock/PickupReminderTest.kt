package com.example.trashoclock

import com.example.trashoclock.notifications.PickupReminders
import com.example.trashoclock.ui.home.PickUpSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class PickupReminderTest {
    // Barangay A: Monday & Thursday. Oct 12, 2026 is a Monday.
    private val barangayA = PickUpSchedule.fromFirestore(listOf("Monday", "Thursday"), "11:30 AM")

    @Test
    fun remindsTheEveningBeforeTheNextPickup() {
        // Monday noon: next pickup Thursday, so Wednesday 7 PM
        assertEquals(LocalDateTime.of(2026, 10, 14, 19, 0), PickupReminders.nextReminderAt(barangayA, LocalDateTime.of(2026, 10, 12, 12, 0)))
    }

    @Test
    fun eveningBeforePickupIsTonightUntilSeven() {
        // Wednesday 6 PM: tonight at 7
        assertEquals(LocalDateTime.of(2026, 10, 14, 19, 0), PickupReminders.nextReminderAt(barangayA, LocalDateTime.of(2026, 10, 14, 18, 0)))
        // Wednesday 8 PM: tonight's has passed, so Sunday 7 PM (for Monday)
        assertEquals(LocalDateTime.of(2026, 10, 18, 19, 0), PickupReminders.nextReminderAt(barangayA, LocalDateTime.of(2026, 10, 14, 20, 0)))
    }

    @Test
    fun singleDayRepeatsWeekly() {
        val mondays = PickUpSchedule.fromFirestore(listOf("Monday"), "11:30 AM")
        // Sunday 8 PM, just after the reminder: next is the following Sunday
        assertEquals(LocalDateTime.of(2026, 10, 25, 19, 0), PickupReminders.nextReminderAt(mondays, LocalDateTime.of(2026, 10, 18, 20, 0)))
    }

    @Test
    fun noDaysMeansNoReminder() {
        assertNull(PickupReminders.nextReminderAt(PickUpSchedule.fromFirestore(emptyList(), ""), LocalDateTime.of(2026, 10, 12, 12, 0)))
    }
}
