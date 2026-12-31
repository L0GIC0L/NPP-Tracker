package io.github.l0gic0l.npptracker.data

/** The units that are generating, the longest run first. */
fun longestRuns(units: List<ReactorUnit>): List<ReactorUnit> =
    units.filter { it.power > 0 }.sortedWith(compareByDescending<ReactorUnit> { it.streakDays }.thenBy { it.name })

/** How many of the last [of] days a unit was at full power. */
data class FullPower(val unit: ReactorUnit, val days: Int, val of: Int)

/** Every unit by its days at full power in the last year of reports, the most first. */
fun fullPowerDays(units: List<ReactorUnit>): List<FullPower> {
    val end = units.mapNotNull { it.latest?.date }.maxOrNull() ?: return emptyList()
    return units.map { unit ->
        val year = unit.since(end.minusDays(364))
        FullPower(unit, year.count { powerStatus(it.power) == PowerStatus.FULL }, year.size)
    }.sortedWith(compareByDescending<FullPower> { it.days }.thenBy { it.unit.name })
}

/** The units of each operator as the NRC names it, the largest fleet first. */
fun operators(units: List<ReactorUnit>): List<Pair<String, List<ReactorUnit>>> =
    units.filter { it.reactor != null }.groupBy { shortCompany(it.reactor!!.operator) }.toList()
        .sortedWith(compareByDescending<Pair<String, List<ReactorUnit>>> { it.second.size }.thenBy { it.first })

/** Without the legal form, which the NRC does not always write the same way. */
internal fun shortCompany(name: String): String = name.replace(Regex(",? (LLC|Inc\\.|Co\\.|Corp\\.|Company|Corporation)(?=,|$)"), "").trim()
