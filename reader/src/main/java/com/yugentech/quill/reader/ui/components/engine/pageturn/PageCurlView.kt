package com.yugentech.quill.reader.ui.components.engine.pageturn

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.HandlerThread
import android.view.TextureView
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.suspendCancellableCoroutine
import timber.log.Timber
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

/**
 * Lies over the book and shows the page being turned. Empty and see-through the rest of the time,
 * and never takes touches: those are the book's.
 */
internal class PageCurlView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {

    private val thread = HandlerThread("PageCurl").apply { start() }
    private val handler = Handler(thread.looper)
    private val renderer = CurlRenderer()

    // The newest frame still to be drawn. A slow frame is skipped, not queued up
    private val pending = AtomicReference<CurlFrame?>()

    /** False until there's a surface to draw on, and for good if OpenGL fails on this device. */
    var isReady = false
        private set

    @Volatile
    private var broken = false

    /** Called when the view changes size or loses its surface: a turn can't go on after that. */
    var onInterrupted: () -> Unit = {}

    init {
        isOpaque = false
        isClickable = false
        surfaceTextureListener = this
    }

    /** Uploads the pages and shows the first frame of a turn. Returns once it's on the screen. */
    suspend fun show(page: Bitmap, under: Bitmap?, frame: CurlFrame) {
        suspendCancellableCoroutine { continuation ->
            pending.set(null)
            handler.post {
                guarded {
                    renderer.upload(page, under)
                    renderer.draw(frame)
                }
                post { if (continuation.isActive) continuation.resume(Unit) }
            }
        }
        // The new frame has already asked for a redraw, which the next refresh does; by the one
        // after that it's on its way to the screen
        awaitFrame()
        awaitFrame()
    }

    fun draw(frame: CurlFrame) {
        if (pending.getAndSet(frame) == null) {
            handler.post { pending.getAndSet(null)?.let { guarded { renderer.draw(it) } } }
        }
    }

    fun clear() {
        pending.set(null)
        handler.post { guarded { renderer.draw(null) } }
    }

    fun release() {
        surfaceTextureListener = null
        isReady = false
        handler.post { guarded { renderer.release() } }
        thread.quitSafely()
    }

    private inline fun guarded(block: () -> Unit) {
        if (broken) return
        try {
            block()
        } catch (e: RuntimeException) {
            broken = true
            Timber.e(e, "Realistic page turns are off: OpenGL failed")
            post {
                isReady = false
                onInterrupted()
                // Whatever it was showing would cover the book
                visibility = INVISIBLE
            }
        }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        handler.post {
            guarded {
                renderer.attach(surface, width, height)
                renderer.draw(null)
                post { isReady = !broken && isAvailable }
            }
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        onInterrupted()
        handler.post {
            guarded {
                renderer.resize(width, height)
                renderer.draw(null)
            }
        }
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        isReady = false
        onInterrupted()
        // Freed on the drawing thread, once nothing is drawing on it any more
        val posted = handler.post {
            guarded { renderer.detach() }
            surface.release()
        }
        return !posted
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
}
