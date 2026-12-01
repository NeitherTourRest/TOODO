package com.example.toodo.domain.usecase

import com.example.toodo.domain.model.Frequency
import com.example.toodo.domain.model.RecurrenceRule
import org.junit.Test
import org.junit.Assert.*
import java.time.DayOfWeek
import java.time.LocalDate

class CalculateNextOccurrenceUseCaseTest {

    private val useCase = CalculateNextOccurrenceUseCase()

    // Use a future date so fromDate.isAfter(LocalDate.now()) is true,
    // making the UseCase base deterministic (base = fromDate).
    private val futureDate = LocalDate.now().plusYears(1).withDayOfMonth(1)

    // Known fixed Monday for pure-function matchesDate tests (2024-01-15)
    private val knownMonday = LocalDate.of(2024, 1, 15)

    @Test
    fun `daily recurrence returns next day`() {
        val rule = RecurrenceRule(freq = Frequency.DAILY, interval = 1)
        val result = useCase(rule, futureDate)
        assertEquals(futureDate.plusDays(1), result)
    }

    @Test
    fun `daily with interval 3 skips 2 days`() {
        val rule = RecurrenceRule(freq = Frequency.DAILY, interval = 3)
        val result = useCase(rule, futureDate)
        assertEquals(futureDate.plusDays(3), result)
    }

    @Test
    fun `weekly without byDay returns next week`() {
        val rule = RecurrenceRule(freq = Frequency.WEEKLY, interval = 1)
        val result = useCase(rule, futureDate)
        assertEquals(futureDate.plusWeeks(1), result)
    }

    @Test
    fun `weekly with byDay returns next matching weekday`() {
        val rule = RecurrenceRule(
            freq = Frequency.WEEKLY,
            interval = 1,
            byDay = setOf(DayOfWeek.WEDNESDAY)
        )
        val result = useCase(rule, futureDate)
        // First Wednesday strictly after futureDate
        val expected =
            generateSequence(futureDate.plusDays(1)) { it.plusDays(1) }
                .first { it.dayOfWeek == DayOfWeek.WEDNESDAY }
        assertEquals(expected, result)
    }

    @Test
    fun `monthly without byMonthDay returns next month`() {
        val rule = RecurrenceRule(freq = Frequency.MONTHLY, interval = 1)
        val result = useCase(rule, futureDate)
        assertEquals(futureDate.plusMonths(1), result)
    }

    @Test
    fun `untilDate before next occurrence returns null`() {
        val rule = RecurrenceRule(
            freq = Frequency.DAILY,
            interval = 1,
            untilDate = futureDate // next occurrence = futureDate+1, which is after untilDate
        )
        val result = useCase(rule, futureDate)
        assertNull(result)
    }

    @Test
    fun `matchesDate returns true for daily interval 1`() {
        val rule = RecurrenceRule(freq = Frequency.DAILY, interval = 1)
        assertTrue(useCase.matchesDate(rule, knownMonday))
    }

    @Test
    fun `matchesDate returns true for matching weekly day`() {
        val rule = RecurrenceRule(freq = Frequency.WEEKLY, byDay = setOf(DayOfWeek.MONDAY))
        assertTrue(useCase.matchesDate(rule, knownMonday))
    }

    @Test
    fun `matchesDate returns false for non matching weekly day`() {
        val rule = RecurrenceRule(freq = Frequency.WEEKLY, byDay = setOf(DayOfWeek.TUESDAY))
        assertFalse(useCase.matchesDate(rule, knownMonday))
    }
}
