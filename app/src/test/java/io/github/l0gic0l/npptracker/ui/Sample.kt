package io.github.l0gic0l.npptracker.ui

import android.app.Application
import org.json.JSONArray
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.sin

/** Made-up power levels for the real units, where the app looks for the last report it downloaded. They are not NRC data. */
fun writeSampleReport(app: Application, earlier: Int = 0) {
    val units = JSONArray(app.assets.open("reactors.json").bufferedReader().use { it.readText() }).let { all -> List(all.length()) { all.getJSONObject(it).getString("name") } }
    val last = LocalDate.of(2026, 12, 23)
    val date = DateTimeFormatter.ofPattern("M/d/yyyy")
    val text = buildString {
        appendLine("ReportDt|Unit|Power")
        units.forEachIndexed { u, name ->
            // Each unit has one refueling outage of about a month, and a few of them are in it or coming out of it.
            val outage = if (u % 12 == 3) 340 else (u * 37) % 320
            for (day in -earlier until 365) {
                val since = day - outage
                val power = when {
                    since in 0..27 -> 0
                    since in 28..33 -> (since - 27) * 15
                    u % 17 == 5 && day > 355 -> 62
                    abs(sin(u * 3.1 + day * 0.21)) > 0.995 -> 88
                    else -> 100
                }
                appendLine("${last.minusDays(364L - day).format(date)} 12:00:00 AM|$name|$power")
            }
        }
    }
    File(app.filesDir, "power_reactor_status.txt").writeText(text)
}
