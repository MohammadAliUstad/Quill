package com.yugentech.quill.ui.config.appearance.parent

import androidx.compose.foundation.layout.Row
import com.yugentech.theme.layout.isTwoPane
import com.yugentech.theme.layout.TwoPaneMaxWidth
import com.yugentech.theme.layout.ReadableContentWidth
import com.yugentech.theme.layout.readableSidePadding
import com.yugentech.theme.layout.AdaptiveLargeTopAppBar
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.yugentech.theme.tokens.spacing
import com.yugentech.quill.theme.viewmodel.ThemeViewModel
import com.yugentech.quill.ui.config.appearance.components.AmoledThemeSelector
import com.yugentech.quill.ui.config.appearance.components.FontSelector
import com.yugentech.quill.ui.config.appearance.components.ThemeColorSelector
import com.yugentech.quill.ui.config.appearance.components.ThemeModeSelector
import com.yugentech.quill.R
import androidx.compose.ui.res.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(
    onNavigateBack: () -> Unit,
    themeViewModel: ThemeViewModel
) {
    val haptic = LocalHapticFeedback.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            AdaptiveLargeTopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.appearance_title))
                        Text(
                            stringResource(R.string.appearance_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                        onNavigateBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { scaffoldPadding ->
        val navBarPadding = WindowInsets.navigationBars.asPaddingValues()

        val isTwoPane = isTwoPane()
        val sidePadding = readableSidePadding(
            minPadding = MaterialTheme.spacing.m,
            maxContentWidth = if (isTwoPane) TwoPaneMaxWidth else ReadableContentWidth
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = scaffoldPadding.calculateTopPadding()),
            contentPadding = PaddingValues(
                bottom = navBarPadding.calculateBottomPadding() + 8.dp,
                start = sidePadding,
                end = sidePadding
            ),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isTwoPane) {
                // Light or dark and the font on the left, the colours on the right
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.l)) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs)
                        ) {
                            ThemeModeSelector(themeViewModel = themeViewModel)
                            AmoledThemeSelector(
                                viewModel = themeViewModel,
                                modifier = Modifier.padding(top = MaterialTheme.spacing.s)
                            )
                            FontSelector(viewModel = themeViewModel)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            ThemeColorSelector(viewModel = themeViewModel)
                        }
                    }
                }
            } else {
                item { ThemeModeSelector(themeViewModel = themeViewModel) }
                item {
                    AmoledThemeSelector(
                        viewModel = themeViewModel,
                        modifier = Modifier.padding(top = MaterialTheme.spacing.s)
                    )
                }
                item { FontSelector(viewModel = themeViewModel) }
                item { ThemeColorSelector(viewModel = themeViewModel) }
            }
        }
    }
}
