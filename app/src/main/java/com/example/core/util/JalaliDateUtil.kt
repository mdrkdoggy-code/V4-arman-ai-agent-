package com.example.core.util

import java.util.Calendar
import java.util.TimeZone

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<JalaliDate> {
    fun formatted(usePersianDigits: Boolean = false): String {
        val raw = "%04d/%02d/%02d".format(year, month, day)
        return if (usePersianDigits) JalaliDateUtil.toPersianDigits(raw) else raw
    }

    override fun compareTo(other: JalaliDate): Int {
        return compareValuesBy(this, other, { it.year }, { it.month }, { it.day })
    }
}

object JalaliDateUtil {
    private val persianMonthNames = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    private val englishJalaliMonthNames = listOf(
        "Farvardin", "Ordibehesht", "Khordad",
        "Tir", "Mordad", "Shahrivar",
        "Mehr", "Aban", "Azar",
        "Dey", "Bahman", "Esfand"
    )

    private val persianWeekdaysFull = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه"
    )

    private val persianWeekdaysShort = listOf(
        "ش", "ی", "د", "س", "چ", "پ", "ج"
    )

    private val englishWeekdaysFull = listOf(
        "Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday"
    )

    private val englishWeekdaysShort = listOf(
        "Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri"
    )

    fun toPersianDigits(input: String): String {
        val map = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(map[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun toLatinDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun isJalaliLeapYear(jy: Int): Boolean {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
        )
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            jp = jm
        }
        var n = jy - jp
        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4
        return leap == 0
    }

    fun daysInJalaliMonth(year: Int, month: Int): Int {
        return when {
            month in 1..6 -> 31
            month in 7..11 -> 30
            month == 12 -> if (isJalaliLeapYear(year)) 30 else 29
            else -> 0
        }
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jyAdj = jy + 1595
        var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val salA = intArrayOf(
            0, 31,
            if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28,
            31, 30, 31, 30, 31, 31, 30, 31, 30, 31
        )
        var gm = 1
        while (gm <= 12 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun toJalali(epochMillis: Long): JalaliDate {
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.timeInMillis = epochMillis
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun toEpochMillis(jy: Int, jm: Int, jd: Int): Long {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.set(gy, gm - 1, gd, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun toGregorianIso(jy: Int, jm: Int, jd: Int): String {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        return "%04d-%02d-%02d".format(gy, gm, gd)
    }

    /**
     * Returns 0 for Saturday, 1 for Sunday, ..., 6 for Friday (Iranian week standard).
     */
    fun dayOfWeekSaturdayFirst(jy: Int, jm: Int, jd: Int): Int {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.set(gy, gm - 1, gd, 12, 0, 0)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun monthName(month: Int, isPersian: Boolean): String {
        val list = if (isPersian) persianMonthNames else englishJalaliMonthNames
        return list.getOrElse(month - 1) { "" }
    }

    fun weekdayName(satFirstIndex: Int, isPersian: Boolean, short: Boolean = false): String {
        val list = when {
            isPersian && short -> persianWeekdaysShort
            isPersian -> persianWeekdaysFull
            short -> englishWeekdaysShort
            else -> englishWeekdaysFull
        }
        return list.getOrElse(satFirstIndex.mod(7)) { "" }
    }

    fun addMonths(jy: Int, jm: Int, deltaMonths: Int): Pair<Int, Int> {
        val zeroBased = jy * 12 + (jm - 1) + deltaMonths
        val newYear = Math.floorDiv(zeroBased, 12)
        val newMonth = Math.floorMod(zeroBased, 12) + 1
        return newYear to newMonth
    }

    fun addDays(jalali: JalaliDate, deltaDays: Int): JalaliDate {
        val (gy, gm, gd) = jalaliToGregorian(jalali.year, jalali.month, jalali.day)
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.set(gy, gm - 1, gd, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun monthGridCells(jy: Int, jm: Int): List<JalaliDate?> {
        val totalDays = daysInJalaliMonth(jy, jm)
        val leadingEmpty = dayOfWeekSaturdayFirst(jy, jm, 1)
        val cells = ArrayList<JalaliDate?>(42)
        repeat(leadingEmpty) { cells.add(null) }
        for (day in 1..totalDays) {
            cells.add(JalaliDate(jy, jm, day))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    fun weekDaysAround(jy: Int, jm: Int, jd: Int): List<JalaliDate> {
        val offset = dayOfWeekSaturdayFirst(jy, jm, jd)
        val saturday = addDays(JalaliDate(jy, jm, jd), -offset)
        return (0..6).map { addDays(saturday, it) }
    }

    fun formatJalali(epochMillis: Long, usePersianDigits: Boolean = false): String {
        return toJalali(epochMillis).formatted(usePersianDigits)
    }

    fun formatJalaliVerbose(epochMillis: Long, isPersian: Boolean): String {
        val j = toJalali(epochMillis)
        return if (isPersian) {
            val monthName = persianMonthNames.getOrElse(j.month - 1) { "" }
            toPersianDigits("${j.day} $monthName ${j.year}")
        } else {
            val monthName = englishJalaliMonthNames.getOrElse(j.month - 1) { "" }
            "${j.day} $monthName ${j.year}"
        }
    }

    fun parseJalali(rawInput: String): JalaliDate? {
        val normalized = toLatinDigits(rawInput.trim()).replace('-', '/')
        val parts = normalized.split("/")
        if (parts.size != 3) return null
        val jy = parts[0].toIntOrNull() ?: return null
        val jm = parts[1].toIntOrNull() ?: return null
        val jd = parts[2].toIntOrNull() ?: return null
        if (jy !in 1300..1500) return null
        if (jm !in 1..12) return null
        val maxDay = daysInJalaliMonth(jy, jm)
        if (jd !in 1..maxDay) return null
        return JalaliDate(jy, jm, jd)
    }

    fun parseJalaliToEpochMillis(rawInput: String): Long? {
        val j = parseJalali(rawInput) ?: return null
        return toEpochMillis(j.year, j.month, j.day)
    }

    fun currentJalaliString(usePersianDigits: Boolean = false): String {
        return formatJalali(System.currentTimeMillis(), usePersianDigits)
    }

    fun startOfDayEpochMillis(date: JalaliDate): Long {
        val (gy, gm, gd) = jalaliToGregorian(date.year, date.month, date.day)
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.set(gy, gm - 1, gd, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun endOfDayEpochMillis(date: JalaliDate): Long {
        val (gy, gm, gd) = jalaliToGregorian(date.year, date.month, date.day)
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.set(gy, gm - 1, gd, 23, 59, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    /**
     * Converts a Jalali date and minutes since midnight (0..1439) to local device epochMillis.
     */
    fun toEpochMillisWithTime(date: JalaliDate, timeMinutes: Int): Long {
        val clamped = timeMinutes.coerceIn(0, 1439)
        val hour = clamped / 60
        val minute = clamped % 60
        val (gy, gm, gd) = jalaliToGregorian(date.year, date.month, date.day)
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.set(gy, gm - 1, gd, hour, minute, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun minutesOfDayFromEpoch(epochMillis: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.timeInMillis = epochMillis
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun formatTimeMinutes(timeMinutes: Int?, usePersianDigits: Boolean = false): String {
        if (timeMinutes == null) return ""
        val clamped = timeMinutes.coerceIn(0, 1439)
        val raw = "%02d:%02d".format(clamped / 60, clamped % 60)
        return if (usePersianDigits) toPersianDigits(raw) else raw
    }

    fun parseTimeMinutes(rawInput: String): Int? {
        val normalized = toLatinDigits(rawInput.trim())
        if (normalized.isEmpty()) return null
        val parts = normalized.split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    /**
     * Signed number of days from [from] to [to] (positive if [to] > [from]).
     */
    fun daysBetween(from: JalaliDate, to: JalaliDate): Int {
        val fromNoon = toEpochMillis(from.year, from.month, from.day)
        val toNoon = toEpochMillis(to.year, to.month, to.day)
        val diffMillis = toNoon - fromNoon
        return kotlin.math.round(diffMillis / 86_400_000.0).toInt()
    }

    fun nextSelectedWeekdayOccurrence(
        afterDate: JalaliDate,
        weekdaysMask: Int
    ): JalaliDate {
        if (weekdaysMask == 0) return addDays(afterDate, 1)
        for (offset in 1..7) {
            val candidate = addDays(afterDate, offset)
            val satIndex = dayOfWeekSaturdayFirst(candidate.year, candidate.month, candidate.day)
            if ((weekdaysMask and (1 shl satIndex)) != 0) {
                return candidate
            }
        }
        return addDays(afterDate, 1)
    }

    fun addOneJalaliMonth(date: JalaliDate): JalaliDate {
        val (ny, nm) = addMonths(date.year, date.month, 1)
        val maxDay = daysInJalaliMonth(ny, nm)
        return JalaliDate(ny, nm, date.day.coerceAtMost(maxDay))
    }
}
