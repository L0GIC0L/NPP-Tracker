package io.github.l0gic0l.npptracker.ui.overview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.data.ReactorUnit
import io.github.l0gic0l.npptracker.data.fullPowerDays
import io.github.l0gic0l.npptracker.data.longestRuns
import io.github.l0gic0l.npptracker.data.operators
import io.github.l0gic0l.npptracker.ui.components.FewFirst
import io.github.l0gic0l.npptracker.ui.components.SectionCard
import io.github.l0gic0l.npptracker.ui.components.UnitLine
import io.github.l0gic0l.npptracker.ui.expressive.ConnectedChoice
import io.github.l0gic0l.npptracker.ui.theme.corner

/** Who has run the longest, who was at full power the most, and who runs the most units. */
@Composable
internal fun RankingsCard(units: List<ReactorUnit>, onUnitClick: (String) -> Unit) {
    var kind by rememberSaveable { mutableIntStateOf(0) }
    @Composable
    fun Line(unit: ReactorUnit, about: String) =
        UnitLine(unit, about, Modifier.clip(corner(16.dp)).clickable { onUnitClick(unit.name) }.padding(vertical = 8.dp))
    SectionCard(stringResource(R.string.rankings), Icons.Outlined.EmojiEvents) {
        ConnectedChoice(listOf(R.string.rank_runs, R.string.rank_full, R.string.rank_operators).map { stringResource(it) }, kind) { kind = it }
        Text(
            stringResource(listOf(R.string.rank_runs_note, R.string.rank_full_note, R.string.rank_operators_note)[kind]),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Each list opens and closes on its own.
        key(kind) {
            when (kind) {
                0 -> FewFirst(remember(units) { longestRuns(units) }) { unit ->
                    val days = unit.streakDays
                    Line(unit, pluralStringResource(if (unit.streakCoversHistory) R.plurals.online_for_at_least else R.plurals.online_for, days, days))
                }
                1 -> FewFirst(remember(units) { fullPowerDays(units) }) { Line(it.unit, stringResource(R.string.days_at_full, it.days, it.of)) }
                else -> FewFirst(remember(units) { operators(units) }) { (name, fleet) ->
                    Column(Modifier.padding(vertical = 8.dp)) { GroupRow(name, fleet.mapNotNull { it.reactor?.state }.distinct().sorted().joinToString(", "), fleet) }
                }
            }
        }
    }
}
