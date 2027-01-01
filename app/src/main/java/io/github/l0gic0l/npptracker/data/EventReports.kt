package io.github.l0gic0l.npptracker.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** What a plant told the NRC about one event: [summary] is the first paragraph of its text. */
data class EventReport(
    val number: String,
    val facility: String,
    val date: LocalDate,
    val title: String,
    val summary: String,
    /** The units it names, as written: "1", "2". */
    val units: List<String>,
    /** Whether it says that a unit went to 0%, or has to. */
    val stopped: Boolean,
    val url: String = "",
)

sealed interface OfflineReason {
    data class Reported(val report: EventReport) : OfflineReason

    /** The NRC's reports of those days name no such event. */
    data object NoReport : OfflineReason

    data object Failed : OfflineReason
}

/** Reads the power reactor events of one of the NRC's daily event pages. */
object EventReportParser {
    private val date = DateTimeFormatter.ofPattern("MM/dd/yyyy")
    private val row = Regex("""<tr>(.*?)</tr>""", RegexOption.DOT_MATCHES_ALL)
    private val cell = Regex("""<td>(.*?)</td>""", RegexOption.DOT_MATCHES_ALL)
    private val number = Regex("""id="en(\d+)"""")
    private val text = Regex("""<b>Event Text</b>\s*<div[^>]*>(.*?)</div>""", RegexOption.DOT_MATCHES_ALL)
    private val paragraph = Regex("""<br\s*/?>\s*<br\s*/?>""")
    private val code = Regex("""&#(\d+);""")

    fun parse(page: String): List<EventReport> =
        page.split("""<div class="grid border" """).drop(1).filter { "Power Reactor</div>" in it.take(300) }.mapNotNull(::event)

    private fun event(block: String): EventReport? {
        fun field(label: String) = Regex("$label:</b>(.*?)<br", RegexOption.DOT_MATCHES_ALL).find(block)?.let { plain(it.groupValues[1]) }
        val rows = row.findAll(block).map { r -> cell.findAll(r.groupValues[1]).map { plain(it.groupValues[1]) }.toList() }.filter { it.size == 7 }.toList()
        val parts = text.find(block)?.groupValues?.get(1).orEmpty().split(paragraph).map(::plain).filter { it.isNotEmpty() }
            .map { it.substringAfter("EN Revision Text:").trim() }.filterNot { it.startsWith("EN Revision Imported") || it.isEmpty() }
        return EventReport(
            number = number.find(block)?.groupValues?.get(1) ?: return null,
            facility = field("Facility") ?: return null,
            date = field("Event Date")?.let { runCatching { LocalDate.parse(it, date) }.getOrNull() } ?: return null,
            title = parts.firstOrNull().orEmpty(),
            summary = parts.drop(1).firstOrNull { !it.startsWith("The following") }.orEmpty().trim('"', '“', '”', ' '),
            units = rows.map { it[0] },
            stopped = "Plant S/D Reqd" in block || rows.any { (it[3].toIntOrNull() ?: 0) > 0 && it[5] == "0" },
        )
    }

    private fun plain(html: String): String = html.replace(Regex("<[^>]+>"), " ")
        .replace(code) { it.groupValues[1].toInt().toChar().toString() }
        .replace("&quot;", "\"").replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
        .replace(Regex("\\s+"), " ").trim()
}

/** Whether [report] is about the unit that the daily power report calls [name]. The two write "D.C. Cook 1" and "Cook", unit 1. */
fun names(report: EventReport, name: String): Boolean {
    fun letters(text: String) = text.lowercase().filter { it in 'a'..'z' }
    val unit = name.takeLastWhile { it.isDigit() }
    val plant = letters(name)
    val facility = letters(report.facility)
    return facility.isNotEmpty() && (plant.startsWith(facility) || plant.endsWith(facility)) && (unit.isEmpty() || unit in report.units)
}

/** Looks in the NRC's daily event reports for why a unit went offline. */
class EventReports(private val get: (String) -> String = ::httpGet) {
    private val found = mutableMapOf<Pair<String, LocalDate>, EventReport>()

    /** Why [unit] went to 0% on [since], its first report day there. Reports are published up to a long weekend later. */
    suspend fun reason(unit: String, since: LocalDate, today: LocalDate = LocalDate.now()): OfflineReason = withContext(Dispatchers.IO) {
        synchronized(found) { found[unit to since] }?.let { return@withContext OfflineReason.Reported(it) }
        var failed = false
        for (day in 0L..DAYS_LATER) {
            val date = since.plusDays(day)
            if (date > today) break
            val url = pageUrl(date)
            val page = try { get(url) } catch (e: IOException) { failed = true; continue }
            val report = EventReportParser.parse(page)
                .filter { it.stopped && names(it, unit) && ChronoUnit.DAYS.between(it.date, since) in 0..DAYS_BEFORE }
                .maxByOrNull { it.date } ?: continue
            val linked = report.copy(url = "$url#en${report.number}")
            synchronized(found) { found[unit to since] = linked }
            return@withContext OfflineReason.Reported(linked)
        }
        if (failed) OfflineReason.Failed else OfflineReason.NoReport
    }

    companion object {
        private const val DAYS_BEFORE = 2L
        private const val DAYS_LATER = 4L

        fun pageUrl(date: LocalDate): String = "https://www.nrc.gov/documents-reports/document-collections/" +
            "events-reports-associated-with/event-notification-reports/${date.year}/${date.format(DateTimeFormatter.BASIC_ISO_DATE)}en"
    }
}
