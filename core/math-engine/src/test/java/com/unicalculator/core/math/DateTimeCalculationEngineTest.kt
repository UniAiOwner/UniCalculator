package com.unicalculator.core.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DateTimeCalculationEngineTest {

    @Test
    fun `test exact age calculation across standard years`() {
        val birthDate = LocalDate.of(2000, 1, 15)
        val asOfDate = LocalDate.of(2026, 10, 14)

        val result = DateTimeCalculationEngine.calculateAge(birthDate, asOfDate)

        assertEquals(26, result.years)
        assertEquals(8, result.months)
        assertEquals(29, result.days)
        assertEquals("Capricorn ♑", result.zodiacSign)
        assertEquals("Saturday", result.dayOfWeekBorn)
        assertTrue(result.totalDays > 9700)
    }

    @Test
    fun `test leap year birth date calculation`() {
        val leapBirth = LocalDate.of(2004, 2, 29)
        val asOfDate = LocalDate.of(2026, 3, 1)

        val result = DateTimeCalculationEngine.calculateAge(leapBirth, asOfDate)

        assertEquals(22, result.years)
        assertEquals(0, result.months)
        assertEquals(1, result.days)
        assertEquals("Pisces ♓", result.zodiacSign)
        assertEquals("Sunday", result.dayOfWeekBorn)
    }

    @Test
    fun `test future birth date returns zero guarded result`() {
        val futureBirth = LocalDate.of(2030, 5, 20)
        val asOfDate = LocalDate.of(2026, 10, 14)

        val result = DateTimeCalculationEngine.calculateAge(futureBirth, asOfDate)

        assertEquals(0, result.years)
        assertEquals(0, result.months)
        assertEquals(0, result.days)
        assertEquals(0L, result.totalDays)
    }

    @Test
    fun `test next birthday calculation`() {
        val birthDate = LocalDate.of(1995, 12, 25)
        val asOfDate = LocalDate.of(2026, 10, 14)

        val result = DateTimeCalculationEngine.calculateAge(birthDate, asOfDate)

        // Birthday is in December, as of October: 2 months and 11 days away
        assertEquals(2, result.nextBirthdayMonths)
        assertEquals(11, result.nextBirthdayDays)
        assertEquals("Friday", result.nextBirthdayDayOfWeek)
    }

    @Test
    fun `test date difference and arithmetic`() {
        val d1 = LocalDate.of(2026, 1, 1)
        val d2 = LocalDate.of(2026, 2, 1)

        val (period, days) = DateTimeCalculationEngine.calculateDateDifference(d1, d2)
        assertEquals(31L, days)
        assertEquals(1, period.months)

        val added = DateTimeCalculationEngine.addDays(d1, 45)
        assertEquals(LocalDate.of(2026, 2, 15), added)
    }
}
