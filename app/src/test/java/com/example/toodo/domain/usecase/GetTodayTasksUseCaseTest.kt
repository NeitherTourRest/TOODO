package com.example.toodo.domain.usecase

import com.example.toodo.domain.model.Task
import com.example.toodo.domain.repository.TaskRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import org.junit.Assert.assertEquals

class GetTodayTasksUseCaseTest {

    private lateinit var repository: TaskRepository
    private lateinit var useCase: GetTodayTasksUseCase

    @Before
    fun setUp() {
        repository = mockk()
        useCase = GetTodayTasksUseCase(repository)
    }

    @Test
    fun `invoke returns today's tasks from repository`() = runTest {
        val todayEpochDay = LocalDate.now().toEpochDay()
        val tasks = listOf(
            Task(id = 1, title = "Task 1"),
            Task(id = 2, title = "Task 2")
        )
        every { repository.getTodayTasks(todayEpochDay) } returns flowOf(tasks)

        val result = useCase().first()

        assertEquals(tasks, result)
        verify { repository.getTodayTasks(todayEpochDay) }
    }
}
