package com.yugentech.quill.ui.tabs.discoverScreen.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yugentech.quill.database.model.Book
import com.yugentech.quill.ui.common.books.BooksGrid
import com.yugentech.quill.ui.common.components.NoSearchResults
import com.yugentech.quill.ui.common.components.SearchStateLayout
import com.yugentech.theme.tokens.dimensions.AppAnimations

/** What the open search shows. */
internal sealed interface SearchView {
    data object Suggestions : SearchView
    data object Loading : SearchView
    data object NoResults : SearchView
    data class Results(val books: List<Book>) : SearchView
}

/**
 * The open search's page, in place of the feed: what was found, or what to look for. It runs the
 * whole height of the screen, so the books scroll on under [DiscoverSearchBar].
 *
 * [topClearance] is how far down the bar reaches.
 */
@Composable
internal fun DiscoverSearchPage(
    visible: Boolean,
    view: SearchView,
    sides: PaddingValues,
    topClearance: Dp,
    bottomPadding: Dp,
    onSuggestionClick: (String) -> Unit,
    onBookClick: (Book) -> Unit
) {
    val ease = FastOutSlowInEasing
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(320, easing = ease)),
        exit = fadeOut(tween(260, easing = ease))
    ) {
        // Closing clears the search at once: what was showing stays as it is while it fades out
        val last = remember { LastShown(view) }
        if (visible) last.view = view

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                // Keeps touches from reaching the feed underneath
                .pointerInput(Unit) {}
        ) {
            SearchContent(
                view = last.view,
                topClearance = topClearance,
                bottomPadding = bottomPadding,
                onSuggestionClick = onSuggestionClick,
                onBookClick = onBookClick,
                modifier = Modifier
                    .animateEnterExit(
                        enter = slideInVertically(tween(400, easing = ease)) { it / 16 },
                        exit = slideOutVertically(tween(260, easing = ease)) { it / 20 }
                    )
                    .padding(sides)
                    .imePadding()
            )
        }
    }
}

private class LastShown(var view: SearchView)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SearchContent(
    view: SearchView,
    topClearance: Dp,
    bottomPadding: Dp,
    onSuggestionClick: (String) -> Unit,
    onBookClick: (Book) -> Unit,
    modifier: Modifier = Modifier
) {
    // As in Ryori: whatever's showing fades out before the next fades in, so typing doesn't snap
    // the results away, and old books never linger under the spinner
    AnimatedContent(
        targetState = view,
        // New results replace the grid in place, not by a fade
        contentKey = { it::class },
        transitionSpec = {
            fadeIn(
                tween(
                    durationMillis = AppAnimations.Durations.Smooth,
                    delayMillis = AppAnimations.Durations.Rapid,
                    easing = AppAnimations.Easings.Decelerate
                )
            ) togetherWith fadeOut(
                tween(durationMillis = AppAnimations.Durations.Rapid, easing = AppAnimations.Easings.Accelerate)
            )
        },
        label = "discoverSearch",
        modifier = modifier.fillMaxSize()
    ) { shown ->
        when (shown) {
            SearchView.Suggestions -> SearchSuggestions(
                contentPadding = PaddingValues(top = topClearance, bottom = 16.dp),
                onSuggestionClick = onSuggestionClick
            )

            // In the icon's spot, with blank text keeping the layout the same height, so the
            // spinner sits exactly where the no-results icon does
            SearchView.Loading -> SearchStateLayout(
                title = "",
                message = "",
                icon = { CircularWavyProgressIndicator() },
                modifier = Modifier.padding(top = topClearance)
            )

            SearchView.NoResults -> NoSearchResults(Modifier.padding(top = topClearance))

            is SearchView.Results -> BooksGrid(
                books = shown.books,
                onBookClick = onBookClick,
                topPadding = topClearance + 16.dp,
                bottomPadding = bottomPadding
            )
        }
    }
}
