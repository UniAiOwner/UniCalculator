package com.unicalculator.core.math

import com.unicalculator.core.model.AgeCalculationResult
import java.time.LocalDate
import java.time.Period
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Enterprise DateTime Precision Engine for UniCalculator.
 * Computes exact calendar age, next birthday countdowns, lifetime metrics,
 * and date arithmetic using official Gregorian rules (accounting for leap years and month lengths).
 */
object DateTimeCalculationEngine {

    fun calculateAge(
        birthDate: LocalDate,
        asOfDate: LocalDate = LocalDate.now()
    ): AgeCalculationResult {
        val zodiac = getZodiacSign(birthDate.dayOfMonth, birthDate.monthValue)
        val dayOfWeekBorn = birthDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

        if (birthDate.isAfter(asOfDate)) {
            // Guard against future birth date
            return AgeCalculationResult(
                years = 0,
                months = 0,
                days = 0,
                totalDays = 0,
                totalWeeks = 0,
                totalHours = 0,
                totalMinutes = 0,
                dayOfWeekBorn = dayOfWeekBorn,
                nextBirthdayMonths = 0,
                nextBirthdayDays = 0,
                nextBirthdayDayOfWeek = "",
                zodiacSign = zodiac,
                formattedAgeString = "0 Years, 0 Months, 0 Days"
            )
        }

        val period = Period.between(birthDate, asOfDate)
        val years = period.years
        val months = period.months
        val days = period.days

        val totalDays = ChronoUnit.DAYS.between(birthDate, asOfDate)
        val totalWeeks = totalDays / 7
        val totalHours = totalDays * 24
        val totalMinutes = totalHours * 60

        // Calculate Next Birthday
        var nextBirthday = birthDate.withYear(asOfDate.year)
        if (nextBirthday.isBefore(asOfDate) || nextBirthday.isEqual(asOfDate)) {
            nextBirthday = nextBirthday.plusYears(1)
        }

        val nextBdayPeriod = Period.between(asOfDate, nextBirthday)
        val nextBdayMonths = nextBdayPeriod.months
        val nextBdayDays = nextBdayPeriod.days
        val nextBdayDayOfWeek = nextBirthday.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

        return AgeCalculationResult(
            years = years,
            months = months,
            days = days,
            totalDays = totalDays,
            totalWeeks = totalWeeks,
            totalHours = totalHours,
            totalMinutes = totalMinutes,
            dayOfWeekBorn = dayOfWeekBorn,
            nextBirthdayMonths = nextBdayMonths,
            nextBirthdayDays = nextBdayDays,
            nextBirthdayDayOfWeek = nextBdayDayOfWeek,
            zodiacSign = zodiac,
            formattedAgeString = "$years Years, $months Months, $days Days"
        )
    }

    fun calculateDateDifference(
        fromDate: LocalDate,
        toDate: LocalDate
    ): Pair<Period, Long> {
        val start = if (fromDate.isBefore(toDate)) fromDate else toDate
        val end = if (fromDate.isBefore(toDate)) toDate else fromDate
        val period = Period.between(start, end)
        val totalDays = ChronoUnit.DAYS.between(start, end)
        return Pair(period, totalDays)
    }

    fun addDays(date: LocalDate, days: Long): LocalDate = date.plusDays(days)
    fun subtractDays(date: LocalDate, days: Long): LocalDate = date.minusDays(days)
    fun addMonths(date: LocalDate, months: Long): LocalDate = date.plusMonths(months)
    fun subtractMonths(date: LocalDate, months: Long): LocalDate = date.minusMonths(months)

    fun getZodiacSign(day: Int, month: Int): String {
        return when (month) {
            1 -> if (day < 20) "Capricorn ♑" else "Aquarius ♒"
            2 -> if (day < 19) "Aquarius ♒" else "Pisces ♓"
            3 -> if (day < 21) "Pisces ♓" else "Aries ♈"
            4 -> if (day < 20) "Aries ♈" else "Taurus ♉"
            5 -> if (day < 21) "Taurus ♉" else "Gemini ♊"
            6 -> if (day < 21) "Gemini ♊" else "Cancer ♋"
            7 -> if (day < 23) "Cancer ♋" else "Leo ♌"
            8 -> if (day < 23) "Leo ♌" else "Virgo ♍"
            9 -> if (day < 23) "Virgo ♍" else "Libra ♎"
            10 -> if (day < 23) "Libra ♎" else "Scorpio ♏"
            11 -> if (day < 22) "Scorpio ♏" else "Sagittarius ♐"
            12 -> if (day < 22) "Sagittarius ♐" else "Capricorn ♑"
            else -> "Unknown"
        }
    }
}
