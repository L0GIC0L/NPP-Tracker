package io.github.l0gic0l.npptracker.data

import java.time.LocalDate
import java.time.YearMonth

/** The units that were at 0% on each day with a report. */
fun outages(units: List<ReactorUnit>): Map<LocalDate, List<ReactorUnit>> {
    val days = sortedMapOf<LocalDate, MutableList<ReactorUnit>>()
    for (unit in units) for (day in unit.history) {
        val off = days.getOrPut(day.date) { mutableListOf() }
        if (day.power == 0) off += unit
    }
    return days
}

/** Every month from the last to the first of [days]. */
fun monthsOf(days: Set<LocalDate>): List<YearMonth> {
    val last = days.maxOrNull()?.let(YearMonth::from) ?: return emptyList()
    val first = YearMonth.from(days.min())
    return generateSequence(last) { it.minusMonths(1) }.takeWhile { it >= first }.toList()
}
