package com.yugentech.quill.ui.info.insights.parent

import com.yugentech.theme.layout.rememberSmoothScrimBrush
import com.yugentech.theme.layout.topBarInsets
import com.yugentech.theme.layout.sides
import androidx.compose.ui.unit.max
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import com.yugentech.theme.layout.isTwoPane
import com.yugentech.theme.layout.TwoPaneMaxWidth
import com.yugentech.theme.layout.ReadableContentWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yugentech.quill.R
import com.yugentech.quill.insights.state.InsightsUiState
import com.yugentech.quill.ui.info.insights.components.AiraCard
import com.yugentech.quill.ui.info.insights.components.AuthorsCard
import com.yugentech.quill.ui.info.insights.components.EmptyInsightPlaceholder
import com.yugentech.quill.ui.info.insights.components.GlanceRow
import com.yugentech.quill.ui.info.insights.components.HighlightsCard
import com.yugentech.quill.ui.info.insights.components.InsightItem
import com.yugentech.quill.ui.info.insights.components.InsightSectionHeader
import com.yugentech.quill.ui.info.insights.components.LibraryCard
import com.yugentech.quill.ui.info.insights.components.RecordsCard
import com.yugentech.quill.ui.info.insights.components.RhythmCard
import com.yugentech.quill.ui.info.insights.components.TopBooksCard
import com.yugentech.quill.ui.info.insights.components.WeekHeroCard
import com.yugentech.quill.ui.info.insights.components.heatmap.Heatmap
import com.yugentech.theme.shapes.itemShape
import com.yugentech.theme.tokens.corners
import com.yugentech.theme.tokens.spacing

