package io.github.l0gic0l.npptracker.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.LocalDate

class RankingsTest {
    private val end = LocalDate.of(2026, 12, 31)

    /** The powers of the last days, the latest last. */
    private fun unit(name: String, vararg powers: Int, reactor: Reactor? = null) =
        ReactorUnit(name, reactor, powers.mapIndexed { i, p -> DailyPower(end.minusDays((powers.size - 1 - i).toLong()), p) })

    @Test fun runsLeaveOutWhatIsOffline() {
        val units = listOf(unit("A", 0, 100, 90), unit("B", 100, 100, 100), unit("C", 100, 100, 0), unit("D", 100, 0, 50))
        assertEquals(listOf("B", "A", "D"), longestRuns(units).map { it.name })
    }

    @Test fun fullPowerCountsOnlyTheLastYear() {
        val old = unit("Old", *IntArray(400) { if (it < 100) 100 else 99 })
        val steady = unit("Steady", 100, 100, 99)
        val ranks = fullPowerDays(listOf(old, steady))
        assertEquals(listOf(Triple("Old", 65, 365), Triple("Steady", 2, 3)), ranks.map { Triple(it.unit.name, it.days, it.of) })
    }

    @Test fun anOperatorIsOneFleetHoweverItIsWritten() {
        val fleets = operators(CatalogParser.reactors(File("src/main/assets/reactors.json").readText()).map { ReactorUnit(it.name, it, emptyList()) })
        assertEquals("Constellation Energy Generation" to 21, fleets.first().let { it.first to it.second.size })
        assertEquals(8, fleets.toMap().getValue("Southern Nuclear Operating").size)
        assertEquals(fleets.map { it.second.size }.sortedDescending(), fleets.map { it.second.size })
    }
}
