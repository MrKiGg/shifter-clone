package com.lrhsoft.shifterclone.export

import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.Shift
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class ShareMonthLogicTest {

    private val shifts = Shift.DEFAULT_SHIFTS
    private fun id(abbreviation: String) =
        shifts.first { it.abbreviation == abbreviation }.id

    private fun assignment(year: Int, month: Int, day: Int, vararg ids: String) =
        DayAssignment(year, month, day, ids.toList())

    @Test
    fun legendOnlyPresentShiftsInUserOrder() {
        val assignments = mapOf(
            "2026-12-1" to assignment(2026, 12, 1, id("N")),
            "2026-12-2" to assignment(2026, 12, 2, id("M")),
            "2026-12-18" to assignment(2026, 12, 18, id("T"), id("N")),
            // Día de enero: no cuenta para diciembre.
            "2027-1-1" to assignment(2027, 1, 1, id("V"))
        )
        val legend = ShareMonthLogic.legendShifts(
            YearMonth.of(2026, 12), assignments, shifts
        )
        // Orden de la lista del usuario (M, T, N), no el de aparición.
        assertEquals(listOf("M", "T", "N"), legend.map { it.abbreviation })
    }

    @Test
    fun legendEmptyMonth() {
        assertEquals(
            emptyList<Shift>(),
            ShareMonthLogic.legendShifts(YearMonth.of(2026, 12), emptyMap(), shifts)
        )
    }

    @Test
    fun monthTitleInSpanish() {
        assertEquals("Diciembre 2026", ShareMonthLogic.monthTitle(YearMonth.of(2026, 12)))
        assertEquals("Enero 2027", ShareMonthLogic.monthTitle(YearMonth.of(2027, 1)))
    }

    @Test
    fun fileNameSanitizesCenter() {
        assertEquals(
            "txandaka-2026-12-basurto.png",
            ShareMonthLogic.fileName(YearMonth.of(2026, 12), "Basurto")
        )
        assertEquals(
            "txandaka-2027-01-hospital-de-cruces.png",
            ShareMonthLogic.fileName(YearMonth.of(2027, 1), "Hospital de Cruces")
        )
        assertEquals(
            "txandaka-2026-12-urduliz.png",
            ShareMonthLogic.fileName(YearMonth.of(2026, 12), "Urduliz ")
        )
        assertEquals(
            "txandaka-2026-12-centro.png",
            ShareMonthLogic.fileName(YearMonth.of(2026, 12), "  ")
        )
    }

    @Test
    fun scheduleLabelOnlyWithFullSchedule() {
        val manana = shifts.first { it.abbreviation == "M" }
        val libre = shifts.first { it.abbreviation == "L" }
        assertEquals("7:00–15:00", ShareMonthLogic.scheduleLabel(manana))
        assertNull(ShareMonthLogic.scheduleLabel(libre))
        assertEquals(
            "7:05–15:30",
            ShareMonthLogic.scheduleLabel(
                manana.copy(startMinute = 5, endMinute = 30)
            )
        )
    }

    @Test
    fun imageHeightGrowsWithLegendRows() {
        val none = ShareMonthLogic.imageHeightDp(0, hasNotes = false)
        val two = ShareMonthLogic.imageHeightDp(2, hasNotes = false)
        val three = ShareMonthLogic.imageHeightDp(3, hasNotes = false)
        val threeWithNotes = ShareMonthLogic.imageHeightDp(3, hasNotes = true)
        assertEquals(44, three - two)
        assertEquals(22, threeWithNotes - three)
        assertEquals(true, two > none)
    }
}
