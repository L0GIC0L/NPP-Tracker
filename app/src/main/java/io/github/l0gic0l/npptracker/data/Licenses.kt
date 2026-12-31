package io.github.l0gic0l.npptracker.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val written = DateTimeFormatter.ofPattern("MM/dd/yyyy")

data class License(val unit: ReactorUnit, val expires: LocalDate)

/** When the license of each unit ends, the first to end first. */
fun licenses(units: List<ReactorUnit>): List<License> = units.mapNotNull { unit ->
    unit.reactor?.licenseExpires?.let { runCatching { LocalDate.parse(it, written) }.getOrNull() }?.let { License(unit, it) }
}.sortedWith(compareBy({ it.expires }, { it.unit.name }))

/** How many of [licenses] end in each five years, by the first of them, with the empty ones in between. */
fun licensePeriods(licenses: List<License>): List<Pair<Int, Int>> {
    if (licenses.isEmpty()) return emptyList()
    val counts = licenses.groupingBy { it.expires.year / 5 * 5 }.eachCount()
    return (counts.keys.min()..counts.keys.max() step 5).map { it to (counts[it] ?: 0) }
}
