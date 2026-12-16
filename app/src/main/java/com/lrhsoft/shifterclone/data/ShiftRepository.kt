package com.lrhsoft.shifterclone.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lrhsoft.shifterclone.model.CeladorCategory
import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.DayNote
import com.lrhsoft.shifterclone.model.PayGroup
import com.lrhsoft.shifterclone.model.SavedPattern
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.model.UserProfile
import com.lrhsoft.shifterclone.model.WorkContract
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "shifter_prefs")

class ShiftRepository(private val context: Context) {

    private val shiftsKey = stringPreferencesKey("shifts")
    private val assignmentsKey = stringPreferencesKey("assignments")
    private val notesKey = stringPreferencesKey("notes")
    private val profileKey = stringPreferencesKey("user_profile")
    private val contractsKey = stringPreferencesKey("work_contracts")
    private val patternsKey = stringPreferencesKey("saved_patterns")
    private val selectedCenterKey = stringPreferencesKey("selected_center")
    private val assignmentsByCenterKey = stringPreferencesKey("assignments_by_center")
    private val centerNamesKey = stringPreferencesKey("center_names")

    val shiftsFlow: Flow<List<Shift>> = context.dataStore.data.map { prefs ->
        val json = prefs[shiftsKey] ?: return@map Shift.DEFAULT_SHIFTS
        parseShifts(json).ifEmpty { Shift.DEFAULT_SHIFTS }
    }

    suspend fun ensureDefaults() {
        context.dataStore.edit { prefs ->
            if (prefs[shiftsKey].isNullOrBlank()) {
                prefs[shiftsKey] = shiftsToJson(Shift.DEFAULT_SHIFTS)
            }
        }
    }

    suspend fun saveShifts(shifts: List<Shift>) {
        context.dataStore.edit { prefs ->
            prefs[shiftsKey] = shiftsToJson(shifts)
        }
    }

    // La clave legacy "assignments" solo se lee como migración en
    // loadAssignmentsByCenter; todo lo demás va por centro.

    suspend fun setShiftOnDay(
        year: Int, month: Int, day: Int, shiftId: String?,
        replace: Boolean = true, center: String = "Basurto"
    ) {
        context.dataStore.edit { prefs ->
            val byCenter = loadAssignmentsByCenter(prefs).toMutableMap()
            val current = (byCenter[center] ?: emptyMap()).toMutableMap()
            applyShiftToMap(current, year, month, day, shiftId, replace)
            byCenter[center] = current
            prefs[assignmentsByCenterKey] = assignmentsByCenterToJson(byCenter)
        }
    }

    /**
     * Pinta un día suelto con la regla de dos turnos (ver DayPaintLogic):
     * añade el segundo, quita el ya pintado o sustituye el segundo.
     * La lectura y la escritura van en la misma edición de DataStore.
     */
    suspend fun toggleShiftOnDay(
        year: Int, month: Int, day: Int, shiftId: String,
        center: String = "Basurto"
    ) {
        context.dataStore.edit { prefs ->
            val byCenter = loadAssignmentsByCenter(prefs).toMutableMap()
            val current = (byCenter[center] ?: emptyMap()).toMutableMap()
            val key = DayAssignment.key(year, month, day)
            val next = DayPaintLogic.togglePaint(current[key]?.shiftIds.orEmpty(), shiftId)
            if (next.isEmpty()) current.remove(key)
            else current[key] = DayAssignment(year, month, day, next)
            byCenter[center] = current
            prefs[assignmentsByCenterKey] = assignmentsByCenterToJson(byCenter)
        }
    }

    suspend fun applyBulk(
        updates: Map<Triple<Int, Int, Int>, List<String>>,
        center: String = "Basurto"
    ) {
        context.dataStore.edit { prefs ->
            val byCenter = loadAssignmentsByCenter(prefs).toMutableMap()
            val current = (byCenter[center] ?: emptyMap()).toMutableMap()
            updates.forEach { (ymd, ids) ->
                val (year, month, day) = ymd
                val key = DayAssignment.key(year, month, day)
                if (ids.isEmpty()) current.remove(key)
                else current[key] = DayAssignment(year, month, day, ids)
            }
            byCenter[center] = current
            prefs[assignmentsByCenterKey] = assignmentsByCenterToJson(byCenter)
        }
    }

