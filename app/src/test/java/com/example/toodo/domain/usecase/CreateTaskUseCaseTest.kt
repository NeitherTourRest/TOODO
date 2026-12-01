package com.example.toodo.domain.usecase

import com.example.toodo.domain.model.Task
import com.example.toodo.domain.repository.TaskRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.assertEquals

class CreateTaskUseCaseTest {

    private lateinit var repository: TaskRepository
    private lateinit var useCase: CreateTaskUseCase

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        useCase = CreateTaskUseCase(repository)
    }

    @Test
    fun `invoke creates task and returns task id`() = runTest {
        val task = Task(title = "New Task")
        coEvery { repository.createTask(task, null, emptyList(), emptyList()) } returns 42L

        val result = useCase(task)

        assertEquals(42L, result)
        coVerify { repository.createTask(task, null, emptyList(), emptyList()) }
    }
}
