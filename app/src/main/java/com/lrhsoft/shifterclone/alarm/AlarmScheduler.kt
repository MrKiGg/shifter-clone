package com.lrhsoft.shifterclone.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.DayNote
import com.lrhsoft.shifterclone.model.Shift
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Programa las alarmas de notas y las automáticas por turno.
 *
 * Sin permiso de alarma exacta (Android 12+) se cae a alarma inexacta
 * con setAndAllowWhileIdle: suena cerca de la hora, no se pierde.
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** True si el sistema deja programar alarmas exactas ahora mismo. */
    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    // --- Notas -----------------------------------------------------------

    fun schedule(note: DayNote) {
        if (!note.hasAlarm) {
            cancel(note)
            return
        }
        val hour = note.alarmHour!!
        val minute = note.alarmMinute!!
        var targetDate = LocalDate.of(note.year, note.month, note.day)
        if (note.alarmDayBefore) targetDate = targetDate.minusDays(1)
        val dateTime = LocalDateTime.of(
            targetDate.year, targetDate.monthValue, targetDate.dayOfMonth, hour, minute
        )
        if (dateTime.isBefore(LocalDateTime.now())) {
            cancel(note)
            return
        }
        val title = if (note.alarmDayBefore) "Recordatorio (día anterior)" else "Recordatorio"
        val body = buildString {
            append("${note.day}/${note.month}/${note.year}")
            if (note.hasText) {
                append(" · ")
                append(note.text.take(80))
            } else {
                append(" · Alarma de nota")
            }
        }
        scheduleAt(note.key, dateTime, title, body)
    }

    fun cancel(note: DayNote) = cancel(note.key)

    fun cancel(key: String) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            key.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }

    fun rescheduleAll(notes: Collection<DayNote>) {
        notes.filter { it.hasAlarm }.forEach { schedule(it) }
    }

    // --- Alarmas automáticas por turno -----------------------------------

    /**
     * Deja programadas exactamente las alarmas de turno que tocan para el
     * centro seleccionado: programa las nuevas, actualiza las que cambiaron
     * de hora y cancela las que ya no existen (día borrado, turno editado,
     * cambio de centro...). Las claves programadas se recuerdan en
     * SharedPreferences para poder cancelar las obsoletas tras reiniciar.
     */
    /** Devuelve las alarmas que quedan programadas, ordenadas por disparo. */
    fun resyncShiftAlarms(
        center: String,
        assignments: Map<String, DayAssignment>,
        shifts: List<Shift>
    ): List<PlannedShiftAlarm> {
        val planned = ShiftAlarmLogic.plannedAlarms(center, assignments, shifts)
        val plannedKeys = planned.map { it.key }.toSet()

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val previouslyScheduled = prefs.getStringSet(KEY_SCHEDULED_SHIFT_ALARMS, emptySet())
            ?: emptySet()
        (previouslyScheduled - plannedKeys).forEach { cancel(it) }

        planned.forEach { alarm ->
            scheduleAt(
                key = alarm.key,
                dateTime = alarm.triggerAt,
                title = "Turno ${alarm.shift.name}",
                body = shiftAlarmBody(alarm)
            )
        }
        prefs.edit().putStringSet(KEY_SCHEDULED_SHIFT_ALARMS, plannedKeys).apply()
        return planned
    }

    private fun shiftAlarmBody(alarm: PlannedShiftAlarm): String {
        val shift = alarm.shift
        val dayLabel = alarm.date.format(
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es", "ES"))
        ).replaceFirstChar { it.uppercase() }
        val start = if (shift.startHour != null) {
            val sm = (shift.startMinute ?: 0).toString().padStart(2, '0')
            " · empieza ${shift.startHour}:$sm"
        } else ""
        return "$dayLabel$start"
    }

    // --- Núcleo común ------------------------------------------------------

    private fun scheduleAt(key: String, dateTime: LocalDateTime, title: String, body: String) {
        val triggerAt = dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_TITLE, title)
            putExtra(AlarmReceiver.EXTRA_BODY, body)
            putExtra(AlarmReceiver.EXTRA_NOTE_KEY, key)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            key.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (canScheduleExact()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, triggerAt, pending
                    )
                } else {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                }
            } else {
                // Sin permiso de exacta: inexacta, mejor cerca que nunca.
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (e: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    private companion object {
        const val PREFS_NAME = "txandaka_alarms"
        const val KEY_SCHEDULED_SHIFT_ALARMS = "scheduled_shift_alarm_keys"
    }
}
