package com.loopwise.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.loopwise.app.ui.rewards.RewardPrefs
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class NightlyRitualReceiver : BroadcastReceiver(), KoinComponent {

    private val scheduler: NightlyRitualScheduler by inject()
    private val ritualState: NightlyRitualState by inject()
    private val rewardPrefs: RewardPrefs by inject()

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_SHOW -> {
                // Already done tonight (ran it early from the manual entry point, or this
                // is a stale snooze firing after the user finished from inside the app) —
                // skip showing it, but still re-arm tomorrow's alarm so the schedule
                // doesn't drift.
                if (!ritualState.isCompletedToday()) {
                    val (title, text) = nightlyCopy(rewardPrefs.lastStreakSnapshot())
                    showNightlyRitualNotification(context, title, text)
                }
                scheduler.scheduleNightly()
            }
            ACTION_SNOOZE -> {
                cancelNightlyRitualNotification(context)
                scheduler.scheduleSnooze()
            }
        }
    }

    companion object {
        /**
         * Loss-aversion copy: when there's a streak and nothing's done yet today, say exactly
         * what's about to be lost and the smallest thing that saves it. The snapshot is
         * whatever the app last computed, so it can lag a completion made on another device.
         */
        fun nightlyCopy(snapshot: RewardPrefs.StreakSnapshot?): Pair<String, String> = when {
            snapshot == null || snapshot.streak == 0 ->
                "Wrap up your day" to "Finish one thing to start a streak, jot a journal line, and plan tomorrow."
            !snapshot.activeToday ->
                "Your ${snapshot.streak}-day streak ends at midnight" to
                    "One habit or to-do keeps it alive. Then journal and plan tomorrow."
            else ->
                "${snapshot.streak}-day streak secured" to
                    "Nice work today. Close it out: a quick journal line and tomorrow's top 3."
        }

        const val ACTION_SHOW = "com.loopwise.app.action.NIGHTLY_RITUAL_SHOW"
        const val ACTION_SNOOZE = "com.loopwise.app.action.NIGHTLY_RITUAL_SNOOZE"

        fun showIntent(context: Context): Intent =
            Intent(context, NightlyRitualReceiver::class.java).apply { action = ACTION_SHOW }

        fun snoozeIntent(context: Context): Intent =
            Intent(context, NightlyRitualReceiver::class.java).apply { action = ACTION_SNOOZE }
    }
}
