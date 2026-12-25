package com.yugentech.quill.reader.ui.parent

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import com.yugentech.theme.layout.isLandscape
import com.yugentech.theme.layout.isCompactHeight
import android.view.ViewTreeObserver
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.yugentech.quill.reader.sound.model.BackgroundSound
import com.yugentech.quill.reader.ui.components.highlightSheet.HighlightSheet
import com.yugentech.quill.reader.viewmodel.quick.QuickViewModel
import com.yugentech.quill.reader.settings.model.ReaderSettings
import com.yugentech.quill.reader.ui.components.engine.ReaderDefaults
import com.yugentech.quill.reader.ui.components.engine.ReadiumEngine
import com.yugentech.quill.reader.ui.components.engine.pageturn.PageCurlView
import com.yugentech.quill.reader.ui.components.engine.pageturn.PageTurnController
import com.yugentech.quill.reader.ui.components.overlay.ReaderAction
import com.yugentech.quill.reader.ui.components.overlay.ReaderMenuOverlay
import com.yugentech.quill.reader.ui.components.paper.MatchPaperScreen
import com.yugentech.quill.reader.ui.components.paper.PaperShader
import com.yugentech.quill.reader.ui.components.paper.dimmedLikePaper
import com.yugentech.quill.reader.ui.components.paper.onPaper
import com.yugentech.quill.reader.ui.components.paper.rememberPaperSheet
import com.yugentech.quill.reader.ui.components.settingsSheet.PageSheet
import com.yugentech.quill.reader.ui.components.settingsSheet.TextSheet
import com.yugentech.quill.reader.ui.components.soundSheet.SoundSelectionSheet
import com.yugentech.quill.reader.ui.components.tocSheet.TocSheet
import com.yugentech.quill.reader.viewmodel.reader.ReaderUiState
import com.yugentech.quill.reader.viewmodel.reader.ReaderViewModel
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.koin.androidx.compose.koinViewModel
import org.readium.r2.navigator.Decoration
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.navigator.preferences.Color as ReadiumColor
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.epub.EpubLayout
import org.readium.r2.shared.publication.presentation.presentation
import com.yugentech.quill.reader.R
import androidx.compose.ui.res.stringResource

@OptIn(ExperimentalReadiumApi::class)
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    uiState: ReaderUiState,
    onBackClick: () -> Unit,
    preferences: ReaderSettings,
    statusBarHeight: Dp = 0.dp,
    onPreferencesChange: (EpubPreferences) -> Unit,
    onLocatorChange: (Locator) -> Unit,
    onMenuVisibilityChange: (Boolean) -> Unit = {}
) {
    when (uiState) {
        is ReaderUiState.Idle -> Unit
        is ReaderUiState.Error -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = stringResource(R.string.reader_error, uiState.message), color = Color.Red)
            }
        }

        is ReaderUiState.Success -> ReaderSuccess(
            viewModel = viewModel,
            state = uiState,
            onBackClick = onBackClick,
            preferences = preferences,
            statusBarHeight = statusBarHeight,
            onPreferencesChange = onPreferencesChange,
            onLocatorChange = onLocatorChange,
            onMenuVisibilityChange = onMenuVisibilityChange
        )
    }
}

