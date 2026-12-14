package com.lrhsoft.shifterclone.data

/**
 * Regla de pintado de un día suelto (máximo dos turnos por día).
 *
 * - Día vacío: pone el turno.
 * - Un turno distinto: añade el segundo.
 * - El turno ya está (solo o acompañado): lo quita, conservando el otro.
 * - Dos turnos y se pinta un tercero distinto: sustituye el segundo.
 *
 * Rango y patrón no pasan por aquí: siguen reemplazando el día entero.
 * Borrar (goma) tampoco: limpia el día.
 */
object DayPaintLogic {

    const val MAX_SHIFTS_PER_DAY = 2

    fun togglePaint(existing: List<String>, shiftId: String): List<String> {
        val current = existing.distinct().take(MAX_SHIFTS_PER_DAY)
        return when {
            shiftId in current -> current - shiftId
            current.size < MAX_SHIFTS_PER_DAY -> current + shiftId
            else -> listOf(current[0], shiftId)
        }
    }
}
