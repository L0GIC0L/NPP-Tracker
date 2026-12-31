package io.github.l0gic0l.npptracker.data

import java.time.LocalDate

/**
 * The NRC's file holds the last 365 days. This puts the days that have dropped out of it, as they stand in [kept], in front
 * of [latest]. Units that are no longer in the report are left out, as they are without this.
 */
fun withEarlierDays(kept: String, latest: String): String {
    var first: LocalDate? = null
    val units = HashSet<String>()
    for (line in latest.lineSequence()) {
        val (date, unit) = dayOf(line) ?: continue
        units += unit
        if (first == null || date < first) first = date
    }
    val start = first ?: return latest
    val earlier = kept.lineSequence().filter { line -> dayOf(line)?.let { (date, unit) -> date < start && unit in units } == true }.toList()
    return if (earlier.isEmpty()) latest else earlier.joinToString("\n", postfix = "\n") + latest
}

private fun dayOf(line: String): Pair<LocalDate, String>? {
    val parts = line.split('|')
    if (parts.size < 3) return null
    return (PowerReportParser.date(parts[0]) ?: return null) to parts[1].trim()
}
