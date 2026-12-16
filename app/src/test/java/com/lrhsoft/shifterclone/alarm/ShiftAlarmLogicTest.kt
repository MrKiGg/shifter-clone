package com.lrhsoft.shifterclone.alarm

import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.Shift
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ShiftAlarmLogicTest {

    private val manana = Shift(
        id = "m", name = "Mañana", abbreviation = "M", color = 0xFF4CAF50,
        startHour = 7, endHour = 15,
        autoAlarm = true, alarmHour = 6, alarmMinute = 30
    )
    private val nocheDiaAnterior = Shift(
        id = "n", name = "Noche", abbreviation = "N", color = 0xFF3F51B5,
        startHour = 23, endHour = 7,
        autoAlarm = true, alarmHour = 21, alarmMinute = 0, alarmDayBefore = true
    )
    private val libre = Shift(
        id = "l", name = "Libre", abbreviation = "L", color = 0xFF9E9E9E, isRest = true
    )

    @Test
    fun `alarma el mismo dia a la hora configurada`() {
        assertEquals(
            LocalDateTime.of(2026, 12, 15, 6, 30),
            ShiftAlarmLogic.alarmDateTime(LocalDate.of(2026, 12, 15), manana)
        )
    }

    @Test
    fun `alarma el dia anterior cruza mes y ano`() {
        assertEquals(
            LocalDateTime.of(2026, 12, 31, 21, 0),
            ShiftAlarmLogic.alarmDateTime(LocalDate.of(2027, 1, 1), nocheDiaAnterior)
        )
    }

    @Test
    fun `sin autoAlarm o sin hora no hay alarma`() {
        val date = LocalDate.of(2026, 12, 15)
        assertNull(ShiftAlarmLogic.alarmDateTime(date, libre))
        assertNull(ShiftAlarmLogic.alarmDateTime(date, manana.copy(autoAlarm = false)))
        assertNull(ShiftAlarmLogic.alarmDateTime(date, manana.copy(alarmHour = null)))
        assertNull(ShiftAlarmLogic.alarmDateTime(date, manana.copy(alarmMinute = null)))
    }

    @Test
    fun `plannedAlarms solo futuras dentro del horizonte y con clave estable`() {
        val now = LocalDateTime.of(2026, 12, 14, 12, 0)
        val assignments = mapOf(
            "2026-12-14" to DayAssignment(2026, 12, 14, listOf("m")), // hoy 06:30, pasada
            "2026-12-15" to DayAssignment(2026, 12, 15, listOf("m", "n")),
            "2026-12-16" to DayAssignment(2026, 12, 16, listOf("l")), // sin alarma
            "2027-12-15" to DayAssignment(2027, 12, 15, listOf("m"))  // fuera de horizonte
        )
        val planned = ShiftAlarmLogic.plannedAlarms(
            center = "Basurto",
            assignments = assignments,
            shifts = listOf(manana, nocheDiaAnterior, libre),
            now = now
        )
        assertEquals(2, planned.size)
        // Ordenadas por disparo: M del 15 a las 06:30, N del 15 (día anterior) el 14 a las 21:00 va antes
        assertEquals(LocalDateTime.of(2026, 12, 14, 21, 0), planned[0].triggerAt)
        assertEquals("shift|Basurto|2026-12-15|n", planned[0].key)
        assertEquals(LocalDateTime.of(2026, 12, 15, 6, 30), planned[1].triggerAt)
        assertEquals("shift|Basurto|2026-12-15|m", planned[1].key)
        assertTrue(planned.all { it.triggerAt.isAfter(now) })
    }

    @Test
    fun `toastLabel muestra el instante real de disparo`() {
        // 15 de diciembre de 2026 es martes; alarma el mismo día 06:30.
        val alarm = PlannedShiftAlarm(
            key = "shift|Basurto|2026-12-15|m",
            date = LocalDate.of(2026, 12, 15),
            shift = manana,
            triggerAt = LocalDateTime.of(2026, 12, 15, 6, 30)
        )
        assertEquals(
            "Alarma programada: martes 15 de diciembre, 06:30",
            ShiftAlarmLogic.toastLabel(alarm)
        )
        // Día anterior: el toast dice el día en que suena, no el del turno.
        val dayBefore = alarm.copy(
            date = LocalDate.of(2027, 1, 1),
            shift = nocheDiaAnterior,
            triggerAt = LocalDateTime.of(2026, 12, 31, 21, 0)
        )
        assertEquals(
            "Alarma programada: jueves 31 de diciembre, 21:00",
            ShiftAlarmLogic.toastLabel(dayBefore)
        )
    }

    @Test
    fun `aviso al pintar solo con alarma y opcion activadas`() {
        // Por defecto apagado: alarma sí, mensaje no.
        assertFalse(ShiftAlarmLogic.shouldShowAlarmToast(manana))
        assertTrue(
            ShiftAlarmLogic.shouldShowAlarmToast(manana.copy(alarmToastEnabled = true))
        )
        assertFalse(
            ShiftAlarmLogic.shouldShowAlarmToast(
                manana.copy(autoAlarm = false, alarmToastEnabled = true)
            )
        )
        assertFalse(ShiftAlarmLogic.shouldShowAlarmToast(libre.copy(alarmToastEnabled = true)))
    }

    @Test
    fun `asignaciones de turnos borrados se ignoran`() {
        val planned = ShiftAlarmLogic.plannedAlarms(
            center = "Cruces",
            assignments = mapOf("2026-12-20" to DayAssignment(2026, 12, 20, listOf("fantasma"))),
            shifts = listOf(manana),
            now = LocalDateTime.of(2026, 12, 14, 12, 0)
        )
        assertTrue(planned.isEmpty())
    }
}
