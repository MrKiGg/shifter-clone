package com.lrhsoft.shifterclone.widget

import android.content.Context
import com.lrhsoft.shifterclone.data.ShiftRepository
import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.DayNote
import com.lrhsoft.shifterclone.model.Shift
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

data class WidgetSnapshot(
    val shifts: List<Shift>,
    val assignments: Map<String, DayAssignment>,
    val notes: Map<String, DayNote> = emptyMap(),
    val center: String = ""
) {
    private val shiftMap by lazy { shifts.associateBy { it.id } }

    fun shiftsFor(date: LocalDate): List<Shift> {
        val key = "${date.year}-${date.monthValue}-${date.dayOfMonth}"
        val ids = assignments[key]?.shiftIds.orEmpty()
        return ids.mapNotNull { shiftMap[it] }
    }

    fun labelFor(date: LocalDate): String {
        val list = shiftsFor(date)
        return if (list.isEmpty()) "\u2014" else list.joinToString("+") { it.abbreviation }
    }

    fun colorFor(date: LocalDate): Long? =
        shiftsFor(date).firstOrNull()?.color

    fun noteFor(date: LocalDate): DayNote? =
        notes["${date.year}-${date.monthValue}-${date.dayOfMonth}"]
            ?.takeIf { it.hasText || it.hasAlarm }

    /**
     * Próximo día con turno de trabajo (no descanso) en los
     * próximos 14 días, para el widget de hoy. Solo lectura de los
     * datos ya cargados por centro.
     */
    fun nextWorkShift(from: LocalDate): Pair<LocalDate, Shift>? {
        for (offset in 1..14) {
            val date = from.plusDays(offset.toLong())
            val shift = shiftsFor(date).firstOrNull { !it.isRest }
            if (shift != null) return date to shift
        }
        return null
    }
}

object WidgetDataLoader {
    suspend fun load(context: Context): WidgetSnapshot {
        val repo = ShiftRepository(context.applicationContext)
        val shifts = repo.shiftsFlow.first()
        // Los turnos se guardan por centro (assignments_by_center); la clave
        // legacy "assignments" ya no se escribe y dejaba los widgets viejos.
        val center = repo.selectedCenterFlow.first()
        val assignments = repo.assignmentsByCenterFlow.first()[center] ?: emptyMap()
        val notes = repo.notesFlow.first()
        return WidgetSnapshot(shifts, assignments, notes, center)
    }
}

fun weekDaysAround(today: LocalDate = LocalDate.now()): List<LocalDate> {
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return (0..6).map { monday.plusDays(it.toLong()) }
}

fun monthCells(yearMonth: YearMonth): List<LocalDate?> {
    val first = yearMonth.atDay(1)
    val startOffset = (first.dayOfWeek.value - 1) % 7
    val cells = mutableListOf<LocalDate?>()
    val prev = yearMonth.minusMonths(1)
    val daysInPrev = prev.lengthOfMonth()
    for (i in startOffset downTo 1) {
        cells.add(prev.atDay(daysInPrev - i + 1))
    }
    for (d in 1..yearMonth.lengthOfMonth()) {
        cells.add(yearMonth.atDay(d))
    }
    val remaining = (7 - cells.size % 7) % 7
    for (d in 1..remaining) {
        cells.add(yearMonth.plusMonths(1).atDay(d))
    }
    return cells
}
