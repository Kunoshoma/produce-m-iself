package dev.kunoshoma.produce.core.time

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.temporal.TemporalAdjusters
import kotlin.math.floor

/**
 * 日本の祝日（「国民の祝日に関する法律」、2020 年以降の規定）。通信しないので計算で出す。
 * 春分・秋分は国立天文台の暦要項と同じ近似式（1980〜2099 年で一致）。
 * 振替休日（日曜の祝日の次の平日）と国民の休日（祝日に挟まれた日）も含む。
 */
object JapaneseHolidays {

    /** 祝日なら名前、そうでなければ null。 */
    fun name(date: LocalDate): String? {
        baseName(date)?.let { return it }
        if (isSubstitute(date)) return "振替休日"
        if (isCitizensHoliday(date)) return "国民の休日"
        return null
    }

    fun isHoliday(date: LocalDate): Boolean = name(date) != null

    /** 法律で日付が決まっている祝日（振替・国民の休日を除く）。 */
    private fun baseName(d: LocalDate): String? {
        val y = d.year
        return when (d.month) {
            Month.JANUARY -> when {
                d.dayOfMonth == 1 -> "元日"
                d == nthMonday(y, Month.JANUARY, 2) -> "成人の日"
                else -> null
            }
            Month.FEBRUARY -> when (d.dayOfMonth) {
                11 -> "建国記念の日"
                23 -> "天皇誕生日"
                else -> null
            }
            Month.MARCH -> if (d.dayOfMonth == vernalEquinoxDay(y)) "春分の日" else null
            Month.APRIL -> if (d.dayOfMonth == 29) "昭和の日" else null
            Month.MAY -> when (d.dayOfMonth) {
                3 -> "憲法記念日"
                4 -> "みどりの日"
                5 -> "こどもの日"
                else -> null
            }
            Month.JULY -> if (d == nthMonday(y, Month.JULY, 3)) "海の日" else null
            Month.AUGUST -> if (d.dayOfMonth == 11) "山の日" else null
            Month.SEPTEMBER -> when {
                d == nthMonday(y, Month.SEPTEMBER, 3) -> "敬老の日"
                d.dayOfMonth == autumnalEquinoxDay(y) -> "秋分の日"
                else -> null
            }
            Month.OCTOBER -> if (d == nthMonday(y, Month.OCTOBER, 2)) "スポーツの日" else null
            Month.NOVEMBER -> when (d.dayOfMonth) {
                3 -> "文化の日"
                23 -> "勤労感謝の日"
                else -> null
            }
            else -> null
        }
    }

    /** 祝日が日曜に当たったら、その後の最初の「祝日でない日」が振替休日。 */
    private fun isSubstitute(d: LocalDate): Boolean {
        if (baseName(d) != null) return false
        var x = d.minusDays(1)
        while (baseName(x) != null) {
            if (x.dayOfWeek == DayOfWeek.SUNDAY) return true
            x = x.minusDays(1)
        }
        return false
    }

    /** 前後の日が祝日で、自分は祝日でない日（日曜を除く）。 */
    private fun isCitizensHoliday(d: LocalDate): Boolean =
        d.dayOfWeek != DayOfWeek.SUNDAY && baseName(d) == null &&
            baseName(d.minusDays(1)) != null && baseName(d.plusDays(1)) != null

    private fun nthMonday(year: Int, month: Month, n: Int): LocalDate =
        LocalDate.of(year, month, 1).with(TemporalAdjusters.dayOfWeekInMonth(n, DayOfWeek.MONDAY))

    private fun vernalEquinoxDay(y: Int): Int =
        floor(20.8431 + 0.242194 * (y - 1980) - floor((y - 1980) / 4.0)).toInt()

    private fun autumnalEquinoxDay(y: Int): Int =
        floor(23.2488 + 0.242194 * (y - 1980) - floor((y - 1980) / 4.0)).toInt()
}
