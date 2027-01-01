package io.github.l0gic0l.npptracker.ui.units

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PowerOff
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.data.DailyPower
import io.github.l0gic0l.npptracker.data.OfflineReason
import io.github.l0gic0l.npptracker.data.Reactor
import io.github.l0gic0l.npptracker.data.ReactorUnit
import io.github.l0gic0l.npptracker.data.RestartProject
import io.github.l0gic0l.npptracker.data.averagePower
import io.github.l0gic0l.npptracker.data.outages
import io.github.l0gic0l.npptracker.ui.components.ChartPoint
import io.github.l0gic0l.npptracker.ui.components.ChartRange
import io.github.l0gic0l.npptracker.ui.components.LabeledValue
import io.github.l0gic0l.npptracker.ui.components.PowerChart
import io.github.l0gic0l.npptracker.ui.components.PowerRing
import io.github.l0gic0l.npptracker.ui.components.RangeSelector
import io.github.l0gic0l.npptracker.ui.components.SectionCard
import io.github.l0gic0l.npptracker.ui.components.StageProgress
import io.github.l0gic0l.npptracker.ui.components.StatTile
import io.github.l0gic0l.npptracker.ui.components.UnitLine
import io.github.l0gic0l.npptracker.ui.components.formatMedium
import io.github.l0gic0l.npptracker.ui.components.formatNumber
import io.github.l0gic0l.npptracker.ui.components.labelRes
import io.github.l0gic0l.npptracker.ui.components.reactorTypeName
import io.github.l0gic0l.npptracker.ui.components.regionName
import io.github.l0gic0l.npptracker.ui.expressive.Badge
import io.github.l0gic0l.npptracker.ui.expressive.ShapeBadge
import io.github.l0gic0l.npptracker.ui.expressive.arriving
import io.github.l0gic0l.npptracker.ui.motion.decorativeMotion
import io.github.l0gic0l.npptracker.ui.motion.entrance
import io.github.l0gic0l.npptracker.ui.theme.LocalStatusColors
import io.github.l0gic0l.npptracker.ui.theme.corner
import java.time.LocalDate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UnitDetailPane(
    unit: ReactorUnit,
    siteUnits: List<ReactorUnit>,
    others: List<ReactorUnit>,
    reportDate: LocalDate?,
    starred: Boolean,
    showBack: Boolean,
    restart: RestartProject?,
    onBack: () -> Unit,
    onToggleStar: () -> Unit,
    onUnitClick: (String) -> Unit,
    onOpenRestarts: () -> Unit,
    reason: suspend (String, LocalDate) -> OfflineReason,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val uriHandler = LocalUriHandler.current
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(unit.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                subtitle = unit.reactor?.let { { Text(it.operator, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                navigationIcon = {
                    if (showBack) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                },
                actions = {
                    // The star turns by one point as it is given or taken.
                    val turn by animateFloatAsState(if (starred && decorativeMotion()) 72f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "star")
                    IconButton(onClick = onToggleStar) {
                        Icon(
                            imageVector = if (starred) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = stringResource(if (starred) R.string.unstar else R.string.star),
                            tint = if (starred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.graphicsLayer { rotationZ = turn },
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatusCard(unit, Modifier.arriving(0))
                if (restart != null) RestartProjectCard(restart, onOpenRestarts)
                ReasonCard(unit, reason, onOpen = { url -> runCatching { uriHandler.openUri(url) } }, Modifier.arriving(1))
                HistoryCard(unit, others, reportDate, Modifier.arriving(1))
                OutagesCard(unit, Modifier.arriving(2))
                DetailsCard(unit.reactor, Modifier.arriving(3))
                if (siteUnits.isNotEmpty()) SiteCard(siteUnits, onUnitClick)
                LinkButtons(
                    reactor = unit.reactor,
                    onOpen = { url -> runCatching { uriHandler.openUri(url) } },
                )
            }
        }
    }
}

@Composable
private fun StatusCard(unit: ReactorUnit, modifier: Modifier) {
    val (container, onContainer) = LocalStatusColors.current.card(unit.status)
    val filled = entrance(MaterialTheme.motionScheme.slowSpatialSpec())
    Surface(modifier.fillMaxWidth(), shape = corner(28.dp), color = container, contentColor = onContainer) {
        // The ring and status sit on one row and the details below, so the card reads well
        // in a narrow pane (e.g. a foldable split in two) as well as a wide one.
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(bottom = 12.dp),
            ) {
                PowerRing(
                    power = unit.power,
                    status = unit.status,
                    size = 96.dp,
                    strokeWidth = 10.dp,
                    textStyle = MaterialTheme.typography.headlineMedium,
                    filled = { filled.value },
                )
                Column {
                    Text(stringResource(unit.status.labelRes()), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    unit.latest?.let {
                        Text(
                            text = stringResource(R.string.as_of, it.date.formatMedium()),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
            val history = unit.history
            if (history.size >= 2) {
                val previous = history[history.size - 2].date.formatMedium()
                Text(
                    text = if (unit.change == 0) {
                        stringResource(R.string.no_change_since, previous)
                    } else {
                        stringResource(R.string.change_since, unit.change, previous)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            val streak = unit.streakDays
            if (streak > 0) {
                val online = unit.power > 0
                val plural = when {
                    online && unit.streakCoversHistory -> R.plurals.online_for_at_least
                    online -> R.plurals.online_for
                    unit.streakCoversHistory -> R.plurals.offline_for_at_least
                    else -> R.plurals.offline_for
                }
                Text(pluralStringResource(plural, streak, streak), style = MaterialTheme.typography.bodyLarge)
            }
            val output = unit.thermalOutputMwt
            val licensed = unit.reactor?.licensedMwt
            if (output != null && licensed != null) {
                Text(
                    text = stringResource(R.string.thermal_output, formatNumber(output), formatNumber(licensed)),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun RestartProjectCard(project: RestartProject, onOpenRestarts: () -> Unit) {
    SectionCard(stringResource(R.string.restart_project), Icons.Outlined.RestartAlt) {
        StageProgress(project.stage)
        LabeledValue(stringResource(R.string.restart_target), project.target)
        FilledTonalButton(onClick = onOpenRestarts) { Text(stringResource(R.string.restart_details_button)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryCard(unit: ReactorUnit, others: List<ReactorUnit>, reportDate: LocalDate?, modifier: Modifier) {
    var range by rememberSaveable { mutableStateOf(ChartRange.YEAR) }
    var otherName by rememberSaveable(unit.name) { mutableStateOf<String?>(null) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val end = reportDate ?: unit.latest?.date ?: return
    val days = remember(unit.history, range, end) { unit.since(end.minusDays(range.days - 1)) }
    if (days.isEmpty()) return
    val average = averagePower(days) ?: 0.0
    val averageText = stringResource(R.string.power_percent, average.toInt())
    val other = others.firstOrNull { it.name == otherName }
    val otherDays = remember(other, days) { other?.since(days.first().date).orEmpty() }
    val description = stringResource(R.string.chart_description, days.first().date.formatMedium(), days.last().date.formatMedium(), averageText)
    if (picking) ComparePicker(others, onPick = { otherName = it; picking = false }, onDismiss = { picking = false })
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val paper = MaterialTheme.colorScheme.surfaceContainer
    val ink = MaterialTheme.colorScheme.onSurface
    val source = stringResource(R.string.share_source, days.first().date.formatMedium(), days.last().date.formatMedium())
    SectionCard(stringResource(R.string.power_history), Icons.AutoMirrored.Outlined.ShowChart, modifier) {
        RangeSelector(range, { range = it }, Modifier.fillMaxWidth(), unit.history.first().date, end)
        Column(
            Modifier.drawWithContent { layer.record { this@drawWithContent.drawContent() }; drawLayer(layer) },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PowerChart(
                points = remember(days) { days.map { ChartPoint(it.date, it.power.toFloat()) } },
                contentDescription = if (other == null) description else {
                    stringResource(R.string.chart_compared, description, other.name, stringResource(R.string.power_percent, (averagePower(otherDays) ?: 0.0).toInt()))
                },
                other = remember(otherDays) { otherDays.map { ChartPoint(it.date, it.power.toFloat()) } },
            )
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(stringResource(R.string.average_power), averageText, Modifier.weight(1f).fillMaxHeight())
                StatTile(stringResource(R.string.days_offline), days.count { it.power <= 0 }.toString(), Modifier.weight(1f).fillMaxHeight())
                StatTile(stringResource(R.string.outage_count), outages(days).size.toString(), Modifier.weight(1f).fillMaxHeight())
            }
            if (other != null) {
                CompareLine(unit.name, days, MaterialTheme.colorScheme.primary)
                CompareLine(other.name, otherDays, MaterialTheme.colorScheme.tertiary)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { if (other == null) picking = true else otherName = null }) {
                Text(stringResource(if (other == null) R.string.compare_button else R.string.compare_stop))
            }
            Box {
                var choosing by remember { mutableStateOf(false) }
                TextButton(onClick = { choosing = true }) { Text(stringResource(R.string.share)) }
                DropdownMenu(choosing, onDismissRequest = { choosing = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.share_picture)) }, onClick = {
                        choosing = false
                        scope.launch {
                            val chart = layer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
                            val picture = titled(chart, listOfNotNull(unit.name, other?.name).joinToString(" · "), source, paper.toArgb(), ink.toArgb(), density)
                            share(context, fileName(unit.name, days, "png"), "image/png") { file -> file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) } }
                        }
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.share_csv)) }, onClick = {
                        choosing = false
                        share(context, fileName(unit.name, days, "csv"), "text/csv") { it.writeText(historyCsv(unit.name, days, other?.name, otherDays)) }
                    })
                }
            }
        }
    }
}

/** Which unit a line of the chart is, and its days in numbers. */
@Composable
private fun CompareLine(name: String, days: List<DailyPower>, color: Color) {
    val off = days.count { it.power <= 0 }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(20.dp, 5.dp).clip(corner(3.dp)).background(color))
        Column {
            Text(name, style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.compare_line, (averagePower(days) ?: 0.0).toInt(), pluralStringResource(R.plurals.days, off, off)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OutagesCard(unit: ReactorUnit, modifier: Modifier) {
    val all = remember(unit.history) { outages(unit.history).reversed() }
    val firstDate = unit.history.firstOrNull()?.date ?: return
    SectionCard(stringResource(R.string.outages_title), Icons.Outlined.PowerOff, modifier) {
        if (all.isEmpty()) {
            Text(
                text = stringResource(R.string.no_outages, firstDate.formatMedium()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        all.forEachIndexed { index, outage ->
            if (index > 0) HorizontalDivider()
            val startText = if (outage.start == firstDate) {
                stringResource(R.string.outage_before, outage.start.formatMedium())
            } else {
                outage.start.formatMedium()
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (outage.ongoing) {
                        stringResource(R.string.outage_ongoing, startText)
                    } else {
                        stringResource(R.string.outage_range, startText, outage.end.formatMedium())
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = pluralStringResource(R.plurals.days, outage.days, outage.days),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (outage.ongoing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsCard(reactor: Reactor?, modifier: Modifier) {
    SectionCard(stringResource(R.string.unit_details), Icons.Outlined.Info, modifier) {
        if (reactor == null) {
            Text(stringResource(R.string.no_unit_details), style = MaterialTheme.typography.bodyMedium)
            return@SectionCard
        }
        val rows = listOfNotNull(
            R.string.detail_full_name to reactor.fullName,
            R.string.detail_type to reactorTypeName(reactor.type),
            reactor.vendor?.let { R.string.detail_vendor to it },
            reactor.containment?.let { R.string.detail_containment to it },
            reactor.licensedMwt?.let { R.string.detail_licensed_power to stringResource(R.string.mwt_value, formatNumber(it)) },
            R.string.detail_operator to reactor.operator,
            R.string.detail_location to reactor.location,
            R.string.detail_region to regionName(reactor.region),
            R.string.detail_docket to reactor.docket,
            R.string.detail_license to reactor.license,
            reactor.licenseIssued?.let { R.string.detail_license_issued to it },
            reactor.licenseRenewed?.let { R.string.detail_license_renewed to it },
            reactor.licenseExpires?.let { R.string.detail_license_expires to it },
        )
        // Two columns, or one in a pane too narrow for them.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            maxItemsInEachRow = 2,
        ) {
            for ((label, value) in rows) {
                LabeledValue(
                    label = stringResource(label),
                    value = value,
                    modifier = Modifier
                        .widthIn(min = 140.dp)
                        .weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SiteCard(siteUnits: List<ReactorUnit>, onUnitClick: (String) -> Unit) {
    SectionCard(stringResource(R.string.site_units), Icons.Outlined.Factory) {
        Column {
            for (unit in siteUnits) {
                UnitLine(
                    unit, stringResource(unit.status.labelRes()),
                    Modifier
                        .clip(corner(16.dp))
                        .clickable { onUnitClick(unit.name) }
                        .padding(vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun LinkButtons(reactor: Reactor?, onOpen: (String) -> Unit) {
    if (reactor == null) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        reactor.nrcUrl?.let { url ->
            OutlinedButton(onClick = { onOpen(url) }, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.nrc_page))
            }
        }
        OutlinedButton(
            onClick = {
                val plant = reactor.fullName.substringBefore(", Unit")
                onOpen("https://www.google.com/maps/search/?api=1&query=" + Uri.encode("$plant, ${reactor.state}"))
            },
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        ) {
            Icon(Icons.Default.Map, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.map))
        }
    }
}

/** Shown in the detail pane on large screens before a unit is picked. */
@Composable
fun NoUnitSelected() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(PaddingValues(32.dp)),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShapeBadge(Icons.Outlined.Factory, Badge.PUFFY, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, size = 88.dp)
        Text(
            text = stringResource(R.string.select_unit),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
