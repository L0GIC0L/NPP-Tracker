package io.github.l0gic0l.npptracker.alerts

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.l0gic0l.npptracker.data.AlertStore
import io.github.l0gic0l.npptracker.data.NrcRepository
import io.github.l0gic0l.npptracker.data.PowerReport
import io.github.l0gic0l.npptracker.data.ReactorUnit
import io.github.l0gic0l.npptracker.data.UnitAlert
import io.github.l0gic0l.npptracker.data.alertsFor
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

/** Looks for a new report while the app is closed, and tells what happened to the units that are followed. */
class DailyCheck(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val store = AlertStore(applicationContext.getSharedPreferences(AlertStore.FILE, Context.MODE_PRIVATE))
        val repository = NrcRepository(applicationContext)
        return try {
            check(store, repository.loadCachedReport(), LocalDate.now(NRC_TIME), repository::downloadReport, Notifier(applicationContext))
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            if (runAttemptCount < TRIES) Result.retry() else Result.success()
        }
    }

    companion object {
        private const val NAME = "daily_check"
        private const val TRIES = 2
        private val NRC_TIME: ZoneId = ZoneId.of("America/New_York")

        fun set(context: Context, on: Boolean) {
            val work = WorkManager.getInstance(context)
            if (!on) {
                work.cancelUniqueWork(NAME)
                return
            }
            // The report comes once a day at no fixed time. Once today's is there, a check downloads nothing.
            val request = PeriodicWorkRequestBuilder<DailyCheck>(3, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            work.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        internal suspend fun check(store: AlertStore, cached: PowerReport?, today: LocalDate, download: suspend () -> PowerReport, show: AlertSink) {
            val prefs = store.prefs
            if (!prefs.on || !show.allowed) return
            val report = if (cached != null && cached.latest >= today) cached else download()
            val told = store.told
            if (told != null && !report.latest.isAfter(told)) return
            val starred = store.starred
            val units = report.history.map { (name, days) -> ReactorUnit(name, null, days) }
            // The latest report is that of the whole fleet, so units are left out only after it is known.
            val alerts = alertsFor(units, told).filter { prefs.everyUnit || it.unit in starred }
            // First written down, then told: rather once too few than again and again.
            store.told = report.latest
            if (alerts.isNotEmpty()) show.show(alerts)
        }
    }
}

private val PowerReport.latest: LocalDate get() = history.values.mapNotNull { it.lastOrNull()?.date }.max()

/** Where alerts go. */
interface AlertSink {
    /** False while nobody would see them. */
    val allowed: Boolean
    fun show(alerts: List<UnitAlert>)
}
