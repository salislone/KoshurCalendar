package com.sa.kcalendar.util

import com.sa.kcalendar.data.model.KashmiriDate
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Robust Kashmiri Solar Date Converter.
 * Based on accurate Srinagar-based Sankranti entry points.
 */
object CalendarConverter {

    /**
     * Converts Gregorian date to an accurate Kashmiri Solar Date.
     */
    fun toKashmiriDate(date: LocalDate): KashmiriDate {
        val year = date.year
        val transitions = mutableListOf<Pair<LocalDate, String>>()
        
        // Populate transitions for current, previous and next year to handle boundaries
        for (y in (year - 1)..(year + 1)) {
            transitions.add(LocalDate.of(y, 1, 14) to "Maag")
            transitions.add(LocalDate.of(y, 2, 13) to "Fagun")
            transitions.add(LocalDate.of(y, 3, 14) to "Tsitter")
            transitions.add(LocalDate.of(y, 4, 14) to "Vahek")
            transitions.add(LocalDate.of(y, 5, 15) to "Zeth")
            transitions.add(LocalDate.of(y, 6, 15) to "Haar")
            transitions.add(LocalDate.of(y, 7, 16) to "Shravun")
            transitions.add(LocalDate.of(y, 8, 16) to "Ba'drepeth")
            transitions.add(LocalDate.of(y, 9, 16) to "A'shid")
            transitions.add(LocalDate.of(y, 10, 17) to "Kartik")
            transitions.add(LocalDate.of(y, 11, 16) to "Monjhor")
            transitions.add(LocalDate.of(y, 12, 15) to "Poh")
        }
        
        // Ensure transitions are sorted chronologically
        transitions.sortBy { it.first }

        // Find the transition that is on or before the given date
        val latestTransition = transitions
            .filter { !it.first.isAfter(date) }
            .lastOrNull() ?: transitions[0]

        val startDate = latestTransition.first
        val monthName = latestTransition.second
        
        // Calculate day of the month (1-based)
        val kDay = ChronoUnit.DAYS.between(startDate, date).toInt() + 1
        
        // Saptarishi Year calculation. 
        // New Year (Navreh) is 1st Tsitter (usually March 14).
        // Saptarishi Year = Gregorian Year + 3076 (after Navreh)
        
        // Find the Navreh date for the current Gregorian year
        val navrehDate = LocalDate.of(year, 3, 14)
        val saptarishiYear = if (date.isBefore(navrehDate)) year + 3075 else year + 3076
        
        return KashmiriDate(
            day = kDay,
            monthName = monthName,
            year = saptarishiYear
        )
    }
}
