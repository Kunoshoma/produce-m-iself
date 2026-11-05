package dev.kunoshoma.produce.core

import dev.kunoshoma.produce.core.rules.WorkConfig
import dev.kunoshoma.produce.core.rules.WorkRules
import dev.kunoshoma.produce.core.time.JapaneseHolidays
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkRulesTest {
    private fun d(s: String) = LocalDate.parse(s)

    @Test
    fun `2026 holidays match the official calendar`() {
        val expected = mapOf(
            "2026-01-01" to "元日", "2026-01-12" to "成人の日", "2026-02-11" to "建国記念の日",
            "2026-02-23" to "天皇誕生日", "2026-03-20" to "春分の日", "2026-04-29" to "昭和の日",
            "2026-05-03" to "憲法記念日", "2026-05-04" to "みどりの日", "2026-05-05" to "こどもの日",
            "2026-05-06" to "振替休日", "2026-07-20" to "海の日", "2026-08-11" to "山の日",
            "2026-09-21" to "敬老の日", "2026-09-22" to "国民の休日", "2026-09-23" to "秋分の日",
            "2026-10-12" to "スポーツの日", "2026-11-03" to "文化の日", "2026-11-23" to "勤労感謝の日",
        )
        expected.forEach { (date, name) -> assertEquals(name, JapaneseHolidays.name(d(date)), date) }
        // 1 年分を数えて、余計な祝日が出ないこと
        val all = generateSequence(d("2026-01-01")) { it.plusDays(1) }.takeWhile { it.year == 2026 }.filter { JapaneseHolidays.isHoliday(it) }.toList()
        assertEquals(expected.keys.map { d(it) }, all)
    }

    @Test
    fun `2027 substitute holidays and equinoxes`() {
        assertEquals("春分の日", JapaneseHolidays.name(d("2027-03-21"))) // 日曜
        assertEquals("振替休日", JapaneseHolidays.name(d("2027-03-22")))
        assertEquals("秋分の日", JapaneseHolidays.name(d("2027-09-23")))
        // 2/11 は木曜なので振替なし
        assertNull(JapaneseHolidays.name(d("2027-02-12")))
        assertNull(JapaneseHolidays.name(d("2026-11-04")))
    }

    @Test
    fun `weekdays are workdays, weekends holidays and year end are not`() {
        val c = WorkConfig()
        assertTrue(WorkRules.isWorkday(d("2026-11-04"), c)) // 水曜
        assertFalse(WorkRules.isWorkday(d("2026-11-07"), c)) // 土曜
        assertEquals("土曜", WorkRules.dayInfo(d("2026-11-07"), c).reason)
        assertEquals("祝日：文化の日", WorkRules.dayInfo(d("2026-11-03"), c).reason)
        assertEquals("年末年始", WorkRules.dayInfo(d("2026-12-29"), c).reason)
        assertEquals("年末年始", WorkRules.dayInfo(d("2027-01-04").minusDays(1), c).reason)
        assertTrue(WorkRules.isWorkday(d("2027-01-04"), c))
        assertTrue(WorkRules.isWorkday(d("2026-12-29"), c.copy(yearEndOff = false)))
        assertTrue(WorkRules.isWorkday(d("2026-11-03"), c.copy(holidaysOff = false)))
        assertFalse(WorkRules.isWorkday(d("2026-11-04"), c.copy(enabled = false)))
    }

    @Test
    fun `special holidays and extra workdays override the calendar`() {
        val c = WorkConfig()
        assertEquals("特別な休み", WorkRules.dayInfo(d("2026-11-04"), c, specialHolidays = setOf(d("2026-11-04"))).reason)
        assertFalse(WorkRules.isWorkday(d("2026-11-04"), c, specialHolidays = setOf(d("2026-11-04"))))
        val sat = d("2026-11-07")
        assertEquals("休日出勤", WorkRules.dayInfo(sat, c, extraWorkdays = setOf(sat)).reason)
        assertTrue(WorkRules.isWorkday(sat, c, extraWorkdays = setOf(sat)))
    }

    @Test
    fun `apply deducts, re-applies from the original value and stops at zero`() {
        assertEquals(40 to 60, WorkRules.apply(currentStamina = 100, previouslyDeducted = 0, cost = 60, max = 100))
        // 付け直し：60 → 80
        assertEquals(20 to 80, WorkRules.apply(currentStamina = 40, previouslyDeducted = 60, cost = 80, max = 100))
        // 体力 30 で 60 → 0 になり、実際に引いたのは 30。あとで 40 に直すと 30 - 40 → 0（戻しすぎない）
        assertEquals(0 to 30, WorkRules.apply(currentStamina = 30, previouslyDeducted = 0, cost = 60, max = 100))
        assertEquals(0 to 30, WorkRules.apply(currentStamina = 0, previouslyDeducted = 30, cost = 40, max = 100))
        // 取り消し（cost 0）で元に戻る
        assertEquals(100 to 0, WorkRules.apply(currentStamina = 40, previouslyDeducted = 60, cost = 0, max = 100))
        assertEquals(60, WorkConfig().defaultCost)
    }
}
