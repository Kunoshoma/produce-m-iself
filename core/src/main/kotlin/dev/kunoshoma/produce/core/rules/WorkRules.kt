package dev.kunoshoma.produce.core.rules

import dev.kunoshoma.produce.core.time.JapaneseHolidays
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay

/**
 * 仕事による体力の消耗（SPEC 3.9）。
 * 仕事の日に終業時刻を過ぎたら「今日の仕事どうだった？」を 3 択で聞き、選んだ分だけ体力を減らす。
 */
data class WorkConfig(
    val enabled: Boolean = true,
    val workDays: Set<DayOfWeek> = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
    val startHour: Int = 10,
    val endHour: Int = 18,
    /** 楽だった / ふつう / きつかった の消耗量。真ん中が基本。 */
    val costs: List<Int> = listOf(40, 60, 80),
    /** 祝日は休み。 */
    val holidaysOff: Boolean = true,
    /** 年末年始（12/29〜1/3）は休み。 */
    val yearEndOff: Boolean = true,
) {
    val defaultCost: Int get() = costs.getOrElse(1) { costs.firstOrNull() ?: 0 }
}

/** その日が仕事の日か、そうでなければなぜ休みか。 */
data class WorkDayInfo(
    val isWorkday: Boolean,
    /** 「休日出勤」「特別な休み」「祝日：文化の日」「年末年始」「土曜」など。ふつうの平日は null。 */
    val reason: String?,
)

object WorkRules {
    val LEVEL_LABELS = listOf("楽だった", "ふつう", "きつかった")

    private val YEAR_END_START = MonthDay.of(12, 29)
    private val YEAR_START_END = MonthDay.of(1, 3)

    fun dayInfo(
        date: LocalDate,
        config: WorkConfig,
        specialHolidays: Set<LocalDate> = emptySet(),
        extraWorkdays: Set<LocalDate> = emptySet(),
    ): WorkDayInfo {
        if (!config.enabled) return WorkDayInfo(false, null)
        // 個別の指定がいちばん強い
        if (date in extraWorkdays) return WorkDayInfo(true, "休日出勤")
        if (date in specialHolidays) return WorkDayInfo(false, "特別な休み")
        if (config.yearEndOff && isYearEnd(date)) return WorkDayInfo(false, "年末年始")
        if (config.holidaysOff) JapaneseHolidays.name(date)?.let { return WorkDayInfo(false, "祝日：$it") }
        if (date.dayOfWeek !in config.workDays) return WorkDayInfo(false, dayOfWeekLabel(date.dayOfWeek))
        return WorkDayInfo(true, null)
    }

    fun isWorkday(
        date: LocalDate,
        config: WorkConfig,
        specialHolidays: Set<LocalDate> = emptySet(),
        extraWorkdays: Set<LocalDate> = emptySet(),
    ): Boolean = dayInfo(date, config, specialHolidays, extraWorkdays).isWorkday

    /**
     * 仕事の消耗を（付け直しも含めて）体力に反映する。
     * [currentStamina] は今の体力、[previouslyDeducted] はこの日すでに仕事で引いた分（付け直し時に戻す）。
     * 戻り値は (新しい体力, 実際に引いた量)。体力 0 で止まるので、実際に引いた量は [cost] より小さいことがある。
     */
    fun apply(currentStamina: Int, previouslyDeducted: Int, cost: Int, max: Int): Pair<Int, Int> {
        val before = (currentStamina + previouslyDeducted.coerceAtLeast(0)).coerceAtMost(max)
        val after = (before - cost.coerceAtLeast(0)).coerceAtLeast(0)
        return after to (before - after)
    }

    fun levelLabel(index: Int): String = LEVEL_LABELS.getOrElse(index) { "" }

    private fun isYearEnd(d: LocalDate): Boolean {
        val md = MonthDay.from(d)
        return !md.isBefore(YEAR_END_START) || !md.isAfter(YEAR_START_END)
    }

    fun dayOfWeekLabel(d: DayOfWeek): String = when (d) {
        DayOfWeek.MONDAY -> "月曜"
        DayOfWeek.TUESDAY -> "火曜"
        DayOfWeek.WEDNESDAY -> "水曜"
        DayOfWeek.THURSDAY -> "木曜"
        DayOfWeek.FRIDAY -> "金曜"
        DayOfWeek.SATURDAY -> "土曜"
        DayOfWeek.SUNDAY -> "日曜"
    }
}
