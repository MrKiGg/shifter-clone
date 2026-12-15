package com.lrhsoft.shifterclone.export

import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.Shift
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Generación del contenido .ics, separada del Intent/FileProvider
 * para poder probarla en tests JVM.
 */
object IcsBuilder {

    private val dateTimeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    fun build(
        from: LocalDate,
        to: LocalDate,
        assignments: Map<String, DayAssignment>,
        shifts: List<Shift>,
        includeRest: Boolean = false,
        now: LocalDateTime = LocalDateTime.now()
    ): String {
        val shiftMap = shifts.associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//Txandaka//ES")
        sb.appendLine("CALSCALE:GREGORIAN")
        sb.appendLine("METHOD:PUBLISH")

        var cursor = from
        while (!cursor.isAfter(to)) {
            val key = "${cursor.year}-${cursor.monthValue}-${cursor.dayOfMonth}"
            val ids = assignments[key]?.shiftIds.orEmpty()
            for (id in ids) {
                val shift = shiftMap[id] ?: continue
                if (shift.isRest && !includeRest) continue

                val (startDt, endDt) = dateTimes(cursor, shift)
                sb.appendLine("BEGIN:VEVENT")
                sb.appendLine("UID:txandaka-$key-${shift.id}@txandaka")
                sb.appendLine("DTSTAMP:${now.format(dateTimeFmt)}Z")
                if (shift.startHour == null) {
                    sb.appendLine("DTSTART;VALUE=DATE:${cursor.format(DateTimeFormatter.BASIC_ISO_DATE)}")
                    sb.appendLine("DTEND;VALUE=DATE:${cursor.plusDays(1).format(DateTimeFormatter.BASIC_ISO_DATE)}")
                } else {
                    sb.appendLine("DTSTART:${startDt.format(dateTimeFmt)}")
                    sb.appendLine("DTEND:${endDt.format(dateTimeFmt)}")
                }
                sb.appendLine("SUMMARY:${escapeText("Turno: ${shift.name} (${shift.abbreviation})")}")
                sb.appendLine("DESCRIPTION:Exportado desde Txandaka")
                sb.appendLine("END:VEVENT")
            }
            cursor = cursor.plusDays(1)
        }
        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }

    /** Inicio/fin del evento; un turno que cruza medianoche termina al día siguiente. */
    fun dateTimes(date: LocalDate, shift: Shift): Pair<LocalDateTime, LocalDateTime> {
        if (shift.startHour == null || shift.endHour == null) {
            return date.atStartOfDay() to date.plusDays(1).atStartOfDay()
        }
        val start = LocalDateTime.of(
            date.year, date.month, date.dayOfMonth,
            shift.startHour, shift.startMinute ?: 0
        )
        var end = LocalDateTime.of(
            date.year, date.month, date.dayOfMonth,
            shift.endHour, shift.endMinute ?: 0
        )
        if (!end.isAfter(start)) end = end.plusDays(1)
        return start to end
    }

    private fun escapeText(text: String): String = text
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\n", "\\n")
}
