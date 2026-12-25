package com.yugentech.quill.ui.info.storage.parent

import com.yugentech.theme.glass.GlassScaffold
import com.yugentech.theme.glass.GlassIconButton
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import com.yugentech.theme.layout.readableSidePadding
import com.yugentech.theme.layout.isTwoPane
import com.yugentech.theme.layout.TwoPaneMaxWidth
import com.yugentech.theme.layout.AdaptiveLargeTopAppBar
import com.yugentech.quill.ui.common.components.EmptyState
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yugentech.quill.R
import com.yugentech.quill.database.model.BookSource
import com.yugentech.quill.database.entity.BookEntity
import com.yugentech.quill.storage.viewmodel.StorageViewModel
import com.yugentech.quill.ui.info.storage.components.BookStorageList
import com.yugentech.quill.ui.info.storage.components.DeleteBookDialog
import com.yugentech.quill.ui.info.storage.components.StorageHeader
import androidx.compose.ui.res.stringResource

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StorageScreen(
    onBackClick: () -> Unit,
    storageViewModel: StorageViewModel
) {
    val haptic = LocalHapticFeedback.current
    val uiState by storageViewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var bookToDelete by remember { mutableStateOf<BookEntity?>(null) }

    GlassScaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            AdaptiveLargeTopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.more_manage_storage), fontWeight = FontWeight.Bold)
                        Text(
                            text = stringResource(R.string.storage_subtitle),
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->

        when {
            uiState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularWavyProgressIndicator()
                }
            }

            uiState.downloadedBooks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        image = R.drawable.empty_storage,
                        imageDescription = stringResource(R.string.no_downloads_cd),
                        title = stringResource(R.string.storage_empty_title),
                        body = stringResource(R.string.storage_empty_body)
                    )
                }
            }

            else -> {
                val header: @Composable (Modifier) -> Unit = { headerModifier ->
                    StorageHeader(
                        appUsedBytes = uiState.appStorageUsedBytes,
                        freeBytes = uiState.deviceFreeSpaceBytes,
                        totalBytes = uiState.deviceTotalSpaceBytes,
                        modifier = headerModifier.padding(horizontal = 24.dp, vertical = 16.dp)
                    )
                }
                val list: @Composable (Modifier) -> Unit = { listModifier ->
                    BookStorageList(
                        books = uiState.downloadedBooks,
                        breakdowns = uiState.bookStorageBreakdowns,
                        onDeleteClick = { book -> bookToDelete = book },
                        modifier = listModifier
                    )
                }
                val contentModifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding() + 8.dp
                    )

                if (isTwoPane()) {
                    // How much is used on the left, what's using it on the right
                    Row(
                        modifier = contentModifier.padding(
                            horizontal = readableSidePadding(minPadding = 0.dp, maxContentWidth = TwoPaneMaxWidth)
                        )
                    ) {
                        header(Modifier.weight(1f).verticalScroll(rememberScrollState()))
                        list(Modifier.weight(1f).padding(top = 16.dp))
                    }
                } else {
                    Column(modifier = contentModifier) {
                        header(Modifier)
                        Spacer(modifier = Modifier.height(8.dp))
                        list(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    bookToDelete?.let { book ->
        DeleteBookDialog(
            bookTitle = book.title,
            isImported = book.source == BookSource.USER_IMPORTED,
            onConfirm = {
                storageViewModel.deleteBook(book.id)
                bookToDelete = null
            },
            onDismiss = {
                bookToDelete = null
            }
        )
    }
}