package io.github.l0gic0l.npptracker.data

import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventReportsTest {
    /** The reactor events of the NRC's page of December 29, 2026, without the names of people. */
    private val page = javaClass.getResource("/events-2026-12-29.html")!!.readText()
    private val day = LocalDate.of(2026, 12, 29)
    private val reports = EventReports { url -> if (url.endsWith("/2026/20261229en")) page else "" }

    private fun reason(unit: String, since: LocalDate, from: EventReports = reports, today: LocalDate = day.plusDays(9)) = runBlocking { from.reason(unit, since, today) }

    @Test
    fun aPageIsReadIntoItsEvents() {
        val (calvert, hope) = EventReportParser.parse(page)
        assertEquals("Calvert Cliffs", calvert.facility)
        assertEquals("AUTOMATIC REACTOR TRIP", calvert.title)
        assertEquals(listOf("1"), calvert.units)
        assertEquals("58578", hope.number)
        assertEquals(LocalDate.of(2026, 12, 28), hope.date)
        assertEquals("PLANT SHUTDOWN REQUIRED BY TECHNICAL SPECIFICATIONS", hope.title)
        assertTrue(hope.summary, hope.summary.startsWith("At 1500 EST on December 28, 2026, a technical"))
        assertTrue(calvert.stopped && hope.stopped)
    }

    @Test
    fun theReportIsFoundUpToFourDaysAfterTheUnitWentOff() {
        for (late in 0L..1L) {
            val found = reason("Hope Creek 1", day.minusDays(late)) as OfflineReason.Reported
            assertEquals("58578", found.report.number)
            assertTrue(found.report.url, found.report.url.endsWith("/20261229en#en58578"))
        }
        assertEquals(OfflineReason.NoReport, reason("Hope Creek 1", day.minusDays(20)))
    }

    @Test
    fun anotherUnitOfThePlantIsNotMeant() {
        assertEquals(OfflineReason.NoReport, reason("Calvert Cliffs 2", day))
        assertEquals(OfflineReason.NoReport, reason("Salem 1", day))
    }

    @Test
    fun namesAreWrittenInTwoWays() {
        fun report(facility: String, vararg units: String) = EventReport("1", facility, day, "", "", units.toList(), true)
        assertTrue(names(report("Cook", "1"), "D.C. Cook 1"))
        assertTrue(names(report("Oconee 1/2", "2"), "Oconee 2"))
        assertTrue(names(report("River Bend", "1"), "River Bend"))
        assertFalse(names(report("Cook", "2"), "D.C. Cook 1"))
        assertFalse(names(report("", "1"), "D.C. Cook 1"))
    }

    @Test
    fun withoutANetworkItSaysSoAndNotThatThereIsNone() {
        assertEquals(OfflineReason.Failed, reason("Hope Creek 1", day, EventReports { throw IOException("offline") }))
    }

    @Test
    fun daysToComeAreNotAskedFor() {
        val asked = mutableListOf<String>()
        reason("Salem 1", day, EventReports { asked += it; "" }, today = day.plusDays(1))
        assertEquals(2, asked.size)
    }
}
