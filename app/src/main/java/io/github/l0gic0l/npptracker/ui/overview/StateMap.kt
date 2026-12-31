package io.github.l0gic0l.npptracker.ui.overview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.data.PowerStatus
import io.github.l0gic0l.npptracker.data.ReactorUnit
import io.github.l0gic0l.npptracker.data.StateTile
import io.github.l0gic0l.npptracker.data.stateMap
import io.github.l0gic0l.npptracker.ui.components.FewFirst
import io.github.l0gic0l.npptracker.ui.components.SectionCard
import io.github.l0gic0l.npptracker.ui.components.UnitLine
import io.github.l0gic0l.npptracker.ui.components.unitSupportingText
import io.github.l0gic0l.npptracker.ui.theme.corner
import io.github.l0gic0l.npptracker.ui.theme.statusColor

/** The fleet on a map of the states. A state that is tapped shows its units below. */
@Composable
internal fun StateMapCard(units: List<ReactorUnit>, onUnitClick: (String) -> Unit, modifier: Modifier = Modifier) {
    val byState = remember(units) { units.groupBy { it.reactor?.state } }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    SectionCard(stringResource(R.string.by_state), Icons.Outlined.Public, modifier) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().align(Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for (row in stateMap) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (tile in row) {
                    val here = tile?.let { byState[it.code] }.orEmpty()
                    if (tile == null) Box(Modifier.weight(1f)) else Tile(tile, here, tile.code == chosen) { chosen = if (chosen == tile.code) null else tile.code }
                }
            }
        }
        val tile = stateMap.flatten().firstOrNull { it?.code == chosen }
        AnimatedVisibility(tile == null) {
            Text(stringResource(R.string.tap_a_state), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (tile != null) key(tile.code) { StateUnits(tile, byState[tile.code].orEmpty(), onUnitClick) }
    }
}

@Composable
private fun RowScope.Tile(tile: StateTile, units: List<ReactorUnit>, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        when {
            selected -> scheme.primary
            units.isEmpty() -> scheme.surfaceContainerHigh
            else -> scheme.primaryContainer
        },
        MaterialTheme.motionScheme.defaultEffectsSpec(),
    )
    val ink = when {
        selected -> scheme.onPrimary
        units.isEmpty() -> scheme.outline
        else -> scheme.onPrimaryContainer
    }
    val shape = Modifier.weight(1f).height(40.dp).clip(corner(8.dp)).background(fill)
    if (units.isEmpty()) {
        Box(shape.clearAndSetSemantics {}, contentAlignment = Alignment.Center) { Code(tile.code, ink, FontWeight.Normal) }
        return
    }
    val about = tile.name + ", " + stringResource(R.string.group_summary, units.size, units.count { it.power > 0 })
    Column(
        shape.selectable(selected, onClick = onClick).semantics { contentDescription = about }.padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Code(tile.code, ink, FontWeight.Bold) }
        // One part for each unit, the ones that are off last.
        Row(Modifier.fillMaxWidth().height(6.dp).clip(corner(3.dp)).background(scheme.surface).padding(1.dp), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
            for (status in PowerStatus.entries) {
                val count = units.count { it.status == status }
                if (count > 0) Box(Modifier.weight(count.toFloat()).fillMaxHeight().clip(corner(2.dp)).background(statusColor(status)))
            }
        }
    }
}

@Composable
private fun Code(code: String, color: Color, weight: FontWeight) =
    Text(code, color = color, style = MaterialTheme.typography.labelSmall.copy(fontWeight = weight, letterSpacing = 0.sp), maxLines = 1, softWrap = false, modifier = Modifier.clearAndSetSemantics {})

@Composable
private fun StateUnits(tile: StateTile, units: List<ReactorUnit>, onUnitClick: (String) -> Unit) {
    Column {
        GroupRow(tile.name, tile.code, units)
        FewFirst(units, few = 8) { unit ->
            UnitLine(unit, unitSupportingText(unit.status, unit.reactor), Modifier.clip(corner(16.dp)).clickable { onUnitClick(unit.name) }.padding(vertical = 8.dp))
        }
    }
}
