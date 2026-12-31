package io.github.l0gic0l.npptracker.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class OutagesTest {
    private val day = LocalDate.of(2026, 12, 31)

    @Test fun eachDayHasTheUnitsThatWereOff() {
        val a = ReactorUnit("A", null, listOf(DailyPower(day, 0), DailyPower(day.plusDays(1), 40)))
        val b = ReactorUnit("B", null, listOf(DailyPower(day, 0)))
        assertEquals(mapOf(day to listOf(a, b), day.plusDays(1) to emptyList()), outages(listOf(a, b)))
    }

    @Test fun monthsRunFromTheLastWithoutGaps() {
        assertEquals(listOf(YearMonth.of(2027, 2), YearMonth.of(2027, 1), YearMonth.of(2026, 12)), monthsOf(setOf(day, day.plusDays(40))))
        assertEquals(emptyList<YearMonth>(), monthsOf(emptySet()))
    }
}
