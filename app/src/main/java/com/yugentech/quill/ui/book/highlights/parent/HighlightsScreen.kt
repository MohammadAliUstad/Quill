package com.yugentech.quill.ui.book.highlights.parent

import com.yugentech.theme.glass.GlassScaffold
import com.yugentech.theme.glass.GlassIconButton
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import com.yugentech.theme.layout.readableSidePadding
import com.yugentech.theme.layout.isTwoPane
import com.yugentech.theme.layout.TwoPaneMaxWidth
import com.yugentech.theme.layout.AdaptiveLargeTopAppBar
import com.yugentech.quill.ui.common.components.EmptyState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yugentech.quill.R
import com.yugentech.quill.database.entity.HighlightEntity
import com.yugentech.quill.ui.book.highlights.components.DeleteHighlightDialog
import com.yugentech.quill.ui.book.highlights.components.HighlightCard
import com.yugentech.quill.ui.book.highlights.viewmodel.HighlightsViewModel
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HighlightsScreen(
    bookId: String,
    onHighlightClick: (String, String) -> Unit,
    onBackClick: () -> Unit,
    viewModel: HighlightsViewModel = koinViewModel()
) {
    val haptic = LocalHapticFeedback.current

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var highlightToDelete by remember { mutableStateOf<HighlightEntity?>(null) }

    LaunchedEffect(bookId) {
        viewModel.loadHighlights(bookId)
    }

    val highlights by viewModel.highlights.collectAsState()

    GlassScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            AdaptiveLargeTopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.highlights))
                        Text(
                            text = stringResource(R.string.highlights_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    GlassIconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                        onBackClick()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                scrollBehavior = scrollBehavior
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->

        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            if (highlights.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        image = R.drawable.empty_notes,
                        imageDescription = stringResource(R.string.no_highlights_cd),
                        title = stringResource(R.string.no_highlights_title),
                        body = stringResource(R.string.no_highlights_body)
                    )
                }
            } else {
                // Two columns where there's room, each card as tall as what's in it
                val sidePadding = readableSidePadding(maxContentWidth = TwoPaneMaxWidth)
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(if (isTwoPane()) 2 else 1),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = sidePadding,
                        end = sidePadding,
                        top = paddingValues.calculateTopPadding() + 8.dp,
                        bottom = paddingValues.calculateBottomPadding() + 8.dp
                    ),
                    verticalItemSpacing = 12.dp,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = highlights,
                        key = { it.id }
                    ) { highlight ->
                        HighlightCard(
                            modifier = Modifier.animateItem(),
                            highlight = highlight,
                            onCardClick = {
                                onHighlightClick(bookId, highlight.locatorJson)
                            },
                            onDeleteClick = {
                                highlightToDelete = highlight
                            }
                        )
                    }
                }
            }
        }
    }

    highlightToDelete?.let { highlight ->
        DeleteHighlightDialog(
            onDismiss = { highlightToDelete = null },
            onConfirm = {
                viewModel.deleteHighlight(highlight.id)
                highlightToDelete = null
            }
        )
    }
}
