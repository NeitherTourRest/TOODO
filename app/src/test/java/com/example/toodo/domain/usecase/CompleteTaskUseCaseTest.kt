package com.example.toodo.domain.usecase

import com.example.toodo.domain.repository.TaskRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class CompleteTaskUseCaseTest {

    private lateinit var repository: TaskRepository
    private lateinit var useCase: CompleteTaskUseCase

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        useCase = CompleteTaskUseCase(repository)
    }

    @Test
    fun `invoke completes task with today's date`() = runTest {
        useCase(1L)
        val todayEpochDay = LocalDate.now().toEpochDay()
        coVerify { repository.completeTask(1L, todayEpochDay, false) }
    }

    @Test
    fun `invoke completes focus task with isFocus true`() = runTest {
        useCase(1L, isFocusTask = true)
        val todayEpochDay = LocalDate.now().toEpochDay()
        coVerify { repository.completeTask(1L, todayEpochDay, true) }
    }
}
