package com.lrhsoft.shifterclone.data

import com.lrhsoft.shifterclone.model.Shift
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShiftJsonTest {

    @Test
    fun `turno guardado sin alarmToastEnabled se lee como false`() {
        val legacy = """[{"id":"m","name":"Mañana","abbreviation":"M","color":123,
            "autoAlarm":true,"alarmHour":6,"alarmMinute":30}]"""
        val shifts = ShiftJson.parse(legacy)
        assertEquals(1, shifts.size)
        assertTrue(shifts[0].autoAlarm)
        assertFalse(shifts[0].alarmToastEnabled)
    }

    @Test
    fun `alarmToastEnabled se respeta y viaja en el JSON`() {
        val shift = Shift(
            id = "m", name = "Mañana", abbreviation = "M", color = 123,
            autoAlarm = true, alarmHour = 6, alarmMinute = 30,
            alarmToastEnabled = true
        )
        val json = ShiftJson.toJson(listOf(shift))
        assertTrue(json.contains("\"alarmToastEnabled\":true"))
        assertEquals(shift, ShiftJson.parse(json)[0])

        // Y apagado también se escribe explícito (false por defecto).
        val silent = ShiftJson.toJson(listOf(shift.copy(alarmToastEnabled = false)))
        assertTrue(silent.contains("\"alarmToastEnabled\":false"))
        assertFalse(ShiftJson.parse(silent)[0].alarmToastEnabled)
    }
}
