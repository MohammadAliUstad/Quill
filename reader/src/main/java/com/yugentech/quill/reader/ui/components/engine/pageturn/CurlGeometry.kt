package com.yugentech.quill.reader.ui.components.engine.pageturn

import kotlin.math.PI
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
 * @property normalX the fold line's normal, pointing from the spine to the free edge
 * @property offset the fold line's distance from the origin, along the normal
 */
data class CurlGeometry(
    val normalX: Float,
    val normalY: Float,
    val offset: Float,
    val radius: Float,
    /** 0 while the page lies flat, 1 once it's properly lifted. Fades the shadows in. */
    val lift: Float
) {
    companion object {
        /** The cylinder's radius when the page is fully lifted, as a share of the shorter side. */
        private const val RADIUS = 0.11f

        /** Under 1/π, so a page just being lifted keeps its edge exactly under the finger. */
        private const val RADIUS_PER_TRAVEL = 0.3f

        /** The steepest angle of the fold, in radians, when the page is held by a corner. */
        private const val MAX_TILT = 0.38f

        /** How far the free edge travels for the page and its shadow to be out of sight. */
        fun fullTravel(width: Float): Float = width * 2.2f

        /**
         * @param travel how far the page's free edge has been pulled toward the spine
         * @param grip where the page is held: -1 at its top corner, 0 halfway, 1 at its bottom one
         */
        fun of(width: Float, height: Float, travel: Float, grip: Float): CurlGeometry {
            val radius = min(min(width, height) * RADIUS, travel * RADIUS_PER_TRAVEL)
            // The fold straightens up as the page goes over, as the spine holds all of it
            val tilt = MAX_TILT * grip.coerceIn(-1f, 1f) *
                (1f - smoothStep(width * 0.9f, width * 1.9f, travel))
            val nx = cos(tilt)
            val ny = sin(tilt)
            val cornerY = if (tilt >= 0f) height else 0f
            val corner = width * nx + cornerY * ny
            return CurlGeometry(
                normalX = nx,
                normalY = ny,
                offset = corner - (travel * nx + PI.toFloat() * radius) / 2f,
                radius = radius,
                lift = smoothStep(0f, width * 0.15f, travel)
            )
        }

        private fun smoothStep(from: Float, to: Float, value: Float): Float {
            val t = ((value - from) / (to - from)).coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
    }
}
