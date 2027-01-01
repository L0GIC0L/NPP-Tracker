package io.github.l0gic0l.npptracker.ui.units

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.data.OfflineReason
import io.github.l0gic0l.npptracker.data.ReactorUnit
import io.github.l0gic0l.npptracker.ui.components.SectionCard
import io.github.l0gic0l.npptracker.ui.components.formatMedium
import java.time.LocalDate

/** What the plant told the NRC when [unit] went offline, looked up as the page opens. */
@Composable
internal fun ReasonCard(unit: ReactorUnit, look: suspend (String, LocalDate) -> OfflineReason, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    // Without the day it began there is nothing to look for.
    if (unit.power > 0 || unit.streakDays == 0 || unit.streakCoversHistory) return
    val since = unit.history[unit.history.size - unit.streakDays].date
    val reason by produceState<OfflineReason?>(null, unit.name, since) {
        value = null // The one shown before, if another unit takes this place.
        value = look(unit.name, since)
    }
    val scheme = MaterialTheme.colorScheme
    SectionCard(stringResource(R.string.reason), Icons.Outlined.Campaign, modifier) {
        when (val told = reason) {
            null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            is OfflineReason.Reported -> {
                Text(told.report.title, style = MaterialTheme.typography.titleSmall)
                if (told.report.summary.isNotEmpty()) Text(told.report.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 8, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.reason_source, told.report.number, told.report.date.formatMedium()), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                OutlinedButton(onClick = { onOpen(told.report.url) }) { Text(stringResource(R.string.reason_open)) }
            }
            OfflineReason.NoReport -> Text(stringResource(R.string.reason_none, since.formatMedium()), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            OfflineReason.Failed -> Text(stringResource(R.string.reason_failed), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
    }
}
