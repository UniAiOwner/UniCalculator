package com.unicalculator.core.common.time

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Universal App-Wide Time & Date Provider for UniCalculator.
 * Guarantees real-time dynamic date & time awareness across all calculator screens.
 */
object AppTimeProvider {
    fun now(): LocalDateTime = LocalDateTime.now()
    fun today(): LocalDate = LocalDate.now()
    fun currentTime(): LocalTime = LocalTime.now()

    fun formatTodayVedic(locale: Locale = Locale.ENGLISH): String {
        val formatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)
        return today().format(formatter)
    }

    fun formatCurrentTimeVedic(locale: Locale = Locale.ENGLISH): String {
        val formatter = DateTimeFormatter.ofPattern("hh:mm a", locale)
        return currentTime().format(formatter)
    }

    fun formatLiveHeader(): String {
        return "${formatTodayVedic()} • ${formatCurrentTimeVedic()}"
    }

    fun formatShortDate(date: LocalDate, locale: Locale = Locale.ENGLISH): String {
        val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
        return date.format(formatter)
    }
}
