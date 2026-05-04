package com.sa.KCalendar.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CalendarConverterTest {

    @Test
    fun testToKashmiriDate_Navreh() {
        val date = LocalDate.of(2024, 4, 9) // Navreh 2024 was approx April 9
        val kashmiriDate = CalendarConverter.toKashmiriDate(date)
        
        assertEquals("Tsitter", kashmiriDate.monthName)
        assertEquals(2024 + 3076, kashmiriDate.year)
    }

    @Test
    fun testToKashmiriDate_BeforeNavreh() {
        val date = LocalDate.of(2024, 1, 1)
        val kashmiriDate = CalendarConverter.toKashmiriDate(date)
        
        assertEquals("Poh", kashmiriDate.monthName)
        assertEquals(2024 + 3075, kashmiriDate.year)
    }

    @Test
    fun testToHijriDate() {
        val date = LocalDate.of(2024, 10, 24)
        val hijriDate = CalendarConverter.toHijriDate(date)
        
        // 24 Oct 2024 is approx 21 Rabi' II 1446
        // The exact string might vary by locale or Hijrah calendar variant, 
        // but it should contain "1446"
        assert(hijriDate.contains("1446"))
    }
}
