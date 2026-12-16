package com.lrhsoft.shifterclone.data

import com.lrhsoft.shifterclone.model.Shift
import org.json.JSONArray
import org.json.JSONObject

/**
 * Serialización JSON de los turnos guardados en el DataStore (y, tal
 * cual, dentro de la copia de seguridad). Los campos nuevos se leen
 * con valor por defecto: un turno guardado antes de que existieran
 * (p. ej. sin «alarmToastEnabled») se lee como false, sin migración.
 */
internal object ShiftJson {

    fun toJson(shifts: List<Shift>): String {
        val arr = JSONArray()
        shifts.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("abbreviation", s.abbreviation)
                put("color", s.color)
                put("textColor", s.textColor)
                put("startHour", s.startHour)
                put("startMinute", s.startMinute)
                put("endHour", s.endHour)
                put("endMinute", s.endMinute)
                put("isRest", s.isRest)
                put("hourlyRate", s.hourlyRate)
                put("autoAlarm", s.autoAlarm)
                put("alarmHour", s.alarmHour)
                put("alarmMinute", s.alarmMinute)
                put("alarmDayBefore", s.alarmDayBefore)
                put("alarmToastEnabled", s.alarmToastEnabled)
            })
        }
        return arr.toString()
    }

    fun parse(json: String): List<Shift> {
        return try {
            val arr = JSONArray(json)
            val list = mutableListOf<Shift>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    Shift(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        abbreviation = o.getString("abbreviation"),
                        color = o.getLong("color"),
                        textColor = o.optLong("textColor", 0xFFFFFFFF),
                        startHour = if (o.has("startHour") && !o.isNull("startHour")) o.getInt("startHour") else null,
                        startMinute = if (o.has("startMinute") && !o.isNull("startMinute")) o.getInt("startMinute") else null,
                        endHour = if (o.has("endHour") && !o.isNull("endHour")) o.getInt("endHour") else null,
                        endMinute = if (o.has("endMinute") && !o.isNull("endMinute")) o.getInt("endMinute") else null,
                        isRest = o.optBoolean("isRest", false),
                        hourlyRate = if (o.has("hourlyRate") && !o.isNull("hourlyRate")) o.getDouble("hourlyRate") else null,
                        autoAlarm = o.optBoolean("autoAlarm", false),
                        alarmHour = if (o.has("alarmHour") && !o.isNull("alarmHour")) o.getInt("alarmHour") else null,
                        alarmMinute = if (o.has("alarmMinute") && !o.isNull("alarmMinute")) o.getInt("alarmMinute") else null,
                        alarmDayBefore = o.optBoolean("alarmDayBefore", false),
                        alarmToastEnabled = o.optBoolean("alarmToastEnabled", false)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }
}
