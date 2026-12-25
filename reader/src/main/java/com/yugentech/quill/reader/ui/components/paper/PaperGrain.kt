package com.yugentech.quill.reader.ui.components.paper

import android.graphics.Bitmap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * A square of paper's surface, made of wood fibres at their real size, that repeats
 * without a seam. Red and green hold how steeply it slopes to the right and down (128 is level), and
 * blue how much paper there is, which is what makes a sheet look cloudy.
 */
internal object PaperGrain {

    /** A power of two, which OpenGL ES 2 needs to repeat it. */
    const val SIZE = 1024
    private const val MASK = SIZE - 1

    fun create(pixelsPerMm: Float): Bitmap =
        Bitmap.createBitmap(pixels(pixelsPerMm), SIZE, SIZE, Bitmap.Config.ARGB_8888)

    fun pixels(pixelsPerMm: Float, seed: Int = 7): IntArray {
        val random = Random(seed)
        val surface = FloatArray(SIZE * SIZE)
        val scaled = pixelsPerMm.coerceIn(6f, 30f)
        layFibres(surface, scaled, perMm2 = 80f, shortest = 0.3f, longest = 1.3f, thickness = 1f, random)
        // And a few strays that can be made out one by one
        layFibres(surface, scaled, perMm2 = 0.5f, shortest = 1f, longest = 3f, thickness = 1.6f, random)
        // The fibres are soft, and lie over and under one another
        val soft = blur(surface)
        val clouds = clouds(random)

        val across = FloatArray(SIZE * SIZE)
        val down = FloatArray(SIZE * SIZE)
        var sum = 0.0
        for (y in 0 until SIZE) for (x in 0 until SIZE) {
            val i = y * SIZE + x
            across[i] = soft[y * SIZE + ((x + 1) and MASK)] - soft[y * SIZE + ((x - 1) and MASK)]
            down[i] = soft[((y + 1) and MASK) * SIZE + x] - soft[((y - 1) and MASK) * SIZE + x]
            sum += across[i] * across[i] + down[i] * down[i]
        }
        // Whatever the screen's resolution, the surface is equally rough
        val scale = ROUGHNESS / sqrt(sum / (2.0 * SIZE * SIZE)).toFloat().coerceAtLeast(1e-6f)
        return IntArray(SIZE * SIZE) { i ->
            val red = (128f + across[i] * scale * 127f).roundToInt().coerceIn(1, 255)
            val green = (128f + down[i] * scale * 127f).roundToInt().coerceIn(1, 255)
            val blue = (clouds[i] * 255f).roundToInt().coerceIn(0, 255)
            (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
        }
    }

    private fun layFibres(
        surface: FloatArray,
        pixelsPerMm: Float,
        perMm2: Float,
        shortest: Float,
        longest: Float,
        thickness: Float,
        random: Random
    ) {
        val area = (SIZE / pixelsPerMm) * (SIZE / pixelsPerMm)
        repeat((area * perMm2).roundToInt()) {
            var x = random.nextFloat() * SIZE
            var y = random.nextFloat() * SIZE
            // They settle mostly the way the paper ran through the machine
            var angle = (random.nextFloat() - 0.5f) * PI.toFloat() * (0.35f + 0.65f * random.nextFloat())
            angle += PI.toFloat() / 2f
            val bend = (random.nextFloat() - 0.5f) * 1.7f / pixelsPerMm
            val length = (shortest + (longest - shortest) * random.nextFloat() * random.nextFloat()) * pixelsPerMm
            val height = thickness * (0.3f + 0.7f * random.nextFloat())
            val steps = length.roundToInt().coerceAtLeast(2)
            for (step in 0..steps) {
                // Thinner toward its ends
                val along = step / steps.toFloat()
                add(surface, x, y, height * sin(PI.toFloat() * along).coerceAtLeast(0.15f))
                x += cos(angle)
                y += sin(angle)
                angle += bend
            }
        }
    }

    private fun add(surface: FloatArray, x: Float, y: Float, amount: Float) {
        val left = floor(x).toInt()
        val top = floor(y).toInt()
        val u = x - left
        val v = y - top
        surface[(top and MASK) * SIZE + (left and MASK)] += amount * (1 - u) * (1 - v)
        surface[(top and MASK) * SIZE + ((left + 1) and MASK)] += amount * u * (1 - v)
        surface[((top + 1) and MASK) * SIZE + (left and MASK)] += amount * (1 - u) * v
        surface[((top + 1) and MASK) * SIZE + ((left + 1) and MASK)] += amount * u * v
    }

    private fun blur(source: FloatArray): FloatArray {
        val half = FloatArray(source.size)
        for (y in 0 until SIZE) for (x in 0 until SIZE) {
            half[y * SIZE + x] = 0.5f * source[y * SIZE + x] +
                0.25f * (source[y * SIZE + ((x + 1) and MASK)] + source[y * SIZE + ((x - 1) and MASK)])
        }
        val result = FloatArray(source.size)
        for (y in 0 until SIZE) for (x in 0 until SIZE) {
            result[y * SIZE + x] = 0.5f * half[y * SIZE + x] +
                0.25f * (half[((y + 1) and MASK) * SIZE + x] + half[((y - 1) and MASK) * SIZE + x])
        }
        return result
    }

    /** Smooth noise at a few sizes, from 0 to 1 around a half. */
    private fun clouds(random: Random): FloatArray {
        val result = FloatArray(SIZE * SIZE) { 0.5f }
        var cells = 16
        var strength = 0.22f
        repeat(4) {
            val corners = FloatArray(cells * cells) { random.nextFloat() - 0.5f }
            val cell = SIZE / cells
            for (y in 0 until SIZE) for (x in 0 until SIZE) {
                val cx = x / cell
                val cy = y / cell
                val u = smooth((x % cell) / cell.toFloat())
                val v = smooth((y % cell) / cell.toFloat())
                val right = (cx + 1) % cells
                val below = (cy + 1) % cells
                val top = corners[cy * cells + cx] * (1 - u) + corners[cy * cells + right] * u
                val bottom = corners[below * cells + cx] * (1 - u) + corners[below * cells + right] * u
                result[y * SIZE + x] += strength * 2f * (top * (1 - v) + bottom * v)
            }
            cells *= 2
            strength *= 0.75f
        }
        return result
    }

    private fun smooth(t: Float) = t * t * (3f - 2f * t)

    /** How far a typical slope is from level, where 1 is as steep as can be stored. */
    private const val ROUGHNESS = 0.25f
}
