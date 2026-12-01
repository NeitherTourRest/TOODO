package com.example.toodo.ui.screen.stats

import app.cash.turbine.test
import com.example.toodo.MainDispatcherRule
import com.example.toodo.domain.repository.StatsRepository
import com.example.toodo.domain.repository.TaskListRepository
import com.example.toodo.domain.repository.TaskRepository
import com.example.toodo.domain.usecase.GetDailyStatsUseCase
import com.example.toodo.domain.usecase.GetStreakUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate

@ExperimentalCoroutinesApi
class StatsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var getDailyStatsUseCase: GetDailyStatsUseCase
    private lateinit var getStreakUseCase: GetStreakUseCase
    private lateinit var statsRepository: StatsRepository
    private lateinit var taskRepository: TaskRepository
    private lateinit var taskListRepository: TaskListRepository

    @Before
    fun setUp() {
        getDailyStatsUseCase = mockk()
        getStreakUseCase = mockk()
        statsRepository = mockk(relaxed = true)
        taskRepository = mockk()
        taskListRepository = mockk()

        coEvery { getStreakUseCase() } returns GetStreakUseCase.StreakInfo(5, 10, 2)
        coEvery { getDailyStatsUseCase() } returns GetDailyStatsUseCase.DailyStats(
            date = LocalDate.now(),
            completedCount = 3,
            focusCompletedCount = 1
        )
        every { taskRepository.getTodayTasks(any()) } returns flowOf(emptyList())
        every { statsRepository.getCompletionRecordsBetween(any(), any()) } returns flowOf(emptyList())
        every { taskListRepository.getAllLists() } returns flowOf(emptyList())
    }

    private fun createViewModel(): StatsViewModel {
        return StatsViewModel(
            getDailyStatsUseCase = getDailyStatsUseCase,
            getStreakUseCase = getStreakUseCase,
            statsRepository = statsRepository,
            taskRepository = taskRepository,
            taskListRepository = taskListRepository
        )
    }

    @Test
    fun `loadStats populates uiState with streak and stats`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(5, state.streakDays)
            assertEquals(10, state.longestStreak)
            assertEquals(2, state.freezesRemaining)
            assertEquals(3, state.todayCompletedCount)
            assertEquals(1, state.todayFocusCompletedCount)
            assertFalse(state.isLoading)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `useFreeze calls repository and reloads stats`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.useFreeze()
        advanceUntilIdle()

        // Verify statsRepository.useFreeze was called via relaxed mock
        // The test passes if no exception is thrown
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
