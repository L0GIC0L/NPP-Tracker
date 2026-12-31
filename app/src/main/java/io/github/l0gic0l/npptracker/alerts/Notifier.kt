package io.github.l0gic0l.npptracker.alerts

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.l0gic0l.npptracker.MainActivity
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.data.AlertKind
import io.github.l0gic0l.npptracker.data.UnitAlert

/** Hands alerts to the phone, all of one report in a single notification. */
class Notifier(private val context: Context) : AlertSink {
    private val phone = NotificationManagerCompat.from(context)

    private val permitted get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    override val allowed get() = permitted && phone.areNotificationsEnabled()

    @SuppressLint("MissingPermission") // Lint does not see that allowed looks.
    override fun show(alerts: List<UnitAlert>) {
        if (!allowed) return
        phone.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.alerts_channel)).setDescription(context.getString(R.string.alerts_channel_about)).build(),
        )
        val lines = alerts.map(::line)
        val one = alerts.singleOrNull()
        val open = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (one != null) open.putExtra(MainActivity.UNIT, one.unit)
        val style = NotificationCompat.InboxStyle().also { style ->
            lines.take(LINES).forEach(style::addLine)
            if (lines.size > LINES) style.setSummaryText(context.getString(R.string.alerts_more, lines.size - LINES))
        }
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_atom)
            .setContentTitle(if (one != null) lines.first() else context.resources.getQuantityString(R.plurals.alerts_title, alerts.size, alerts.size))
            .setContentText(if (one != null) context.getString(R.string.change_from_to, one.from, one.to) else lines.joinToString(", "))
            .apply { if (one == null) setStyle(style) }
            .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true)
            .build()
        phone.notify(ID, notification)
    }

    private fun line(alert: UnitAlert) = when (alert.kind) {
        AlertKind.OFFLINE -> context.getString(R.string.alert_offline, alert.unit)
        AlertKind.BACK -> context.getString(R.string.alert_back, alert.unit, alert.to)
        AlertKind.CHANGE -> context.getString(if (alert.to > alert.from) R.string.alert_up else R.string.alert_down, alert.unit, alert.to)
    }

    private companion object {
        const val CHANNEL = "unit_alerts"
        const val ID = 1
        const val LINES = 6
    }
}
