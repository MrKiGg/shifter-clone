package com.lrhsoft.shifterclone.ui

import com.lrhsoft.shifterclone.ui.components.SpiralBindingLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpiralBindingLogicTest {

    @Test
    fun `anillas segun ancho, entre 9 y 13`() {
        assertEquals(9, SpiralBindingLogic.ringCount(320f))
        assertEquals(12, SpiralBindingLogic.ringCount(412f))
        assertEquals(13, SpiralBindingLogic.ringCount(600f))
    }

    @Test
    fun `centros repartidos con margen y separacion regular`() {
        val centers = SpiralBindingLogic.ringCentersDp(412f)
        assertEquals(12, centers.size)
        assertEquals(22f, centers.first(), 0.01f)
        assertEquals(390f, centers.last(), 0.01f)
        val gaps = centers.zipWithNext { a, b -> b - a }
        assertTrue(gaps.all { it in 30f..38f })
    }
}
