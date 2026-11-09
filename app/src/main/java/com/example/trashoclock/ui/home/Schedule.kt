package com.example.trashoclock.ui.home

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.TextStyle
import java.util.Locale

/** The Sunday-to-Saturday week containing [date]. */
fun weekOf(date: LocalDate): List<LocalDate> {
    // DayOfWeek numbers run Monday = 1 … Sunday = 7, so "% 7" gives days since Sunday
    val sunday = date.minusDays((date.dayOfWeek.value % 7).toLong())
    return (0L..6L).map { sunday.plusDays(it) }
}

// Day and month names come from [locale], so they follow the app language
// ("Mon" / "Lun"); tests use the English default.

/** "Sun", "Mon", … */
fun shortDayName(date: LocalDate, locale: Locale = Locale.US): String = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)

/** "Monday", … */
fun dayName(day: DayOfWeek, locale: Locale = Locale.US): String = day.getDisplayName(TextStyle.FULL, locale)

/** "Oct 14, 2026" */
fun fullDate(date: LocalDate, locale: Locale = Locale.US): String =
    date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", locale))

/**
 * One document from the Firestore "Schedules" collection: the weekdays and time
 * the truck comes to a barangay. [timeLabel] is the Time field as typed in Firestore
 * ("11:30 AM"); [time] is that parsed, or null if it isn't in "h:mm AM/PM" form.
 */
data class PickUpSchedule(val days: List<DayOfWeek>, val timeLabel: String) {
    val time: LocalTime? = parseTime(timeLabel)

    companion object {
        /** Builds a schedule from the Firestore fields, skipping day names it doesn't recognize. */
        fun fromFirestore(days: List<String>, time: String): PickUpSchedule =
            PickUpSchedule(days.mapNotNull(::parseDay).distinct(), time.trim())
    }
}

private fun parseDay(name: String): DayOfWeek? =
    DayOfWeek.entries.find { it.name.equals(name.trim(), ignoreCase = true) }

private val TimeFormat = DateTimeFormatterBuilder()
    .parseCaseInsensitive()
    .appendPattern("h:mm a")
    .toFormatter(Locale.US)

private fun parseTime(text: String): LocalTime? =
    try {
        LocalTime.parse(text.trim(), TimeFormat)
    } catch (_: Exception) {
        null
    }

/**
 * The next date the truck comes, counting today only while its time hasn't passed yet.
 * Null if the schedule has no days.
 */
fun nextPickUp(schedule: PickUpSchedule, today: LocalDate, now: LocalTime): LocalDate? =
    (0L..7L).map { today.plusDays(it) }.firstOrNull { date ->
        date.dayOfWeek in schedule.days &&
            !(date == today && schedule.time != null && now.isAfter(schedule.time))
    }

/** "Monday & Thursday", in the order Firestore lists them (Home shows "Every Monday & Thursday"). */
fun joinedDays(schedule: PickUpSchedule, locale: Locale = Locale.US): String =
    schedule.days.joinToString(" & ") { dayName(it, locale) }

private val HourFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

/** "8:00 AM" */
fun hourLabel(hour: LocalTime): String = hour.format(HourFormat)

/**
 * The seven hour rows shown in the schedule card, with the pick-up hour fourth
 * (11:30 AM gives 8:00 AM … 2:00 PM, as in the design).
 */
fun scheduleHours(pickUpTime: LocalTime?): List<LocalTime> {
    val first = ((pickUpTime?.hour ?: 11) - 3).coerceIn(0, 17)
    return (0..6).map { LocalTime.of(first + it, 0) }
}
