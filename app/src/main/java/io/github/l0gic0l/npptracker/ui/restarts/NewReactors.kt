package io.github.l0gic0l.npptracker.ui.restarts

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.data.NewReactor
import io.github.l0gic0l.npptracker.data.NewReactorData
import io.github.l0gic0l.npptracker.ui.components.formatMedium
import io.github.l0gic0l.npptracker.ui.components.formatNumber
import io.github.l0gic0l.npptracker.ui.components.formatPartialDate
import io.github.l0gic0l.npptracker.ui.motion.decorativeMotion
import io.github.l0gic0l.npptracker.ui.theme.corner

/** The reactors that are not built yet: those under review, then those with a permit. */
fun LazyStaggeredGridScope.newReactors(data: NewReactorData) {
    item(key = "new", span = StaggeredGridItemSpan.FullLine) {
        Column(Modifier.padding(start = 4.dp, end = 4.dp, top = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.new_reactors),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.new_reactors_intro, data.updated.formatMedium()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    for ((label, projects) in listOf(R.string.new_reactors_in_review to data.inReview, R.string.new_reactors_permitted to data.permitted)) {
        if (projects.isEmpty()) continue
        item(key = "new-$label", span = StaggeredGridItemSpan.FullLine) {
            Text(
                text = stringResource(label, projects.size),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp).semantics { heading() },
            )
        }
        items(projects, key = { "new-" + it.id }) { NewReactorCard(it) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NewReactorCard(reactor: NewReactor, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    var open by rememberSaveable(reactor.id) { mutableStateOf(false) }
    Surface(modifier.fillMaxWidth(), shape = corner(24.dp), color = colors.surfaceContainer) {
        Column(
            Modifier
                .then(if (decorativeMotion()) Modifier.animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()) else Modifier)
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column {
                Text(reactor.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = stringResource(R.string.restart_owner_location, reactor.applicant, reactor.location),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val issued = reactor.issued
                Icon(
                    if (issued != null) Icons.Default.CheckCircle else Icons.Default.HourglassTop,
                    contentDescription = null,
                    tint = if (issued != null) colors.primary else colors.tertiary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (issued != null) {
                        stringResource(R.string.new_reactor_issued, reactor.asks, issued.formatMedium())
                    } else {
                        stringResource(R.string.new_reactor_asked, reactor.asks)
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            val facts = listOfNotNull(
                reactor.design,
                reactor.units?.let { pluralStringResource(R.plurals.new_reactor_units, it, it) },
                reactor.capacityMwe?.let { stringResource(R.string.mwe_value, formatNumber(it)) },
                reactor.thermalMwt?.let { stringResource(R.string.mwt_heat_value, formatNumber(it)) },
                if (reactor.research) stringResource(R.string.new_reactor_research) else null,
            )
            if (facts.isNotEmpty()) Text(facts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            reactor.next?.let { next ->
                Text(
                    text = if (next.date.isEmpty()) {
                        stringResource(R.string.new_reactor_next, next.text)
                    } else {
                        stringResource(R.string.new_reactor_next_on, next.text, formatPartialDate(next.date))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            if (open) Column(Modifier.padding(top = 4.dp)) { Timeline(reactor.milestones) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { open = !open }) {
                    Text(stringResource(if (open) R.string.hide_timeline else R.string.show_timeline))
                }
                TextButton(onClick = { runCatching { uriHandler.openUri(reactor.nrcUrl) } }) {
                    Text(stringResource(R.string.nrc_project_page))
                }
            }
        }
    }
}
