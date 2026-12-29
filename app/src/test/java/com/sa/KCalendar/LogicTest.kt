package com.sa.kcalendar

import com.sa.kcalendar.util.CalendarConverter
import com.sa.kcalendar.util.HijriEngine
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class LogicTest {
    @Test
    fun testNavigationToFeb2026() {
        val month = YearMonth.of(2026, 2)
        val firstDay = month.atDay(1)
        for (i in 0 until 42) {
            val date = firstDay.plusDays(i.toLong() - 7) // Simulate some days before/after
            HijriEngine.getIslamicForGregorian(date)
            CalendarConverter.toKashmiriDate(date)
        }
    }

    @Test
    fun testNavigationToFeb2027() {
        val month = YearMonth.of(2027, 2)
        val firstDay = month.atDay(1)
        for (i in 0 until 42) {
            val date = firstDay.plusDays(i.toLong() - 7)
            HijriEngine.getIslamicForGregorian(date)
            CalendarConverter.toKashmiriDate(date)
        }
    }
    
    @Test
    fun testFarFuture() {
        val date = LocalDate.of(2050, 1, 1)
        HijriEngine.getIslamicForGregorian(date)
        CalendarConverter.toKashmiriDate(date)
    }
}
