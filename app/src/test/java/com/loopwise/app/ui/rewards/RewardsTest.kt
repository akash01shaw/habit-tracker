package com.loopwise.app.ui.rewards

import com.loopwise.app.domain.model.Habit
import com.loopwise.app.domain.model.HabitLog
import com.loopwise.app.domain.model.HabitType
import com.loopwise.app.ui.theme.ThemeSkin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class RewardsTest {
    private val zone = ZoneOffset.UTC
    private val start = LocalDate.of(2026, 11, 1)

    private fun habit(id: String, type: HabitType = HabitType.BOOLEAN) = Habit(
        id = id,
        ownerId = "u",
        name = id,
        color = 0xFF000000,
        type = type,
        createdAt = start.minusDays(30).atStartOfDay(zone).toInstant(),
    )

    private fun done(habitId: String, date: LocalDate) =
        HabitLog(id = "$habitId-$date", habitId = habitId, userId = "u", date = date, value = 1.0, isDone = true)

    @Test
    fun `level curve thresholds`() {
        assertEquals(0, totalXpForLevel(1))
        assertEquals(100, totalXpForLevel(2))
        assertEquals(300, totalXpForLevel(3))
        assertEquals(1000, totalXpForLevel(5))
        assertEquals(1, levelFor(99).level)
        assertEquals(2, levelFor(100).level)
        assertEquals(2, levelFor(299).level)
        assertEquals(3, levelFor(300).level)
        assertEquals(50, levelFor(150).xpIntoLevel)
        assertEquals(200, levelFor(150).xpNeededForLevel)
    }

    @Test
    fun `bonus multiplier is deterministic and mostly 1`() {
        val rolls = (0 until 2000).map { bonusMultiplier("h|habit|$it") }
        assertEquals(rolls, (0 until 2000).map { bonusMultiplier("h|habit|$it") })
        val ones = rolls.count { it == 1 }
        val threes = rolls.count { it == 3 }
        assertTrue("ones=$ones", ones in 1400..1800)
        assertTrue("threes=$threes", threes in 40..200)
        assertTrue(rolls.all { it in 1..3 })
    }

    @Test
    fun `perfect day needs every due habit, skips excused`() {
        val a = habit("a")
        val b = habit("b")
        val day = start
        assertFalse(isPerfectDay(listOf(a, b), mapOf("a" to done("a", day)), day, zone))
        assertTrue(isPerfectDay(listOf(a, b), mapOf("a" to done("a", day), "b" to done("b", day)), day, zone))
        val skippedB = HabitLog(id = "s", habitId = "b", userId = "u", date = day, isSkipped = true)
        assertTrue(isPerfectDay(listOf(a, b), mapOf("a" to done("a", day), "b" to skippedB), day, zone))
        assertFalse(isPerfectDay(emptyList(), emptyMap(), day, zone))
    }

    @Test
    fun `total xp sums habits, perfect days and milestones`() {
        val a = habit("a")
        val logs = (0 until 3).map { done("a", start.plusDays(it.toLong())) }
        val habitPart = logs.sumOf { habitXp(it.habitId, it.date) }
        val expected = habitPart + 3 * XpRules.PERFECT_DAY + XpRules.milestoneBonus(3)
        assertEquals(expected, computeTotalXp(listOf(a), logs, emptyList(), zone))
    }

    @Test
    fun `avoidance logs earn nothing`() {
        val q = habit("q", HabitType.AVOIDANCE)
        assertEquals(0, computeTotalXp(listOf(q), listOf(done("q", start)), emptyList(), zone))
    }

    @Test
    fun `milestones and themes`() {
        assertEquals(7, nextMilestoneAfter(3))
        assertEquals(listOf(ThemeSkin.OCEAN, ThemeSkin.FOREST), ThemeSkin.unlockedBetween(2, 5))
        assertEquals(ThemeSkin.TIME_OF_DAY, ThemeSkin.fromId("nope"))
        assertTrue(ThemeSkin.TIME_OF_DAY.isUnlockedAt(1))
        assertFalse(ThemeSkin.AURORA.isUnlockedAt(11))
    }
}
