package com.example.calendar

import com.example.models.AppLanguage
import com.example.models.CalendarSystem
import com.example.models.Hemisphere
import com.example.models.Season
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class SolarHijriDate(
  val year: Int,
  val month: Int, // 1..12
  val day: Int,   // 1..31
)

object SolarHijriCalendar {

  private val gregorianMonthsEn = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
  )

  private val gregorianMonthsFa = listOf(
    "جنوری", "فبروری", "مارچ", "اپریل", "می", "جون",
    "جولای", "آگست", "سپتمبر", "اکتوبر", "نومبر", "دسمبر",
  )

  // Natural Afghan Dari month names for Solar Hijri (Shamsi)
  private val solarHijriMonthsEn = listOf(
    "Hamal", "Sawr", "Jawza", "Saratan", "Asad", "Sunbula",
    "Mizan", "Aqrab", "Qaws", "Jadi", "Dalwa", "Hoot",
  )

  private val solarHijriMonthsFa = listOf(
    "حمل", "ثور", "جوزا", "سرطان", "اسد", "سنبله",
    "میزان", "عقرب", "قوس", "جدی", "دلو", "حوت",
  )

  private val weekdaysEnShort = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
  private val weekdaysFaShort = listOf("د", "س", "چ", "پ", "ج", "ش", "ی")

  fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

  fun epochDayFromMillis(millis: Long): Long =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

  fun isSolarHijriLeapYear(jy: Int): Boolean {
    val breaks = intArrayOf(
      -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210,
      1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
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
    if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
    var leap = ((n + 1) % 33 - 1) % 4
    if (leap == -1) leap = 4
    return leap == 0
  }

  fun daysInSolarHijriMonth(jy: Int, jm: Int): Int = when {
    jm in 1..6 -> 31
    jm in 7..11 -> 30
    jm == 12 -> if (isSolarHijriLeapYear(jy)) 30 else 29
    else -> 30
  }

  /**
   * Accurate Gregorian <-> Solar Hijri (Jalali) algorithmic conversion.
   */
  fun gregorianToSolarHijri(date: LocalDate): SolarHijriDate {
    val gy = date.year
    val gm = date.monthValue
    val gd = date.dayOfMonth

    val gDayNoPrefix = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gDayNoPrefix[gm - 1]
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
    return SolarHijriDate(jy, jm, jd)
  }

  fun solarHijriToGregorian(jy: Int, jm: Int, jd: Int): LocalDate {
    val jyAdj = jy + 1595
    var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) + jd +
      if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
    var gy = 400 * (days / 146097)
    days %= 146097
    if (days > 36524) {
      days--
      gy += 100 * (days / 36524)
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
      0, 31, if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28,
      31, 30, 31, 30, 31, 31, 30, 31, 30, 31,
    )
    var gm = 0
    while (gm < 13 && gd > salA[gm]) {
      gd -= salA[gm]
      gm++
    }
    return LocalDate.of(gy, gm, gd)
  }

  fun epochDayToSolarHijri(epochDay: Long): SolarHijriDate =
    gregorianToSolarHijri(LocalDate.ofEpochDay(epochDay))

  fun solarHijriToEpochDay(date: SolarHijriDate): Long =
    solarHijriToGregorian(date.year, date.month, date.day).toEpochDay()

  fun localizeDigits(input: String, language: AppLanguage): String {
    if (language != AppLanguage.DARI) return input
    val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val sb = StringBuilder(input.length)
    for (ch in input) {
      if (ch in '0'..'9') {
        sb.append(persianDigits[ch - '0'])
      } else {
        sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun formatNumber(value: Int, language: AppLanguage): String =
    localizeDigits(value.toString(), language)

  fun formatPercent(value: Float, language: AppLanguage): String =
    localizeDigits("${value.toInt().coerceIn(0, 100)}%", language)

  fun formatDate(
    epochDay: Long,
    calendarSystem: CalendarSystem,
    language: AppLanguage,
  ): String {
    val gDate = LocalDate.ofEpochDay(epochDay)
    val raw = when (calendarSystem) {
      CalendarSystem.GREGORIAN -> {
        val monthName = if (language == AppLanguage.DARI) {
          gregorianMonthsFa[gDate.monthValue - 1]
        } else {
          gregorianMonthsEn[gDate.monthValue - 1]
        }
        if (language == AppLanguage.DARI) {
          "${gDate.dayOfMonth} $monthName ${gDate.year}"
        } else {
          "$monthName ${gDate.dayOfMonth}, ${gDate.year}"
        }
      }
      CalendarSystem.SOLAR_HIJRI -> {
        val sh = gregorianToSolarHijri(gDate)
        val monthName = if (language == AppLanguage.DARI) {
          solarHijriMonthsFa[sh.month - 1]
        } else {
          solarHijriMonthsEn[sh.month - 1]
        }
        "${sh.day} $monthName ${sh.year}"
      }
    }
    return localizeDigits(raw, language)
  }

  fun formatMonthYear(
    epochDay: Long,
    calendarSystem: CalendarSystem,
    language: AppLanguage,
  ): String {
    val gDate = LocalDate.ofEpochDay(epochDay)
    val raw = when (calendarSystem) {
      CalendarSystem.GREGORIAN -> {
        val monthName = if (language == AppLanguage.DARI) {
          gregorianMonthsFa[gDate.monthValue - 1]
        } else {
          gregorianMonthsEn[gDate.monthValue - 1]
        }
        "$monthName ${gDate.year}"
      }
      CalendarSystem.SOLAR_HIJRI -> {
        val sh = gregorianToSolarHijri(gDate)
        val monthName = if (language == AppLanguage.DARI) {
          solarHijriMonthsFa[sh.month - 1]
        } else {
          solarHijriMonthsEn[sh.month - 1]
        }
        "$monthName ${sh.year}"
      }
    }
    return localizeDigits(raw, language)
  }

  fun weekdayShortLabels(language: AppLanguage): List<String> =
    if (language == AppLanguage.DARI) weekdaysFaShort else weekdaysEnShort

  fun dayOfWeekIndexMon0(epochDay: Long): Int {
    val dow: DayOfWeek = LocalDate.ofEpochDay(epochDay).dayOfWeek
    return dow.value - 1 // Mon=0 .. Sun=6
  }

  fun currentSeasonForHemisphere(
    epochDay: Long,
    hemisphere: Hemisphere,
  ): Season {
    val date = LocalDate.ofEpochDay(epochDay)
    val month = date.monthValue
    val baseNorthern = when (month) {
      3, 4, 5 -> Season.SPRING
      6, 7, 8 -> Season.SUMMER
      9, 10, 11 -> Season.AUTUMN
      else -> Season.WINTER
    }
    return when (hemisphere) {
      Hemisphere.NORTHERN -> baseNorthern
      Hemisphere.SOUTHERN -> when (baseNorthern) {
        Season.SPRING -> Season.AUTUMN
        Season.SUMMER -> Season.WINTER
        Season.AUTUMN -> Season.SPRING
        Season.WINTER -> Season.SUMMER
      }
      Hemisphere.TROPICAL -> if (month in 5..10) Season.SPRING else Season.SUMMER
    }
  }
}
