package com.lrhsoft.shifterclone.data

import com.lrhsoft.shifterclone.model.CeladorCategory
import com.lrhsoft.shifterclone.model.PayGroup
import org.json.JSONArray
import org.json.JSONObject

/**
 * Copia de seguridad (opción A): sobre JSON versionado con las claves
 * del DataStore `shifter_prefs`. Lógica pura y testeable en JVM:
 * construir el sobre, validarlo entero antes de tocar nada y contar
 * lo que trae para la vista previa.
 *
 * Formato v1: {"app":"txandaka","version":1,"exportedAt":"…","data":{…}}
 * Dentro de `data`, cada clave lleva su valor ya como JSON (objeto o
 * lista), salvo `selected_center`, que es texto. Ver docs/BACKUP.md.
 */
object BackupLogic {

    const val APP_ID = "txandaka"
    const val FORMAT_VERSION = 1

    /** Claves que viajan en la copia, en orden estable. */
    val KEYS = listOf(
        "shifts",
        "assignments_by_center",
        "notes",
        "user_profile",
        "work_contracts",
        "saved_patterns",
        "selected_center",
        "center_names"
    )

    data class Backup(
        val exportedAt: String,
        /** Valores crudos listos para escribir en el DataStore. */
        val data: Map<String, String>,
        val counts: Counts
    )

    data class Counts(
        val shifts: Int = 0,
        val paintedDaysByCenter: Map<String, Int> = emptyMap(),
        val notes: Int = 0,
        val contracts: Int = 0,
        val patterns: Int = 0
    ) {
        val paintedDays: Int get() = paintedDaysByCenter.values.sum()
    }

    sealed class ParseResult {
        data class Ok(val backup: Backup) : ParseResult()
        data class Error(val message: String) : ParseResult()
    }

    /**
     * Construye el sobre desde los valores crudos del DataStore.
     * Las claves ausentes no viajan; al importar, una clave ausente
     * se limpia (sustitución completa, ver docs/BACKUP.md).
     */
    fun buildEnvelope(data: Map<String, String>, exportedAt: String): String {
        val dataObj = JSONObject()
        for (key in KEYS) {
            val raw = data[key] ?: continue
            if (key == "selected_center") {
                dataObj.put(key, raw)
            } else {
                dataObj.put(key, parseJsonValue(raw))
            }
        }
        return JSONObject()
            .put("app", APP_ID)
            .put("version", FORMAT_VERSION)
            .put("exportedAt", exportedAt)
            .put("data", dataObj)
            .toString(2)
    }

    /**
     * Valida el fichero entero: sobre, app, versión y cada clave con
     * las mismas exigencias que los parsers del repositorio, pero en
     * estricto (ellos tragan errores y devuelven vacío; aquí un dato
     * corrupto rechaza la copia sin tocar nada).
     */
    fun parse(text: String): ParseResult {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            return ParseResult.Error(
                "Ese fichero no es una copia de Txandaka: no se puede leer como JSON."
            )
        }
        if (root.optString("app") != APP_ID) {
            return ParseResult.Error(
                "Ese fichero no es una copia de Txandaka."
            )
        }
        if (!root.has("version") || root.isNull("version")) {
            return ParseResult.Error("La copia no indica su versión de formato.")
        }
        val version = root.optInt("version", -1)
        if (version != FORMAT_VERSION) {
            return ParseResult.Error(
                if (version > FORMAT_VERSION) {
                    "La copia es de una versión más nueva de Txandaka " +
                        "(formato $version) y esta app no sabe leerla todavía."
                } else {
                    "La copia tiene una versión de formato no válida ($version)."
                }
            )
        }
        val dataObj = root.optJSONObject("data")
            ?: return ParseResult.Error("La copia no contiene datos.")

