package com.yugentech.quill.reader.ui.components.engine.pageturn

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Where a turning page is bent, in page pixels. The page is wrapped around a cylinder lying along a
 * fold line: everything past the line rises over the cylinder and comes back upside down.
 *
 * Coordinates always have the spine at x = 0 and the free edge at x = width. A book read right to
 * left is the same picture mirrored, which the renderer takes care of.
 *
 * The cylinder is really a cone: paper bends tightest at the corner it's held by, and more loosely
 * the further away it is.
 *
 * @property normalX the fold line's normal, pointing from the spine to the free edge
 * @property offset the fold line's distance from the origin, along the normal
 */
data class CurlGeometry(
    val normalX: Float,
    val normalY: Float,
    val offset: Float,
    val radius: Float,
    /** 0 while the page lies flat, 1 once it's properly lifted. Fades the shadows in. */
    val lift: Float,
    /** Where along the fold line the held corner is, and which way (1 or -1) the other one lies. */
    val anchor: Float,
    val along: Float,
    /** How much wider the bend is a page's height away from the held corner, as a share of [radius]. */
    val cone: Float
) {
    companion object {
        /** The cylinder's radius when the page is lifted, as a share of the shorter side. */
        private const val RADIUS = 0.095f

        /** How much wider the bend gets when the page stands up halfway through its turn. */
        private const val LOFT = 0.45f

        /** How much wider the bend gets when the page moves fast, bowed by the air it pushes. */
        private const val BOW = 0.35f

        /** The bend's extra width at the corner that isn't held. */
        private const val CONE = 0.7f

        /** Under 1/π, so a page just being lifted keeps its edge exactly under the finger. */
        private const val RADIUS_PER_TRAVEL = 0.3f

        /** The steepest angle of the fold, in radians, as a page held by its corner is lifted. */
        private const val MAX_TILT = 0.5f

        /** The share of that angle left once the page is halfway over. */
        private const val TILT_HALFWAY = 0.55f

        /** How far the free edge travels for the page and its shadow to be out of sight. */
        fun fullTravel(width: Float): Float = width * 2.2f

        /**
         * @param travel how far the page's free edge has been pulled toward the spine
         * @param grip where the page is held: -1 at its top corner, 0 halfway, 1 at its bottom one
         * @param rush how fast the page moves: 1 toward the spine at full speed, -1 away from it
         */
        fun of(width: Float, height: Float, travel: Float, grip: Float, rush: Float): CurlGeometry {
            val standing = smoothStep(0f, width, travel) * (1f - smoothStep(width, width * 2f, travel))
            val fullRadius = min(width, height) * RADIUS * (1f + LOFT * standing) * (1f + BOW * abs(rush))
            val radius = min(fullRadius, travel * RADIUS_PER_TRAVEL)

            // A corner is lifted first, and the fold straightens as the rest of the page follows: the
            // spine holds all of it. The free corner trails behind the held one when moved fast
            val steepness = (1f - (1f - TILT_HALFWAY) * smoothStep(0f, width, travel)) *
                (1f - smoothStep(width * 0.9f, width * 1.9f, travel))
            val held = grip.coerceIn(-1f, 1f)
            val tilt = MAX_TILT * steepness * (1f + 0.3f * rush) * 1.5f * held / (1f + 0.5f * abs(held))
            val nx = cos(tilt)
            val ny = sin(tilt)
            val cornerY = if (tilt >= 0f) height else 0f
            val corner = width * nx + cornerY * ny
            return CurlGeometry(
                normalX = nx,
                normalY = ny,
                // Divided by nx, so that the corner moves sideways by the whole of the travel
                offset = corner - (travel / nx + PI.toFloat() * radius) / 2f,
                radius = radius,
                // Gone again by the end, so that no shadow is left to vanish at once
                lift = smoothStep(0f, width * 0.15f, travel) *
                    (1f - smoothStep(width * 1.8f, width * 2.15f, travel)),
                anchor = cornerY * nx - width * ny,
                along = if (tilt >= 0f) -1f else 1f,
                cone = CONE * abs(tilt) / MAX_TILT
            )
        }

        private fun smoothStep(from: Float, to: Float, value: Float): Float {
            val t = ((value - from) / (to - from)).coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
    }
}
