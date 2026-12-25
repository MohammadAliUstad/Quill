package com.yugentech.quill.reader.ui.components.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.util.AttributeSet
import android.view.ActionMode
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.FragmentContainerView
import com.yugentech.quill.reader.ui.components.engine.pageturn.PageTurnController
import org.readium.r2.shared.publication.Locator
import kotlin.math.abs

/**
 * Most frames in a row the selection page lock will skip while putting the page back. A stray
 * reveal needs one; this only stops a stubborn scroll from holding up drawing.
 */
private const val MAX_SKIPPED_FRAMES = 3

/** The share of the touch slop at which a drag turns the page: ahead of the web view's own scrolling. */
private const val TURN_SLOP = 0.75f

/** How long a picture covers the page while the web view goes back to drawing on the GPU. */
private const val COVER_MS = 150L

/** How far sideways (dp) a swipe must travel to change the chapter in scroll mode. */
private const val MIN_CHAPTER_SWIPE_DP = 72f

/** How many times its vertical travel a chapter swipe's sideways travel must be. */
private const val SWIPE_DOMINANCE = 1.5f

class ReadiumWrapperView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    var onAskAira: (String, Locator?) -> Unit = { _, _ -> }
    var onHighlightRequest: (Locator) -> Unit = {}
    var onSelectionStarted: () -> Unit = {}
    var onSelectionEnded: () -> Unit = {}
    var onSelectionChanged: (text: String) -> Unit = {}
    var currentSelectedText: String? = null
    var currentSelectionLocator: Locator? = null
    var isPro: Boolean = false
    var isAiraReady: Boolean = false

    /** Whether the book is in scroll mode, where sideways swipes change the chapter. */
    var scrollMode: Boolean = false

    /** Turns the pages like paper. When it's off, or can't turn one, Readium slides them. */
    internal var pageTurn: PageTurnController? = null
        set(value) {
            field = value
            value?.book = this
        }

    private var activeActionMode: ActionMode? = null
    val container = FragmentContainerView(context).also { addView(it) }

    // Where the current gesture went down, and whether it's a single-finger one being watched
    private var downX = 0f
    private var downY = 0f
    private var trackingSwipe = false
    private var multiTouch = false
    private val minSwipeDistancePx = MIN_CHAPTER_SWIPE_DP * resources.displayMetrics.density

    /**
     * In scroll mode Readium changes the chapter on any gesture that drifted sideways past the
     * touch slop (about 16dp) while moving less than 200 raw pixels up or down: a short scroll
     * that wandered a little sideways flipped the chapter. Readium decides by comparing where
     * the finger lifted with where it went down, so a gesture that isn't a real sideways swipe
     * gets its lift reported at the x it started from. Readium then sees no sideways travel and
     * stays put. Vertical scrolling and flings are untouched (they ride the vertical motion).
     *
     * A real swipe has to travel [MIN_CHAPTER_SWIPE_DP] sideways and be mostly sideways
     * ([SWIPE_DOMINANCE] times its vertical travel). Gestures while text is selected (dragging
     * a handle) and multi-finger ones are left exactly as they are, so handles land where
     * they're let go.
     */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        // The page may be about to move, and the picture over it wouldn't
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) uncoverPage()

        if (!scrollMode) {
            return if (pageTurn?.enabled == true || turnGesture == TurnGesture.TURNING) turnPages(ev)
            else super.dispatchTouchEvent(ev)
        }

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                trackingSwipe = true
                multiTouch = false
            }
            MotionEvent.ACTION_POINTER_DOWN -> multiTouch = true
            MotionEvent.ACTION_CANCEL -> trackingSwipe = false
            MotionEvent.ACTION_UP -> if (trackingSwipe) {
                trackingSwipe = false
                if (!multiTouch && activeActionMode == null) {
                    val dx = abs(ev.x - downX)
                    val dy = abs(ev.y - downY)
                    val deliberateSwipe = dx >= minSwipeDistancePx && dx >= dy * SWIPE_DOMINANCE
                    if (!deliberateSwipe && ev.x != downX) {
                        val neutral = MotionEvent.obtain(ev).apply { offsetLocation(downX - ev.x, 0f) }
                        try {
                            return super.dispatchTouchEvent(neutral)
                        } finally {
                            neutral.recycle()
                        }
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    // ── Realistic page turns ──────────────────────────────────────────────────────────────────

    private enum class TurnGesture {
        /** Could still become a turn. The book sees every event meanwhile. */
        WATCHING,

        /** The page is following the finger. */
        TURNING,

        /** Not a turn, and nothing the book should act on either. */
        IGNORED,

        /** The book's own: a tap, a selection, a pinch. */
        LEFT_ALONE
    }

    private var turnGesture = TurnGesture.LEFT_ALONE
    private var velocityTracker: VelocityTracker? = null
    private val turnSlopPx = ViewConfiguration.get(context).scaledTouchSlop * TURN_SLOP
    private val placeInWindow = IntArray(2)

    /**
     * Watches for a sideways drag, and takes the gesture away from the book when one comes. This
     * can't be done by intercepting: Readium's web view forbids that as soon as it's touched.
     */
    private fun turnPages(ev: MotionEvent): Boolean {
        val controller = pageTurn ?: return super.dispatchTouchEvent(ev)

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                getLocationInWindow(placeInWindow)
                turnGesture = when {
                    controller.isFallingBack -> TurnGesture.IGNORED
                    activeActionMode == null -> TurnGesture.WATCHING
                    else -> TurnGesture.LEFT_ALONE
                }
                velocityTracker?.recycle()
                velocityTracker = VelocityTracker.obtain()
            }
            MotionEvent.ACTION_POINTER_DOWN ->
                if (turnGesture == TurnGesture.WATCHING) turnGesture = TurnGesture.LEFT_ALONE
        }
        velocityTracker?.addMovement(ev)

        if (turnGesture == TurnGesture.WATCHING && ev.actionMasked == MotionEvent.ACTION_MOVE) {
            val dx = ev.x - downX
            val dy = ev.y - downY
            if (maxOf(abs(dx), abs(dy)) > turnSlopPx) {
                val held = ev.eventTime - ev.downTime >= ViewConfiguration.getLongPressTimeout()
                turnGesture = when {
                    // A long press that moves on is selecting text
                    held || activeActionMode != null -> TurnGesture.LEFT_ALONE
                    // A page has nowhere to scroll to up or down, but Readium would still slide it
                    // sideways if the finger strayed far enough
                    abs(dy) > abs(dx) -> TurnGesture.IGNORED
                    else -> when (controller.start(dx < 0, windowX(ev), windowY(ev))) {
                        PageTurnController.Start.TURNING -> TurnGesture.TURNING
                        PageTurnController.Start.BUSY -> TurnGesture.IGNORED
                        PageTurnController.Start.UNAVAILABLE -> TurnGesture.LEFT_ALONE
                    }
                }
                if (turnGesture != TurnGesture.LEFT_ALONE) {
                    val cancel = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
                    super.dispatchTouchEvent(cancel)
                    cancel.recycle()
                    return true
                }
            }
        }

        val gesture = turnGesture
        if (gesture == TurnGesture.TURNING) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_MOVE -> controller.drag(windowX(ev), windowY(ev))
                MotionEvent.ACTION_UP -> {
                    val velocity = velocityTracker?.run {
                        computeCurrentVelocity(1000)
                        xVelocity
                    } ?: 0f
                    controller.release(velocity)
                }
                MotionEvent.ACTION_CANCEL -> controller.release(0f, cancelled = true)
            }
        }
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            turnGesture = TurnGesture.LEFT_ALONE
            velocityTracker?.recycle()
            velocityTracker = null
        }
        return when (gesture) {
            TurnGesture.TURNING, TurnGesture.IGNORED -> true
            TurnGesture.WATCHING, TurnGesture.LEFT_ALONE -> super.dispatchTouchEvent(ev)
        }
    }

    private fun windowX(ev: MotionEvent) = placeInWindow[0] + ev.x
    private fun windowY(ev: MotionEvent) = placeInWindow[1] + ev.y

    fun finishActionMode() {
        activeActionMode?.finish()
        activeActionMode = null
    }

    override fun startActionModeForChild(
        originalView: View,
        callback: ActionMode.Callback,
        type: Int
    ): ActionMode? {
        // Toggle software rendering to eliminate selection flickering.
        // GPU tile rasterization can lag behind selection handle movement;
        // software mode renders atomically to a single CPU bitmap.
        val webView = (originalView as? WebView) ?: findWebView(this)
        uncoverPage()
        webView?.setLayerType(LAYER_TYPE_SOFTWARE, null)

        val generation = ++selectionGeneration
        if (!scrollMode && webView != null) lockPageScroll(webView)

        onSelectionStarted()

        val onDestroy: () -> Unit = {
            // Back to normal (still hardware) rendering once the selection is dismissed. Not
            // LAYER_TYPE_HARDWARE: with a layer, drawing the page into a bitmap, as the realistic
            // page turns do, gives back an old cached picture of it instead of the page as it is.
            if (generation == selectionGeneration) coverPage()
            webView?.setLayerType(LAYER_TYPE_NONE, null)
            // Only the newest selection's end releases the page (a restarted action mode may
            // already be holding it)
            if (generation == selectionGeneration) {
                // Android ends the selection by itself too (a tap elsewhere on the page). Left set,
                // this would keep every later swipe from turning the page
                activeActionMode = null
                unlockPageScroll()
            }
            onSelectionEnded()
        }

        val wrapped = if (callback is ActionMode.Callback2) {
            WrappedCallback2(
                callback, onAskAira, onHighlightRequest, isPro, isAiraReady,
                { currentSelectedText }, { currentSelectionLocator }, onDestroy
            )
        } else {
            WrappedCallback(
                callback, onAskAira, onHighlightRequest, isPro, isAiraReady,
                { currentSelectedText }, { currentSelectionLocator }, onDestroy
            )
        }
        val mode = super.startActionModeForChild(originalView, wrapped, type)
        activeActionMode = mode
        return mode
    }

    // ── Cover while the selection's software rendering ends ───────────────────────────────────
    //
    // The GPU has none of the page's tiles ready when the web view goes back to it, so the first
    // frame can be missing part of the page: a blink. A picture of the page hides that frame.

    private var pageCover: BitmapDrawable? = null
    private val removeCover = Runnable { uncoverPage() }

    private fun coverPage() {
        uncoverPage()
        if (width <= 0 || height <= 0 || !isAttachedToWindow) return
        val picture = createBitmap(width, height)
        draw(Canvas(picture))
        pageCover = picture.toDrawable(resources).also {
            it.setBounds(0, 0, width, height)
            overlay.add(it)
        }
        postDelayed(removeCover, COVER_MS)
    }

    private fun uncoverPage() {
        val cover = pageCover ?: return
        pageCover = null
        removeCallbacks(removeCover)
        overlay.remove(cover)
    }

    // ── Page lock while text is selected (paginated mode) ─────────────────────────────────────
    //
    // Dragging the upper handle into a paragraph that began on the previous page makes Chromium
    // scroll the page back to reveal where the selection now starts. Two guards already undo
    // this: the page script's animation-frame guard, and Readium's onScrollChanged, which posts
    // a scroll back. A posted message is an ordinary one, though, and while a handle is being
    // dragged the window redraws every frame, so a redraw is nearly always pending. Android
    // holds ordinary messages back until that redraw is done (Chromium's own messages are
    // exempt, so the scroll itself gets through). The frame is drawn on the previous page first,
    // and only then is the scroll undone: a one-frame flash of the previous page.
    //
    // This guard runs inside that redraw, just before anything is drawn. If the page has moved
    // off the one the selection began on, it puts it straight back and skips that one frame
    // (the screen keeps showing the right page), so the previous page is never drawn.

    private var selectionGeneration = 0
    private var lockedWebView: WebView? = null
    private var lockedScrollX = 0
    private var correctionsInARow = 0

    private val pageLock = ViewTreeObserver.OnPreDrawListener {
        val webView = lockedWebView ?: return@OnPreDrawListener true
        if (webView.scrollX == lockedScrollX) {
            correctionsInARow = 0
            return@OnPreDrawListener true
        }
        if (correctionsInARow >= MAX_SKIPPED_FRAMES) {
            // Something keeps moving it back (not a stray reveal): don't hold up drawing any
            // longer; the older guards still have their say
            correctionsInARow = 0
            return@OnPreDrawListener true
        }
        correctionsInARow++
        webView.scrollTo(lockedScrollX, webView.scrollY)
        false
    }

    private fun lockPageScroll(webView: WebView) {
        if (lockedWebView === webView) return // Already holding this page (action mode restarted)
        unlockPageScroll()
        lockedWebView = webView
        lockedScrollX = webView.scrollX
        correctionsInARow = 0
        viewTreeObserver.addOnPreDrawListener(pageLock)
    }

    private fun unlockPageScroll() {
        if (lockedWebView == null) return
        lockedWebView = null
        correctionsInARow = 0
        if (viewTreeObserver.isAlive) viewTreeObserver.removeOnPreDrawListener(pageLock)
    }

    override fun onDetachedFromWindow() {
        unlockPageScroll()
        uncoverPage()
        super.onDetachedFromWindow()
    }

    private fun findWebView(view: View): WebView? {
        if (view is WebView) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                findWebView(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }
}