    private fun loadAssignmentsByCenter(prefs: Preferences): Map<String, Map<String, DayAssignment>> {
        val nested = prefs[assignmentsByCenterKey]
        if (!nested.isNullOrBlank()) return parseAssignmentsByCenter(nested)
        val legacy = prefs[assignmentsKey]
        if (legacy.isNullOrBlank()) return emptyMap()
        return mapOf("Basurto" to parseAssignments(legacy))
    }

    private fun applyShiftToMap(
        map: MutableMap<String, DayAssignment>,
        year: Int, month: Int, day: Int,
        shiftId: String?, replace: Boolean
    ) {
        val key = DayAssignment.key(year, month, day)
        if (shiftId == null) {
            map.remove(key)
            return
        }
        val existing = map[key]?.shiftIds?.toMutableList() ?: mutableListOf()
        if (replace) {
            map[key] = DayAssignment(year, month, day, listOf(shiftId))
        } else {
            if (!existing.contains(shiftId)) existing.add(shiftId)
            map[key] = DayAssignment(year, month, day, existing)
        }
    }

    val notesFlow: Flow<Map<String, DayNote>> = context.dataStore.data.map { prefs ->
        val json = prefs[notesKey] ?: return@map emptyMap()
        parseNotes(json)
    }

    suspend fun saveNote(note: DayNote) {
        context.dataStore.edit { prefs ->
            val current = parseNotes(prefs[notesKey] ?: "{}").toMutableMap()
            current[DayNote.key(note.year, note.month, note.day)] = note
            prefs[notesKey] = notesToJson(current)
        }
    }

    suspend fun deleteNote(year: Int, month: Int, day: Int) {
        context.dataStore.edit { prefs ->
            val current = parseNotes(prefs[notesKey] ?: "{}").toMutableMap()
            current.remove(DayNote.key(year, month, day))
            prefs[notesKey] = notesToJson(current)
        }
    }

    val profileFlow: Flow<UserProfile> = context.dataStore.data.map { prefs ->
        val json = prefs[profileKey] ?: return@map UserProfile()
        parseProfile(json)
    }

    suspend fun saveProfile(profile: UserProfile) {
        context.dataStore.edit { prefs ->
            prefs[profileKey] = profileToJson(profile)
        }
    }

    val contractsFlow: Flow<List<WorkContract>> = context.dataStore.data.map { prefs ->
        val json = prefs[contractsKey] ?: return@map emptyList()
        parseContracts(json)
    }

    suspend fun saveContracts(contracts: List<WorkContract>) {
        context.dataStore.edit { prefs ->
            prefs[contractsKey] = contractsToJson(contracts)
        }
    }

    val patternsFlow: Flow<List<SavedPattern>> = context.dataStore.data.map { prefs ->
        val json = prefs[patternsKey] ?: return@map emptyList()
        parsePatterns(json)
    }

    suspend fun savePatterns(patterns: List<SavedPattern>) {
        context.dataStore.edit { prefs ->
            prefs[patternsKey] = patternsToJson(patterns)
        }
    }

