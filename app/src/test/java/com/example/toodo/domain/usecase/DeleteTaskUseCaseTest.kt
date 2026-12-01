package com.example.toodo.domain.usecase

import com.example.toodo.domain.repository.TaskRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class DeleteTaskUseCaseTest {

    private lateinit var repository: TaskRepository
    private lateinit var useCase: DeleteTaskUseCase

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        useCase = DeleteTaskUseCase(repository)
    }

    @Test
    fun `invoke deletes task by id`() = runTest {
        useCase(1L)
        coVerify { repository.deleteTask(1L) }
    }
}
