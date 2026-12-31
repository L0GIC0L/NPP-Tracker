package io.github.l0gic0l.npptracker.data

import android.content.SharedPreferences
import androidx.core.content.edit
import java.time.LocalDate
import kotlin.math.abs

/** What is told about: nothing until it is switched on, then starred units or all of them. */
data class AlertPrefs(val on: Boolean = false, val everyUnit: Boolean = false)

enum class AlertKind { OFFLINE, BACK, CHANGE }

/** What happened to a unit between two reports. */
data class UnitAlert(val unit: String, val kind: AlertKind, val from: Int, val to: Int)

/** Points of power between two reports that are worth telling about. */
const val BIG_CHANGE = 20

/**
 * What happened to [units] since the report of [told], or since the one before the latest when nothing was told yet. A unit
 * whose last day is not that of the latest report has nothing new.
 */
fun alertsFor(units: List<ReactorUnit>, told: LocalDate?): List<UnitAlert> {
    val latest = units.mapNotNull { it.latest?.date }.maxOrNull() ?: return emptyList()
    return units.mapNotNull { unit ->
        val now = unit.latest?.takeIf { it.date == latest } ?: return@mapNotNull null
        val before = unit.history.lastOrNull { if (told != null) !it.date.isAfter(told) else it.date.isBefore(latest) } ?: return@mapNotNull null
        val kind = when {
            before.date == now.date || before.power == now.power -> return@mapNotNull null
            now.power <= 0 -> AlertKind.OFFLINE
            before.power <= 0 -> AlertKind.BACK
            abs(now.power - before.power) >= BIG_CHANGE -> AlertKind.CHANGE
            else -> return@mapNotNull null
        }
        UnitAlert(unit.name, kind, before.power, now.power)
    }.sortedWith(compareBy({ it.kind }, { it.unit }))
}

/** Keeps what the alerts need between two checks, in the app's preferences. */
class AlertStore(private val file: SharedPreferences) {
    var prefs: AlertPrefs
        get() = AlertPrefs(file.getBoolean(ON, false), file.getBoolean(EVERY, false))
        set(value) = file.edit { putBoolean(ON, value.on); putBoolean(EVERY, value.everyUnit) }

    /** The date of the last report that was looked at for alerts. */
    var told: LocalDate?
        get() = file.getString(TOLD, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        set(value) = file.edit { putString(TOLD, value?.toString()) }

    val starred: Set<String> get() = file.getStringSet(STARRED, emptySet()).orEmpty().toSet()

    companion object {
        const val FILE = "npp_tracker"
        const val STARRED = "starred"
        private const val ON = "alerts_on"
        private const val EVERY = "alerts_every_unit"
        private const val TOLD = "alerts_told"
    }
}