    val selectedCenterFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[selectedCenterKey]?.takeIf { it.isNotBlank() } ?: "Basurto"
    }

    suspend fun setSelectedCenter(center: String) {
        context.dataStore.edit { prefs ->
            prefs[selectedCenterKey] = center
        }
    }

    /** Nombres de los 5 slots de centro (estilo CALENDARIOS del original). */
    val centerNamesFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        parseCenterNames(prefs[centerNamesKey])
    }

    suspend fun saveCenterNames(names: List<String>) {
        context.dataStore.edit { prefs ->
            val normalized = normalizeCenterNames(names)
            prefs[centerNamesKey] = centerNamesToJson(normalized)
        }
    }

    /**
     * Renombra el slot [index] (0..4). Si era el centro seleccionado,
     * actualiza selectedCenter y migra las assignments a la nueva clave.
     */
    suspend fun renameCenter(index: Int, newName: String) {
        context.dataStore.edit { prefs ->
            val names = normalizeCenterNames(parseCenterNames(prefs[centerNamesKey])).toMutableList()
            if (index !in names.indices) return@edit
            val oldName = names[index]
            val trimmed = newName.trim().ifBlank { "Sin nombre" }
            if (oldName == trimmed) return@edit
            names[index] = trimmed
            prefs[centerNamesKey] = centerNamesToJson(names)

            val selected = prefs[selectedCenterKey]?.takeIf { it.isNotBlank() } ?: "Basurto"
            if (selected == oldName) {
                prefs[selectedCenterKey] = trimmed
            }

            val byCenter = loadAssignmentsByCenter(prefs).toMutableMap()
            if (byCenter.containsKey(oldName)) {
                val days = byCenter.remove(oldName) ?: emptyMap()
                val existing = byCenter[trimmed] ?: emptyMap()
                byCenter[trimmed] = existing + days
                prefs[assignmentsByCenterKey] = assignmentsByCenterToJson(byCenter)
            }
        }
    }

    private fun normalizeCenterNames(names: List<String>): List<String> {
        val defaults = listOf("Basurto", "Cruces", "Sin nombre", "Sin nombre", "Sin nombre")
        val out = MutableList(5) { i ->
            names.getOrNull(i)?.trim()?.takeIf { it.isNotEmpty() } ?: defaults[i]
        }
        if (names.isEmpty()) return defaults
        return out
    }

    private fun centerNamesToJson(names: List<String>): String {
        val arr = JSONArray()
        normalizeCenterNames(names).forEach { arr.put(it) }
        return arr.toString()
    }

    private fun parseCenterNames(json: String?): List<String> {
        if (json.isNullOrBlank()) {
            return listOf("Basurto", "Cruces", "Sin nombre", "Sin nombre", "Sin nombre")
        }
        return try {
            val arr = JSONArray(json)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) list.add(arr.getString(i))
            normalizeCenterNames(list)
        } catch (e: Exception) {
            listOf("Basurto", "Cruces", "Sin nombre", "Sin nombre", "Sin nombre")
        }
    }

    /** assignments por centro: Map<centro, Map<fechaKey, DayAssignment>> */
    val assignmentsByCenterFlow: Flow<Map<String, Map<String, DayAssignment>>> =
        context.dataStore.data.map { prefs ->
            val nested = prefs[assignmentsByCenterKey]
            if (!nested.isNullOrBlank()) {
                parseAssignmentsByCenter(nested)
            } else {
                val legacy = prefs[assignmentsKey]
                if (legacy.isNullOrBlank()) emptyMap()
                else mapOf("Basurto" to parseAssignments(legacy))
            }
        }

    private fun assignmentsByCenterToJson(map: Map<String, Map<String, DayAssignment>>): String {
        val root = JSONObject()
        map.forEach { (center, days) ->
            root.put(center, JSONObject().apply {
                days.forEach { (key, a) ->
                    put(key, JSONObject().apply {
                        put("year", a.year)
                        put("month", a.month)
                        put("day", a.day)
                        put("shiftIds", JSONArray(a.shiftIds))
                    })
                }
            })
        }
        return root.toString()
    }

    private fun parseAssignmentsByCenter(json: String): Map<String, Map<String, DayAssignment>> {
        return try {
            val root = JSONObject(json)
            val result = mutableMapOf<String, Map<String, DayAssignment>>()
            root.keys().forEach { center ->
                val dayObj = root.getJSONObject(center)
                val days = mutableMapOf<String, DayAssignment>()
                dayObj.keys().forEach { key ->
                    val o = dayObj.getJSONObject(key)
                    val ids = mutableListOf<String>()
                    val arr = o.getJSONArray("shiftIds")
                    for (i in 0 until arr.length()) ids.add(arr.getString(i))
                    days[key] = DayAssignment(o.getInt("year"), o.getInt("month"), o.getInt("day"), ids)
                }
                result[center] = days
            }
            result
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun shiftsToJson(shifts: List<Shift>): String {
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
            })
        }
        return arr.toString()
    }

    private fun parseShifts(json: String): List<Shift> {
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
                        alarmDayBefore = o.optBoolean("alarmDayBefore", false)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun assignmentsToJson(map: Map<String, DayAssignment>): String {
        val obj = JSONObject()
        map.forEach { (key, a) ->
            obj.put(key, JSONObject().apply {
                put("year", a.year)
                put("month", a.month)
                put("day", a.day)
                put("shiftIds", JSONArray(a.shiftIds))
            })
        }
        return obj.toString()
    }

    private fun parseAssignments(json: String): Map<String, DayAssignment> {
        return try {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, DayAssignment>()
            obj.keys().forEach { key ->
                val o = obj.getJSONObject(key)
                val ids = mutableListOf<String>()
                val arr = o.getJSONArray("shiftIds")
                for (i in 0 until arr.length()) ids.add(arr.getString(i))
                result[key] = DayAssignment(o.getInt("year"), o.getInt("month"), o.getInt("day"), ids)
            }
            result
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun notesToJson(map: Map<String, DayNote>): String {
        val obj = JSONObject()
        map.forEach { (key, n) ->
            obj.put(key, JSONObject().apply {
                put("year", n.year)
                put("month", n.month)
                put("day", n.day)
                put("text", n.text)
                put("alarmHour", n.alarmHour)
                put("alarmMinute", n.alarmMinute)
                put("alarmDayBefore", n.alarmDayBefore)
                put("enabled", n.enabled)
            })
        }
        return obj.toString()
    }

    private fun parseNotes(json: String): Map<String, DayNote> {
        return try {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, DayNote>()
            obj.keys().forEach { key ->
                val o = obj.getJSONObject(key)
                result[key] = DayNote(
                    year = o.getInt("year"),
                    month = o.getInt("month"),
                    day = o.getInt("day"),
                    text = o.optString("text", ""),
                    alarmHour = if (o.has("alarmHour") && !o.isNull("alarmHour")) o.getInt("alarmHour") else null,
                    alarmMinute = if (o.has("alarmMinute") && !o.isNull("alarmMinute")) o.getInt("alarmMinute") else null,
                    alarmDayBefore = o.optBoolean("alarmDayBefore", false),
                    enabled = o.optBoolean("enabled", true)
                )
            }
            result
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun profileToJson(p: UserProfile): String =
        JSONObject().apply {
            put("category", p.category.name)
            put("group", p.group.name)
            put("destinoLevel", p.destinoLevel)
            put("trienios", p.trienios)
            put("hasTurnicidad", p.hasTurnicidad)
            put("horasNocheCompleta", p.horasNocheCompleta)
            put("countNightShiftAsFullNight", p.countNightShiftAsFullNight)
        }.toString()

    private fun parseProfile(json: String): UserProfile {
        return try {
            val o = JSONObject(json)
            val cat = runCatching { CeladorCategory.valueOf(o.optString("category", CeladorCategory.POLIVALENTE.name)) }.getOrDefault(CeladorCategory.POLIVALENTE)
            val group = runCatching { PayGroup.valueOf(o.optString("group", PayGroup.E.name)) }.getOrDefault(PayGroup.E)
            UserProfile(
                category = cat,
                group = group,
                destinoLevel = o.optInt("destinoLevel", cat.destinoLevel),
                trienios = o.optInt("trienios", 0),
                hasTurnicidad = o.optBoolean("hasTurnicidad", true),
                horasNocheCompleta = o.optDouble("horasNocheCompleta", 10.0),
                countNightShiftAsFullNight = o.optBoolean("countNightShiftAsFullNight", true)
            )
        } catch (e: Exception) {
            UserProfile()
        }
    }

    private fun contractsToJson(list: List<WorkContract>): String {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("startDate", c.startDate)
                put("endDate", c.endDate)
                put("center", c.center)
                put("hasTurnicidad", c.hasTurnicidad)
                put("notes", c.notes)
            })
        }
        return arr.toString()
    }

    private fun parseContracts(json: String): List<WorkContract> {
        return try {
            val arr = JSONArray(json)
            val list = mutableListOf<WorkContract>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    WorkContract(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        startDate = o.getString("startDate"),
                        endDate = if (o.isNull("endDate") || !o.has("endDate")) null else o.getString("endDate").ifBlank { null },
                        center = o.optString("center", ""),
                        hasTurnicidad = o.optBoolean("hasTurnicidad", true),
                        notes = o.optString("notes", "")
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun patternsToJson(list: List<SavedPattern>): String {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                val seq = JSONArray()
                p.sequence.forEach { id -> if (id == null) seq.put(JSONObject.NULL) else seq.put(id) }
                put("sequence", seq)
            })
        }
        return arr.toString()
    }

    private fun parsePatterns(json: String): List<SavedPattern> {
        return try {
            val arr = JSONArray(json)
            val list = mutableListOf<SavedPattern>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val seqArr = o.getJSONArray("sequence")
                val seq = mutableListOf<String?>()
                for (j in 0 until seqArr.length()) {
                    if (seqArr.isNull(j)) seq.add(null) else seq.add(seqArr.getString(j))
                }
                list.add(SavedPattern(id = o.getString("id"), name = o.optString("name", "Patron"), sequence = seq))
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    // --- Copia de seguridad (ver BackupLogic y docs/BACKUP.md) ---------

    private fun backupKeys() = mapOf(
        "shifts" to shiftsKey,
        "assignments_by_center" to assignmentsByCenterKey,
        "notes" to notesKey,
        "user_profile" to profileKey,
        "work_contracts" to contractsKey,
        "saved_patterns" to patternsKey,
        "selected_center" to selectedCenterKey,
        "center_names" to centerNamesKey
    )

    /**
     * Foto completa de los datos para exportar. Siempre autocontenida:
     * lo que aún no se ha guardado nunca viaja con su valor por defecto
     * (turnos de fábrica, centros por defecto, listas vacías). La clave
     * legacy `assignments` no viaja: si es lo único que hay, se convierte
     * a `assignments_by_center` bajo Basurto, como hace la migración.
     */
    suspend fun snapshotBackupData(): Map<String, String> {
        val prefs = context.dataStore.data.first()
        val byCenter = prefs[assignmentsByCenterKey]?.takeIf { it.isNotBlank() }
            ?: prefs[assignmentsKey]?.takeIf { it.isNotBlank() }?.let { legacy ->
                JSONObject().put("Basurto", JSONObject(legacy)).toString()
            }
            ?: "{}"
        return linkedMapOf(
            "shifts" to (prefs[shiftsKey]?.takeIf { it.isNotBlank() }
                ?: shiftsToJson(Shift.DEFAULT_SHIFTS)),
            "assignments_by_center" to byCenter,
            "notes" to (prefs[notesKey]?.takeIf { it.isNotBlank() } ?: "{}"),
            "user_profile" to (prefs[profileKey]?.takeIf { it.isNotBlank() }
                ?: profileToJson(UserProfile())),
            "work_contracts" to (prefs[contractsKey]?.takeIf { it.isNotBlank() } ?: "[]"),
            "saved_patterns" to (prefs[patternsKey]?.takeIf { it.isNotBlank() } ?: "[]"),
            "selected_center" to (prefs[selectedCenterKey]?.takeIf { it.isNotBlank() }
                ?: "Basurto"),
            "center_names" to (prefs[centerNamesKey]?.takeIf { it.isNotBlank() }
                ?: centerNamesToJson(parseCenterNames(null)))
        )
    }

    /**
     * Sustituye todos los datos por los de una copia ya validada, en una
     * sola edición del DataStore. Una clave ausente en la copia se borra
     * (la app vuelve a su valor por defecto en esa clave) y la legacy
     * `assignments` se elimina para que no resucite como migración.
     */
    suspend fun applyBackupData(data: Map<String, String>) {
        context.dataStore.edit { prefs ->
            for ((name, key) in backupKeys()) {
                val value = data[name]
                if (value == null) prefs.remove(key) else prefs[key] = value
            }
            prefs.remove(assignmentsKey)
        }
    }
}
