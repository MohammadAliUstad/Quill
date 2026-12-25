package com.yugentech.quill.reader.viewmodel.reader

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yugentech.quill.database.entity.HighlightEntity
import com.yugentech.quill.reader.settings.model.PaperSettings
import com.yugentech.quill.reader.settings.model.ReaderSettings
import com.yugentech.quill.reader.settings.repository.ReaderSettingsRepository
import com.yugentech.quill.reader.repository.book.ReaderBookRepository
import com.yugentech.quill.reader.sound.repository.BackgroundSoundRepository
import com.yugentech.quill.reader.repository.session.ReadingSessionRepository
import com.yugentech.quill.reader.ui.components.engine.ReaderDefaults
import com.yugentech.quill.reader.sound.model.BackgroundSound
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.positions
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser
import java.io.File
import java.util.UUID
import com.yugentech.quill.reader.localization.ReaderStrings
import com.yugentech.quill.reader.R

sealed class ReaderCommand {
    object NextPage : ReaderCommand()
    object PreviousPage : ReaderCommand()
}

class ReaderViewModel(
    application: Application,
    private val readerRepository: ReaderBookRepository,
    private val sessionRepository: ReadingSessionRepository,
    private val preferencesRepository: ReaderSettingsRepository,
    private val backgroundSoundRepository: BackgroundSoundRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<ReaderUiState>(ReaderUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _highlights = MutableStateFlow<List<HighlightEntity>>(emptyList())
    val highlights = _highlights.asStateFlow()

    private val _activeSound = MutableStateFlow<BackgroundSound>(BackgroundSound.NONE)
    val activeSound = _activeSound.asStateFlow()

    val readerPreferences = preferencesRepository.readerSettings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReaderSettings(ReaderDefaults.getPreferences())
    )

    private val _commands = Channel<ReaderCommand>(Channel.BUFFERED)
    val commands = _commands.receiveAsFlow()

    private var publication: Publication? = null
    private var saveJob: Job? = null
    private var highlightsJob: Job? = null
    private var tocMap: Map<String, String> = emptyMap()

    private var sessionStartTime: Long = 0L

    fun loadBook(bookId: String, initialHref: String?, locatorJson: String? = null) {
        viewModelScope.launch {
            _uiState.value = ReaderUiState.Idle

            withContext(Dispatchers.IO) {
                try {
                    val bookEntity = readerRepository.getBook(bookId).firstOrNull()
                    val path = bookEntity?.localFilePath
                    val totalPages = bookEntity?.totalPages ?: 0

                    if (path == null) {
                        _uiState.value = ReaderUiState.Error(ReaderStrings.get(R.string.reader_book_path_missing))
                        return@withContext
                    }

                    val file = File(path)
                    val context = getApplication<Application>()
                    val httpClient = DefaultHttpClient()
                    val assetRetriever = AssetRetriever(context.contentResolver, httpClient)
                    val parser = DefaultPublicationParser(context, httpClient, assetRetriever, null)
                    val publicationOpener =
                        PublicationOpener(
                            parser,
                            emptyList(),
                            onCreatePublication = { guardAgainstClosedBook() }
                        )

                    val asset = assetRetriever.retrieve(file)
                        .getOrElse { error -> throw Exception("Failed to retrieve asset: $error") }

                    val pub = publicationOpener.open(asset, allowUserInteraction = false)
                        .getOrElse { error -> throw Exception("Failed to open publication: $error") }

                    // The book is opened again when Android rebuilds the screen
                    publication?.close()
                    publication = pub

                    // Readium's navigator crashes on a book with nothing to read in it
                    if (pub.readingOrder.isEmpty()) {
                        _uiState.value = ReaderUiState.Error(ReaderStrings.get(R.string.reader_open_failed))
                        return@withContext
                    }

                    val positions = pub.positions()
                    tocMap = flattenToc(pub.tableOfContents)

                    val targetLocator = locatorJson?.let { jsonStr ->
                        try {
                            Locator.fromJSON(JSONObject(jsonStr))
                        } catch (_: Exception) {
                            null
                        }
                    }

                    val explicitLocator = initialHref?.let { href ->
                        Url.Companion(href)?.let { url ->
                            pub.linkWithHref(url)?.let { link ->
                                pub.locatorFromLink(link)
                            }
                        }
                    }

                    val savedLocator = bookEntity.lastLocatorJson?.let { jsonStr ->
                        try {
                            Locator.fromJSON(JSONObject(jsonStr))
                        } catch (_: Exception) {
                            null
                        }
                    }

                    val finalLocator = targetLocator ?: explicitLocator ?: savedLocator

                    sessionStartTime = System.currentTimeMillis()

                    _uiState.value = ReaderUiState.Success(
                        bookId = bookId,
                        publication = pub,
                        // Unknown (0) when the book couldn't be parsed as it was added
                        totalPages = totalPages.takeIf { it > 0 } ?: positions.size.coerceAtLeast(1),
                        allPositions = positions,
                        initialLocator = finalLocator
                    )

                    observeHighlights(bookId)

                    // Auto-play sound if enabled
                    viewModelScope.launch {
                        val prefs = preferencesRepository.readerSettings.first()
                        if (prefs.soundEnabled && prefs.autoPlaySound && prefs.lastSelectedSound != BackgroundSound.NONE) {
                            playBackgroundSound(prefs.lastSelectedSound)
                        }
                    }

                } catch (e: Exception) {
                    _uiState.value = ReaderUiState.Error(e.message ?: ReaderStrings.get(R.string.reader_open_failed))
                }
            }
        }
    }

    private fun observeHighlights(bookId: String) {
        highlightsJob?.cancel()
        highlightsJob = viewModelScope.launch {
            readerRepository.getHighlights(bookId).collect { highlightList ->
                _highlights.value = highlightList
            }
        }
    }

    fun addHighlight(
        bookId: String,
        locatorJson: String,
        colorInt: Int
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val newEntity = HighlightEntity(
                id = UUID.randomUUID().toString(),
                bookId = bookId,
                locatorJson = locatorJson,
                colorInt = colorInt,
                createdAt = System.currentTimeMillis()
            )
            readerRepository.saveHighlight(newEntity)
        }
    }

    fun deleteHighlight(highlightId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            readerRepository.deleteHighlight(highlightId)
        }
    }

    fun saveProgress(bookId: String, locator: Locator) {
        saveJob?.cancel()

        saveJob = viewModelScope.launch {
            delay(2000)

            val pub = publication ?: return@launch

            val currentHref = locator.href.toString().substringBefore("#")
            val chapterIndex = pub.readingOrder
                .indexOfFirst { it.href.toString().substringBefore("#") == currentHref }
                .coerceAtLeast(0)

            val totalProgress = locator.locations.totalProgression?.toFloat() ?: 0f

            val chapterTitle = tocMap[locator.href.toString()]
                ?: pub.readingOrder.getOrNull(chapterIndex)?.title

            val locatorJson = locator.toJSON().toString()

            readerRepository.saveProgress(
                bookId = bookId,
                progress = totalProgress,
                chapterTitle = chapterTitle,
                chapterIndex = chapterIndex,
                locatorJson = locatorJson
            )
        }
    }

    fun updateEpubPreferences(newPreferences: EpubPreferences) {
        viewModelScope.launch {
            preferencesRepository.saveEpubPreferences(newPreferences)
        }
    }

    fun updateRealisticPages(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.saveRealisticPages(enabled)
        }
    }

    fun updatePaper(paper: PaperSettings) {
        viewModelScope.launch {
            preferencesRepository.savePaper(paper)
        }
    }

    fun updateVolumeNavigation(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.saveVolumeNavigation(enabled)
        }
    }

    fun updateNightLight(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.saveNightLight(enabled)
        }
    }

    fun updateAutoPlaySound(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.saveAutoPlaySound(enabled)
        }
    }

    fun onVolumeUp() {
        viewModelScope.launch {
            _commands.send(ReaderCommand.PreviousPage)
        }
    }

    fun onVolumeDown() {
        viewModelScope.launch {
            _commands.send(ReaderCommand.NextPage)
        }
    }

    fun toggleBackgroundSound(sound: BackgroundSound) {
        if (_activeSound.value == sound) {
            stopBackgroundSound()
        } else {
            playBackgroundSound(sound)
        }
    }

    fun previewSound(sound: BackgroundSound) {
        viewModelScope.launch {
            preferencesRepository.saveLastSelectedSound(sound)
        }

        if (sound == BackgroundSound.NONE) {
            stopBackgroundSound()
            return
        }

        if (_activeSound.value != BackgroundSound.NONE) {
            playBackgroundSound(sound)
            return
        }

        backgroundSoundRepository.playPreview(sound, 1.0f)
    }

    /** Fades the background sound out as the reader closes, starting with its exit animation. */
    fun stopSoundOnExit() {
        backgroundSoundRepository.stop()
    }

    fun stopPreview() {
        if (_activeSound.value == BackgroundSound.NONE) {
            backgroundSoundRepository.stop()
        }
    }

    private fun playBackgroundSound(sound: BackgroundSound) {
        backgroundSoundRepository.play(sound, 1.0f)
        _activeSound.value = sound
        if (sound != BackgroundSound.NONE) {
            viewModelScope.launch {
                preferencesRepository.saveLastSelectedSound(sound)
            }
        }
    }

    private fun stopBackgroundSound() {
        backgroundSoundRepository.stop()
        _activeSound.value = BackgroundSound.NONE
    }

    // Master switch for the ambient sound feature -- it never starts real playback (that's the
    // overlay sound button's job). Turning it on previews the selected sound, same as tapping its
    // card; turning it off stops anything playing or previewing.
    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.saveSoundEnabled(enabled)
        }
        if (enabled) {
            // Older builds could persist NONE via the removed "None" card; fall back to the default.
            val lastSound = readerPreferences.value.lastSelectedSound
                .takeIf { it != BackgroundSound.NONE } ?: BackgroundSound.RAIN
            previewSound(lastSound)
        } else {
            stopBackgroundSound()
        }
    }

    fun quickToggleSound() {
        if (!readerPreferences.value.soundEnabled) return
        // Older builds could persist NONE via the removed "None" card; fall back to the default.
        val lastSound = readerPreferences.value.lastSelectedSound
            .takeIf { it != BackgroundSound.NONE } ?: BackgroundSound.RAIN
        if (_activeSound.value == BackgroundSound.NONE) {
            toggleBackgroundSound(lastSound)
        } else {
            toggleBackgroundSound(_activeSound.value)
        }
    }

    private fun flattenToc(links: List<Link>): Map<String, String> {
        val map = mutableMapOf<String, String>()
        fun recurse(list: List<Link>) {
            for (link in list) {
                link.title?.let { title ->
                    map[link.href.toString()] = title
                }
                recurse(link.children)
            }
        }
        recurse(links)
        return map
    }

    override fun onCleared() {
        saveReadingSession()
        backgroundSoundRepository.stop()
        super.onCleared()
        publication?.close()
    }

    private fun saveReadingSession() {
        val currentState = _uiState.value
        if (currentState is ReaderUiState.Success && sessionStartTime > 0L) {
            val endTime = System.currentTimeMillis()
            val duration = endTime - sessionStartTime

            if (duration > 10_000L) {
                CoroutineScope(Dispatchers.IO).launch {
                    sessionRepository.insertSession(
                        bookId = currentState.bookId,
                        startTime = sessionStartTime,
                        endTime = endTime
                    )
                }
            }
        }
    }
}