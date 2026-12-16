package com.lrhsoft.shifterclone.export

import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.Shift
import java.text.Normalizer
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Lógica pura de «Compartir mes como imagen»: qué turnos van en la
 * leyenda, título y nombre de fichero. Sin Android ni Compose para
 * poder testearla en JVM.
 */
object ShareMonthLogic {

    /** Ancho de la imagen en dp; se renderiza a densidad 3 → 1080 px. */
    const val IMAGE_WIDTH_DP = 360
    const val IMAGE_DENSITY = 3f

    /**
     * Turnos presentes en el mes compartido, en el orden en que el
     * usuario los tiene en su lista (no alfabético: respeta su orden).
     * Solo cuentan los días del propio mes, no los vecinos atenuados.
     */
    fun legendShifts(
        yearMonth: YearMonth,
        assignments: Map<String, DayAssignment>,
        shifts: List<Shift>
    ): List<Shift> {
        val presentIds = assignments.values
            .filter { it.year == yearMonth.year && it.month == yearMonth.monthValue }
            .flatMap { it.shiftIds }
            .toSet()
        return shifts.filter { it.id in presentIds }
    }

    /** «Diciembre 2026» en español, con mayúscula inicial. */
    fun monthTitle(yearMonth: YearMonth): String {
        val monthName = yearMonth.month
            .getDisplayName(TextStyle.FULL, Locale("es", "ES"))
            .replaceFirstChar { it.uppercase() }
        return "$monthName ${yearMonth.year}"
    }

    /** «txandaka-2026-12-basurto.png»; centro saneado sin acentos. */
    fun fileName(yearMonth: YearMonth, center: String): String {
        val month = yearMonth.monthValue.toString().padStart(2, '0')
        val slug = slugify(center).ifBlank { "centro" }
        return "txandaka-${yearMonth.year}-$month-$slug.png"
    }

    /** «7:00–15:00» si el turno tiene horario completo; si no, null. */
    fun scheduleLabel(shift: Shift): String? {
        val startHour = shift.startHour ?: return null
        val endHour = shift.endHour ?: return null
        fun time(hour: Int, minute: Int?) =
            "$hour:${(minute ?: 0).toString().padStart(2, '0')}"
        return "${time(startHour, shift.startMinute)}–${time(endHour, shift.endMinute)}"
    }

    /**
     * Alto total de la imagen en dp para [legendCount] turnos en la
     * leyenda (dos por fila). Debe casar con el layout de
     * ShareMonthImageContent: cabecera 92 + rejilla 500 + leyenda.
     */
    fun imageHeightDp(legendCount: Int, hasNotes: Boolean): Int {
        val legendRows = (legendCount + 1) / 2
        val legend = if (legendCount == 0) 10 else 28 + legendRows * 50
        val notesLine = if (hasNotes) 22 else 0
        return 92 + 500 + legend + notesLine + 14
    }

    private fun slugify(text: String): String {
        val withoutAccents = Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return withoutAccents.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
    }
}
