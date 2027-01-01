package io.github.l0gic0l.npptracker.data

import io.github.l0gic0l.npptracker.ui.units.historyCsv
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.LocalDate

class LicensesTest {
    private val units = CatalogParser.reactors(File("src/main/assets/reactors.json").readText()).map { ReactorUnit(it.name, it, emptyList()) }

    @Test fun everyLicenseHasADate() {
        val all = licenses(units)
        assertEquals(units.size, all.size)
        assertEquals(all.map { it.expires }.sorted(), all.map { it.expires })
        assertEquals(LocalDate.of(2034, 5, 20), all.first { it.unit.name == "Arkansas Nuclear 1" }.expires)
        // Renewed in 2025: the NRC's page of the plant still had the old date a year later.
        assertEquals(LocalDate.of(2053, 2, 6), all.first { it.unit.name == "Oconee 1" }.expires)
    }

    @Test fun periodsCoverEveryLicenseWithoutGaps() {
        val periods = licensePeriods(licenses(units))
        assertEquals(units.size, periods.sumOf { it.second })
        assertEquals((periods.first().first..periods.last().first step 5).toList(), periods.map { it.first })
    }

    @Test fun aTableHoldsBothUnits() {
        val day = LocalDate.of(2026, 12, 30)
        val days = listOf(DailyPower(day, 100), DailyPower(day.plusDays(1), 95))
        assertEquals("Date,A (%)\r\n2026-12-30,100\r\n2026-12-31,95\r\n", historyCsv("A", days))
        assertEquals("Date,A (%),\"B, 2 (%)\"\r\n2026-12-30,100,\r\n2026-12-31,95,0\r\n", historyCsv("A", days, "B, 2", listOf(DailyPower(day.plusDays(1), 0))))
    }
}
