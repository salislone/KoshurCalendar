package com.sa.kcalendar.util

import android.util.Log
import com.sa.kcalendar.data.model.IslamicOverride
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Authoritative Hijri Engine for Jammu & Kashmir.
 * This engine prioritizes Admin sightings (overrides) from GitHub as calculation seeds.
 */
object HijriEngine {
    private const val TAG = "HijriEngine"

    // Base System Seed (1 Shawwal 1447 = March 21, 2026)
    private val SYSTEM_SEED_G = LocalDate.of(2026, 3, 21)
    private val SYSTEM_SEED_H = HijriDate(1447, 10, 1)

    @Volatile
    private var checkpoints: List<Pair<LocalDate, HijriDate>> = listOf(SYSTEM_SEED_G to SYSTEM_SEED_H)
    
    private val knownMonthLengths = mutableMapOf<String, Int>()

    private val dateFormats = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("yyyy-M-d"),
        DateTimeFormatter.ofPattern("yyyy/M/d"),
        DateTimeFormatter.ofPattern("d-M-yyyy")
    )

    /**
     * Updates the engine config after strict validation.
     * Throws IllegalArgumentException if the configuration is invalid.
     */
    fun updateConfig(overrides: List<IslamicOverride>, monthLengths: Map<String, Int>) {
        Log.d(TAG, "Validating Engine Update: ${overrides.size} overrides")
        
        val tempCheckpoints = mutableListOf<Pair<LocalDate, HijriDate>>()
        tempCheckpoints.add(SYSTEM_SEED_G to SYSTEM_SEED_H)

        overrides.forEach { ov ->
            parseDateString(ov.gregorianDate)?.let { date ->
                tempCheckpoints.add(date to HijriDate(ov.hijriYear, ov.hijriMonth, ov.hijriDay))
            }
        }
        
        val sortedCheckpoints = tempCheckpoints.distinctBy { it.first }.sortedBy { it.first }
        val tempMonthLengths = mutableMapOf<String, Int>()
        monthLengths.forEach { (key, value) ->
            val cleanKey = key.replace("-0", "-")
            if (value !in 29..30) {
                throw IllegalArgumentException("Invalid month length for $cleanKey: $value. Hijri months must be 29 or 30 days.")
            }
            tempMonthLengths[cleanKey] = value
        }

        // Validate transitions between anchors
        for (i in 0 until sortedCheckpoints.size - 1) {
            val (g1, h1) = sortedCheckpoints[i]
            val (g2, h2) = sortedCheckpoints[i + 1]
            
            val daysDiff = ChronoUnit.DAYS.between(g1, g2).toInt()
            if (daysDiff <= 0) {
                throw IllegalArgumentException("Override date error: $g2 must be after $g1")
            }

            // Check if anchors are exactly 1 Hijri month apart
            val monthsDiff = (h2.year - h1.year) * 12 + (h2.month - h1.month)
            if (h1.day == 1 && h2.day == 1 && monthsDiff == 1) {
                if (daysDiff !in 29..30) {
                    throw IllegalArgumentException("Invalid transition: Month starting $g1 has $daysDiff days. Hijri months must be 29 or 30 days.")
                }
                tempMonthLengths["${h1.year}-${h1.month}"] = daysDiff
            }

            // Validation against sequence "1 then again 1" or skips
            // We run a dry calculation between checkpoints to ensure no duplicates or invalid gaps
            validateSequence(g1, h1, g2, h2, tempMonthLengths)
        }

        // If validation passed, apply changes
        this.checkpoints = sortedCheckpoints
        this.knownMonthLengths.clear()
        this.knownMonthLengths.putAll(tempMonthLengths)
        Log.d(TAG, "Engine updated successfully with ${checkpoints.size} valid anchors")
    }

    private fun validateSequence(g1: LocalDate, h1: HijriDate, g2: LocalDate, h2: HijriDate, lengths: Map<String, Int>) {
        val diff = ChronoUnit.DAYS.between(g1, g2).toInt()
        var y = h1.year
        var m = h1.month
        var d = h1.day

        repeat(diff) {
            val len = lengths["$y-$m"] ?: if (m % 2 != 0) 30 else 29
            d++
            if (d > len) {
                d = 1
                m++
                if (m > 12) { m = 1; y++ }
            }
        }

        if (y != h2.year || m != h2.month || d != h2.day) {
            throw IllegalArgumentException("Logical gap: Sequence from $g1 (${h1.month}/${h1.day}) to $g2 does not match override (${h2.month}/${h2.day}). Check month lengths.")
        }
    }

    private fun parseDateString(s: String): LocalDate? {
        val trimmed = s.trim()
        for (fmt in dateFormats) {
            try { return LocalDate.parse(trimmed, fmt) } catch (e: Exception) {}
        }
        return null
    }

    data class HijriDate(val year: Int, val month: Int, val day: Int)

    fun getIslamicForGregorian(date: LocalDate): HijriDate {
        checkpoints.find { it.first == date }?.let { return it.second }

        val anchor = checkpoints.minByOrNull { 
            kotlin.math.abs(ChronoUnit.DAYS.between(it.first, date)) 
        } ?: (SYSTEM_SEED_G to SYSTEM_SEED_H)

        return runCalculation(anchor.first, anchor.second, date)
    }

    private fun runCalculation(baseG: LocalDate, baseH: HijriDate, target: LocalDate): HijriDate {
        val diff = ChronoUnit.DAYS.between(baseG, target).toInt()
        var y = baseH.year
        var m = baseH.month
        var d = baseH.day

        if (diff >= 0) {
            repeat(diff) {
                val len = getMonthLen(y, m)
                d++
                if (d > len) {
                    d = 1
                    m++
                    if (m > 12) { m = 1; y++ }
                }
            }
        } else {
            repeat(-diff) {
                d--
                if (d < 1) {
                    m--
                    if (m < 1) { m = 12; y-- }
                    d = getMonthLen(y, m)
                }
            }
        }
        return HijriDate(y, m, d)
    }

    private fun getMonthLen(y: Int, m: Int): Int {
        val key = "$y-$m"
        return knownMonthLengths[key] ?: if (m % 2 != 0) 30 else 29
    }

    fun getMonthName(m: Int) = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    ).getOrElse(m - 1) { "Unknown" }

    fun getShortMonthName(m: Int) = listOf(
        "Muh.", "Saf.", "Rab-I", "Rab-II",
        "Jum-I", "Jum-II", "Raj.", "Sha.",
        "Ram.", "Shaw.", "Dhu-Q", "Dhu-H"
    ).getOrElse(m - 1) { "Unk" }

    /**
     * Checks if a given date is the last Friday of Ramadan.
     */
    fun isJamatUlVida(date: LocalDate): Boolean {
        if (date.dayOfWeek.value != 5) return false // Friday is 5
        val hDate = getIslamicForGregorian(date)
        if (hDate.month != 9) return false
        
        // Check if there's another Friday in Ramadan after this one
        val nextFriday = date.plusDays(7)
        val nextHDate = getIslamicForGregorian(nextFriday)
        return nextHDate.month != 9
    }
}
