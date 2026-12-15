package com.lrhsoft.shifterclone.ui

import com.lrhsoft.shifterclone.ui.screens.MonthTransitionLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthTransitionLogicTest {

    @Test
    fun `direccion segun signo del arrastre`() {
        assertEquals(1, MonthTransitionLogic.directionFor(-0.2f))
        assertEquals(-1, MonthTransitionLogic.directionFor(0.2f))
        assertEquals(0, MonthTransitionLogic.directionFor(0f))
    }

    @Test
    fun `soltar pasado el umbral completa en ambas direcciones`() {
        assertTrue(MonthTransitionLogic.shouldComplete(-0.30f, 0f))
        assertTrue(MonthTransitionLogic.shouldComplete(0.45f, 0f))
    }

    @Test
    fun `soltar antes del umbral sin velocidad vuelve`() {
        assertFalse(MonthTransitionLogic.shouldComplete(-0.29f, 0f))
        assertFalse(MonthTransitionLogic.shouldComplete(0.10f, 0.2f))
        assertFalse(MonthTransitionLogic.shouldComplete(0f, 3f))
    }

    @Test
    fun `fling en la direccion del arrastre completa aunque sea corto`() {
        assertTrue(MonthTransitionLogic.shouldComplete(-0.08f, -1.5f))
        assertTrue(MonthTransitionLogic.shouldComplete(0.08f, 1.5f))
    }

    @Test
    fun `fling en contra devuelve aunque se pasara el umbral`() {
        assertFalse(MonthTransitionLogic.shouldComplete(-0.50f, 1.5f))
        assertFalse(MonthTransitionLogic.shouldComplete(0.50f, -1.5f))
    }

    @Test
    fun `transformaciones en reposo y al completar`() {
        assertEquals(1f, MonthTransitionLogic.currentScale(0f), 0.001f)
        assertEquals(1f, MonthTransitionLogic.currentAlpha(0f), 0.001f)
        assertEquals(0.96f, MonthTransitionLogic.currentScale(-1f), 0.001f)
        assertEquals(0.80f, MonthTransitionLogic.currentAlpha(1f), 0.001f)
        assertEquals(0.96f, MonthTransitionLogic.incomingScale(0f), 0.001f)
        assertEquals(0.60f, MonthTransitionLogic.incomingAlpha(0f), 0.001f)
        assertEquals(1f, MonthTransitionLogic.incomingScale(-1f), 0.001f)
        assertEquals(1f, MonthTransitionLogic.incomingAlpha(1f), 0.001f)
    }

    @Test
    fun `parallax del entrante entra desde el lado correcto y aterriza a cero`() {
        // Mes siguiente: entra desde la derecha, desplazado solo el 35%.
        assertEquals(0.35f, MonthTransitionLogic.incomingTranslation(-0.001f), 0.01f)
        assertEquals(0.35f * 0.55f, MonthTransitionLogic.incomingTranslation(-0.45f), 0.001f)
        assertEquals(0f, MonthTransitionLogic.incomingTranslation(-1f), 0.001f)
        // Mes anterior: espejo desde la izquierda.
        assertEquals(-0.35f * 0.55f, MonthTransitionLogic.incomingTranslation(0.45f), 0.001f)
        assertEquals(0f, MonthTransitionLogic.incomingTranslation(1f), 0.001f)
    }
}
