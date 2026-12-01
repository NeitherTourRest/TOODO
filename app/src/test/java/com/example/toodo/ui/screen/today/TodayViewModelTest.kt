package com.example.toodo.ui.screen.today

import app.cash.turbine.test
import com.example.toodo.MainDispatcherRule
import com.example.toodo.domain.model.Priority
import com.example.toodo.domain.model.Task
import com.example.toodo.domain.model.TaskType
import com.example.toodo.domain.usecase.CompleteTaskUseCase
import com.example.toodo.domain.usecase.DeleteTaskUseCase
import com.example.toodo.domain.usecase.GetDailyStatsUseCase
import com.example.toodo.domain.usecase.GetStreakUseCase
import com.example.toodo.domain.usecase.GetTodayTasksUseCase
import com.example.toodo.domain.usecase.SkipTodayTaskUseCase
import com.example.toodo.domain.usecase.UncompleteTaskUseCase
import com.example.toodo.domain.usecase.UpdateTaskUseCase
import io.mockk.coEvery
import io.mockk.coVerify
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
import java.time.Instant

@ExperimentalCoroutinesApi
class TodayViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var getTodayTasksUseCase: GetTodayTasksUseCase
    private lateinit var completeTaskUseCase: CompleteTaskUseCase
    private lateinit var uncompleteTaskUseCase: UncompleteTaskUseCase
    private lateinit var deleteTaskUseCase: DeleteTaskUseCase
    private lateinit var updateTaskUseCase: UpdateTaskUseCase
    private lateinit var skipTodayTaskUseCase: SkipTodayTaskUseCase
    private lateinit var getStreakUseCase: GetStreakUseCase
    private lateinit var getDailyStatsUseCase: GetDailyStatsUseCase

    private val tasks = listOf(
        Task(id = 1, title = "Focus Task", isFocusTask = true, priority = Priority.HIGH),
        Task(id = 2, title = "Normal Task", priority = Priority.MEDIUM),
        Task(id = 3, title = "Completed Task", priority = Priority.LOW, completedAt = Instant.now())
    )

    @Before
    fun setUp() {
        getTodayTasksUseCase = mockk()
        completeTaskUseCase = mockk(relaxed = true)
        uncompleteTaskUseCase = mockk(relaxed = true)
        deleteTaskUseCase = mockk(relaxed = true)
        updateTaskUseCase = mockk(relaxed = true)
        skipTodayTaskUseCase = mockk(relaxed = true)
        getStreakUseCase = mockk(relaxed = true)
        getDailyStatsUseCase = mockk(relaxed = true)

        every { getTodayTasksUseCase() } returns flowOf(tasks)
        coEvery { getStreakUseCase() } returns GetStreakUseCase.StreakInfo(0, 0, 2)
    }

    private fun createViewModel(): TodayViewModel {
        return TodayViewModel(
            getTodayTasksUseCase = getTodayTasksUseCase,
            completeTaskUseCase = completeTaskUseCase,
            uncompleteTaskUseCase = uncompleteTaskUseCase,
            deleteTaskUseCase = deleteTaskUseCase,
            updateTaskUseCase = updateTaskUseCase,
            skipTodayTaskUseCase = skipTodayTaskUseCase,
            getStreakUseCase = getStreakUseCase,
            getDailyStatsUseCase = getDailyStatsUseCase
        )
    }

    @Test
    fun `uiState separates focused today and completed tasks`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(1, state.focusedTasks.size)
            assertEquals("Focus Task", state.focusedTasks[0].title)
            assertEquals(1, state.todayTasks.size)
            assertEquals("Normal Task", state.todayTasks[0].title)
            assertEquals(1, state.completedTasks.size)
            assertEquals("Completed Task", state.completedTasks[0].title)
            assertFalse(state.isLoading)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `active tasks sort high priority before low`() = runTest {
        val low = Task(id = 10, title = "Low", priority = Priority.LOW)
        val high = Task(id = 11, title = "High", priority = Priority.HIGH)
        every { getTodayTasksUseCase() } returns flowOf(listOf(low, high))

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("High", "Low"), state.todayTasks.map { it.title })
    }

    @Test
    fun `search filters focused today and completed tasks`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onSearchQueryChange("Focus")

        val searching = viewModel.uiState.value
        assertTrue(searching.isSearching)
        assertEquals(1, searching.focusedTasks.size)
        assertTrue(searching.todayTasks.isEmpty())
        assertTrue(searching.completedTasks.isEmpty())

        viewModel.clearSearch()
        assertFalse(viewModel.uiState.value.isSearching)
    }

    @Test
    fun `completeTask calls useCase with correct params`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val task = Task(id = 2, title = "Normal Task")
        viewModel.completeTask(task)
        advanceUntilIdle()

        coVerify { completeTaskUseCase(2L, false) }
    }

    @Test
    fun `deleteTask calls useCase and dismisses bottom sheet`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val task = Task(id = 2, title = "Normal Task")
        viewModel.selectTask(task)
        advanceUntilIdle()

        viewModel.deleteTask(task)
        advanceUntilIdle()

        coVerify { deleteTaskUseCase(2L) }
        assertFalse(viewModel.uiState.value.showBottomSheet)
        assertNull(viewModel.uiState.value.selectedTask)
    }

    @Test
    fun `toggleFocus rejects when 3 focus tasks already exist`() = runTest {
        val focusTasks = listOf(
            Task(id = 1, title = "F1", isFocusTask = true),
            Task(id = 2, title = "F2", isFocusTask = true),
            Task(id = 3, title = "F3", isFocusTask = true),
            Task(id = 4, title = "New", isFocusTask = false)
        )
        every { getTodayTasksUseCase() } returns flowOf(focusTasks)
        coEvery { getStreakUseCase() } returns GetStreakUseCase.StreakInfo(0, 0, 2)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleFocus(focusTasks[3])
        advanceUntilIdle()

        assertTrue(viewModel.showFocusLimitReached.value)
        coVerify(exactly = 0) { updateTaskUseCase(any()) }
    }

    @Test
    fun `completed focus tasks do not block a new focus task`() = runTest {
        val focusTasks = listOf(
            Task(id = 1, title = "F1", isFocusTask = true, completedAt = Instant.now()),
            Task(id = 2, title = "F2", isFocusTask = true),
            Task(id = 3, title = "F3", isFocusTask = true),
            Task(id = 4, title = "New", isFocusTask = false)
        )
        every { getTodayTasksUseCase() } returns flowOf(focusTasks)

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.toggleFocus(focusTasks[3])
        advanceUntilIdle()

        assertFalse(viewModel.showFocusLimitReached.value)
    }

    @Test
    fun `deferTask pushes due date for one-time task`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val task = Task(id = 2, title = "One-time", taskType = TaskType.ONE_TIME, dueDate = java.time.LocalDate.now())
        viewModel.deferTask(task)
        advanceUntilIdle()

        coVerify { updateTaskUseCase(any()) }
        coVerify(exactly = 0) { skipTodayTaskUseCase(any()) }
    }

    @Test
    fun `deferTask skips today for daily task`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val task = Task(id = 2, title = "Daily", taskType = TaskType.DAILY)
        viewModel.deferTask(task)
        advanceUntilIdle()

        coVerify { skipTodayTaskUseCase(2L) }
        coVerify(exactly = 0) { updateTaskUseCase(any()) }
    }
}