@OptIn(ExperimentalReadiumApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ReaderSuccess(
    viewModel: ReaderViewModel,
    state: ReaderUiState.Success,
    onBackClick: () -> Unit,
    preferences: ReaderSettings,
    statusBarHeight: Dp,
    onPreferencesChange: (EpubPreferences) -> Unit,
    onLocatorChange: (Locator) -> Unit,
    onMenuVisibilityChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val quickViewModel: QuickViewModel = koinViewModel()
    val airaUiState by quickViewModel.uiState.collectAsState()
    val isPro = airaUiState.isPro
    val isReady = airaUiState.isReady

    val screenState = rememberReaderScreenState(
        publication = state.publication,
        allPositions = state.allPositions,
        totalPages = state.totalPages,
        initialLocator = state.initialLocator
    )

    val dbHighlights by viewModel.highlights.collectAsState()

    val activeDecorations = remember(dbHighlights) {
        dbHighlights.mapNotNull { entity ->
            try {
                Locator.fromJSON(JSONObject(entity.locatorJson))?.let { locator ->
                    Decoration(
                        id = entity.id,
                        locator = locator,
                        style = Decoration.Style.Highlight(tint = entity.colorInt)
                    )
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    var pendingHighlightLocator by remember { mutableStateOf<Locator?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = isCompactHeight())

    var highlightToDelete by remember { mutableStateOf<Decoration?>(null) }

    LaunchedEffect(state.bookId) {
        quickViewModel.observeIndexingStatus(state.bookId)
    }

    LaunchedEffect(screenState.isMenuVisible, screenState.showAiraPeek) {
        onMenuVisibilityChange(screenState.isMenuVisible || screenState.showAiraPeek)
    }

    LaunchedEffect(
        screenState.isMenuVisible,
        screenState.isBrightnessInteracting,
        screenState.isScrubbing,
        screenState.showAiraPeek
    ) {
        if (screenState.isMenuVisible && !screenState.isBrightnessInteracting && !screenState.isScrubbing && !screenState.showAiraPeek) {
            delay(4000L)
            screenState.isMenuVisible = false
        }
    }

    // Turning the phone lays the book out again at another width, which can leave it at a different
    // passage. Once it has settled, it goes back to the one that was being read.
    val isLandscape = isLandscape()
    var laidOutInLandscape by remember { mutableStateOf(isLandscape) }
    LaunchedEffect(isLandscape) {
        if (isLandscape == laidOutInLandscape) return@LaunchedEffect
        laidOutInLandscape = isLandscape
        val place = screenState.currentLocator ?: return@LaunchedEffect
        delay(600)
        screenState.isExplicitJump = true
        screenState.targetLocator = place
    }

    val isPagedMode = preferences.epub.scroll == false

    // Mode transition orchestration
    var engineScrollMode by remember { mutableStateOf(preferences.epub.scroll ?: true) }
    var isTransitioningMode by remember { mutableStateOf(true) }

    LaunchedEffect(preferences.epub.scroll) {
        val newScroll = preferences.epub.scroll ?: true
        if (newScroll != engineScrollMode) {
            isTransitioningMode = true
            delay(350) // Wait for fade out
            engineScrollMode = newScroll
            delay(1150) // More generous buffer for engine layout change and scroll snap
            isTransitioningMode = false
        } else {
            // Initial load case: wait for the engine to settle before revealing
            // Scroll mode (vertical) usually needs more time to calculate layout and snap
            val initialDelay = if (newScroll) 1400L else 800L
            delay(initialDelay)
            isTransitioningMode = false
        }
    }

    val readerAlpha by animateFloatAsState(
        targetValue = if (isTransitioningMode) 0f else 1f,
        animationSpec = tween(300),
        label = "ReaderAlpha"
    )

    // Books with fixed pages (comics, picture books) keep sliding: theirs can be zoomed into
    val turnsPages = !engineScrollMode &&
        state.publication.metadata.presentation.layout != EpubLayout.FIXED

    // On paper the book is printed in one ink, and the paper's own shader does the rest
    val paperSettings = preferences.paper
    val bookPreferences = if (paperSettings.enabled) {
        preferences.epub.copy(
            theme = Theme.LIGHT,
            backgroundColor = ReadiumColor(PaperShader.PAPER),
            textColor = ReadiumColor(PaperShader.INK)
        )
    } else {
        preferences.epub
    }
    var isMatchingPaper by remember { mutableStateOf(false) }
    // Sheets and dialogs have windows of their own, which the page's dimming doesn't reach
    val hasOtherWindow = screenState.showPageSheet || screenState.showTextSheet ||
        screenState.showTocSheet || screenState.showSoundSheet || pendingHighlightLocator != null || highlightToDelete != null
    val paper = rememberPaperSheet(
        settings = paperSettings,
        eInk = turnsPages && !preferences.realisticPages,
        steady = !hasOtherWindow
    )

    val targetBgColor = Color(
        bookPreferences.backgroundColor?.int
            ?: ReaderDefaults.getPreferences().backgroundColor!!.int
    )
    val animatedBgColor by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = if (isPagedMode) snap() else tween(300),
        label = "ReaderBg"
    )

    val realisticPages = turnsPages && (preferences.realisticPages || paperSettings.enabled)
    val turnScope = rememberCoroutineScope()
    val pageTurn = remember(state.publication) {
        PageTurnController(turnScope, state.publication.readingOrder)
    }
    SideEffect {
        pageTurn.enabled = realisticPages
        pageTurn.paperColor = targetBgColor.toArgb()
        pageTurn.paper = paper
        screenState.returnsToChapterPlace = !realisticPages
    }
    DisposableEffect(pageTurn) { onDispose { pageTurn.release() } }

    if (paper != null) {
        // The next page shows through this one. It's another one after a jump, or in another layout
        val isJumping = screenState.targetJumpHref != null || screenState.pendingSeekProgress != null ||
            screenState.targetLocator != null
        LaunchedEffect(
            paper, pageTurn, isJumping, turnsPages, isMatchingPaper, bookPreferences, LocalConfiguration.current
        ) {
            if (turnsPages && !isJumping && !isMatchingPaper) pageTurn.lookAhead(paper) else paper.clear()
        }

        val view = LocalView.current
        DisposableEffect(paper, view, engineScrollMode) {
            val onScroll = ViewTreeObserver.OnScrollChangedListener { paper.scrolled = pageTurn.scrolledBy() }
            if (engineScrollMode) {
                onScroll.onScrollChanged()
                view.viewTreeObserver.addOnScrollChangedListener(onScroll)
            } else {
                paper.scrolled = 0
            }
            onDispose { view.viewTreeObserver.removeOnScrollChangedListener(onScroll) }
        }
    }

    // acknowledgedBgColor is updated after a delay; while it differs from targetBgColor the
    // overlay is active. Because the comparison is done IN composition (not in a LaunchedEffect)
    // the overlay becomes visible in the SAME frame where the colour changes — eliminating
    // the 1-frame two-piece flash that a LaunchedEffect-driven approach would still produce.
    var acknowledgedBgColor by remember { mutableStateOf(targetBgColor) }
    val themeOverlayOn = acknowledgedBgColor != targetBgColor
    LaunchedEffect(targetBgColor) {
        delay(120)
        acknowledgedBgColor = targetBgColor
    }
    val overlayAlpha by animateFloatAsState(
        targetValue = if (themeOverlayOn) 1f else 0f,
        animationSpec = if (themeOverlayOn) snap() else tween(180),
        label = "ThemeOverlay"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(animatedBgColor)
    ) {
        // Use a fixed padding in Paged mode to avoid shifting when system bars are toggled. On its
        // side the camera isn't at the top any more, so a short window gives up less height to it.
        val pagedTopPadding = if (isCompactHeight()) minOf(statusBarHeight, 16.dp) else statusBarHeight
        val engineModifier = Modifier
            // On its side the camera cutout is beside the text instead of above it
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .then(if (engineScrollMode == false) Modifier.padding(top = pagedTopPadding) else Modifier)

        Box(modifier = Modifier.fillMaxSize().alpha(readerAlpha)) {
            Box(modifier = Modifier.fillMaxSize().onPaper(paper).background(animatedBgColor)) {
            ReadiumEngine(
                modifier = engineModifier,
                publication = state.publication,
                bookId = state.bookId,
                initialLocation = screenState.currentLocator ?: state.initialLocator,
                targetJumpHref = screenState.targetJumpHref,
                targetSeekProgress = screenState.pendingSeekProgress,
                targetLocator = screenState.targetLocator,
                allPositions = state.allPositions,
                preferences = bookPreferences.copy(scroll = engineScrollMode),
                commands = viewModel.commands,
                pageTurn = pageTurn,
                onPaper = paperSettings.enabled,
                isPro = isPro,
                isAiraReady = isReady,
                decorations = activeDecorations,
                onTap = { screenState.toggleMenu() },
                onAskAira = { text, locator ->
                    screenState.showAira(text, locator)
                    quickViewModel.clearResponse()
                },
                onSelectionAction = { locator ->
                    pendingHighlightLocator = locator
                },
                onDecorationTapped = { tappedDecoration ->
                    haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    highlightToDelete = tappedDecoration
                },
                onJumpComplete = { screenState.targetJumpHref = null },
                onSeekComplete = { screenState.pendingSeekProgress = null },
                onTargetLocatorComplete = { screenState.targetLocator = null },
                onLocatorChange = { newLocator ->
                    screenState.handleLocatorChange(newLocator)
                    onLocatorChange(newLocator)
                }
            )
            }

            // Over the whole screen, not just the text, so that a page turns margins and all
            if (realisticPages) {
                AndroidView(
                    factory = { PageCurlView(it).also { view -> pageTurn.curlView = view } },
                    onRelease = { view ->
                        if (pageTurn.curlView === view) pageTurn.curlView = null
                        view.release()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Night light overlay
        if (preferences.nightLight) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFE58F00).copy(alpha = 0.15f))
                    .zIndex(0.5f)
            )
        }

        ReaderMenuOverlay(
            modifier = Modifier.zIndex(1f),
            isPro = isPro,
            isVisible = screenState.isMenuVisible || screenState.showAiraPeek,
            showBottomControls = !screenState.showAiraPeek,
            showAiraPeek = screenState.showAiraPeek,
            readerOverlayState = screenState.overlayState,
            airaUiState = airaUiState,
            currentSound = viewModel.activeSound.collectAsState().value,
            lastSelectedSound = preferences.lastSelectedSound,
            soundEnabled = preferences.soundEnabled,
            onAction = { action ->
                when (action) {
                    is ReaderAction.OnBackClick -> onBackClick()
                    is ReaderAction.OnPageClick -> {
                        screenState.isMenuVisible = false
                        screenState.showPageSheet = true
                    }

                    is ReaderAction.OnTextClick -> {
                        screenState.isMenuVisible = false
                        screenState.showTextSheet = true
                    }

                    is ReaderAction.OnTocClick -> {
                        screenState.isMenuVisible = false
                        screenState.showTocSheet = true
                    }

                    is ReaderAction.OnSoundClick -> {
                        screenState.isMenuVisible = false
                        screenState.showSoundSheet = true
                    }

                    is ReaderAction.OnSeek -> {
                        screenState.isExplicitJump = true
                        screenState.pendingSeekProgress = action.progress.toDouble()
                    }

                    is ReaderAction.OnScrubStart -> screenState.isScrubbing = true
                    is ReaderAction.OnScrubEnd -> screenState.isScrubbing = false
                    is ReaderAction.OnBrightnessInteraction -> screenState.isBrightnessInteracting =
                        action.isInteracting

                    is ReaderAction.OnAskAiraClick -> screenState.showAira(null)
                    is ReaderAction.OnAiraDismiss -> {
                        screenState.dismissAira()
                        quickViewModel.clearResponse()
                    }

                    is ReaderAction.OnAiraSend -> quickViewModel.ask(state.bookId, action.question)
                    is ReaderAction.OnQuickAction -> quickViewModel.handleQuickPrompt(
                        state.bookId,
                        action.prompt
                    )

                    is ReaderAction.OnStopGeneration -> quickViewModel.stopGeneration()
                    is ReaderAction.OnClearSelection -> screenState.selectedText = null
                    is ReaderAction.OnSoundQuickToggle -> {
                        viewModel.quickToggleSound()
                    }
                }
            }
        )

        // Theme-change overlay: drawn on top of everything (zIndex 2) so it covers both
        // the status-bar strip (Compose) and the WebView area during the rendering gap.
        if (overlayAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(targetBgColor.copy(alpha = overlayAlpha))
                    .zIndex(2f)
            )
        }

        if (isMatchingPaper && paper != null) {
            MatchPaperScreen(
                modifier = Modifier.zIndex(3f),
                paper = paper,
                settings = paperSettings,
                onSettingsChange = { viewModel.updatePaper(it) },
                onDone = { isMatchingPaper = false }
            )
        }

        if (paper != null) Box(Modifier.fillMaxSize().zIndex(4f).dimmedLikePaper(paper))
    }

    if (pendingHighlightLocator != null) {
        HighlightSheet(
            sheetState = sheetState,
            onDismiss = { pendingHighlightLocator = null },
            onSave = { colorInt ->
                val locator = pendingHighlightLocator!!

                viewModel.addHighlight(
                    bookId = state.bookId,
                    locatorJson = locator.toJSON().toString(),
                    colorInt = colorInt
                )

                pendingHighlightLocator = null
            }
        )
    }

    if (highlightToDelete != null) {
        AlertDialog(
            onDismissRequest = { highlightToDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.reader_delete_highlight),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.reader_delete_highlight_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        viewModel.deleteHighlight(highlightToDelete!!.id)
                        highlightToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.reader_delete))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        highlightToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.reader_cancel))
                }
            }
        )
    }

    if (screenState.showTocSheet) {
        TocSheet(
            publication = state.publication,
            allPositions = state.allPositions,
            currentHref = screenState.currentLocator?.href?.toString(),
            onDismiss = { screenState.showTocSheet = false },
            onTocItemClick = { href ->
                screenState.isExplicitJump = true
                screenState.targetJumpHref = href
                screenState.showTocSheet = false
            }
        )
    }

    if (screenState.showSoundSheet) {
        val activeSound by viewModel.activeSound.collectAsState()
        val selectedSound = if (activeSound != BackgroundSound.NONE) activeSound else preferences.lastSelectedSound

        SoundSelectionSheet(
            selectedSound = selectedSound,
            isSoundOn = preferences.soundEnabled,
            autoPlayEnabled = preferences.autoPlaySound,
            onSoundEnabledChange = { viewModel.setSoundEnabled(it) },
            onSoundToggle = { viewModel.previewSound(it) },
            onAutoPlayChange = { viewModel.updateAutoPlaySound(it) },
            onDismiss = {
                viewModel.stopPreview()
                screenState.showSoundSheet = false
            }
        )
    }

    if (screenState.showPageSheet) {
        PageSheet(
            preferences = preferences,
            onPreferencesChange = {
                onPreferencesChange(it.copy(publisherStyles = false))
            },
            onRealisticPagesChange = { viewModel.updateRealisticPages(it) },
            onPaperChange = { viewModel.updatePaper(it) },
            onMatchPaper = {
                screenState.showPageSheet = false
                // Comparing it with a real sheet is only any use in the light it will be read in
                if (!paperSettings.followsLight) viewModel.updatePaper(paperSettings.copy(followsLight = true))
                isMatchingPaper = true
            },
            onVolumeNavigationChange = { viewModel.updateVolumeNavigation(it) },
            onNightLightChange = { viewModel.updateNightLight(it) },
            onDismiss = { screenState.showPageSheet = false }
        )
    }

    if (screenState.showTextSheet) {
        TextSheet(
            epub = preferences.epub,
            onPreferencesChange = { onPreferencesChange(it.copy(publisherStyles = false)) },
            onDismiss = { screenState.showTextSheet = false }
        )
    }
}
