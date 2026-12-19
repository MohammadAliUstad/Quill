package com.yugentech.quill.reader

import android.content.Context
import android.content.Intent
import com.yugentech.theme.locale.LocaleContext
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.yugentech.quill.reader.ui.parent.ReaderScreen
import com.yugentech.quill.reader.viewmodel.reader.ReaderViewModel
import com.yugentech.theme.QuillTheme
import com.yugentech.theme.ThemeRepository
import com.yugentech.theme.models.ThemeConfiguration
import kotlinx.coroutines.flow.Flow
import org.koin.android.ext.android.inject
import org.koin.core.qualifier.named
import org.koin.androidx.viewmodel.ext.android.viewModel

class ReaderActivity : AppCompatActivity() {

    private val viewModel: ReaderViewModel by viewModel()
    private val themeRepository: ThemeRepository by inject()
    private val hapticsEnabledFlow: Flow<Boolean> by inject(named("hapticsEnabled"))
    private lateinit var insetsController: WindowInsetsControllerCompat

    // Below Android 13, the language picked in the app; from 13 the system applies it
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleContext.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The saved state is dropped on purpose. It holds Readium's navigator fragment, which Android
        // can't rebuild by itself (it has no empty constructor), so restoring it crashes the reader.
        // Nothing else is lost: the book is opened again below, at the saved progress
        super.onCreate(null)
        val bookId = intent.getStringExtra(EXTRA_BOOK_ID) ?: run { finish(); return }
        // Coming back after Android closed the reader, the intent still names the place it was first
        // opened at; skip it so the book opens where the reading stopped
        val isRestored = savedInstanceState != null
        val initialChapterHref = if (isRestored) null else intent.getStringExtra(EXTRA_INITIAL_HREF)
        val locatorJson = if (isRestored) null else intent.getStringExtra(EXTRA_LOCATOR_JSON)
        setupWindow()
        viewModel.loadBook(bookId, initialChapterHref, locatorJson)

        val statusBarHeightPx = run {
            val id = resources.getIdentifier("status_bar_height", "dimen", "android")
            if (id > 0) resources.getDimensionPixelSize(id) else 0
        }

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val preferences by viewModel.readerPreferences.collectAsState()
            val currentThemeConfig by themeRepository.themeConfiguration.collectAsState(
                initial = ThemeConfiguration()
            )
            val hapticsEnabled by hapticsEnabledFlow.collectAsState(initial = true)

            val density = androidx.compose.ui.platform.LocalDensity.current
            val statusBarHeightDp = with(density) { statusBarHeightPx.toDp() }

            QuillTheme(themeConfiguration = currentThemeConfig, hapticsEnabled = hapticsEnabled) {
                ReaderScreen(
                    viewModel = viewModel,
                    uiState = uiState,
                    onBackClick = { finish() },
                    preferences = preferences,
                    statusBarHeight = statusBarHeightDp,
                    onPreferencesChange = { viewModel.updateEpubPreferences(it) },
                    onLocatorChange = { locator -> viewModel.saveProgress(bookId, locator) },
                    onMenuVisibilityChange = { visible -> setSystemBarsVisible(visible) }
                )
            }
        }
    }

    // Every way out (the back arrow, the system back) ends here. Stop the sound now: waiting for
    // the view model to be cleared lets it play on through the exit animation
    override fun finish() {
        viewModel.stopSoundOnExit()
        super.finish()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (viewModel.readerPreferences.value.volumeNavigation) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    viewModel.onVolumeUp()
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    viewModel.onVolumeDown()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun setupWindow() {
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        insetsController = WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun setSystemBarsVisible(visible: Boolean) {
        if (visible) insetsController.show(WindowInsetsCompat.Type.systemBars())
        else insetsController.hide(WindowInsetsCompat.Type.systemBars())
    }

    companion object {
        private const val EXTRA_BOOK_ID = "extra_book_id"
        private const val EXTRA_INITIAL_HREF = "extra_initial_href"
        private const val EXTRA_LOCATOR_JSON = "extra_locator_json"

        fun createIntent(
            context: Context,
            bookId: String,
            initialChapterHref: String? = null,
            locatorJson: String? = null
        ): Intent =
            Intent(context, ReaderActivity::class.java).apply {
                putExtra(EXTRA_BOOK_ID, bookId)
                putExtra(EXTRA_INITIAL_HREF, initialChapterHref)
                putExtra(EXTRA_LOCATOR_JSON, locatorJson)
            }
    }
}