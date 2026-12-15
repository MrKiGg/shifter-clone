package com.lrhsoft.shifterclone.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.DayNote
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.ui.screens.BottomModeBar
import com.lrhsoft.shifterclone.ui.screens.EditMode
import com.lrhsoft.shifterclone.ui.screens.MonthGrid
import com.lrhsoft.shifterclone.ui.screens.PaintPaletteBar
import com.lrhsoft.shifterclone.ui.screens.TopTab
import com.lrhsoft.shifterclone.ui.screens.TopTabBar
import com.lrhsoft.shifterclone.ui.screens.TxandakaHeader
import com.lrhsoft.shifterclone.ui.theme.ShifterTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.YearMonth

/**
 * Capturas de la pantalla de mes (fase 1 visual Txandaka).
 *
 * Datos falsos deterministas: diciembre de 2026 con hoy fijo en el
 * lunes 14, para que la captura no cambie según el día en que corra
 * CI. Se graban con recordRoborazziDebug y se suben como artefacto.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h892dp")
class MonthScreenScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun monthScreenLight() {
        composeRule.setContent {
            ShifterTheme(darkTheme = false) {
                MonthScreenFixture()
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/month_light.png")
    }

    @Test
    fun monthScreenDark() {
        composeRule.setContent {
            ShifterTheme(darkTheme = true) {
                MonthScreenFixture()
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/month_dark.png")
    }
}

@Composable
private fun MonthScreenFixture() {
    val shifts = Shift.DEFAULT_SHIFTS
    val byAbbreviation = shifts.associateBy { it.abbreviation }
    // Patrón de diciembre de 2026; el 18 lleva dos turnos (T + N).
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

    Column(
        modifier = Modifier
            .size(width = 412.dp, height = 892.dp)
            .background(MaterialTheme.colorScheme.background)
    ) {
        TxandakaHeader(
            selectedCenter = "Basurto",
            title = "Diciembre 2026",
            subtitle = "Hoy: Mañana 07:00–15:00",
            onCenterClick = {},
            onPrevious = {},
            onNext = {},
            onProfile = {},
            onContracts = {},
            onStats = {},
            onExport = {},
            onToday = {}
        )
        TopTabBar(
            selected = TopTab.MONTH,
            onSelect = {}
        )
        MonthGrid(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            yearMonth = YearMonth.of(2026, 12),
            assignments = assignments,
            shifts = shifts,
            notes = notes,
            selectedRange = null,
            selectedCenter = "Basurto",
            today = LocalDate.of(2026, 12, 14),
            onDayClick = { _, _, _ -> },
            onDayLongClick = { _, _, _ -> }
        )
        PaintPaletteBar(
            shifts = shifts,
            selectedId = byAbbreviation["M"]?.id,
            isEraser = false,
            onSelectShift = {},
            onSelectEraser = {}
        )
        BottomModeBar(
            mode = EditMode.PAINT,
            patternActive = false,
            onPaint = {},
            onEdit = {},
            onPattern = {},
            onShifts = {}
        )
    }
}
