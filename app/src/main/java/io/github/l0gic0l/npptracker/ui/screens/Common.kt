package io.github.l0gic0l.npptracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.l0gic0l.npptracker.R
import io.github.l0gic0l.npptracker.ui.NppUiState
import io.github.l0gic0l.npptracker.ui.adaptive.HingeSplit
import io.github.l0gic0l.npptracker.ui.adaptive.currentFold
import io.github.l0gic0l.npptracker.ui.components.formatMedium
import io.github.l0gic0l.npptracker.ui.components.roomForLargeTitle
import io.github.l0gic0l.npptracker.ui.expressive.Badge
import io.github.l0gic0l.npptracker.ui.expressive.ShapeBadge
import java.time.LocalDate

/** "NRC report · Oct 26, 2026", the subtitle used under screen titles. */
@Composable
fun reportSubtitle(reportDate: LocalDate?): String? =
    reportDate?.let { stringResource(R.string.report_date, it.formatMedium()) }

/** How [AppTopBar] moves with the page: a large title shrinks into the bar, and a small one stays. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun appBarBehavior(): TopAppBarScrollBehavior =
    if (roomForLargeTitle()) TopAppBarDefaults.exitUntilCollapsedScrollBehavior() else TopAppBarDefaults.pinnedScrollBehavior()

/** A top app bar showing a title with a smaller subtitle (usually the report date) underneath. Use it with [appBarBehavior]. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppTopBar(
    title: String,
    subtitle: String?,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    if (roomForLargeTitle()) {
        MediumFlexibleTopAppBar(
            title = { Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            subtitle = subtitle?.let { { Text(it) } },
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
        )
        return
    }
    TopAppBar(
        title = {
            Column {
                Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        navigationIcon = navigationIcon,
        actions = actions,
        scrollBehavior = scrollBehavior,
    )
}

/** Shows [content] once there is data, otherwise a progress indicator or an error with a retry button. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoadingOrError(
    state: NppUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    when {
        state.units.isNotEmpty() -> content()
        state.isLoading || state.isRefreshing -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LoadingIndicator(Modifier.size(56.dp))
        }
        else -> Column(
            modifier = modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ShapeBadge(Icons.Default.CloudOff, Badge.PUFFY, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, size = 88.dp)
            Text(stringResource(R.string.load_failed_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.load_failed_body, state.errorMessage.orEmpty()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefreshableContent(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = modifier.fillMaxSize()) {
        content()
    }
}

/**
 * Cards in as many columns as the window has room for. On a foldable half open [first] and [second] lie on either side of
 * the hinge, each scrolling by itself, so that no card runs across it.
 */
@Composable
fun CardGrid(minColumn: Dp, first: LazyStaggeredGridScope.() -> Unit, second: LazyStaggeredGridScope.() -> Unit) {
    val fold = currentFold()
    if (fold.halfOpen) {
        HingeSplit(fold.book, fold.hinge, first = { CardColumns(minColumn, it, first) }, second = { CardColumns(minColumn, it, second) })
    } else {
        CardColumns(minColumn, Modifier.fillMaxSize()) { first(); second() }
    }
}

@Composable
private fun CardColumns(minColumn: Dp, modifier: Modifier, cards: LazyStaggeredGridScope.() -> Unit) = LazyVerticalStaggeredGrid(
    columns = StaggeredGridCells.Adaptive(minSize = minColumn),
    modifier = modifier,
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalItemSpacing = 12.dp,
    content = cards,
)

