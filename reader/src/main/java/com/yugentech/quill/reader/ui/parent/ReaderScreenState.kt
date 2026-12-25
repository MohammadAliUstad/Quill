package com.yugentech.quill.reader.ui.parent

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.yugentech.quill.reader.ui.components.overlay.ReaderOverlayState
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import kotlin.math.abs
import com.yugentech.quill.reader.localization.ReaderStrings
import com.yugentech.quill.reader.R

@Stable
class ReaderScreenState(
    private val publication: Publication,
    private val allPositions: List<Locator>,
    private val totalPages: Int,
    initialLocator: Locator?
) {
    var isMenuVisible by mutableStateOf(false)
    var showSettingsSheet by mutableStateOf(false)
    var showTocSheet by mutableStateOf(false)
    var showSoundSheet by mutableStateOf(false)
    var isBrightnessInteracting by mutableStateOf(false)
    var showAiraPeek by mutableStateOf(false)
    var selectedText by mutableStateOf<String?>(null)
    var selectedTextLocator by mutableStateOf<Locator?>(null)
    var targetJumpHref by mutableStateOf<String?>(null)
    var pendingSeekProgress by mutableStateOf<Double?>(null)
    var currentLocator by mutableStateOf(initialLocator)
    var isScrubbing by mutableStateOf(false)
    private val chapterProgressMap = mutableMapOf<String, Locator>()
    private var previousHref by mutableStateOf<String?>(null)
    var isHandlingAutoJump by mutableStateOf(false)
    var isExplicitJump by mutableStateOf(false)

    /**
     * Whether coming back to a chapter goes to the place it was left at. Not with realistic pages:
     * the page before a chapter's first is the last of the one before, as in a printed book.
     */
    var returnsToChapterPlace = true
    var targetLocator by mutableStateOf<Locator?>(null)

    private val currentChapterIndex: Int
        get() {
            val currentHref = currentLocator?.href?.toString()?.substringBefore("#") ?: return 0
            return publication.readingOrder
                .indexOfFirst { it.href.toString().substringBefore("#") == currentHref }
                .coerceAtLeast(0)
        }

    private val chapterStarts: List<Float> =
        allPositions
            .mapIndexed { index, position -> position.href.toString() to index }
            .distinctBy { it.first }
            .map { (_, index) -> index / (allPositions.size - 1).coerceAtLeast(1).toFloat() }

    private val displayTitle: String
        get() = currentLocator?.title ?: publication.metadata.title ?: ReaderStrings.get(R.string.reader_chapter)

    private val chapterPagesLeft: Int
        get() {
            val href = currentLocator?.href ?: return 0
            val chapterPositions = allPositions.filter { it.href == href }
            val currentProgression = currentLocator?.locations?.progression ?: 0.0
            val currentIndex = chapterPositions
                .indexOfLast { (it.locations.progression ?: 0.0) <= currentProgression }
                .coerceAtLeast(0)
            return (chapterPositions.size - 1 - currentIndex).coerceAtLeast(0)
        }

    val overlayState: ReaderOverlayState
        get() = ReaderOverlayState(
            bookTitle = publication.metadata.title ?: ReaderStrings.get(R.string.reader_book),
            chapterTitle = displayTitle,
            chapterPagesLeft = chapterPagesLeft,
            progress = (currentLocator?.locations?.totalProgression ?: 0.0).toFloat(),
            totalPages = totalPages,
            currentChapterIndex = currentChapterIndex,
            chapterStarts = chapterStarts,
            selectedText = selectedText,
            selectedTextLocator = selectedTextLocator
        )

    fun toggleMenu() {
        if (showAiraPeek) {
            showAiraPeek = false
            selectedText = null
            selectedTextLocator = null
        } else {
            isMenuVisible = !isMenuVisible
        }
    }

    fun showAira(text: String?, locator: Locator? = null) {
        selectedText = text
        selectedTextLocator = locator
        showAiraPeek = true
        isMenuVisible = false
    }

    fun dismissAira() {
        showAiraPeek = false
        selectedText = null
        selectedTextLocator = null
    }

    fun handleLocatorChange(newLocator: Locator) {
        currentLocator = newLocator
        val currentHref = newLocator.href.toString()

        if (isHandlingAutoJump) {
            isHandlingAutoJump = false
            previousHref = currentHref
            chapterProgressMap[currentHref] = newLocator
            return
        }

        if (isExplicitJump) {
            isExplicitJump = false
            previousHref = currentHref
            chapterProgressMap[currentHref] = newLocator
            return
        }

        if (returnsToChapterPlace && previousHref != null && previousHref != currentHref) {
            val savedLocator = chapterProgressMap[currentHref]
            if (savedLocator != null) {
                val currentProg = newLocator.locations.progression ?: 0.0
                val savedProg = savedLocator.locations.progression ?: 0.0

                if (abs(currentProg - savedProg) > 0.01) {
                    isHandlingAutoJump = true
                    targetLocator = savedLocator
                    return
                }
            }
        }

        previousHref = currentHref
        chapterProgressMap[currentHref] = newLocator
    }
}

@Composable
fun rememberReaderScreenState(
    publication: Publication,
    allPositions: List<Locator>,
    totalPages: Int,
    initialLocator: Locator?
): ReaderScreenState {
    return remember(publication, allPositions, totalPages) {
        ReaderScreenState(publication, allPositions, totalPages, initialLocator)
    }
}