package io.github.l0gic0l.npptracker.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.data.ReactorUnit
import io.github.l0gic0l.npptracker.ui.motion.decorativeMotion
import io.github.l0gic0l.npptracker.ui.motion.pressScale
import io.github.l0gic0l.npptracker.ui.theme.corner

/** A card with what it is about in a small line at the top, and that below. With [onClick] all of it can be tapped. */
@Composable
fun SectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    val inside: @Composable () -> Unit = {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, Modifier.size(18.dp), tint = scheme.primary)
                Text(
                    title,
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp).semantics { heading() },
                )
            }
            content()
        }
    }
    if (onClick == null) {
        Surface(modifier.fillMaxWidth(), shape = corner(28.dp), color = scheme.surfaceContainer, content = inside)
    } else {
        Surface(onClick, modifier.fillMaxWidth().pressScale(press, 0.98f), shape = corner(28.dp), color = scheme.surfaceContainer, interactionSource = press, content = inside)
    }
}

/** The card a screen opens with, in a color of its own. */
@Composable
fun HeroCard(container: Color, content: Color, modifier: Modifier = Modifier, spacing: Dp = 12.dp, inside: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), shape = corner(28.dp), color = container, contentColor = content) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(spacing), content = inside)
    }
}

/** A unit's ring, its name and a line about it. */
@Composable
fun UnitLine(unit: ReactorUnit, supporting: String, modifier: Modifier = Modifier, ring: Dp = 40.dp, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        PowerRing(unit.power, unit.status, size = ring, textStyle = if (ring < 48.dp) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge)
        Column(Modifier.weight(1f)) {
            Text(unit.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(supporting, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

/** The first [few] of [items], and the others once asked for. */
@Composable
fun <T> FewFirst(items: List<T>, few: Int = 5, row: @Composable (T) -> Unit) {
    var all by rememberSaveable { mutableStateOf(false) }
    // A button that hides a single row would take as much room as the row.
    val long = items.size > few + 1
    Column(if (decorativeMotion()) Modifier.animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()) else Modifier) {
        for (item in if (long && !all) items.take(few) else items) row(item)
        if (long) {
            TextButton(onClick = { all = !all }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text(if (all) stringResource(R.string.show_fewer) else stringResource(R.string.show_all, items.size))
            }
        }
    }
}

/** A small labelled number, used in rows of statistics. */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = corner(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Column(Modifier.padding(12.dp)) {
            Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A label above a value, used for the unit details list. */
@Composable
fun LabeledValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}
