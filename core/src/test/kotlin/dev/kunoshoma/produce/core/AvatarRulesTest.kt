package dev.kunoshoma.produce.core

import dev.kunoshoma.produce.core.avatar.AvatarContext
import dev.kunoshoma.produce.core.avatar.AvatarMood
import dev.kunoshoma.produce.core.avatar.AvatarRules
import dev.kunoshoma.produce.core.model.Condition
import dev.kunoshoma.produce.core.model.DayPart
import dev.kunoshoma.produce.core.model.LessonResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AvatarRulesTest {
    private val base = AvatarContext(stamina = 80, staminaMax = 100, condition = Condition.NORMAL, dayPart = DayPart.DAYTIME, lessonsToday = 1, streak = 0)

    @Test
    fun `mood follows the situation`() {
        assertEquals(AvatarMood.NORMAL, AvatarRules.mood(base))
        assertEquals(AvatarMood.SLEEPY, AvatarRules.mood(base.copy(isClosed = true)))
        assertEquals(AvatarMood.TIRED, AvatarRules.mood(base.copy(stamina = 20)))
        assertEquals(AvatarMood.SAD, AvatarRules.mood(base.copy(recentResult = LessonResult.FAILED)))
        assertEquals(AvatarMood.HAPPY, AvatarRules.mood(base.copy(recentResult = LessonResult.SUCCESS)))
        assertEquals(AvatarMood.SPARKLE, AvatarRules.mood(base.copy(condition = Condition.EXCELLENT)))
        assertEquals(AvatarMood.HAPPY, AvatarRules.mood(base.copy(condition = Condition.GOOD)))
    }

    @Test
    fun `stage and fans grow with total gain`() {
        assertEquals("練習生", AvatarRules.stage(0).title)
        assertEquals("研修生", AvatarRules.stage(200).title)
        assertEquals("デビュー", AvatarRules.stage(1499).title)
        assertEquals("新人アイドル", AvatarRules.stage(1500).title)
        val last = AvatarRules.stage(99999)
        assertEquals("伝説のアイドル", last.title)
        assertNull(last.nextTotal)
        assertEquals(1f, last.progress(99999))
        assertEquals(0.5f, AvatarRules.stage(100).progress(100))
        assertEquals(12340, AvatarRules.fans(1234))
    }

    @Test
    fun `line is stable for the same seed and changes on tap`() {
        val c = base.copy(lessonsToday = 0, dayPart = DayPart.MORNING, themeAxisLabel = "趣味")
        val a = AvatarRules.line(c, "プロデューサー", seed = 42)
        assertEquals(a, AvatarRules.line(c, "プロデューサー", seed = 42))
        assertNotEquals(a, AvatarRules.line(c, "プロデューサー", seed = 42, tap = 1))
        assertTrue(AvatarRules.line(base.copy(interrupting = true, activeLesson = true), "P", 1).isNotBlank())
        assertTrue("お仕事" in AvatarRules.line(base.copy(askingWork = true), "P", 3))
    }
}
