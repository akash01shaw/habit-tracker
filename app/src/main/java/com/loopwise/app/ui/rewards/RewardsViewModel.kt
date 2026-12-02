@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.loopwise.app.ui.rewards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loopwise.app.data.repository.AuthRepository
import com.loopwise.app.data.repository.HabitRepository
import com.loopwise.app.data.repository.TaskRepository
import com.loopwise.app.ui.theme.ThemeSkin
import com.loopwise.app.ui.today.computeDayStreak
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class RewardsUiState(
    val level: LevelProgress = levelFor(0),
    val dayStreak: Int = 0,
    val selectedSkin: ThemeSkin = ThemeSkin.TIME_OF_DAY,
)

class RewardsViewModel(
    authRepository: AuthRepository,
    habitRepository: HabitRepository,
    taskRepository: TaskRepository,
    private val rewardPrefs: RewardPrefs,
) : ViewModel() {

    val uiState: StateFlow<RewardsUiState> = authRepository.currentUser.flatMapLatest { user ->
        if (user == null) {
            flowOf(RewardsUiState())
        } else {
            val today = LocalDate.now()
            combine(
                habitRepository.observeHabits(user.id),
                habitRepository.observeLogsInRangeForUser(user.id, today.minusDays(400), today),
                taskRepository.observeCompletedTasks(user.id),
                rewardPrefs.selectedSkin,
            ) { habits, logs, completedTasks, skin ->
                RewardsUiState(
                    level = levelFor(computeTotalXp(habits, logs, completedTasks)),
                    dayStreak = computeDayStreak(logs, completedTasks, today),
                    selectedSkin = skin,
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RewardsUiState())

    fun selectSkin(skin: ThemeSkin) {
        if (skin.isUnlockedAt(uiState.value.level.level)) rewardPrefs.selectSkin(skin)
    }
}
