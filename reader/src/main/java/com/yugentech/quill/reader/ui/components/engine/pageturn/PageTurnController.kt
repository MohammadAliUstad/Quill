package com.yugentech.quill.reader.ui.components.engine.pageturn

import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.core.graphics.createBitmap
import androidx.core.view.isVisible
import com.yugentech.quill.reader.ui.components.paper.GHOST_SCALE
import com.yugentech.quill.reader.ui.components.paper.PaperShader
import com.yugentech.quill.reader.ui.components.paper.PaperSheet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.preferences.ReadingProgression
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Link
import timber.log.Timber
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/** How long the book gets to show its next page. Into a chapter that's still loading takes longest. */
private const val ARRIVAL_TIMEOUT_MS = 1500L

/** How long the web view gets to draw a page it has just moved to. */
private const val DRAWN_TIMEOUT_MS = 300L

/** How tightly the page is tied to the finger. Loose at first, so that it doesn't leap there. */
private const val FOLLOW = 70f
private const val FOLLOW_AT_FIRST = 26f
private const val FOLLOW_TIGHTENS_MS = 160f

/** How strongly a page that was let go is drawn to where it will lie, and one turned by a key. */
private const val FALL = 12f
private const val FALL_BY_KEY = 9f

/** The speed, in page widths per second, at which a page is bowed as far as it goes. */
private const val FULL_RUSH = 7f

/** How slowly the bowing follows the speed, in ms. Paper takes a moment to give and recover. */
private const val RUSH_MS = 80f

/** How long the book gets to lay itself out, and to come to rest, before the next page is peeked at. */
private const val LAYOUT_MS = 700L
private const val REST_MS = 120L

/** How often, and how many times, to try again while the next page isn't ready. */
private const val PEEK_AGAIN_MS = 400L
private const val PEEK_TRIES = 12

/** A flick at least this fast (dp per second) turns the page however short it was. */
private const val FLING_DP = 350f

/**
 * Turns the book's pages like paper.
 *
 * Readium can only show one page at a time, so a turn works on a picture of it: the page is copied,
 * the copy is laid over the book, and the book moves to the next page unseen beneath it. The copy is
 * then peeled away. Turning back does the reverse: the book moves to the previous page, and a copy
 * of that one is laid down over a copy of the page being left. Either way the book is already where
 * the turn leads, and only has to move again if the turn is let go halfway.
 *
 * @param chapters the book's reading order
 */
