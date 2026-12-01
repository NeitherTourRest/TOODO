package com.example.toodo.domain.usecase

import com.example.toodo.data.local.db.entity.StreakFreezeEntity
import com.example.toodo.domain.repository.StatsRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import org.junit.Assert.assertEquals

class GetStreakUseCaseTest {

    private lateinit var repository: StatsRepository
    private lateinit var useCase: GetStreakUseCase

    @Before
    fun setUp() {
        repository = mockk()
        useCase = GetStreakUseCase(repository)
    }

    @Test
    fun `invoke returns zero streak when no completions`() = runTest {
        val today = LocalDate.now()
        val monthStart = today.withDayOfMonth(1).toEpochDay()
        val monthEnd = today.withDayOfMonth(today.lengthOfMonth()).toEpochDay()

        coEvery { repository.getFreezesUsedThisMonth(monthStart, monthEnd) } returns 0
        coEvery { repository.getFreezesBetween(any(), any()) } returns emptyList()
        coEvery { repository.getCompletionCountForDate(any()) } returns 0

        val result = useCase()

        assertEquals(0, result.currentStreak)
        assertEquals(0, result.longestStreak)
        assertEquals(2, result.freezesRemaining)
    }

    @Test
    fun `invoke counts current streak with completions`() = runTest {
        val today = LocalDate.now()
        val epochDay = today.toEpochDay()
        val monthStart = today.withDayOfMonth(1).toEpochDay()
        val monthEnd = today.withDayOfMonth(today.lengthOfMonth()).toEpochDay()

        coEvery { repository.getFreezesUsedThisMonth(monthStart, monthEnd) } returns 0
        coEvery { repository.getFreezesBetween(any(), any()) } returns emptyList()
        coEvery { repository.getCompletionCountForDate(epochDay) } returns 1
        coEvery { repository.getCompletionCountForDate(epochDay - 1) } returns 1
        coEvery { repository.getCompletionCountForDate(epochDay - 2) } returns 0
        coEvery { repository.getCompletionCountForDate(less(epochDay - 2)) } returns 0

        val result = useCase()

        assertEquals(2, result.currentStreak)
        assertEquals(2, result.longestStreak)
    }

    @Test
    fun `invoke handles freeze in streak`() = runTest {
        val today = LocalDate.now()
        val epochDay = today.toEpochDay()
        val monthStart = today.withDayOfMonth(1).toEpochDay()
        val monthEnd = today.withDayOfMonth(today.lengthOfMonth()).toEpochDay()

        coEvery { repository.getFreezesUsedThisMonth(monthStart, monthEnd) } returns 1
        coEvery { repository.getFreezesBetween(any(), any()) } returns listOf(
            StreakFreezeEntity(date = epochDay - 1)
        )
        coEvery { repository.getCompletionCountForDate(epochDay) } returns 1
        coEvery { repository.getCompletionCountForDate(epochDay - 1) } returns 0
        coEvery { repository.getCompletionCountForDate(epochDay - 2) } returns 1
        coEvery { repository.getCompletionCountForDate(less(epochDay - 2)) } returns 0

        val result = useCase()

        assertEquals(3, result.currentStreak)
        assertEquals(1, result.freezesRemaining)
    }
}
