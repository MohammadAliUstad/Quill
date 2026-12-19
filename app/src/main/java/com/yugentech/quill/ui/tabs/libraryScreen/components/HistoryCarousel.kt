package com.yugentech.quill.ui.tabs.libraryScreen.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.yugentech.quill.ui.common.components.MaintenanceAwareCover
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yugentech.quill.database.view.LibraryBookView
import com.yugentech.quill.ui.common.util.toCoverThumbnailUrl
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import com.yugentech.quill.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource

/** A recent book's height, unless it's asked to match something beside it. */
val HistoryCardHeight = 130.dp

/** How wide its cover is for its height. */
private const val COVER_RATIO = 90f / 130f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryCarousel(
    books: List<LibraryBookView>,
    onBookClick: (LibraryBookView) -> Unit,
    itemHeight: Dp = HistoryCardHeight,
    onCurrentBookChange: (LibraryBookView) -> Unit = {}
) {
    val carouselState = rememberCarouselState { books.size }

    LaunchedEffect(carouselState) {
        snapshotFlow { carouselState.currentItem }
            .collect { centerIndex ->
                if (books.isNotEmpty() && centerIndex >= 0 && centerIndex < books.size) {
                    onCurrentBookChange(books[centerIndex])
                }
            }
    }

    // The 16dp side margin is a plain modifier padding, not the carousel's contentPadding:
    // leading contentPadding makes Material3 add an extra keyline step that shifts every item
    // by the padding over just the last 16dp of scroll, so swiping back to the first book
    // ended in a visible squeeze-and-snap.
    HorizontalMultiBrowseCarousel(
        state = carouselState,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        preferredItemWidth = 280.dp,
        itemSpacing = 12.dp
    ) { index ->
        val book = books[index]
        HistoryCard(
            book = book,
            onClick = { onBookClick(book) },
            height = itemHeight,
            // An explicit width, or the carousel squeezes the card
            modifier = Modifier
                .width(280.dp)
                .height(itemHeight)
                .maskClip(RoundedCornerShape(16.dp))
        )
    }
}

@Composable
fun HistoryCard(
    book: LibraryBookView,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = HistoryCardHeight
) {
    val haptic = LocalHapticFeedback.current
    val currentPage = remember(book.progressPercent, book.totalPages) {
        if (book.totalPages > 0) {
            ((book.progressPercent * (book.totalPages - 1)).roundToInt()).coerceIn(
                0,
                book.totalPages - 1
            ) + 1
        } else 0
    }

    val progressText = if (book.totalPages > 0) {
        stringResource(R.string.page_of, currentPage, book.totalPages)
    } else {
        stringResource(R.string.percent_complete, (book.progressPercent * 100).toInt())
    }

    val formattedDayInfo = run {
        if (book.lastReadTime == 0L) return@run stringResource(R.string.not_read_yet)
        val zoneId = ZoneId.systemDefault()
        val lastReadDateTime =
            Instant.ofEpochMilli(book.lastReadTime).atZone(zoneId).toLocalDateTime()
        val now = LocalDateTime.now(zoneId)
        val daysBetween = ChronoUnit.DAYS.between(lastReadDateTime.toLocalDate(), now.toLocalDate())

        when {
            daysBetween <= 0L -> stringResource(R.string.today)
            daysBetween == 1L -> stringResource(R.string.yesterday)
            else -> pluralStringResource(R.plurals.days_ago, daysBetween.toInt(), daysBetween.toInt())
        }
    }

    Card(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
            onClick()
        },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Image
            MaintenanceAwareCover(
                url = book.coverUrl?.toCoverThumbnailUrl(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                iconSize = 28.dp,
                modifier = Modifier
                    .width(height * COVER_RATIO)
                    .fillMaxHeight()
            )

            // Content Section
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // TOP: Title
                Column {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        // A taller card has room for a long title
                        maxLines = if (height > HistoryCardHeight) 3 else 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = book.lastChapterTitle ?: stringResource(R.string.continuing),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // BOTTOM: Stats
                Column {
                    // Time Info
                    Text(
                        text = formattedDayInfo,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )

                    // Page Progress
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}