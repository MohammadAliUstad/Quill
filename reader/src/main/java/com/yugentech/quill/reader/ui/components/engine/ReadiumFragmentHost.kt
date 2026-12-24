package com.yugentech.quill.reader.ui.components.engine

import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.FragmentActivity
import com.yugentech.quill.reader.ui.components.engine.pageturn.PageTurnController
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication

@OptIn(ExperimentalReadiumApi::class)
@Composable
internal fun ReadiumFragmentHost(
    modifier: Modifier = Modifier,
    publication: Publication,
    fragmentTag: String,
    initialLocation: Locator?,
    preferences: EpubPreferences,
    pageTurn: PageTurnController? = null,
    onTap: () -> Unit,
    isPro: Boolean = false,
    isAiraReady: Boolean = false,
    onAskAira: (selectedText: String, locator: Locator?) -> Unit = { _, _ -> },
    onHighlightRequest: (Locator) -> Unit = {},
    onSelectionStarted: () -> Unit = {},
    onSelectionEnded: () -> Unit = {},
    onSelectionChanged: (text: String) -> Unit = {},
    onClearSelection: (() -> Unit) -> Unit = { it() },
    onNavigatorReady: (EpubNavigatorFragment) -> Unit
) {

    val context = LocalContext.current
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnNavigatorReady by rememberUpdatedState(onNavigatorReady)
    val currentOnAskAira by rememberUpdatedState(onAskAira)
    val currentOnHighlightRequest by rememberUpdatedState(onHighlightRequest)
    val currentOnSelectionStarted by rememberUpdatedState(onSelectionStarted)
    val currentOnSelectionEnded by rememberUpdatedState(onSelectionEnded)
    val currentOnSelectionChanged by rememberUpdatedState(onSelectionChanged)
    val currentOnClearSelection by rememberUpdatedState(onClearSelection)
    val currentIsPro by rememberUpdatedState(isPro)
    val currentIsAiraReady by rememberUpdatedState(isAiraReady)

    androidx.compose.runtime.key(fragmentTag) {
        AndroidView(
            modifier = modifier.fillMaxSize(),
            factory = { ctx ->
                ReadiumWrapperView(ctx).apply {
                    container.id = View.generateViewId()
                    clipToPadding = false
                    fitsSystemWindows = false
                    this.isPro = currentIsPro
                    this.isAiraReady = currentIsAiraReady
                    this.onSelectionChanged = currentOnSelectionChanged
                    this.scrollMode = preferences.scroll == true
                    this.pageTurn = pageTurn

                    ViewCompat.setOnApplyWindowInsetsListener(this) { _, _ -> WindowInsetsCompat.CONSUMED }

                    addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                        override fun onViewAttachedToWindow(v: View) {
                            val activity = ctx as? FragmentActivity ?: return
                            attachNavigator(
                                activity,
                                this@apply,
                                container.id,
                                fragmentTag,
                                publication,
                                initialLocation,
                                preferences,
                                currentOnTap,
                                currentOnNavigatorReady
                            )
                            removeOnAttachStateChangeListener(this)
                        }

                        override fun onViewDetachedFromWindow(v: View) = Unit
                    })
                }
            },
            update = { view ->
                view.isPro = currentIsPro
                view.isAiraReady = currentIsAiraReady
                view.scrollMode = preferences.scroll == true
                view.pageTurn = pageTurn
                view.onAskAira = currentOnAskAira
                view.onHighlightRequest = currentOnHighlightRequest
                view.onSelectionStarted = currentOnSelectionStarted
                view.onSelectionEnded = currentOnSelectionEnded
                view.onSelectionChanged = currentOnSelectionChanged
                currentOnClearSelection { view.finishActionMode() }
            }
        )
    }

    DisposableEffect(fragmentTag) {
        onDispose {
            val fm = (context as? FragmentActivity)?.supportFragmentManager ?: return@onDispose
            val fragment = fm.findFragmentByTag(fragmentTag)
            if (fragment != null && !fm.isStateSaved) {
                fm.beginTransaction().remove(fragment).commitNowAllowingStateLoss()
            }
        }
    }
}