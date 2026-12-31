package io.github.l0gic0l.npptracker.ui.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.data.ReactorUnit
import io.github.l0gic0l.npptracker.data.licensePeriods
import io.github.l0gic0l.npptracker.data.licenses
import io.github.l0gic0l.npptracker.ui.components.FewFirst
import io.github.l0gic0l.npptracker.ui.components.SectionCard
import io.github.l0gic0l.npptracker.ui.components.UnitLine
import io.github.l0gic0l.npptracker.ui.components.formatMedium
import io.github.l0gic0l.npptracker.ui.motion.entrance
import io.github.l0gic0l.npptracker.ui.theme.corner
import java.time.LocalDate

/** How many licenses end in each five years, and whose are next. */
@Composable
internal fun LicensesCard(units: List<ReactorUnit>, today: LocalDate, onUnitClick: (String) -> Unit) {
    val all = remember(units) { licenses(units) }
    if (all.isEmpty()) return
    val periods = remember(all) { licensePeriods(all) }
    val most = periods.maxOf { it.second }
    val grown by entrance(MaterialTheme.motionScheme.slowSpatialSpec())
    val scheme = MaterialTheme.colorScheme
    SectionCard(stringResource(R.string.licenses), Icons.Outlined.EventBusy) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            for ((start, count) in periods) {
                val about = pluralStringResource(R.plurals.licenses_end, count, count, start, start + 4)
                Column(Modifier.weight(1f).clearAndSetSemantics { contentDescription = about }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(count.toString(), style = MaterialTheme.typography.labelMedium)
                    Box(Modifier.fillMaxWidth().height((96.dp * count / most * grown).coerceAtLeast(2.dp)).clip(corner(6.dp)).background(scheme.primary))
                    Text("’%02d".format(start % 100), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        Text(stringResource(R.string.licenses_note), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        FewFirst(all) { (unit, expires) ->
            UnitLine(
                unit, stringResource(if (expires < today) R.string.license_ended else R.string.license_ends, expires.formatMedium()),
                Modifier.clip(corner(16.dp)).clickable { onUnitClick(unit.name) }.padding(vertical = 8.dp),
            )
        }
    }
}