        val data = mutableMapOf<String, String>()
        return try {
            for (key in KEYS) {
                if (!dataObj.has(key) || dataObj.isNull(key)) continue
                data[key] = validateAndNormalize(key, dataObj.get(key))
            }
            ParseResult.Ok(
                Backup(
                    exportedAt = root.optString("exportedAt", ""),
                    data = data,
                    counts = countsOf(data)
                )
            )
            // Claves desconocidas dentro de data: se ignoran a propósito
            // (compatibilidad hacia adelante dentro de la versión 1).
        } catch (e: BackupFormatException) {
            ParseResult.Error(e.message ?: "La copia está dañada.")
        }
    }

    /** Conteos de un conjunto de valores crudos ya validado. */
    fun countsOf(data: Map<String, String>): Counts {
        fun arraySize(key: String): Int =
            data[key]?.let { runCatching { JSONArray(it).length() }.getOrDefault(0) } ?: 0

        val painted = mutableMapOf<String, Int>()
        data["assignments_by_center"]?.let { raw ->
            runCatching {
                val root = JSONObject(raw)
                root.keys().forEach { center ->
                    painted[center] = root.getJSONObject(center).length()
                }
            }
        }
        val notes = data["notes"]?.let {
            runCatching { JSONObject(it).length() }.getOrDefault(0)
        } ?: 0
        return Counts(
            shifts = arraySize("shifts"),
            paintedDaysByCenter = painted,
            notes = notes,
            contracts = arraySize("work_contracts"),
            patterns = arraySize("saved_patterns")
        )
    }

    class BackupFormatException(message: String) : Exception(message)

    private fun fail(key: String, detail: String): Nothing =
        throw BackupFormatException("La copia está dañada en «$key»: $detail.")

    private fun parseJsonValue(raw: String): Any {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("{") -> JSONObject(trimmed)
            trimmed.startsWith("[") -> JSONArray(trimmed)
            else -> raw
        }
    }

    /** Valida una clave y devuelve su valor crudo para el DataStore. */
    private fun validateAndNormalize(key: String, value: Any): String = when (key) {
        "shifts" -> validateShifts(key, value).toString()
        "assignments_by_center" -> validateAssignments(key, value).toString()
        "notes" -> validateNotes(key, value).toString()
        "user_profile" -> validateProfile(key, value).toString()
        "work_contracts" -> validateContracts(key, value).toString()
        "saved_patterns" -> validatePatterns(key, value).toString()
        "center_names" -> validateCenterNames(key, value).toString()
        "selected_center" -> {
            val center = value as? String
            if (center.isNullOrBlank()) fail(key, "el centro seleccionado está vacío")
            center
        }
        else -> value.toString()
    }

    private fun asArray(key: String, value: Any): JSONArray =
        value as? JSONArray ?: fail(key, "se esperaba una lista")

    private fun asObject(key: String, value: Any): JSONObject =
        value as? JSONObject ?: fail(key, "se esperaba un objeto")

    private fun requireString(key: String, obj: JSONObject, field: String) {
        if (!obj.has(field) || obj.isNull(field) || obj.opt(field) !is String) {
            fail(key, "falta el campo «$field» o no es texto")
        }
    }

    private fun requireNumber(key: String, obj: JSONObject, field: String) {
        if (!obj.has(field) || obj.isNull(field) || obj.opt(field) !is Number) {
            fail(key, "falta el campo «$field» o no es un número")
        }
    }

    private fun optionalNumberOrNull(key: String, obj: JSONObject, field: String) {
        if (obj.has(field) && !obj.isNull(field) && obj.opt(field) !is Number) {
            fail(key, "el campo «$field» no es un número")
        }
    }

    private fun optionalBoolean(key: String, obj: JSONObject, field: String) {
        if (obj.has(field) && !obj.isNull(field) && obj.opt(field) !is Boolean) {
            fail(key, "el campo «$field» no es verdadero/falso")
        }
    }

    private fun validateShifts(key: String, value: Any): JSONArray {
        val arr = asArray(key, value)
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: fail(key, "el turno ${i + 1} no es un objeto")
            requireString(key, o, "id")
            requireString(key, o, "name")
            requireString(key, o, "abbreviation")
            requireNumber(key, o, "color")
            listOf(
                "textColor", "startHour", "startMinute", "endHour", "endMinute",
                "hourlyRate", "alarmHour", "alarmMinute"
            ).forEach { optionalNumberOrNull(key, o, it) }
            // Copias antiguas sin el campo: vale (se lee como false).
            optionalBoolean(key, o, "alarmToastEnabled")
        }
        return arr
    }

    private fun validateAssignments(key: String, value: Any): JSONObject {
        val root = asObject(key, value)
        root.keys().forEach { center ->
            val days = root.optJSONObject(center)
                ?: fail(key, "los días de «$center» no son un objeto")
            days.keys().forEach { dayKey ->
                val o = days.optJSONObject(dayKey)
                    ?: fail(key, "el día $dayKey de «$center» no es un objeto")
                requireNumber(key, o, "year")
                requireNumber(key, o, "month")
                requireNumber(key, o, "day")
                val ids = o.optJSONArray("shiftIds")
                    ?: fail(key, "el día $dayKey de «$center» no trae turnos")
                for (i in 0 until ids.length()) {
                    if (ids.opt(i) !is String) {
                        fail(key, "un turno del día $dayKey de «$center» no es texto")
                    }
                }
            }
        }
        return root
    }

    private fun validateNotes(key: String, value: Any): JSONObject {
        val root = asObject(key, value)
        root.keys().forEach { dayKey ->
            val o = root.optJSONObject(dayKey)
                ?: fail(key, "la nota de $dayKey no es un objeto")
            requireNumber(key, o, "year")
            requireNumber(key, o, "month")
            requireNumber(key, o, "day")
            if (o.has("text") && !o.isNull("text") && o.opt("text") !is String) {
                fail(key, "el texto de la nota de $dayKey no es texto")
            }
            listOf("alarmHour", "alarmMinute").forEach {
                optionalNumberOrNull(key, o, it)
            }
        }
        return root
    }

    private fun validateProfile(key: String, value: Any): JSONObject {
        val o = asObject(key, value)
        if (o.has("category") && !o.isNull("category")) {
            val category = o.opt("category") as? String
                ?: fail(key, "la categoría no es texto")
            if (CeladorCategory.entries.none { it.name == category }) {
                fail(key, "categoría desconocida «$category»")
            }
        }
        if (o.has("group") && !o.isNull("group")) {
            val group = o.opt("group") as? String
                ?: fail(key, "el grupo no es texto")
            if (PayGroup.entries.none { it.name == group }) {
                fail(key, "grupo desconocido «$group»")
            }
        }
        listOf("destinoLevel", "trienios", "horasNocheCompleta").forEach {
            optionalNumberOrNull(key, o, it)
        }
        return o
    }

    private fun validateContracts(key: String, value: Any): JSONArray {
        val arr = asArray(key, value)
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i)
                ?: fail(key, "el contrato ${i + 1} no es un objeto")
            requireString(key, o, "id")
            requireString(key, o, "name")
            requireString(key, o, "startDate")
            if (o.has("endDate") && !o.isNull("endDate") && o.opt("endDate") !is String) {
                fail(key, "la fecha de fin del contrato ${i + 1} no es texto")
            }
        }
        return arr
    }

    private fun validatePatterns(key: String, value: Any): JSONArray {
        val arr = asArray(key, value)
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i)
                ?: fail(key, "el patrón ${i + 1} no es un objeto")
            requireString(key, o, "id")
            val sequence = o.optJSONArray("sequence")
                ?: fail(key, "el patrón ${i + 1} no trae secuencia")
            for (j in 0 until sequence.length()) {
                if (!sequence.isNull(j) && sequence.opt(j) !is String) {
                    fail(key, "un paso del patrón ${i + 1} no es texto")
                }
            }
        }
        return arr
    }

    private fun validateCenterNames(key: String, value: Any): JSONArray {
        val arr = asArray(key, value)
        for (i in 0 until arr.length()) {
            if (arr.opt(i) !is String) fail(key, "un nombre de centro no es texto")
        }
        return arr
    }
}
