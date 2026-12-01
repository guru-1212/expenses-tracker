package com.paisatrack.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object Dates {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val dayHeaderFmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    private val shortFmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val fullFmt = DateTimeFormatter.ofPattern("d MMM yyyy · h:mm a", Locale.ENGLISH)
    private val csvDate = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)
    private val csvTime = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    fun localDateTime(ts: Long): LocalDateTime = Instant.ofEpochMilli(ts).atZone(zone).toLocalDateTime()
    fun localDate(ts: Long): LocalDate = localDateTime(ts).toLocalDate()

    /** "2026-11" */
    fun monthKey(ts: Long): String = YearMonth.from(localDateTime(ts)).toString()

    /** "2026-11" -> "November 2026" */
    fun monthLabel(key: String): String {
        val ym = YearMonth.parse(key)
        return ym.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + ym.year
    }

    /** "2026-11" -> "Nov 2026" */
    fun shortMonthLabel(key: String): String {
        val ym = YearMonth.parse(key)
        return ym.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + ym.year
    }

    fun dayHeader(date: LocalDate): String = date.format(dayHeaderFmt).uppercase(Locale.ENGLISH)
    fun shortDate(ts: Long): String = localDateTime(ts).format(shortFmt)
    fun full(ts: Long): String = localDateTime(ts).format(fullFmt)
    fun csvDate(ts: Long): String = localDateTime(ts).format(csvDate)
    fun csvTime(ts: Long): String = localDateTime(ts).format(csvTime)
}
