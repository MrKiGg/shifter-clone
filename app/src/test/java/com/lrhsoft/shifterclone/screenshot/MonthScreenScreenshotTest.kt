package com.lrhsoft.shifterclone.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import com.lrhsoft.shifterclone.ui.components.MonthSheetWithSpiral
import com.lrhsoft.shifterclone.ui.screens.BottomModeBar
import com.lrhsoft.shifterclone.ui.screens.EditMode
import com.lrhsoft.shifterclone.ui.screens.MonthGrid
import com.lrhsoft.shifterclone.ui.screens.MonthFlipLayers
import com.lrhsoft.shifterclone.ui.screens.MonthParallaxLayers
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

    // Estado intermedio del deslizamiento con parallax hacia enero
    // (progreso fijo -0,45): ambos meses visibles, diciembre
    // desplazado y encogido, enero entrando detrás con parallax.
    @Test
    fun monthParallaxLight() {
        composeRule.setContent {
            ShifterTheme(darkTheme = false) {
                MonthScreenFixture(parallaxProgress = -0.45f)
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/month_parallax_light.png")
    }

    // Estado intermedio del paso de hoja con flechas hacia enero
    // (progreso fijo 0,62): la hoja de diciembre ya va por el
    // reverso en blanco sobre la fila de pestañas y enero queda
    // al descubierto debajo.
    @Test
    fun monthFlipLight() {
        composeRule.setContent {
            ShifterTheme(darkTheme = false) {
                MonthScreenFixture(flipProgress = 0.62f)
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/month_flip_light.png")
    }

    @Test
    fun monthFlipDark() {
        composeRule.setContent {
            ShifterTheme(darkTheme = true) {
                MonthScreenFixture(flipProgress = 0.62f)
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/month_flip_dark.png")
    }

    @Test
    fun monthParallaxDark() {
        composeRule.setContent {
            ShifterTheme(darkTheme = true) {
                MonthScreenFixture(parallaxProgress = -0.45f)
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/month_parallax_dark.png")
    }
}

@Composable
private fun MonthScreenFixture(parallaxProgress: Float = 0f, flipProgress: Float = 0f) {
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
    val december = plan.map { (day, abbreviations) ->
        val key = "2026-12-$day"
        key to DayAssignment(
            year = 2026,
            month = 12,
            day = day,
            shiftIds = abbreviations.mapNotNull { byAbbreviation[it]?.id }
        )
    }.toMap()
    // Enero de 2027 para la captura intermedia del parallax.
    val januaryPlan = mapOf(
        1 to "L", 2 to "L", 3 to "M", 4 to "M", 5 to "T", 6 to "T",
        7 to "N", 8 to "L", 9 to "L", 10 to "M", 11 to "M", 12 to "T",
        13 to "T", 14 to "N", 15 to "L", 16 to "L", 17 to "M", 18 to "M",
        19 to "T", 20 to "T", 21 to "N", 22 to "L", 23 to "L", 24 to "M",
        25 to "M", 26 to "T", 27 to "T", 28 to "N", 29 to "L", 30 to "L",
        31 to "M"
    )
    val january = januaryPlan.map { (day, abbreviation) ->
        val key = "2027-1-$day"
        key to DayAssignment(
            year = 2027,
            month = 1,
            day = day,
            shiftIds = listOfNotNull(byAbbreviation[abbreviation]?.id)
        )
    }.toMap()
    // Vecino anterior visible en diciembre: 30 de noviembre con
    // turno; los de enero ya salen del plan de enero (vecinos
    // atenuados pero pintados, decisión de Jefe 2026-12-21).
    val november = mapOf(
        "2026-11-30" to DayAssignment(
            year = 2026, month = 11, day = 30,
            shiftIds = listOfNotNull(byAbbreviation["T"]?.id)
        )
    )
    val assignments = december + january + november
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
        "2027-1-3" to DayNote(
            year = 2027, month = 1, day = 3,
            text = "Guardia"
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
            titleProgress = when {
                flipProgress != 0f -> ({ -flipProgress })
                parallaxProgress != 0f -> ({ parallaxProgress })
                else -> null
            },
            titleNext = "Enero 2027",
            titlePrevious = "Noviembre 2026",
            onCenterClick = {},
            onProfile = {},
            onContracts = {},
            onStats = {},
            onExport = {},
            onToday = {}
        )
        TopTabBar(
            selected = TopTab.MONTH,
            onSelect = {},
            onPrevious = {},
            onNext = {}
        )
        @Composable
        fun grid(yearMonth: YearMonth) {
            MonthGrid(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 4.dp),
                yearMonth = yearMonth,
                assignments = assignments,
                shifts = shifts,
                notes = notes,
                selectedRange = null,
                selectedCenter = "Basurto",
                today = LocalDate.of(2026, 12, 14),
                onDayClick = { _, _, _ -> },
                onDayLongClick = { _, _, _ -> }
            )
        }
        // Misma espiral fija que en la app, sobre la hoja.
        MonthSheetWithSpiral(modifier = Modifier.weight(1f)) {
            if (flipProgress != 0f) {
                MonthFlipLayers(
                    progress = { flipProgress },
                    direction = 1,
                    showBack = true,
                    modifier = Modifier.fillMaxSize(),
                    below = { grid(YearMonth.of(2027, 1)) },
                    sheet = { grid(YearMonth.of(2026, 12)) }
                )
            } else if (parallaxProgress == 0f) {
                Box(Modifier.fillMaxSize()) { grid(YearMonth.of(2026, 12)) }
            } else {
                MonthParallaxLayers(
                    progress = { parallaxProgress },
                    showIncoming = true,
                    modifier = Modifier.fillMaxSize(),
                    incoming = { grid(YearMonth.of(2027, 1)) },
                    current = { grid(YearMonth.of(2026, 12)) }
                )
            }
        }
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
