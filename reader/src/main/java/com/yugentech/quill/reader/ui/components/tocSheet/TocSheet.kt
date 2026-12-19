package com.yugentech.quill.reader.ui.components.tocSheet

import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.core.animateDpAsState
import com.yugentech.theme.SheetTheme
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.Url
import com.yugentech.quill.reader.R
import androidx.compose.ui.res.stringResource

private data class TocDisplayItem(
    val link: Link, val depth: Int, val pageNumber: Int? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TocSheet(
    publication: Publication,
    allPositions: List<Locator>,
    currentHref: String?,
    onTocItemClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val toc = publication.tableOfContents
    val flattenedToc = remember(toc, allPositions) { flattenToc(toc, firstPages(allPositions)) }

    val activeIndex = remember(flattenedToc, currentHref) {
        flattenedToc.indexOfFirst { item ->
            item.link.href.toString().substringBefore("#") == currentHref?.substringBefore("#")
        }
    }

    val sheetState = rememberModalBottomSheetState()
    val initialScrollIndex = if (activeIndex >= 0) activeIndex + 1 else 0
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)

    val cornerRadius by animateDpAsState(
        targetValue = if (sheetState.targetValue == SheetValue.Expanded) 0.dp else 28.dp,
        label = "sheetCornerRadius"
    )

    CompositionLocalProvider(
        LocalOverscrollFactory provides null
    ) {
        SheetTheme {
            ModalBottomSheet(
                onDismissRequest = onDismiss,
                sheetState = sheetState,
                shape = RoundedCornerShape(
                    topStart = cornerRadius, topEnd = cornerRadius
                ),
                modifier = Modifier.fillMaxHeight(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {})
                            .padding(vertical = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 32.dp, height = 6.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                        )
                    }
                }) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.reader_toc_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
                        )
                    }

                    itemsIndexed(flattenedToc) { index, item ->
                        val isActive = index == activeIndex
                        SimpleTocItem(
                            item = item, isActive = isActive, onClick = onTocItemClick
                        )
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }
}

/** The page each file of the book starts on. */
private fun firstPages(allPositions: List<Locator>): Map<Url, Int?> {
    val pages = HashMap<Url, Int?>()
    for (position in allPositions) {
        if (position.href !in pages) pages[position.href] = position.locations.position
    }
    return pages
}

// Looks pages up in a map: asking Readium to find every link in the book, and then going through all
// the positions for each, froze the app on books with long contents
private fun flattenToc(
    links: List<Link>, firstPages: Map<Url, Int?>, depth: Int = 0
): List<TocDisplayItem> {
    val result = mutableListOf<TocDisplayItem>()
    for (link in links) {
        val pageNumber = firstPages[link.url().removeFragment()]

        // Kept as a number: reader_page_number formats it with %d
        result.add(TocDisplayItem(link, depth, pageNumber))
        if (link.children.isNotEmpty()) {
            result.addAll(flattenToc(link.children, firstPages, depth + 1))
        }
    }
    return result
}

@Composable
private fun SimpleTocItem(
    item: TocDisplayItem, isActive: Boolean, onClick: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val containerColor =
        if (isActive) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val contentColor =
        if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val textWeight = if (isActive) FontWeight.Bold else FontWeight.Medium

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(CircleShape)
            .background(containerColor)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                onClick(item.link.href.toString())
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (item.depth > 0) {
            Spacer(modifier = Modifier.width((item.depth * 16).dp))
        }

        Text(
            text = item.link.title ?: stringResource(R.string.reader_untitled),
            style = MaterialTheme.typography.bodyLarge,
            color = contentColor,
            fontWeight = textWeight,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (item.pageNumber != null) {
            Text(
                text = stringResource(R.string.reader_page_number, item.pageNumber),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = contentColor.copy(alpha = 0.6f),
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        if (isActive) {
            Box(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(8.dp)
                    .background(MaterialTheme.colorScheme.tertiary, CircleShape)
            )
        }
    }
}