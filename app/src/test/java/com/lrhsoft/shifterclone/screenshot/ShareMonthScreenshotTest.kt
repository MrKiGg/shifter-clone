package com.lrhsoft.shifterclone.screenshot

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.github.takahirom.roborazzi.captureRoboImage
import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.DayNote
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.ui.components.ShareMonthImageContent
import com.lrhsoft.shifterclone.ui.components.ShareMonthRequest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.YearMonth

/**
 * Captura de la imagen que se comparte (diciembre de 2026, hoy fijo
 * el 14, notas y día 18 con doble turno): es la evidencia del diseño.
 * La imagen sale siempre en claro, así que solo hay una captura; el
 * texto de las notas no debe verse, solo el punto ámbar.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h900dp")
class ShareMonthScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun shareMonthImage() {
        val shifts = Shift.DEFAULT_SHIFTS
        val byAbbreviation = shifts.associateBy { it.abbreviation }
        val plan = mapOf(
            1 to listOf("M"), 2 to listOf("M"), 3 to listOf("T"), 4 to listOf("T"),
            5 to listOf("N"), 6 to listOf("L"), 7 to listOf("L"), 8 to listOf("M"),
            9 to listOf("M"), 10 to listOf("M"), 11 to listOf("T"), 12 to listOf("T"),
            13 to listOf("L"), 14 to listOf("M"), 15 to listOf("M"), 16 to listOf("T"),
            17 to listOf("T"), 18 to listOf("T", "N"), 19 to listOf("N"), 20 to listOf("L"),
            21 to listOf("L"), 22 to listOf("M"), 23 to listOf("M"), 24 to listOf("T"),
            25 to listOf("V"), 26 to listOf("V"), 27 to listOf("L"), 28 to listOf("M"),
            29 to listOf("M"), 30 to listOf("T"), 31 to listOf("N")
        )
        val assignments = plan.map { (day, abbreviations) ->
            val key = "2026-12-$day"
            key to DayAssignment(
                year = 2026,
                month = 12,
                day = day,
                shiftIds = abbreviations.mapNotNull { byAbbreviation[it]?.id }
            )
        }.toMap()
        val notes = mapOf(
            "2026-12-14" to DayNote(
                year = 2026, month = 12, day = 14,
                text = "Revisión", alarmHour = 6, alarmMinute = 30
            ),
            "2026-12-9" to DayNote(
                year = 2026, month = 12, day = 9,
                text = "Reunión de equipo"
            ),
            "2026-12-18" to DayNote(
                year = 2026, month = 12, day = 18,
                text = "Doble turno"
            ),
            "2026-12-24" to DayNote(
                year = 2026, month = 12, day = 24,
                text = "Cena familiar"
            )
        )
        composeRule.setContent {
            ShareMonthImageContent(
                ShareMonthRequest(
                    yearMonth = YearMonth.of(2026, 12),
                    center = "Basurto",
                    assignments = assignments,
                    shifts = shifts,
                    notes = notes,
                    today = LocalDate.of(2026, 12, 14)
                )
            )
        }
        composeRule.onNodeWithTag("share-month-image")
            .captureRoboImage("src/test/snapshots/share_month.png")
    }
}
