package com.yugentech.quill.ui.tabs.discoverScreen.parent

import com.yugentech.theme.glass.rememberGlassSource
import com.yugentech.theme.glass.glassSource
import com.yugentech.theme.glass.glass
import com.yugentech.theme.layout.withinWindowHeight
import com.yugentech.theme.layout.sides
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.yugentech.quill.database.model.Book
import com.yugentech.quill.sources.discover.viewmodel.DiscoverViewModel
import com.yugentech.quill.ui.tabs.discoverScreen.components.DiscoverSearchBar
import com.yugentech.quill.ui.tabs.discoverScreen.components.DiscoverSearchPage
import com.yugentech.quill.ui.tabs.discoverScreen.components.SearchBarHeight
import com.yugentech.quill.ui.tabs.discoverScreen.components.SearchBarTopGap
import com.yugentech.quill.ui.tabs.discoverScreen.components.SearchView
import com.yugentech.theme.layout.rememberSmoothScrimBrush
import com.yugentech.quill.ui.tabs.discoverScreen.components.BookShelfRow
import com.yugentech.quill.ui.common.components.BookShelfSkeleton
import com.yugentech.quill.ui.tabs.discoverScreen.components.DiscoverMaintenanceCard
import com.yugentech.quill.ui.tabs.discoverScreen.components.ShelfHeader
import com.yugentech.quill.ui.tabs.discoverScreen.components.HeroCarousel
import com.yugentech.quill.ui.common.components.HeroCarouselSkeleton
import com.yugentech.quill.ui.common.util.toCoverThumbnailUrl
import com.yugentech.quill.ui.common.components.LibraryParallaxBackground
import com.yugentech.quill.ui.common.util.getSubtitleForCategory
import com.yugentech.quill.ui.common.util.getTitleForCategory
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import com.yugentech.quill.R
import androidx.compose.ui.res.stringResource

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun DiscoverScreen(
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onBookClick: (Book) -> Unit,
    // A whole shelf: New Arrivals, or a subject by its English name
    onShelfClick: (String) -> Unit,
    // Whether the search is open, so the tab's Subjects button can step aside for it
    onSearchExpandedChange: (Boolean) -> Unit = {},
    viewModel: DiscoverViewModel = koinViewModel()
) {
    val haptic = LocalHapticFeedback.current
    val uiState by viewModel.uiState.collectAsState()

    var searchText by rememberSaveable { mutableStateOf("") }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(searchExpanded) { onSearchExpandedChange(searchExpanded) }

    // What the side dock and the camera cutout take; nothing on an upright phone
    val sides = contentPadding.sides()

    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // The search bar is glass over the feed, and over the results when it's open
    val glass = rememberGlassSource()

    val listState = rememberLazyListState()
    val scrollAlpha by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / 100f).coerceIn(0f, 1f)
            }
        }
    }

    val parallaxScrollOffset by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset else 10000
        }
    }

    var visibleHeroBooks by remember { mutableStateOf<List<Book>>(emptyList()) }

    var parallaxCoverUrl by remember { mutableStateOf<String?>(null) }

    // Whenever the user scrolls (changing the visible books), or every 6 seconds, pick a new background
    LaunchedEffect(visibleHeroBooks) {
        if (visibleHeroBooks.isNotEmpty()) {
            // Instantly change to a random visible book when they scroll to it
            parallaxCoverUrl = visibleHeroBooks.random().coverUrl

            // Continue to rotate randomly between the visible ones if they stop scrolling
            while (true) {
                delay(6000)
                parallaxCoverUrl = visibleHeroBooks.random().coverUrl
            }
        } else {
            parallaxCoverUrl = uiState.heroBooks.firstOrNull()?.coverUrl
        }
    }

    // How far open the search is: the bar eases out and the feed sinks back a little with it
    val reveal = animateFloatAsState(
        targetValue = if (searchExpanded) 1f else 0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "searchReveal"
    )
    val closeSearch = {
        searchExpanded = false
        searchText = ""
        viewModel.clearSearch()
    }
    BackHandler(enabled = searchExpanded) { closeSearch() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(modifier = Modifier.fillMaxSize().glassSource(glass)) {
          // The feed. Not drawn, or read out, while the open search covers it.
          Box(
              modifier = Modifier
                  .fillMaxSize()
                  .graphicsLayer {
                      val scale = 1f - 0.03f * reveal.value
                      scaleX = scale
                      scaleY = scale
                      alpha = if (reveal.value < 1f) 1f else 0f
                  }
                  .then(if (searchExpanded) Modifier.clearAndSetSemantics {} else Modifier)
          ) {
            // The parallax layer
            if (parallaxCoverUrl != null) {
                LibraryParallaxBackground(
                    coverUrl = parallaxCoverUrl?.toCoverThumbnailUrl(),
                    scrollOffset = parallaxScrollOffset,
                    headerHeight = withinWindowHeight(550.dp)
                )
            }

            // The scrolling content
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    top = statusBarHeight + 80.dp,
                    // 16dp above the dock, as Sessions' tabs: 8 here plus the 8dp every section (the
                    // hero, each shelf) already ends with
                    bottom = contentPadding.calculateBottomPadding() + 8.dp
                )
            ) {
                item(key = "hero_section") {
                    // Part of the first item rather than one of its own, so the parallax (which
                    // follows the first item's scroll) moves smoothly past it
                    if (uiState.isSourceDown) {
                        DiscoverMaintenanceCard(
                            backAfter = uiState.sourceBackAfter,
                            modifier = Modifier.padding(sides).padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                        )
                    }

                    // While the source is down nothing's on its way, so no skeleton waits for it
                    if (uiState.isFeedLoading && !uiState.isSourceDown) {
                        HeroCarouselSkeleton(
                            title = stringResource(R.string.new_releases),
                            subtitle = stringResource(R.string.new_releases_subtitle),
                            sidePadding = sides
                        )
                    } else if (uiState.heroBooks.isNotEmpty()) {
                        ShelfHeader(
                            title = stringResource(R.string.new_releases),
                            subtitle = stringResource(R.string.new_releases_subtitle),
                            modifier = Modifier.padding(sides).padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                        )

                        HeroCarousel(
                            books = uiState.heroBooks,
                            onBookClick = onBookClick,
                            onVisibleBooksChanged = { visibleHeroBooks = it },
                            sidePadding = sides
                        )
                    }
                }

                // Category rows
                uiState.categoryRows.forEach { (categoryName, books) ->
                    item(key = categoryName) {
                        if (books.isNotEmpty()) {
                            BookShelfRow(
                                title = getTitleForCategory(categoryName),
                                subtitle = getSubtitleForCategory(categoryName),
                                books = books,
                                onBookClick = onBookClick,
                                onSeeAllClick = { onShelfClick(categoryName) },
                                sidePadding = sides
                            )
                        } else if (!uiState.isSourceDown) {
                            BookShelfSkeleton(
                                title = getTitleForCategory(categoryName),
                                subtitle = getSubtitleForCategory(categoryName),
                                sidePadding = sides
                            )
                        }
                    }
                }
            }
          }

            DiscoverSearchPage(
                visible = searchExpanded,
                view = when {
                    searchText.isEmpty() -> SearchView.Suggestions
                    uiState.isSearchLoading -> SearchView.Loading
                    uiState.searchResults.isEmpty() -> SearchView.NoResults
                    else -> SearchView.Results(uiState.searchResults)
                },
                sides = sides,
                topClearance = statusBarHeight + SearchBarTopGap + SearchBarHeight,
                // 16dp above the dock, as on the other tabs' lists
                bottomPadding = contentPadding.calculateBottomPadding() + 16.dp,
                onSuggestionClick = { suggestion ->
                    searchText = suggestion
                    viewModel.onSearchQuery(suggestion)
                    focusManager.clearFocus()
                },
                onBookClick = { book ->
                    // The search stays as it is (query, results, open bar), so coming back from
                    // the book lands on the results again
                    focusManager.clearFocus()
                    onBookClick(book)
                }
            )
        }

        // Keeps the status bar and the bar's surroundings readable as the page scrolls under them
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusBarHeight + 110.dp)
                .graphicsLayer { alpha = maxOf(scrollAlpha, reveal.value) }
                .background(rememberSmoothScrimBrush(MaterialTheme.colorScheme.surface))
        )

        DiscoverSearchBar(
            searching = searchExpanded,
            reveal = { reveal.value },
            query = searchText,
            glass = glass,
            onQueryChange = { query ->
                searchText = query
                if (query.isNotEmpty()) viewModel.onSearchQuery(query) else viewModel.clearSearch()
            },
            onOpen = {
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                searchExpanded = true
            },
            onClose = {
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                closeSearch()
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = statusBarHeight + SearchBarTopGap)
                .padding(sides)
        )
    }
}
