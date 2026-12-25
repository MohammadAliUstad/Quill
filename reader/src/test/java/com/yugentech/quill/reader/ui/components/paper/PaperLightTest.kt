package com.yugentech.quill.reader.ui.components.paper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

class PaperLightTest {

    private fun seen(light: PageLight, peak: Float) = light.panel * peak * (1f - light.dim).pow(2.2f)

    @Test
    fun `a page looks as bright however the panel and the dimming share it`() {
        for (lux in listOf(0f, 5f, 60f, 300f, 900f)) {
            val plain = PaperLight.pageLight(lux, 0f, 1500f, steady = 0f)
            val half = PaperLight.pageLight(lux, 0f, 1500f, steady = 0.5f)
            val steady = PaperLight.pageLight(lux, 0f, 1500f, steady = 1f)
            assertEquals(0f, plain.dim, 0.0001f)
            assertEquals(seen(plain, 1500f), seen(half, 1500f), 0.05f)
            assertEquals(seen(plain, 1500f), seen(steady, 1500f), 0.05f)
        }
    }

    @Test
    fun `paper in an office gives off about 76 nits`() {
        assertEquals(76.4f, PaperLight.paperNits(300f, 0f), 0.5f)
        assertEquals(152.8f, PaperLight.paperNits(300f, 1f), 1f)
    }

    @Test
    fun `a page can be read in the dark`() {
        val light = PaperLight.pageLight(0f, -2.5f, 1500f, steady = 1f)
        assertTrue(seen(light, 1500f) >= 3f)
    }

    @Test
    fun `the lamp always shines on the page`() {
        val ways = listOf(-9.8f, -4f, 0f, 4f, 9.8f)
        for (x in ways) for (y in ways) for (z in ways) {
            val lamp = PaperLight.lamp(floatArrayOf(x, y, z))
            assertEquals(1f, sqrt(lamp[0] * lamp[0] + lamp[1] * lamp[1] + lamp[2] * lamp[2]), 0.001f)
            assertTrue(lamp[2] > 0.1f)
        }
    }

    @Test
    fun `candlelight comes with the dark`() {
        assertEquals(0f, PaperLight.candlelight(300f), 0f)
        assertEquals(0f, PaperLight.candlelight(20f), 0.001f)
        assertEquals(1f, PaperLight.candlelight(0f), 0f)
        assertTrue(PaperLight.candlelight(5f) in 0.3f..0.9f)
    }

    @Test
    fun `a flickering lamp doesn't change the page`() {
        val room = RoomLight()
        val first = room.follow(60f, 0.1f)
        val seen = List(200) { room.follow(if (it % 2 == 0) 52f else 70f, 0.1f) }
        assertTrue(seen.all { abs(it / first - 1f) < 0.02f })
    }

    @Test
    fun `a hand over the sensor doesn't either`() {
        val room = RoomLight()
        repeat(20) { room.follow(200f, 0.1f) }
        val seen = List(7) { room.follow(5f, 0.1f) } + List(20) { room.follow(200f, 0.1f) }
        assertTrue(seen.all { abs(it / 200f - 1f) < 0.02f })
    }

    @Test
    fun `the page follows the room, but not at once`() {
        val room = RoomLight()
        repeat(20) { room.follow(300f, 0.1f) }
        val soon = List(20) { room.follow(10f, 0.1f) }.last()
        val later = List(600) { room.follow(10f, 0.1f) }.last()
        assertTrue(soon > 100f)
        assertEquals(10f, later, 1f)
    }

    @Test
    fun `the grain repeats without a seam`() {
        val size = PaperGrain.SIZE
        val pixels = PaperGrain.pixels(14.4f)
        fun red(x: Int, y: Int) = pixels[y * size + x] shr 16 and 0xFF
        fun step(x: Int, next: Int) =
            (0 until size).sumOf { abs(red(x, it) - red(next, it)) } / size.toFloat()
        val inside = (100 until 900 step 50).map { step(it, it + 1) }.average()
        assertTrue(step(size - 1, 0) < inside * 1.3)
        val spread = sqrt(pixels.sumOf { ((it shr 16 and 0xFF) - 128.0).pow(2) } / pixels.size)
        assertTrue("$spread", spread in 20.0..40.0)
    }
}
