package com.lrhsoft.shifterclone.export

import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.Shift
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class IcsBuilderTest {

    private val manana = Shift(
        id = "m", name = "Mañana", abbreviation = "M", color = 0xFF4CAF50,
        startHour = 7, startMinute = 0, endHour = 15, endMinute = 0
    )
    private val noche = Shift(
        id = "n", name = "Noche", abbreviation = "N", color = 0xFF3F51B5,
        startHour = 23, startMinute = 0, endHour = 7, endMinute = 0
    )
    private val libre = Shift(
        id = "l", name = "Libre", abbreviation = "L", color = 0xFF9E9E9E, isRest = true
    )
    private val now = LocalDateTime.of(2026, 12, 14, 18, 0)

    @Test
    fun `genera un evento por turno con dos turnos el mismo dia`() {
        val ics = IcsBuilder.build(
            from = LocalDate.of(2026, 12, 15),
            to = LocalDate.of(2026, 12, 16),
            assignments = mapOf(
                "2026-12-15" to DayAssignment(2026, 12, 15, listOf("m", "n")),
                "2026-12-16" to DayAssignment(2026, 12, 16, listOf("l"))
            ),
            shifts = listOf(manana, noche, libre),
            now = now
        )
        assertTrue(ics.startsWith("BEGIN:VCALENDAR"))
        assertTrue(ics.trimEnd().endsWith("END:VCALENDAR"))
        assertEquals(2, ics.split("BEGIN:VEVENT").size - 1)
        assertTrue(ics.contains("DTSTART:20261215T070000"))
        assertTrue(ics.contains("DTEND:20261215T150000"))
        // La noche cruza medianoche: termina el 16 a las 07:00
        assertTrue(ics.contains("DTSTART:20261215T230000"))
        assertTrue(ics.contains("DTEND:20261216T070000"))
        // El descanso no se exporta por defecto
        assertFalse(ics.contains("Libre"))
        assertTrue(ics.contains("DTSTAMP:20261214T180000Z"))
    }

    @Test
    fun `includeRest exporta descansos como todo el dia`() {
        val ics = IcsBuilder.build(
            from = LocalDate.of(2026, 12, 16),
            to = LocalDate.of(2026, 12, 16),
            assignments = mapOf("2026-12-16" to DayAssignment(2026, 12, 16, listOf("l"))),
            shifts = listOf(libre),
            includeRest = true,
            now = now
        )
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20261216"))
        assertTrue(ics.contains("DTEND;VALUE=DATE:20261217"))
    }

    @Test
    fun `rango sin turnos produce calendario vacio valido`() {
        val ics = IcsBuilder.build(
            from = LocalDate.of(2026, 12, 1),
            to = LocalDate.of(2026, 12, 31),
            assignments = emptyMap(),
            shifts = listOf(manana),
            now = now
        )
        assertFalse(ics.contains("BEGIN:VEVENT"))
        assertTrue(ics.contains("END:VCALENDAR"))
    }
}