@OptIn(ExperimentalReadiumApi::class)
internal class PageTurnController(
    private val scope: CoroutineScope,
    private val chapters: List<Link>
) {

    enum class Start {
        /** The page is turning, and follows [drag] until [release]. */
        TURNING,

        /** A turn is under way that can't be taken over: the gesture does nothing. */
        BUSY,

        /** There's nothing to turn to, or no way to draw it: the gesture is Readium's. */
        UNAVAILABLE
    }

    private class Turn(val forward: Boolean, val grabX: Float) {
        /** How far the page has gone over, and how fast it's going, in pixels (per second). */
        var travel = 0f
        var speed = 0f
        var targetTravel = 0f
        var grip = 0f
        var gripSpeed = 0f
        var targetGrip = 0f
        var rush = 0f

        /** Set once the finger is up: whether the page goes over or falls back. */
        var completes: Boolean? = null
        var pulled = 0f

        /** The finger's speed as it let go, positive toward the spine. */
        var fling = 0f
        var settling = false

        /** Which sheets of paper are being drawn, and what's left on them. */
        var pageNumber = 0
        var underNumber = 0
        var pageGhost: Bitmap? = null
        var underGhost: Bitmap? = null
    }

    var enabled = false
        set(value) {
            if (field == value) return
            field = value
            if (!value) {
                interrupt()
                pageCopy = null
                underCopy = null
            }
        }

    var paperColor: Int = Color.BLACK
    var navigator by mutableStateOf<EpubNavigatorFragment?>(null)

    /** The paper the book is printed on, in Paper mode. */
    var paper: PaperSheet? = null

    /** The view holding Readium's navigator. */
    var book: ViewGroup? = null

    var curlView: PageCurlView? = null
        set(value) {
            field = value
            value?.onInterrupted = ::interrupt
        }

    private var turn: Turn? = null
    private var job: Job? = null

    /** The book is moving back to the page of a turn that was let go. */
    private var returning = false

    private var pageCopy: Bitmap? = null
    private var underCopy: Bitmap? = null

    /** The page that what [paper] shows through belongs to. */
    private var peekedFrom: String? = null

    /**
     * Whether a turn that was let go is falling back. The book is still on the other page under it,
     * so a touch would land on something that can't be seen.
     */
    val isFallingBack: Boolean
        get() = returning || turn?.completes == false

    private val rightToLeft: Boolean
        get() = navigator?.settings?.value?.readingProgression == ReadingProgression.RTL

    private val width get() = curlView?.width?.toFloat() ?: 0f
    private val height get() = curlView?.height?.toFloat() ?: 0f
    private val fullTravel get() = CurlGeometry.fullTravel(width)

    /** @param towardLeft whether the finger is moving to the left, from ([x], [y]) in the window */
    fun start(towardLeft: Boolean, x: Float, y: Float): Start =
        begin(forward = towardLeft != rightToLeft, x = x, y = y)

    /** Turns the page without a finger on it, as for the volume keys. */
    fun turn(forward: Boolean) {
        val view = curlView
        val edge = if (forward != rightToLeft) width else 0f
        val started = if (view == null) Start.UNAVAILABLE else begin(forward, edge, height * 0.68f)
        when (started) {
            Start.TURNING -> this.turn?.completes = true
            Start.BUSY -> Unit
            Start.UNAVAILABLE -> navigator?.let { if (forward) it.goForward(true) else it.goBackward(true) }
        }
    }

    private fun begin(forward: Boolean, x: Float, y: Float): Start {
        val view = curlView
        val nav = navigator
        val pages = book
        if (!enabled || view == null || nav == null || pages == null || !view.isReady || width <= 0f) {
            return Start.UNAVAILABLE
        }
        if (returning) return Start.BUSY
        turn?.let {
            // The last page is still settling. It's as good as turned: finish it and go on
            if (!it.settling || it.completes != true) return Start.BUSY
            finish()
        }
        val web = currentWebView() ?: return Start.UNAVAILABLE
        if (!hasPage(web, nav, forward)) return Start.UNAVAILABLE

        val new = Turn(forward = forward, grabX = x)
        new.targetGrip = gripAt(y)
        new.grip = new.targetGrip
        new.travel = if (forward) 0f else fullTravel
        new.targetTravel = new.travel
        paper?.let {
            new.pageNumber = it.number
            new.underNumber = it.number
            new.pageGhost = it.ghost
            // There's nothing to hold on to: the page will change by itself
            if (it.eInk) new.completes = true
        }
        turn = new
        job = scope.launch { run(new, web, nav, view, pages) }
        return Start.TURNING
    }

    fun drag(x: Float, y: Float) {
        val turn = turn ?: return
        if (turn.completes != null) return
        // How far the finger has moved the way the page is turning
        val towardSpine = if (rightToLeft) x - turn.grabX else turn.grabX - x
        turn.pulled = (if (turn.forward) towardSpine else -towardSpine).coerceAtLeast(0f)
        // The page's edge belongs under the finger, but the finger rarely starts there: the edge
        // comes to it over the first part of the drag, and stays with it from then on
        val fromSpine = if (rightToLeft) width - x else x
        val underFinger = (width - fromSpine).coerceIn(0f, width)
        val start = if (turn.forward) 0f else fullTravel
        val reach = width * if (turn.forward) 0.25f else 0.5f
        val share = (turn.pulled / reach).coerceAtMost(1f).let { it * it * (3f - 2f * it) }
        turn.targetTravel = start + (underFinger - start) * share
        turn.targetGrip = gripAt(y)
    }

    /** @param velocityX the finger's speed as it was lifted, in pixels per second */
    fun release(velocityX: Float, cancelled: Boolean = false) {
        val turn = turn ?: return
        if (turn.completes != null) return
        val density = book?.resources?.displayMetrics?.density ?: 1f
        // Positive in the direction the page is being turned
        val towardSpine = if (rightToLeft) velocityX else -velocityX
        val speed = if (turn.forward) towardSpine else -towardSpine
        turn.fling = towardSpine.coerceIn(-8f * width, 8f * width)
        // A third of the page's width, or half the room there was, if it was grabbed near the end
        val grabbed = if (rightToLeft) width - turn.grabX else turn.grabX
        val room = if (turn.forward) grabbed else width - grabbed
        turn.completes = when {
            cancelled -> false
            speed > FLING_DP * density -> true
            speed < -FLING_DP * density -> false
            else -> turn.pulled > minOf(width * 0.33f, room * 0.5f)
        }
    }

    private suspend fun run(
        turn: Turn,
        web: WebView,
        nav: EpubNavigatorFragment,
        view: PageCurlView,
        pages: ViewGroup
    ) {
        val leaving = copyOf(pages, view, pageCopy).also { pageCopy = it }
        // A page lying flat, looking just like the one it covers
        val sheet = paper
        view.show(
            CurlPictures(leaving, null, sheet?.grain, turn.pageGhost),
            frame(turn, 0f, 0f, 0f, hasUnder = false)
        )

        if (!move(nav, web, turn.forward)) {
            Timber.w("The book didn't move to its next page")
            finish()
            return
        }

        sheet?.turned(leaving, turn.forward)
        peekedFrom = currentWebView()?.let(::placeIn)
        if (sheet?.eInk == true) {
            change(turn, sheet, view)
            return
        }

        if (!turn.forward) {
            val arriving = copyOf(pages, view, underCopy).also { underCopy = it }
            if (sheet != null) {
                turn.underGhost = turn.pageGhost
                turn.pageNumber = sheet.number
                turn.pageGhost = sheet.ghost
            }
            view.show(
                CurlPictures(arriving, leaving, sheet?.grain, turn.pageGhost, turn.underGhost),
                frame(turn)
            )
        }

        var last = 0L
        var held = 0f
        while (turn.completes == null) {
            val now = awaitFrame()
            val seconds = secondsBetween(last, now)
            last = now
            held += seconds * 1000f
            val grasp = (held / FOLLOW_TIGHTENS_MS).coerceAtMost(1f)
            advance(turn, seconds, turn.targetTravel, FOLLOW_AT_FIRST + (FOLLOW - FOLLOW_AT_FIRST) * grasp)
            view.draw(frame(turn))
        }

        val completes = turn.completes == true
        turn.settling = true
        settle(turn, view, to = if (turn.forward == completes) fullTravel else 0f, last = last)
        if (!completes) goBack(turn, nav)
        finish()
    }

    /** Shows the next page all at once, with the flash that keeps an e-ink screen clean if it's due. */
    private suspend fun change(turn: Turn, sheet: PaperSheet, view: PageCurlView) {
        // The paper under the copy has changed too, and has to have been drawn
        awaitFrame()
        awaitFrame()
        turn.settling = true
        if (sheet.needsRefresh()) {
            sheet.refresh {
                awaitFrame()
                awaitFrame()
                view.clear()
            }
        }
        finish()
    }

    /** Lets the page fall the rest of the way, going on at the speed it already has. */
    private suspend fun settle(turn: Turn, view: PageCurlView, to: Float, last: Long) {
        if (!ValueAnimator.areAnimatorsEnabled()) {
            // Animations are off on this device
            turn.travel = to
            return
        }
        // After a quick flick the page may hardly have started to move: it gets the finger's speed
        val onward = if (to > turn.travel) 1f else -1f
        if (turn.fling * onward > turn.speed * onward) turn.speed = turn.fling
        val pull = if (turn.pulled == 0f) FALL_BY_KEY
        else FALL + (abs(turn.speed) / width).coerceAtMost(6f)
        // Out of sight it needn't be exact, but a page lying down has to lie flat
        val near = if (to > 0f) width * 0.02f else 1f

        var previous = last
        while (abs(to - turn.travel) > near) {
            val now = awaitFrame()
            advance(turn, secondsBetween(previous, now), to, pull)
            previous = now
            view.draw(frame(turn))
        }
    }

    private fun secondsBetween(last: Long, now: Long): Float =
        if (last == 0L) 1f / 60f else ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)

    /**
     * Moves the page on by one frame, as if a spring tied it to [target]. One spring does for both
     * following the finger and falling, so the page never changes speed all at once.
     */
    private fun advance(turn: Turn, seconds: Float, target: Float, strength: Float) {
        if (seconds <= 0f) return
        spring(turn.travel, turn.speed, target, strength, seconds) { at, speed ->
            turn.travel = at.coerceIn(0f, fullTravel)
            turn.speed = if (at == turn.travel) speed else 0f
        }
        spring(turn.grip, turn.gripSpeed, turn.targetGrip, 18f, seconds) { at, speed ->
            turn.grip = at
            turn.gripSpeed = speed
        }
        val rush = (turn.speed / (width * FULL_RUSH)).coerceIn(-1f, 1f)
        turn.rush += (rush - turn.rush) * (1f - exp(-seconds * 1000f / RUSH_MS))
    }

    /** A critically damped spring, solved exactly, so that uneven frames don't disturb it. */
    private inline fun spring(
        at: Float, speed: Float, target: Float, strength: Float, seconds: Float,
        result: (at: Float, speed: Float) -> Unit
    ) {
        val offset = at - target
        val change = (speed + strength * offset) * seconds
        val decay = exp(-strength * seconds)
        result(target + (offset + change) * decay, (speed - strength * change) * decay)
    }

    /** Moves the book back to the page the turn began on, still hidden under its copy. */
    private suspend fun goBack(turn: Turn, nav: EpubNavigatorFragment) {
        returning = true
        try {
            currentWebView()?.let { move(nav, it, !turn.forward) }
            paper?.let {
                it.turnedBack(turn.forward)
                peekedFrom = currentWebView()?.let(::placeIn)
                awaitFrame()
                awaitFrame()
            }
        } finally {
            returning = false
        }
    }

    private fun finish() {
        turn = null
        val running = job
        job = null
        curlView?.clear()
        running?.cancel()
    }

    /** Drops a turn that can't go on, making sure the book is on the page it should be on. */
    private fun interrupt() {
        val turn = turn ?: return
        val undo = turn.completes == false && !returning && turn.settling
        finish()
        if (undo) {
            navigator?.let { if (turn.forward) it.goBackward(false) else it.goForward(false) }
            paper?.turnedBack(turn.forward)
        }
    }

    fun release() {
        turn = null
        job?.cancel()
        job = null
        navigator = null
        book = null
        pageCopy = null
        underCopy = null
    }

    // ── The page underneath ───────────────────────────────────────────────────────────────────

    /** Keeps [sheet] supplied with the pages lying under the one being read, for as long as it runs. */
    suspend fun lookAhead(sheet: PaperSheet) {
        sheet.clear()
        peekedFrom = null
        if (!sheet.isFull) return
        // The book may still be laying itself out
        delay(LAYOUT_MS)
        snapshotFlow { navigator }.collectLatest { nav ->
            nav?.currentLocator?.collectLatest {
                delay(REST_MS)
                repeat(PEEK_TRIES) {
                    if (peekUnder(sheet)) return@collectLatest
                    delay(PEEK_AGAIN_MS)
                }
            }
        }
    }

    /** Finds the pages that are still missing. False if the book wasn't ready to show them. */
    private suspend fun peekUnder(sheet: PaperSheet): Boolean {
        val web = currentWebView() ?: return false
        val place = placeIn(web)
        if (place != peekedFrom) {
            // The book got here some other way than by a turn
            sheet.clear()
            peekedFrom = place
        }
        var isDone = true
        // The page after next first: it's needed for the next turn, and showing the other takes a while
        for (ahead in 2 downTo 1) {
            if ((if (ahead == 1) sheet.ghost else sheet.ghostAfter) != null) continue
            val here = web.peek(ahead, fromStart = false, rightToLeft, GHOST_SCALE) ?: return false
            var picture = here.picture
            if (ahead > here.pagesLeft) {
                val onward = if (rightToLeft) -1 else 1
                val next = webViewAt(onward)
                if (next == null) {
                    if (navigator?.let { hasPage(web, it, forward = true) } == true) isDone = false
                    continue
                }
                picture = (next.peek(ahead - here.pagesLeft - 1, fromStart = true, rightToLeft, GHOST_SCALE)
                    ?: return false).picture
            }
            if (picture == null) continue
            val page = pageWith(picture, web) ?: return false
            // The book may have moved on in the meantime
            if (peekedFrom != place || currentWebView()?.let(::placeIn) != place) return false
            if (ahead == 1) sheet.showNext(page) else sheet.keepAfterNext(page)
        }
        return isDone
    }

    /** The whole page, margins included, with [text] where the book has it. */
    private fun pageWith(text: Bitmap, web: WebView): Bitmap? {
        val view = curlView?.takeIf { it.width > 0 && it.height > 0 } ?: return null
        val at = IntArray(2)
        val origin = IntArray(2)
        web.getLocationInWindow(at)
        view.getLocationInWindow(origin)
        val left = (at[0] - origin[0]).toFloat()
        val top = (at[1] - origin[1]).toFloat()
        val page = createBitmap(view.width / GHOST_SCALE, view.height / GHOST_SCALE)
        Canvas(page).apply {
            drawColor(PaperShader.PAPER)
            scale(1f / GHOST_SCALE, 1f / GHOST_SCALE)
            val place = RectF(left, top, left + web.width, top + web.height)
            drawBitmap(text, null, place, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        return page
    }

    private fun placeIn(web: WebView): String =
        "${web.url} ${if (web.width > 0) (web.scrollX / web.width.toFloat()).roundToInt() else 0}"

    // ── The book ──────────────────────────────────────────────────────────────────────────────

    /** Goes one page on or back, and waits until the new page is drawn. False if it never came. */
    private suspend fun move(nav: EpubNavigatorFragment, from: WebView, forward: Boolean): Boolean {
        val scroll = from.scrollX
        if (forward) nav.goForward(animated = false) else nav.goBackward(animated = false)

        val arrived = withTimeoutOrNull(ARRIVAL_TIMEOUT_MS) {
            var web = currentWebView()
            while (web == null || !web.isVisible || (web === from && web.scrollX == scroll)) {
                awaitFrame()
                web = currentWebView()
            }
            web
        } ?: return false

        withTimeoutOrNull(DRAWN_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                arrived.postVisualStateCallback(0, object : WebView.VisualStateCallback() {
                    override fun onComplete(requestId: Long) {
                        if (continuation.isActive) continuation.resume(Unit)
                    }
                })
            }
        }
        // What's ready to be drawn is on the screen a frame later
        awaitFrame()
        awaitFrame()
        return true
    }

    /** Whether there's a page after (or before) this one, in this chapter or the next. */
    private fun hasPage(web: WebView, nav: EpubNavigatorFragment, forward: Boolean): Boolean {
        if (web.canScrollHorizontally(if (forward != rightToLeft) 1 else -1)) return true
        val current = nav.currentLocator.value.href.toString().substringBefore("#")
        val edge = if (forward) chapters.lastOrNull() else chapters.firstOrNull()
        return edge != null && edge.href.toString().substringBefore("#") != current
    }

    /** How far down the chapter being read is scrolled, in pixels. */
    fun scrolledBy(): Int = currentWebView()?.scrollY ?: 0

    /** Readium keeps the chapters on either side loaded too: the one being read is in the middle. */
    private fun currentWebView(): WebView? = webViewAt(0)

    /** The chapter [chaptersOn] screens to the right of what's showing, if it's loaded. */
    private fun webViewAt(chaptersOn: Int): WebView? {
        val pages = book ?: return null
        val place = IntArray(2)
        pages.getLocationInWindow(place)
        val middle = place[0] + pages.width / 2 + chaptersOn * pages.width

        fun find(view: View): WebView? {
            if (view is WebView) {
                view.getLocationInWindow(place)
                return view.takeIf { it.width > 0 && middle >= place[0] && middle < place[0] + it.width }
            }
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) find(view.getChildAt(i))?.let { return it }
            }
            return null
        }
        return find(pages)
    }

    // ── The picture ───────────────────────────────────────────────────────────────────────────

    /** Copies the page as it is now, margins included, so that the whole screen turns as one. */
    private fun copyOf(pages: ViewGroup, view: PageCurlView, reuse: Bitmap?): Bitmap {
        val bitmap = reuse?.takeIf { it.width == view.width && it.height == view.height }
            ?: createBitmap(view.width, view.height)
        val at = IntArray(2)
        val origin = IntArray(2)
        pages.getLocationInWindow(at)
        view.getLocationInWindow(origin)
        Canvas(bitmap).apply {
            drawColor(paperColor or Color.BLACK)
            translate((at[0] - origin[0]).toFloat(), (at[1] - origin[1]).toFloat())
            clipRect(0, 0, pages.width, pages.height)
            pages.draw(this)
        }
        return bitmap
    }

    private fun gripAt(y: Float): Float =
        if (height <= 0f) 0f else ((y / height - 0.5f) * 2f).coerceIn(-1f, 1f)

    private fun frame(turn: Turn) =
        frame(turn, turn.travel, turn.grip, turn.rush, hasUnder = !turn.forward)

    private fun frame(turn: Turn, travel: Float, grip: Float, rush: Float, hasUnder: Boolean) = CurlFrame(
        geometry = CurlGeometry.of(width, height, travel, grip, rush),
        paperColor = paperColor,
        hasUnder = hasUnder,
        mirrored = rightToLeft,
        paper = paper?.frame(turn.pageNumber, turn.underNumber),
        hasPageGhost = turn.pageGhost != null,
        hasUnderGhost = turn.underGhost != null
    )
}
