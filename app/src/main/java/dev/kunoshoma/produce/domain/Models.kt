package dev.kunoshoma.produce.domain

import dev.kunoshoma.produce.core.model.Axis
import dev.kunoshoma.produce.core.model.Condition
import dev.kunoshoma.produce.core.rules.WorkRules
import dev.kunoshoma.produce.data.db.ActionLogEntity
import dev.kunoshoma.produce.data.db.ActionTemplateEntity
import dev.kunoshoma.produce.data.db.ActiveLessonEntity
import dev.kunoshoma.produce.data.db.DayStateEntity
import dev.kunoshoma.produce.data.db.RestLogEntity
import dev.kunoshoma.produce.data.settings.Settings
import dev.kunoshoma.produce.goal.GoalEvaluation
import java.time.LocalDate

data class StreakInfo(
    /** 昨日までの連続日数。 */
    val throughYesterday: Int,
    val lessonsToday: Int,
    val isOffToday: Boolean,
) {
    /** 表示用。今日レッスンしていれば今日も数える。 */
    val displayStreak: Int get() = throughYesterday + if (lessonsToday > 0) 1 else 0
}

/** 今日の仕事の状態（SPEC 3.9）。 */
data class WorkStatus(
    /** 仕事を記録する機能が ON か。 */
    val enabled: Boolean,
    val isWorkday: Boolean,
    /** 休みの理由・休日出勤などの表示用。ふつうの平日は null。 */
    val reason: String?,
    /** 終業時刻を過ぎたか。 */
    val afterWork: Boolean,
    val startHour: Int,
    val endHour: Int,
    /** 楽だった / ふつう / きつかった の消耗量。 */
    val costs: List<Int>,
    /** 記録済みの消耗。null なら未記録。 */
    val recordedCost: Int?,
    /** 実際に体力から引いた量。 */
    val deducted: Int,
) {
    /** 終業後で、まだ記録していない → 3 択で聞く。 */
    val shouldAsk: Boolean get() = enabled && isWorkday && afterWork && recordedCost == null

    /** 記録した量の段階名（楽だった / ふつう / きつかった）。設定が変わって一致しなければ数値だけ。 */
    val recordedLabel: String? get() = recordedCost?.let { c -> costs.indexOf(c).takeIf { it >= 0 }?.let(WorkRules::levelLabel) }

    companion object {
        val NONE = WorkStatus(false, false, null, false, 10, 18, listOf(40, 60, 80), null, 0)
    }
}

data class HomeState(
    val date: LocalDate,
    val settings: Settings,
    val day: DayStateEntity,
    val templates: List<ActionTemplateEntity>,
    val todayLogs: List<ActionLogEntity>,
    val todayRests: List<RestLogEntity>,
    val totals: Map<Axis, Int>,
    val todayGains: Map<Axis, Int>,
    val weekGains: Map<Axis, Int>,
    val streak: StreakInfo,
    val displayCondition: Condition,
    val activeLesson: ActiveLessonEntity?,
    val activeRest: RestLogEntity?,
    val comebackEligible: Boolean,
    /** 「寝る」宣言したあと、まだ翌日になっていない。 */
    val isClosed: Boolean,
    /** 睡眠時間の申告を促すべきか。 */
    val shouldAskSleep: Boolean,
    /** 中期目標の現時点の評価。目標がなければ null。 */
    val goal: GoalEvaluation? = null,
    /** 今日の仕事。 */
    val work: WorkStatus = WorkStatus.NONE,
) {
    val redrawsLeft: Int get() = (settings.redrawsPerDay - day.redrawsUsed).coerceAtLeast(0)
    val weekTotal: Int get() = weekGains.values.sum()
}
