package com.lrhsoft.shifterclone.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupLogicTest {

    private fun sampleData(): Map<String, String> = linkedMapOf(
        "shifts" to """[{"id":"m","name":"Mañana","abbreviation":"M","color":123456,"textColor":4294967295,"startHour":7,"startMinute":0,"endHour":15,"endMinute":0,"isRest":false,"autoAlarm":true,"alarmHour":6,"alarmMinute":30,"alarmDayBefore":false},{"id":"l","name":"Libre","abbreviation":"L","color":654321,"isRest":true}]""",
        "assignments_by_center" to """{"Basurto":{"2026-12-14":{"year":2026,"month":12,"day":14,"shiftIds":["m"]},"2026-12-15":{"year":2026,"month":12,"day":15,"shiftIds":["m","l"]}},"Cruces":{"2026-12-16":{"year":2026,"month":12,"day":16,"shiftIds":["l"]}}}""",
        "notes" to """{"2026-12-14":{"year":2026,"month":12,"day":14,"text":"Revisión","alarmHour":8,"alarmMinute":0,"alarmDayBefore":false,"enabled":true}}""",
        "user_profile" to """{"category":"POLIVALENTE","group":"E","destinoLevel":14,"trienios":2,"hasTurnicidad":true,"horasNocheCompleta":10.0,"countNightShiftAsFullNight":true}""",
        "work_contracts" to """[{"id":"c1","name":"Contrato","startDate":"2026-09-01","endDate":"2027-08-31","center":"Basurto","hasTurnicidad":true,"notes":""}]""",
        "saved_patterns" to """[{"id":"p1","name":"Semana tipo","sequence":["m",null,"l"]}]""",
        "selected_center" to "Basurto",
        "center_names" to """["Basurto","Cruces","Sin nombre","Sin nombre","Sin nombre"]"""
    )

    private fun ok(result: BackupLogic.ParseResult): BackupLogic.Backup {
        assertTrue("se esperaba Ok y fue $result", result is BackupLogic.ParseResult.Ok)
        return (result as BackupLogic.ParseResult.Ok).backup
    }

    private fun error(result: BackupLogic.ParseResult): String {
        assertTrue("se esperaba Error y fue $result", result is BackupLogic.ParseResult.Error)
        return (result as BackupLogic.ParseResult.Error).message
    }

    @Test
    fun roundTripPreservesData() {
        val data = sampleData()
        val envelope = BackupLogic.buildEnvelope(data, "2026-12-16T15:30:00")
        val backup = ok(BackupLogic.parse(envelope))
        assertEquals("2026-12-16T15:30:00", backup.exportedAt)
        assertEquals(data.keys, backup.data.keys)
        // Semánticamente idéntico clave a clave (el orden JSON puede variar).
        for ((key, raw) in data) {
            if (key == "selected_center") {
                assertEquals(raw, backup.data[key])
            } else {
                assertEquals(
                    "clave $key",
                    JSONObject.wrap(JSONObject("{\"v\":$raw}").get("v")).toString(),
                    JSONObject.wrap(JSONObject("{\"v\":${backup.data[key]}}").get("v")).toString()
                )
            }
        }
        // Y una segunda vuelta es estable.
        val again = ok(BackupLogic.parse(BackupLogic.buildEnvelope(backup.data, "2026-12-17T09:00:00")))
        assertEquals(backup.data, again.data)
    }

    @Test
    fun countsForPreview() {
        val backup = ok(BackupLogic.parse(BackupLogic.buildEnvelope(sampleData(), "2026-12-16T15:30:00")))
        assertEquals(2, backup.counts.shifts)
        assertEquals(mapOf("Basurto" to 2, "Cruces" to 1), backup.counts.paintedDaysByCenter)
        assertEquals(3, backup.counts.paintedDays)
        assertEquals(1, backup.counts.notes)
        assertEquals(1, backup.counts.contracts)
        assertEquals(1, backup.counts.patterns)
        assertEquals(backup.counts, BackupLogic.countsOf(sampleData()))
    }

    @Test
    fun corruptFileRejected() {
        assertTrue(error(BackupLogic.parse("esto no es json")).contains("no es una copia"))
        assertTrue(error(BackupLogic.parse("")).contains("no es una copia"))
        assertTrue(error(BackupLogic.parse("[1,2,3]")).contains("no es una copia"))
    }

    @Test
    fun otherAppFileRejected() {
        val foreign = JSONObject()
            .put("app", "otra-app").put("version", 1).put("data", JSONObject())
            .toString()
        assertTrue(error(BackupLogic.parse(foreign)).contains("no es una copia"))
    }

    @Test
    fun futureVersionRejected() {
        val future = JSONObject()
            .put("app", "txandaka").put("version", 99).put("data", JSONObject())
            .toString()
        assertTrue(error(BackupLogic.parse(future)).contains("más nueva"))
    }

    @Test
    fun corruptKeyInsideEnvelopeRejected() {
        val envelope = JSONObject(BackupLogic.buildEnvelope(sampleData(), "2026-12-16T15:30:00"))
        // Turno sin id: los parsers del repositorio lo tragarían; aquí no.
        envelope.getJSONObject("data").getJSONArray("shifts").getJSONObject(0).remove("id")
        val message = error(BackupLogic.parse(envelope.toString()))
        assertTrue(message.contains("shifts"))

        val envelope2 = JSONObject(BackupLogic.buildEnvelope(sampleData(), "2026-12-16T15:30:00"))
        envelope2.getJSONObject("data").put("notes", JSONArray())
        assertTrue(error(BackupLogic.parse(envelope2.toString())).contains("notes"))

        val envelope3 = JSONObject(BackupLogic.buildEnvelope(sampleData(), "2026-12-16T15:30:00"))
        envelope3.getJSONObject("data").getJSONObject("user_profile").put("category", "INVENTADA")
        assertTrue(error(BackupLogic.parse(envelope3.toString())).contains("user_profile"))
    }

    @Test
    fun alarmToastFieldOldAndNewBackups() {
        // Copia antigua sin el campo: importa y se lee como false.
        val old = ok(BackupLogic.parse(BackupLogic.buildEnvelope(sampleData(), "2026-12-16T15:30:00")))
        assertFalse(ShiftJson.parse(old.data.getValue("shifts"))[0].alarmToastEnabled)

        // Copia nueva con el campo: ida y vuelta lo conserva.
        val data = sampleData().toMutableMap()
        data["shifts"] = JSONArray(data.getValue("shifts"))
            .also { it.getJSONObject(0).put("alarmToastEnabled", true) }
            .toString()
        val backup = ok(BackupLogic.parse(BackupLogic.buildEnvelope(data, "2026-12-16T15:30:00")))
        assertTrue(ShiftJson.parse(backup.data.getValue("shifts"))[0].alarmToastEnabled)
        val again = ok(BackupLogic.parse(BackupLogic.buildEnvelope(backup.data, "2026-12-17T09:00:00")))
        assertTrue(ShiftJson.parse(again.data.getValue("shifts"))[0].alarmToastEnabled)

        // Tipo incorrecto: rechazo estricto, sin importar nada.
        val bad = JSONObject(BackupLogic.buildEnvelope(sampleData(), "2026-12-16T15:30:00"))
        bad.getJSONObject("data").getJSONArray("shifts").getJSONObject(0)
            .put("alarmToastEnabled", "sí")
        assertTrue(error(BackupLogic.parse(bad.toString())).contains("alarmToastEnabled"))
    }

    @Test
    fun unknownKeysIgnoredAndAbsentKeysStayAbsent() {
        val envelope = JSONObject(BackupLogic.buildEnvelope(sampleData(), "2026-12-16T15:30:00"))
        envelope.getJSONObject("data").put("clave_futura", JSONObject().put("x", 1))
        envelope.getJSONObject("data").remove("saved_patterns")
        val backup = ok(BackupLogic.parse(envelope.toString()))
        assertTrue("clave_futura" !in backup.data)
        assertTrue("saved_patterns" !in backup.data)
        assertEquals(0, backup.counts.patterns)
    }
}
