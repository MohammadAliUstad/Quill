package com.yugentech.quill.reader.ui.components.paper

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/** The share of the light falling on it that white book paper gives back. */
private const val REFLECTANCE = 0.8f

/** The page's own colour isn't quite white: it gives off this share of what a white screen would. */
private const val PAGE_SHARE = 0.84f

/** Below this a page can't be read, whatever real paper would look like. In nits. */
private const val DIMMEST = 3f

/** The panel is kept at least this bright, as OLED screens flicker more when they're dim. In nits. */
private const val STEADY_PANEL = 45f

/** The page's colours are darkened to this share at most, to make up for a brighter panel. */
private const val DARKEST_WHITE = 0.3f

/** Rooms darker than this (in lux) start to look candlelit, and are fully so at the other. */
private const val DUSK = 20f
private const val CANDLELIGHT = 2f

private const val GAMMA = 2.2f

/** How bright to make the screen, and how much of that the page's colours should then take away. */
internal data class PageLight(
    /** The window's brightness, from 0 to 1. */
    val panel: Float,
    /** How strongly black is laid over everything, from 0 to 1. */
    val dim: Float
)

/** The sums behind a page that seems lit by the room instead of from behind. */
internal object PaperLight {

    /** How bright a sheet of paper is in a room, in nits: what falls on it, scattered every way. */
    fun paperNits(lux: Float, brighter: Float): Float =
        (lux * REFLECTANCE / PI.toFloat() * 2f.pow(brighter)).coerceAtLeast(DIMMEST)

    /**
     * @param peakNits what the screen gives off at full brightness
     * @param steady from 0 to 1, how far to keep the panel bright and darken the colours instead
     */
    fun pageLight(lux: Float, brighter: Float, peakNits: Float, steady: Float): PageLight {
        val white = paperNits(lux, brighter) / PAGE_SHARE
        val brightest = minOf(STEADY_PANEL, white / DARKEST_WHITE)
        val panelNits = white + (maxOf(white, brightest) - white) * steady
        val share = white / panelNits
        return PageLight(
            panel = (panelNits / peakNits).coerceIn(0.001f, 1f),
            dim = 1f - share.pow(1f / GAMMA)
        )
    }

    /** How candlelit a room is, from 0 to 1. */
    fun candlelight(lux: Float): Float {
        val darkness = (ln(DUSK) - ln(lux.coerceAtLeast(0.01f))) / (ln(DUSK) - ln(CANDLELIGHT))
        return darkness.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
    }

    /** What the page's colours are multiplied by: red, green and blue. */
    fun tint(warmth: Float, candlelight: Float): FloatArray {
        val warm = warmth.coerceIn(0f, 1f)
        val cool = (-warmth).coerceIn(0f, 1f)
        return floatArrayOf(
            1f - 0.10f * cool,
            (1f - 0.06f * warm - 0.03f * cool) * (1f - 0.13f * candlelight),
            (1f - 0.20f * warm) * (1f - 0.36f * candlelight)
        )
    }

    /**
     * Where the light on the page comes from, in the screen's directions: right, down, and out of it.
     * The lamp is above the reader and a little to the left, wherever the phone is pointing.
     *
     * @param up which way is up, in the screen's directions: right, up, and out of it
     */
    fun lamp(up: FloatArray): FloatArray {
        val length = sqrt(up[0] * up[0] + up[1] * up[1] + up[2] * up[2]).coerceAtLeast(0.001f)
        val x = up[0] / length - 0.35f
        val y = -up[1] / length - 0.25f
        // Never quite from behind the page, as when it's held above the reader's head
        val z = (up[2] / length).coerceAtLeast(0.35f)
        val lamp = sqrt(x * x + y * y + z * z)
        return floatArrayOf(x / lamp, y / lamp, z / lamp)
    }
}

/**
 * Follows the room's light the way eyes do: in proportion, slowly, and not at all for a flickering
 * lamp or a hand passing over the sensor.
 */
internal class RoomLight {

    private val recent = ArrayDeque<Float>()
    private var shown = Float.NaN
    private var following = false

    /** Takes a reading and says what light the page should be in, [seconds] after the last one. */
    fun follow(lux: Float, seconds: Float): Float {
        recent.addLast(lux.coerceAtLeast(0f))
        if (recent.size > READINGS) recent.removeFirst()
        val goal = ln(recent.sorted()[recent.size / 2] + 1f)

        if (shown.isNaN()) {
            shown = goal
        } else {
            val apart = kotlin.math.abs(goal - shown)
            if (apart > NOTICED) following = true
            if (apart < SETTLED) following = false
            if (following) {
                // Eyes take longer to get used to the dark
                val time = if (goal > shown) BRIGHTENS else DARKENS
                shown += (goal - shown) * (1f - exp(-seconds / time))
            }
        }
        return exp(shown) - 1f
    }

    private companion object {
        const val READINGS = 17
        const val NOTICED = 0.18f
        const val SETTLED = 0.03f
        const val BRIGHTENS = 5f
        const val DARKENS = 10f
    }
}
