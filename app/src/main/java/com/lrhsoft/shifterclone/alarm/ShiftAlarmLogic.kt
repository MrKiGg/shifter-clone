package com.lrhsoft.shifterclone.alarm

import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.Shift
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Una alarma de turno ya resuelta: cuándo suena y con qué clave se programa/cancela. */
data class PlannedShiftAlarm(
    val key: String,
    val date: LocalDate,
    val shift: Shift,
    val triggerAt: LocalDateTime
)

/**
 * Lógica pura de las alarmas automáticas por turno (sin Android),
 * para poder probarla en tests JVM.
 */
object ShiftAlarmLogic {

    /** Solo se programan las alarmas próximas; al abrir la app o reiniciar se re-sincroniza. */
    const val HORIZON_DAYS = 90L

    /**
     * Momento en que debe sonar la alarma de [shift] asignado el día [date],
     * o null si el turno no tiene alarma automática configurada.
     */
    fun alarmDateTime(date: LocalDate, shift: Shift): LocalDateTime? {
        if (!shift.autoAlarm) return null
        val hour = shift.alarmHour ?: return null
        val minute = shift.alarmMinute ?: return null
        val alarmDate = if (shift.alarmDayBefore) date.minusDays(1) else date
        return LocalDateTime.of(
            alarmDate.year, alarmDate.monthValue, alarmDate.dayOfMonth,
            hour.coerceIn(0, 23), minute.coerceIn(0, 59)
        )
    }

    /** Clave estable por centro/día/turno: programar y cancelar usan la misma. */
    fun alarmKey(center: String, date: LocalDate, shiftId: String): String =
        "shift|$center|${date.year}-${date.monthValue}-${date.dayOfMonth}|$shiftId"

    /**
     * Alarmas que deberían estar programadas para el centro [center]:
     * futuras y dentro del horizonte. Todo lo demás debe cancelarse.
     */
    fun plannedAlarms(
        center: String,
        assignments: Map<String, DayAssignment>,
        shifts: List<Shift>,
        now: LocalDateTime = LocalDateTime.now()
    ): List<PlannedShiftAlarm> {
        val shiftMap = shifts.associateBy { it.id }
        val limit = now.plusDays(HORIZON_DAYS)
        val planned = mutableListOf<PlannedShiftAlarm>()
        for (assignment in assignments.values) {
            val date = runCatching {
                LocalDate.of(assignment.year, assignment.month, assignment.day)
            }.getOrNull() ?: continue
            for (shiftId in assignment.shiftIds) {
                val shift = shiftMap[shiftId] ?: continue
                val trigger = alarmDateTime(date, shift) ?: continue
                if (trigger.isAfter(now) && !trigger.isAfter(limit)) {
                    planned += PlannedShiftAlarm(
                        key = alarmKey(center, date, shiftId),
                        date = date,
                        shift = shift,
                        triggerAt = trigger
                    )
                }
            }
        }
        return planned.sortedBy { it.triggerAt }
    }

    /**
     * ¿Mostrar el mensaje «Alarma programada: …» de este turno? Solo si
     * tiene alarma automática y el aviso está activado en su editor
     * (por defecto no: la alarma se programa igual, en silencio).
     */
    fun shouldShowAlarmToast(shift: Shift): Boolean =
        shift.autoAlarm && shift.alarmToastEnabled

    /**
     * Texto de confirmación para el usuario con el instante real en que
     * sonará la alarma (p. ej. «Alarma programada: martes 15 de
     * diciembre, 06:30»). Permite verificar sin esperar a que suene.
     */
    fun toastLabel(alarm: PlannedShiftAlarm): String {
        val day = alarm.triggerAt.format(
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es", "ES"))
        )
        val time = alarm.triggerAt.format(DateTimeFormatter.ofPattern("HH:mm"))
        return "Alarma programada: $day, $time"
    }
}
