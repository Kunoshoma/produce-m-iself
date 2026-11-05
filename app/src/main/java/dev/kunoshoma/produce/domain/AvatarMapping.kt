package dev.kunoshoma.produce.domain

import dev.kunoshoma.produce.core.avatar.AvatarContext
import dev.kunoshoma.produce.core.time.ProduceCalendar
import dev.kunoshoma.produce.data.db.DayKind
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** ホームの状態 → 分身ちゃんの判断材料。 */
fun HomeState.avatarContext(now: Instant = Instant.now(), interrupting: Boolean = false, zone: ZoneId = ZoneId.systemDefault()): AvatarContext {
    val latest = todayLogs.maxByOrNull { it.endedAt }
    val recent = latest?.takeIf { Duration.between(it.endedAt, now).toMinutes() in 0..120 }
    return AvatarContext(
        stamina = day.stamina,
        staminaMax = settings.stamina.max,
        condition = displayCondition,
        dayPart = ProduceCalendar(zone, settings.dayBoundaryHour).dayPart(now),
        lessonsToday = todayLogs.size,
        streak = streak.displayStreak,
        recentResult = recent?.result,
        recentLessonName = recent?.templateName,
        isClosed = isClosed,
        isOffDay = day.kind == DayKind.OFF,
        activeLesson = activeLesson != null,
        lessonAllowsApps = activeLesson?.allowApps == true,
        activeRest = activeRest != null,
        comebackEligible = comebackEligible,
        askingWork = work.shouldAsk,
        workCost = work.recordedCost,
        themeAxisLabel = day.themeAxis?.let { settings.label(it) },
        interrupting = interrupting,
    )
}

/** その日のセリフの種（同じ日・同じ状況なら同じセリフ）。 */
val HomeState.avatarSeed: Long get() = date.toEpochDay() * 13 + todayLogs.size * 3 + todayRests.size
