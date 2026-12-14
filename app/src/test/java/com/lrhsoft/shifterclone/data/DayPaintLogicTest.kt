package com.lrhsoft.shifterclone.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DayPaintLogicTest {

    @Test
    fun `dia vacio pone el turno`() {
        assertEquals(listOf("M"), DayPaintLogic.togglePaint(emptyList(), "M"))
    }

    @Test
    fun `un turno distinto anade el segundo`() {
        assertEquals(listOf("M", "T"), DayPaintLogic.togglePaint(listOf("M"), "T"))
    }

    @Test
    fun `pintar el unico turno lo quita`() {
        assertEquals(emptyList<String>(), DayPaintLogic.togglePaint(listOf("M"), "M"))
    }

    @Test
    fun `pintar uno de dos lo quita y conserva el otro`() {
        assertEquals(listOf("T"), DayPaintLogic.togglePaint(listOf("M", "T"), "M"))
        assertEquals(listOf("M"), DayPaintLogic.togglePaint(listOf("M", "T"), "T"))
    }

    @Test
    fun `tercer turno distinto sustituye el segundo`() {
        assertEquals(listOf("M", "N"), DayPaintLogic.togglePaint(listOf("M", "T"), "N"))
    }

    @Test
    fun `nunca mas de dos aunque el dato venga sucio`() {
        assertEquals(listOf("M", "N"), DayPaintLogic.togglePaint(listOf("M", "T", "L"), "N"))
        // Duplicado colapsa a uno y el toggle lo quita: queda vacío.
        assertEquals(emptyList<String>(), DayPaintLogic.togglePaint(listOf("M", "M"), "M"))
    }
}