/**
 * Insights, laid out as Hajime's (shown plainly in a LazyColumn, as Sessions does): the week at a glance, then insights generated from the
 * reader's own records (see InsightsEngine), then the detail behind them: the year in pixels,
 * when they read, their records, the books and authors they spend time with, their library,
 * highlights, and reading with Aira.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InsightsScreen(
    uiState: InsightsUiState,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    // Off for a guest: Aira needs an account, so there's nothing to show
    showAira: Boolean = true
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyStaggeredGridState()
    val isTwoPane = isTwoPane()
    val report = uiState.report
    val hasReading = report.sessionCount > 0

    Scaffold(
        topBar = {
            // Same as Library: a transparent bar over a gradient scrim that fades in as the page
            // scrolls under it
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            val index = if (isTwoPane) gridState.firstVisibleItemIndex else listState.firstVisibleItemIndex
                            val offset = if (isTwoPane) gridState.firstVisibleItemScrollOffset
                            else listState.firstVisibleItemScrollOffset
                            alpha = if (index > 0) 1f else (offset / 100f).coerceIn(0f, 1f)
                        }
                        .background(rememberSmoothScrimBrush(MaterialTheme.colorScheme.surface))
                )
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.profile_insights),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    // The scrim behind it spans the window; the title keeps clear of the side dock
                    modifier = Modifier.padding(contentPadding.sides()),
                    windowInsets = topBarInsets().only(WindowInsetsSides.Top),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent
                    )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { paddingValues ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (uiState.isLoading) {
                CircularWavyProgressIndicator()
                return@Box
            }

            val blocks = buildList<InsightBlock> {
                item(key = "week") { WeekHeroCard(report) }
                item(key = "glance") { GlanceRow(report) }

                // The generated insights, as one grouped list
                item(key = "insights") {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        report.insights.forEachIndexed { index, insight ->
                            InsightItem(insight = insight, shape = itemShape(index, report.insights.size))
                        }
                    }
                }

                item(key = "heatmap") {
                    Heatmap(intensities = report.heatmap, readByDay = report.readByDay)
                }

                section(
                    key = "rhythm",
                    title = { stringResource(R.string.insights_rhythm_title) },
                    subtitle = { stringResource(R.string.insights_rhythm_subtitle) }
                ) {
                    if (hasReading) RhythmCard(report.partsOfDay)
                    else EmptyInsightPlaceholder(stringResource(R.string.insights_rhythm_empty))
                }

                if (hasReading) {
                    section(
                        key = "records",
                        title = { stringResource(R.string.insights_bests_title) },
                        subtitle = { stringResource(R.string.insights_bests_subtitle) }
                    ) { RecordsCard(report.records) }
                }

                section(
                    key = "topBooks",
                    title = { stringResource(R.string.insights_top_books_title) },
                    subtitle = { stringResource(R.string.insights_top_books_subtitle) }
                ) {
                    if (report.topBooks.isEmpty()) EmptyInsightPlaceholder(stringResource(R.string.insights_top_books_empty))
                    else TopBooksCard(report.topBooks)
                }

                section(
                    key = "library",
                    title = { stringResource(R.string.insights_library_title) },
                    subtitle = { stringResource(R.string.insights_library_subtitle) }
                ) {
                    if (report.library.total == 0) EmptyInsightPlaceholder(stringResource(R.string.insights_library_empty))
                    else LibraryCard(report.library)
                }

                section(
                    key = "authors",
                    title = { stringResource(R.string.insights_authors_title) },
                    subtitle = { stringResource(R.string.insights_authors_subtitle) }
                ) {
                    if (report.topAuthors.isEmpty()) EmptyInsightPlaceholder(stringResource(R.string.insights_authors_empty))
                    else AuthorsCard(report.topAuthors)
                }

                section(
                    key = "highlights",
                    title = { stringResource(R.string.insights_highlights_section_title) },
                    subtitle = { stringResource(R.string.insights_highlights_section_subtitle) }
                ) {
                    if (report.highlights.total == 0 && report.aira.visuals == 0) {
                        EmptyInsightPlaceholder(stringResource(R.string.insights_highlights_empty))
                    } else {
                        HighlightsCard(report.highlights, visuals = report.aira.visuals)
                    }
                }

                if (showAira) {
                    section(
                        key = "aira",
                        title = { stringResource(R.string.insights_aira_title) },
                        subtitle = { stringResource(R.string.insights_aira_subtitle) }
                    ) { AiraCard(report.aira) }
                }
            }

            // One column on an upright phone; two where there's room, each card going under the
            // shorter one
            // Centred in what the side dock leaves when there's width to spare
            val direction = LocalLayoutDirection.current
            val startTaken = contentPadding.calculateStartPadding(direction)
            val endTaken = contentPadding.calculateEndPadding(direction)
            val freeWidth = LocalConfiguration.current.screenWidthDp.dp - startTaken - endTaken
            val maxWidth = if (isTwoPane) TwoPaneMaxWidth else ReadableContentWidth
            val margin = max(MaterialTheme.spacing.m, (freeWidth - maxWidth) / 2)
            val listPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + MaterialTheme.spacing.s,
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
                start = startTaken + margin,
                end = endTaken + margin
            )
            if (isTwoPane) {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = listPadding,
                    verticalItemSpacing = MaterialTheme.spacing.s,
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.s)
                ) {
                    items(blocks, key = { it.key }) { block -> block.content() }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = listPadding,
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.s)
                ) {
                    items(blocks, key = { it.key }) { block -> block.content() }
                }
            }
        }
    }
}

/** One card of the screen, laid out in one column or two. */
private class InsightBlock(val key: String, val content: @Composable () -> Unit)

private fun MutableList<InsightBlock>.item(key: String, content: @Composable () -> Unit) {
    add(InsightBlock(key, content))
}

/** A titled section on its own card. */
private fun MutableList<InsightBlock>.section(
    key: String,
    title: @Composable () -> String,
    subtitle: @Composable () -> String,
    content: @Composable () -> Unit
) {
    item(key = key) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(MaterialTheme.corners.large),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(Modifier.padding(MaterialTheme.spacing.m)) {
                InsightSectionHeader(title = title(), subtitle = subtitle())
                Spacer(Modifier.height(MaterialTheme.spacing.s))
                content()
            }
        }
    }
}
