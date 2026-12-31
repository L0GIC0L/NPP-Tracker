package io.github.l0gic0l.npptracker.ui.overview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.data.PowerStatus
import io.github.l0gic0l.npptracker.data.ReactorUnit
import io.github.l0gic0l.npptracker.data.monthsOf
import io.github.l0gic0l.npptracker.data.outages
import io.github.l0gic0l.npptracker.ui.components.FewFirst
import io.github.l0gic0l.npptracker.ui.components.SectionCard
import io.github.l0gic0l.npptracker.ui.components.UnitLine
import io.github.l0gic0l.npptracker.ui.components.formatMedium
import io.github.l0gic0l.npptracker.ui.components.formatMonth
import io.github.l0gic0l.npptracker.ui.components.unitSupportingText
import io.github.l0gic0l.npptracker.ui.theme.corner
import io.github.l0gic0l.npptracker.ui.theme.statusColor
import java.time.LocalDate
import java.time.YearMonth

private const val FEW_MONTHS = 13

/** A line of days for each month, darker the more units were offline. A day that is tapped lists them. */
@Composable
internal fun OutageCalendarCard(units: List<ReactorUnit>, onUnitClick: (String) -> Unit) {
    val days = remember(units) { outages(units) }
    if (days.isEmpty()) return
    val months = remember(days) { monthsOf(days.keys) }
    val counts = remember(days) { days.mapValues { it.value.size } }
    val fewest = counts.values.min()
    val most = counts.values.max()
    var all by rememberSaveable { mutableStateOf(false) }
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val day = picked?.let(LocalDate::parse)?.takeIf { it in days }
    val scheme = MaterialTheme.colorScheme
    SectionCard(stringResource(R.string.outages), Icons.Outlined.CalendarMonth) {
        Text(stringResource(R.string.outages_note, fewest, most), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for (month in if (all) months else months.take(FEW_MONTHS)) MonthLine(month, counts, fewest, most, day) { picked = if (it == day) null else it.toString() }
        }
        if (!all && months.size > FEW_MONTHS) TextButton(onClick = { all = true }) { Text(stringResource(R.string.outages_all, months.size)) }
        if (day != null) {
            val off = days.getValue(day)
            Text(pluralStringResource(R.plurals.outages_on, off.size, off.size, day.formatMedium()), style = MaterialTheme.typography.titleSmall)
            FewFirst(off) { unit ->
                UnitLine(unit, unitSupportingText(unit.status, unit.reactor), Modifier.clip(corner(16.dp)).clickable { onUnitClick(unit.name) }.padding(vertical = 8.dp))
            }
        }
    }
}

@Composable
private fun MonthLine(month: YearMonth, counts: Map<LocalDate, Int>, fewest: Int, most: Int, picked: LocalDate?, onPick: (LocalDate) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val name = month.atDay(1).formatMonth()
    val here = (1..month.lengthOfMonth()).mapNotNull { counts[month.atDay(it)] }
    val about = if (here.isEmpty()) name else stringResource(R.string.outages_month, name, here.min(), here.max())
    val off = statusColor(PowerStatus.OFFLINE)
    val current by rememberUpdatedState(onPick)
    Row(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = about }, verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, softWrap = false, modifier = Modifier.width(60.dp))
        Canvas(
            Modifier.weight(1f).height(18.dp).pointerInput(month, counts) {
                detectTapGestures { at ->
                    val number = (at.x / size.width * 31).toInt() + 1
                    if (number <= month.lengthOfMonth()) month.atDay(number).takeIf { it in counts }?.let(current)
                }
            },
        ) {
            val step = size.width / 31
            val gap = 1.dp.toPx()
            val round = CornerRadius(2.dp.toPx())
            for (number in 1..month.lengthOfMonth()) {
                val count = counts[month.atDay(number)]
                val at = Offset((number - 1) * step + gap / 2, 0f)
                val cell = Size(step - gap, size.height)
                val share = if (count == null) 0f else 0.1f + 0.9f * (count - fewest) / (most - fewest).coerceAtLeast(1)
                drawRoundRect(if (count == null) scheme.surfaceContainerHigh.copy(alpha = 0.4f) else lerp(scheme.surfaceContainerHighest, off, share), at, cell, round)
                if (picked == month.atDay(number)) drawRoundRect(scheme.onSurface, at, cell, round, Stroke(2.dp.toPx()))
            }
        }
    }
}
