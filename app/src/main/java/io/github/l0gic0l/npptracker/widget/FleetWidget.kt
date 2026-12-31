package io.github.l0gic0l.npptracker.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.l0gic0l.npptracker.MainActivity
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.alerts.DailyCheck
import io.github.l0gic0l.npptracker.data.AlertStore
import io.github.l0gic0l.npptracker.data.NrcRepository
import io.github.l0gic0l.npptracker.data.PowerStatus
import io.github.l0gic0l.npptracker.data.ReactorUnit
import io.github.l0gic0l.npptracker.ui.components.formatShort
import java.time.LocalDate

/** What the widget says about the latest report. */
data class FleetNow(val date: LocalDate, val counts: Map<PowerStatus, Int>, val starred: List<Star>) {
    data class Star(val name: String, val power: Int, val status: PowerStatus)

    val total: Int get() = counts.values.sum()
    val online: Int get() = total - (counts[PowerStatus.OFFLINE] ?: 0)

    companion object {
        /** Null while there is no report. The starred units that run the least come first, as there may not be room for all. */
        fun of(units: List<ReactorUnit>, starred: Set<String>): FleetNow? {
            val date = units.mapNotNull { it.latest?.date }.maxOrNull() ?: return null
            return FleetNow(
                date, PowerStatus.entries.associateWith { status -> units.count { it.status == status } },
                units.filter { it.name in starred }.sortedWith(compareBy({ it.power }, { it.name })).map { Star(it.name, it.power, it.status) },
            )
        }
    }
}

/** How much of the fleet is generating, and how the starred units are doing. */
class FleetWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val report = runCatching { NrcRepository(context).loadCachedReport() }.getOrNull()
        val starred = AlertStore(context.getSharedPreferences(AlertStore.FILE, Context.MODE_PRIVATE)).starred
        val now = FleetNow.of(report?.history.orEmpty().map { (name, days) -> ReactorUnit(name, null, days) }, starred)
        provideContent { GlanceTheme { FleetWidgetContent(now) } }
    }

    companion object {
        fun placed(context: Context): Boolean =
            AppWidgetManager.getInstance(context)?.getAppWidgetIds(ComponentName(context, FleetWidgetReceiver::class.java))?.isNotEmpty() == true

        suspend fun refresh(context: Context) {
            if (placed(context)) runCatching { FleetWidget().updateAll(context) }
        }

        fun open(context: Context, unit: String? = null): Intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            // Android takes two intents that differ only in their extras for the same one.
            .apply { if (unit != null) { data = Uri.fromParts("unit", unit, null); putExtra(MainActivity.UNIT, unit) } }
    }
}

private val ROW = 28.dp
private val SIDE = 16.dp
private val EDGE = 10.dp

@Composable
internal fun FleetWidgetContent(now: FleetNow?) {
    val context = LocalContext.current
    val size = LocalSize.current
    val wide = size.width >= 230.dp
    val tall = size.height >= 100.dp
    val high = size.height >= 200.dp && !wide
    val colors = GlanceTheme.colors
    val on = colors.onPrimaryContainer
    val base = GlanceModifier.fillMaxSize().appWidgetBackground().background(colors.primaryContainer).cornerRadius(28.dp)
        .padding(horizontal = SIDE, vertical = if (tall) EDGE else 4.dp).clickable(actionStartActivity(FleetWidget.open(context)))
    if (now == null) {
        Box(base, contentAlignment = Alignment.Center) { Text(context.getString(R.string.widget_empty), style = TextStyle(on, 14.sp)) }
        return
    }
    val full = size.width - SIDE * 2
    if (wide) Row(base, verticalAlignment = Alignment.CenterVertically) {
        val half = (full - 16.dp) / 2
        Fleet(now, half, tall, on)
        Spacer(GlanceModifier.width(16.dp))
        Stars(now, (((size.height - EDGE * 2) / ROW).toInt()).coerceAtLeast(1), GlanceModifier.defaultWeight(), on)
    } else Column(base, verticalAlignment = Alignment.CenterVertically) {
        Fleet(now, full, tall, on)
        if (high) {
            Spacer(GlanceModifier.height(10.dp))
            Stars(now, ((size.height - EDGE * 2 - 100.dp) / ROW).toInt().coerceAtLeast(1), GlanceModifier.fillMaxWidth(), on)
        }
    }
}

@Composable
private fun Fleet(now: FleetNow, width: Dp, tall: Boolean, on: ColorProvider) {
    val context = LocalContext.current
    Column(GlanceModifier.width(width), verticalAlignment = Alignment.CenterVertically) {
        if (tall) {
            Text("${now.online}", style = TextStyle(on, 36.sp, FontWeight.Bold), maxLines = 1)
            Text(context.getString(R.string.widget_generating, now.total), style = TextStyle(on, 13.sp), maxLines = 1)
            Spacer(GlanceModifier.height(6.dp))
            Bar(now, width)
            Spacer(GlanceModifier.height(4.dp))
            Text(now.date.formatShort(), style = TextStyle(on, 11.sp), maxLines = 1)
        } else {
            Text(context.getString(R.string.widget_short, now.online, now.total), style = TextStyle(on, 18.sp, FontWeight.Bold), maxLines = 1)
            Spacer(GlanceModifier.height(4.dp))
            Bar(now, width)
        }
    }
}

/** One part for each status, as wide as the number of its units. */
@Composable
private fun Bar(now: FleetNow, width: Dp) {
    val parts = now.counts.filterValues { it > 0 }.toList()
    val room = width - 2.dp * (parts.size - 1)
    Row(GlanceModifier.height(8.dp)) {
        parts.forEachIndexed { i, (status, count) ->
            if (i > 0) Spacer(GlanceModifier.width(2.dp))
            Box(GlanceModifier.width(room * (count.toFloat() / now.total)).height(8.dp).cornerRadius(4.dp).background(color(status))) {}
        }
    }
}

@Composable
private fun Stars(now: FleetNow, rows: Int, modifier: GlanceModifier, on: ColorProvider) {
    val context = LocalContext.current
    Column(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (now.starred.isEmpty()) Text(context.getString(R.string.widget_no_stars), style = TextStyle(on, 13.sp), maxLines = 3)
        for (star in now.starred.take(rows)) {
            Row(GlanceModifier.fillMaxWidth().height(ROW).clickable(actionStartActivity(FleetWidget.open(context, star.name))), verticalAlignment = Alignment.CenterVertically) {
                Box(GlanceModifier.size(10.dp).cornerRadius(5.dp).background(color(star.status))) {}
                Spacer(GlanceModifier.width(8.dp))
                Text(star.name, GlanceModifier.defaultWeight(), TextStyle(on, 13.sp), maxLines = 1)
                Text(context.getString(R.string.power_percent, star.power), style = TextStyle(on, 13.sp, FontWeight.Bold), maxLines = 1)
            }
        }
    }
}

@Composable
private fun color(status: PowerStatus): ColorProvider = when (status) {
    PowerStatus.FULL -> GlanceTheme.colors.primary
    PowerStatus.REDUCED -> GlanceTheme.colors.tertiary
    PowerStatus.OFFLINE -> GlanceTheme.colors.error
}

/** The reports are looked for while there is a widget, whether or not alerts are on. */
class FleetWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FleetWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        DailyCheck.sync(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        DailyCheck.sync(context)
    }
}
