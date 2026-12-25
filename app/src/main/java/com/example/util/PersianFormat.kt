package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

private val persianMonths = arrayOf(
    "فروردین", "اردیبهشت", "خرداد",
    "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر",
    "دی", "بهمن", "اسفند"
)

private val persianWeekdays = arrayOf(
    "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه"
)

private val persianWeekdaysShort = arrayOf(
    "ش", "ی", "د", "س", "چ", "پ", "ج"
)

fun String.toPersianDigits(): String = buildString(length) {
    for (ch in this@toPersianDigits) {
        append(if (ch in '0'..'9') persianDigits[ch - '0'] else ch)
    }
}

fun Int.toPersian(): String = this.toString().toPersianDigits()
fun Long.toPersian(): String = this.toString().toPersianDigits()

fun formatToman(amount: Long, showUnit: Boolean = true): String {
    val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = '،' }
    val absFormatted = DecimalFormat("#,###", symbols).format(abs(amount)).toPersianDigits()
    val sign = if (amount < 0) "−" else ""
    return if (showUnit) "$sign$absFormatted تومان" else "$sign$absFormatted"
}

fun formatDuration(minutes: Long): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "${h.toPersian()} ساعت و ${m.toPersian()} دقیقه"
        h > 0 -> "${h.toPersian()} ساعت"
        else -> "${m.toPersian()} دقیقه"
    }
}

fun formatCompactDuration(minutes: Long): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "${h.toPersian()}س ${m.toPersian()}د"
        h > 0 -> "${h.toPersian()}س"
        else -> "${m.toPersian()}د"
    }
}

fun formatDateKey(year: Int, monthOneBased: Int, day: Int): String =
    String.format(Locale.US, "%04d-%02d-%02d", year, monthOneBased, day)

fun parseDateKey(dateKey: String): Calendar {
    val cal = Calendar.getInstance()
    val parts = dateKey.split("-")
    if (parts.size == 3) {
        val y = parts[0].toIntOrNull()
        val m = parts[1].toIntOrNull()
        val d = parts[2].toIntOrNull()
        if (y != null && m != null && d != null) {
            cal.set(y, m - 1, d, 12, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal
        }
    }
    return cal
}

fun todayDateKey(): String {
    val cal = Calendar.getInstance()
    return formatDateKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
}

fun shiftDateKey(dateKey: String, deltaDays: Int): String {
    val cal = parseDateKey(dateKey)
    cal.add(Calendar.DAY_OF_YEAR, deltaDays)
    return formatDateKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
}

/**
 * Returns the Saturday start-of-week ISO dateKey for Persian Saturday–Friday week.
 */
fun weekStartDateKey(dateKey: String): String {
    val cal = parseDateKey(dateKey)
    val dow = cal.get(Calendar.DAY_OF_WEEK) // Calendar.SATURDAY == 7, SUNDAY == 1 ... FRIDAY == 6
    val daysSinceSaturday = (dow - Calendar.SATURDAY + 7) % 7
    cal.add(Calendar.DAY_OF_YEAR, -daysSinceSaturday)
    return formatDateKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
}

/**
 * Returns 7 ISO dateKeys from Saturday to Friday for the week containing [anchorDateKey].
 */
fun weekDateKeys(anchorDateKey: String): List<String> {
    val start = weekStartDateKey(anchorDateKey)
    return (0..6).map { offset -> shiftDateKey(start, offset) }
}

/**
 * Persian day-of-week index: 0 = Saturday .. 6 = Friday.
 */
fun persianDayIndex(dateKey: String): Int {
    val dow = parseDateKey(dateKey).get(Calendar.DAY_OF_WEEK)
    return (dow - Calendar.SATURDAY + 7) % 7
}

fun persianWeekdayName(dateKey: String): String = persianWeekdays[persianDayIndex(dateKey)]
fun persianWeekdayShort(dateKey: String): String = persianWeekdaysShort[persianDayIndex(dateKey)]

data class JalaliDate(val year: Int, val month: Int, val day: Int)

fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
    val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gDaysInMonth[gm - 1]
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

fun dateKeyToJalali(dateKey: String): JalaliDate {
    val cal = parseDateKey(dateKey)
    return gregorianToJalali(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
}

fun formatJalaliFull(dateKey: String): String {
    val j = dateKeyToJalali(dateKey)
    val wd = persianWeekdayName(dateKey)
    val monthName = persianMonths.getOrElse(j.month - 1) { "" }
    return "$wd، ${j.day.toPersian()} $monthName ${j.year.toPersian()}"
}

fun formatJalaliDayMonth(dateKey: String): String {
    val j = dateKeyToJalali(dateKey)
    val monthName = persianMonths.getOrElse(j.month - 1) { "" }
    return "${j.day.toPersian()} $monthName"
}

fun formatWeekRangeJalali(weekStartKey: String): String {
    val endKey = shiftDateKey(weekStartKey, 6)
    val startJ = dateKeyToJalali(weekStartKey)
    val endJ = dateKeyToJalali(endKey)
    val startMonth = persianMonths.getOrElse(startJ.month - 1) { "" }
    val endMonth = persianMonths.getOrElse(endJ.month - 1) { "" }
    return if (startJ.month == endJ.month) {
        "${startJ.day.toPersian()} تا ${endJ.day.toPersian()} $endMonth"
    } else {
        "${startJ.day.toPersian()} $startMonth تا ${endJ.day.toPersian()} $endMonth"
    }
}

fun calculateSleepMinutes(bedtime: String, wakeTime: String): Long {
    val b = parseTimeToMinutes(bedtime) ?: return 480L
    val w = parseTimeToMinutes(wakeTime) ?: return 480L
    var diff = w - b
    if (diff <= 0) diff += 24 * 60
    return diff.toLong().coerceIn(0L, 1440L)
}

fun parseTimeToMinutes(timeStr: String): Int? {
    val parts = timeStr.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

fun isValidTimeFormat(timeStr: String): Boolean = parseTimeToMinutes(timeStr) != null

fun greetingForCurrentHour(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "صبح بخیر"
        in 12..16 -> "ظهر بخیر"
        in 17..20 -> "عصر بخیر"
        else -> "شب بخیر"
    }
}

fun toEnglishDigits(input: String): String = buildString(input.length) {
    for (ch in input) {
        val persianIdx = persianDigits.indexOf(ch)
        when {
            persianIdx >= 0 -> append(('0' + persianIdx))
            ch in '٠'..'٩' -> append(('0' + (ch - '٠')))
            else -> append(ch)
        }
    }
}
