package com.lrhsoft.shifterclone.ui

import com.lrhsoft.shifterclone.ui.screens.MonthFlipLogic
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

    @Test
    fun `flip siguiente gira de 0 a 180 y anterior al reves`() {
        assertEquals(0f, MonthFlipLogic.angleDegrees(0f, 1), 0.001f)
        assertEquals(90f, MonthFlipLogic.angleDegrees(0.5f, 1), 0.001f)
        assertEquals(180f, MonthFlipLogic.angleDegrees(1f, 1), 0.001f)
        assertEquals(180f, MonthFlipLogic.angleDegrees(0f, -1), 0.001f)
        assertEquals(90f, MonthFlipLogic.angleDegrees(0.5f, -1), 0.001f)
        assertEquals(0f, MonthFlipLogic.angleDegrees(1f, -1), 0.001f)
    }

    @Test
    fun `reverso visible solo pasados los 90 grados`() {
        assertFalse(MonthFlipLogic.showBack(89f))
        assertFalse(MonthFlipLogic.showBack(90f))
        assertTrue(MonthFlipLogic.showBack(91f))
    }

    @Test
    fun `sombra e inclinacion maximas a mitad de giro`() {
        assertEquals(0f, MonthFlipLogic.shadowAlpha(0f), 0.001f)
        assertEquals(0.20f, MonthFlipLogic.shadowAlpha(0.5f), 0.001f)
        assertEquals(0f, MonthFlipLogic.shadowAlpha(1f), 0.001f)
        assertEquals(-1.1f, MonthFlipLogic.tiltDegrees(0.5f), 0.001f)
    }

    @Test
    fun `hoja se desvanece al salir y aparece al entrar`() {
        assertEquals(1f, MonthFlipLogic.sheetAlpha(0f, 1), 0.001f)
        assertEquals(1f, MonthFlipLogic.sheetAlpha(0.86f, 1), 0.001f)
        assertEquals(0f, MonthFlipLogic.sheetAlpha(1f, 1), 0.001f)
        assertEquals(0f, MonthFlipLogic.sheetAlpha(0f, -1), 0.001f)
        assertEquals(1f, MonthFlipLogic.sheetAlpha(0.14f, -1), 0.001f)
        assertEquals(1f, MonthFlipLogic.sheetAlpha(1f, -1), 0.001f)
    }

    @Test
    fun `cara impresa se oscurece hasta ir de canto`() {
        assertEquals(0f, MonthFlipLogic.frontShadeAlpha(0f), 0.001f)
        assertEquals(0.12f, MonthFlipLogic.frontShadeAlpha(90f), 0.001f)
        assertEquals(0.12f, MonthFlipLogic.frontShadeAlpha(180f), 0.001f)
    }
}
