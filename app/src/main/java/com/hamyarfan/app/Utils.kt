package com.hamyarfan.app

import java.util.Calendar
import java.util.Locale

val UNITS = listOf("عدد", "متر", "شاخه", "کیلوگرم", "بسته", "رول", "دست", "حلقه", "پره")

fun faDigits(s: String): String {
    val sb = StringBuilder()
    for (c in s) sb.append(if (c in '0'..'9') ('۰' + (c - '0')) else c)
    return sb.toString()
}

fun enDigits(s: String): String {
    val sb = StringBuilder()
    for (c in s) {
        when (c) {
            in '۰'..'۹' -> sb.append('0' + (c - '۰'))
            in '٠'..'٩' -> sb.append('0' + (c - '٠'))
            '٫' -> sb.append('.')
            '٬', '،', ',' -> {}
            else -> sb.append(c)
        }
    }
    return sb.toString()
}

fun parseNumber(s: String): Double? = enDigits(s).trim().toDoubleOrNull()

fun fmtQty(d: Double): String {
    val s = if (d == Math.floor(d) && d < 1e12) {
        d.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", d).trimEnd('0').trimEnd('.')
    }
    return faDigits(s)
}

fun fmtMoney(v: Long): String =
    faDigits(String.format(Locale.US, "%,d", v)).replace(',', '٬')

fun normFa(s: String): String = s.replace('ي', 'ی').replace('ك', 'ک').trim()

fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
    val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
        ((gy2 + 399) / 400) + gd + gdm[gm - 1]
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
        jm = 1 + days / 31
        jd = 1 + days % 31
    } else {
        jm = 7 + (days - 186) / 30
        jd = 1 + (days - 186) % 30
    }
    return Triple(jy, jm, jd)
}

/** تاریخ امروز به شمسی، مثل ۱۴۰۵/۱۰/۱۰ */
fun jalaliToday(): String {
    val c = Calendar.getInstance()
    val (y, m, d) = gregorianToJalali(
        c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)
    )
    return faDigits(String.format(Locale.US, "%04d/%02d/%02d", y, m, d))
}
