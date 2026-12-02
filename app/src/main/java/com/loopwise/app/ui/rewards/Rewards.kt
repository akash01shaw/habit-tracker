package com.loopwise.app.ui.rewards

import com.loopwise.app.domain.model.Habit
import com.loopwise.app.domain.model.HabitLog
import com.loopwise.app.domain.model.HabitType
import com.loopwise.app.domain.model.Task
import com.loopwise.app.ui.today.isLogComplete
import com.loopwise.app.ui.today.isScheduledOn
import java.time.LocalDate
import java.time.ZoneId

/**
 * XP, levels and streak milestones. Like the day streak, everything here is computed on the
 * fly from existing habit logs and completed tasks rather than stored as a counter, so it
 * stays correct across devices (logs already sync) and can't drift out of step with the data.
 *
 * Bonus drops are the "variable reward": each completion has a small chance of paying 2x or
 * 3x. The roll is a hash of the habit/task id and date rather than Random, so recomputing
 * from history always lands on the same total, while still being unpredictable to the user.
 */
object XpRules {
    const val HABIT = 10
    const val TASK = 5
    const val PERFECT_DAY = 25

    /** Milestone bonus is 10 XP per day of the milestone: 3 days = 30, 30 days = 300. */
    fun milestoneBonus(days: Int): Int = days * 10
}

/** Day-streak lengths that trigger a celebration and a one-off XP bonus. */
val StreakMilestones = listOf(3, 7, 14, 21, 30, 50, 75, 100, 150, 200, 365)

fun nextMilestoneAfter(streak: Int): Int? = StreakMilestones.firstOrNull { it > streak }

/** 1 normally, 2 on roughly 15% of completions, 3 on roughly 5%. */
fun bonusMultiplier(seed: String): Int {
    // Murmur-style finalizer so similar ids (same habit, consecutive dates) don't roll alike.
    var h = seed.hashCode()
    h = h xor (h ushr 16)
    h *= -0x7a143595
    h = h xor (h ushr 13)
    h *= -0x3d4d51cb
    h = h xor (h ushr 16)
    val bucket = Math.floorMod(h, 100)
    return when {
        bucket < 5 -> 3
        bucket < 20 -> 2
        else -> 1
    }
}

fun habitXp(habitId: String, date: LocalDate): Int = XpRules.HABIT * bonusMultiplier("h|$habitId|$date")

fun taskXp(taskId: String): Int = XpRules.TASK * bonusMultiplier("t|$taskId")

/** Total XP needed to reach [level]: L1 = 0, L2 = 100, L3 = 300, L4 = 600, L5 = 1000 … */
fun totalXpForLevel(level: Int): Int = 50 * (level - 1) * level

data class LevelProgress(val level: Int, val totalXp: Int) {
    val levelStartXp: Int get() = totalXpForLevel(level)
    val nextLevelXp: Int get() = totalXpForLevel(level + 1)
    val xpIntoLevel: Int get() = totalXp - levelStartXp
    val xpNeededForLevel: Int get() = nextLevelXp - levelStartXp
    val fraction: Float get() = (xpIntoLevel.toFloat() / xpNeededForLevel).coerceIn(0f, 1f)
}

fun levelFor(totalXp: Int): LevelProgress {
    var level = 1
    while (totalXpForLevel(level + 1) <= totalXp) level++
    return LevelProgress(level, totalXp)
}

/**
 * Sums every XP source over the history given: habit completions (with bonus drops), task
 * completions, perfect days (every scheduled build habit done, at least one), and streak
 * milestones reached in any run of consecutive active days.
 */
fun computeTotalXp(
    habits: List<Habit>,
    logs: List<HabitLog>,
    completedTasks: List<Task>,
    zone: ZoneId = ZoneId.systemDefault(),
): Int {
    val habitById = habits.associateBy { it.id }
    val completeLogs = logs
        .filter { !it.isSkipped }
        .filter { log -> habitById[log.habitId]?.let { isLogComplete(it, log) } ?: log.isDone }
        .filter { habitById[it.habitId]?.type != HabitType.AVOIDANCE }
        .distinctBy { it.habitId to it.date }

    var xp = completeLogs.sumOf { habitXp(it.habitId, it.date) }
    xp += completedTasks.filter { it.completedAt != null }.sumOf { taskXp(it.id) }

    // Perfect days
    val logsByDate = logs.groupBy { it.date }
    val buildHabits = habits.filter { it.type != HabitType.AVOIDANCE }
    completeLogs.map { it.date }.toSet().forEach { date ->
        val dayLogs = logsByDate[date].orEmpty().associateBy { it.habitId }
        if (isPerfectDay(buildHabits, dayLogs, date, zone)) xp += XpRules.PERFECT_DAY
    }

    // Streak milestones, over every run of consecutive active days
    val activeDates = activeDates(completeLogs, completedTasks, zone).sorted()
    var runLength = 0
    var previous: LocalDate? = null
    fun closeRun() {
        xp += StreakMilestones.filter { it <= runLength }.sumOf { XpRules.milestoneBonus(it) }
    }
    activeDates.forEach { date ->
        runLength = if (previous != null && previous!!.plusDays(1) == date) runLength + 1 else {
            closeRun(); 1
        }
        previous = date
    }
    closeRun()

    return xp
}

fun activeDates(completeLogs: List<HabitLog>, completedTasks: List<Task>, zone: ZoneId): Set<LocalDate> = buildSet {
    completeLogs.forEach { add(it.date) }
    completedTasks.forEach { task -> task.completedAt?.let { add(it.atZone(zone).toLocalDate()) } }
}

/** Every build habit scheduled on [date] (and existing by then) was completed or skipped, with at least one completed. */
fun isPerfectDay(
    buildHabits: List<Habit>,
    logsByHabit: Map<String, HabitLog>,
    date: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
): Boolean {
    val due = buildHabits.filter { it.isScheduledOn(date) && !it.createdAt.atZone(zone).toLocalDate().isAfter(date) }
    val counted = due.filter { logsByHabit[it.id]?.isSkipped != true }
    if (counted.isEmpty()) return false
    return counted.all { isLogComplete(it, logsByHabit[it.id]) }
}
