package io.github.l0gic0l.npptracker.data

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.l0gic0l.npptracker.alerts.AlertSink
import io.github.l0gic0l.npptracker.alerts.DailyCheck
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AlertsTest {
    private val start = LocalDate.of(2026, 3, 1)

    private fun days(vararg power: Int) = power.mapIndexed { i, p -> DailyPower(start.plusDays(i.toLong()), p) }

    private fun unit(name: String, vararg power: Int) = ReactorUnit(name, null, days(*power))

    @Test
    fun tellsOfOutagesReturnsAndBigChanges() {
        val units = listOf(unit("Down", 100, 0), unit("Back", 0, 15), unit("Less", 100, 60), unit("Little", 100, 90), unit("Same", 0, 0))
        assertEquals(
            listOf(UnitAlert("Down", AlertKind.OFFLINE, 100, 0), UnitAlert("Back", AlertKind.BACK, 0, 15), UnitAlert("Less", AlertKind.CHANGE, 100, 60)),
            alertsFor(units, null),
        )
    }

    @Test
    fun countsFromTheReportThatWasToldLast() {
        val units = listOf(unit("Slow", 100, 90, 80, 70), unit("Blip", 100, 0, 0, 100))
        assertEquals(listOf(UnitAlert("Slow", AlertKind.CHANGE, 100, 70)), alertsFor(units, start))
        assertEquals(emptyList<UnitAlert>(), alertsFor(units, start.plusDays(3)))
    }

    @Test
    fun aUnitThatIsNotInTheLatestReportHasNothingNew() =
        assertEquals(emptyList<UnitAlert>(), alertsFor(listOf(unit("Closed", 100, 0), unit("Other", 100, 100, 100)), null))

    private class Shown(override var allowed: Boolean = true) : AlertSink {
        val told = mutableListOf<List<String>>()
        override fun show(alerts: List<UnitAlert>) { told += alerts.map { it.unit } }
    }

    @Test
    fun aCheckTellsOncePerReportAndOnlyWhatIsFollowed() = runBlocking {
        val prefs = ApplicationProvider.getApplicationContext<Application>().getSharedPreferences(AlertStore.FILE, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(AlertStore.STARRED, setOf("A")).commit()
        val store = AlertStore(prefs)
        val shown = Shown()
        var downloads = 0
        var report = PowerReport(mapOf("A" to days(100, 0), "B" to days(100, 0)), Instant.EPOCH)
        suspend fun check(cached: PowerReport?, today: LocalDate) = DailyCheck.check(store, cached, today, { downloads++; report }, shown)

        check(null, start.plusDays(1)) // Still switched off.
        assertEquals(0, downloads)
        store.prefs = AlertPrefs(on = true)
        shown.allowed = false
        check(null, start.plusDays(1))
        assertNull(store.told)
        shown.allowed = true
        check(null, start.plusDays(1))
        check(report, start.plusDays(1)) // Today's is there, so nothing is downloaded.
        assertEquals(listOf(listOf("A")), shown.told)
        assertEquals(1, downloads)
        check(report, start.plusDays(2)) // The next day, before the new report.
        assertEquals(1, shown.told.size)
        report = PowerReport(mapOf("A" to days(100, 0, 30), "B" to days(100, 0, 0)), Instant.EPOCH)
        store.prefs = AlertPrefs(on = true, everyUnit = true)
        check(report, start.plusDays(2))
        assertEquals(listOf(listOf("A"), listOf("A")), shown.told)
    }

    @Test
    fun daysThatDropOutOfTheReportAreKept() {
        val kept = "ReportDt|Unit|Power\n1/1/2026 12:00:00 AM|A|90\n1/1/2026 12:00:00 AM|Gone|100\n1/2/2026 12:00:00 AM|A|80\n"
        val latest = "ReportDt|Unit|Power\n1/2/2026 12:00:00 AM|A|81\n1/3/2026 12:00:00 AM|A|100\n"
        val all = withEarlierDays(kept, latest)
        assertEquals(mapOf("A" to listOf(90, 81, 100)), PowerReportParser.parse(all).mapValues { (_, days) -> days.map { it.power } })
        assertEquals(all, withEarlierDays(all, latest))
        assertEquals(latest, withEarlierDays("", latest))
    }
}
