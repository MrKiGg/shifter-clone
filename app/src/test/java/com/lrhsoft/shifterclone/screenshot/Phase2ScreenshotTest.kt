package com.lrhsoft.shifterclone.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.model.ShiftBreakdown
import com.lrhsoft.shifterclone.model.StatsSummary
import com.lrhsoft.shifterclone.model.WorkContract
import com.lrhsoft.shifterclone.ui.components.ContractsContent
import com.lrhsoft.shifterclone.ui.components.ShiftEditorForm
import com.lrhsoft.shifterclone.ui.components.ShiftEditorState
import com.lrhsoft.shifterclone.ui.components.StatsContent
import com.lrhsoft.shifterclone.ui.components.StatsPeriod
import com.lrhsoft.shifterclone.ui.theme.LocalTxandakaColors
import com.lrhsoft.shifterclone.ui.theme.ShifterTheme
import com.lrhsoft.shifterclone.ui.theme.shiftOnTint
import com.lrhsoft.shifterclone.ui.theme.shiftTint
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.YearMonth

/**
 * Capturas de la fase 2 visual: editor de turno, estadísticas,
 * contratos y widgets, en claro y oscuro con datos deterministas
 * (diciembre de 2026, hoy fijo el lunes 14).
 *
 * Editor/estadísticas/contratos renderizan el contenido real de la
 * app (extraído de su diálogo/hoja). El widget es una réplica fiel
 * en Compose: Glance se renderiza como RemoteViews en el launcher
 * y no se puede capturar con Roborazzi en JVM; la réplica usa los
 * mismos tokens y helpers (shiftTint/shiftOnTint) que el widget.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h1420dp")
class Phase2ScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun editorLight() = capture(dark = false, name = "editor_light.png") { EditorFixture() }

    @Test
    fun editorDark() = capture(dark = true, name = "editor_dark.png") { EditorFixture() }

    @Test
    fun statsLight() = capture(dark = false, name = "stats_light.png") { StatsFixture() }

    @Test
    fun statsDark() = capture(dark = true, name = "stats_dark.png") { StatsFixture() }

    @Test
    fun contractsLight() = capture(dark = false, name = "contracts_light.png") { ContractsFixture() }

    @Test
    fun contractsDark() = capture(dark = true, name = "contracts_dark.png") { ContractsFixture() }

    @Test
    fun widgetLight() = capture(dark = false, name = "widget_light.png") { WidgetFixture() }

    @Test
    fun widgetDark() = capture(dark = true, name = "widget_dark.png") { WidgetFixture() }

    private fun capture(dark: Boolean, name: String, content: @Composable () -> Unit) {
        composeRule.setContent {
            ShifterTheme(darkTheme = dark) {
                content()
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/$name")
    }
}

@Composable
private fun EditorFixture() {
    val manana = Shift.DEFAULT_SHIFTS.first { it.abbreviation == "M" }
    Column(
        modifier = Modifier
            .size(width = 412.dp, height = 1340.dp)
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant
            )
        ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Text(
                "Editar turno",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(14.dp))
            ShiftEditorForm(state = ShiftEditorState(manana))
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(onClick = {}) { Text("Cancelar") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = {}) { Text("Guardar") }
            }
        }
        }
    }
}

@Composable
private fun StatsFixture() {
    val byAbbr = Shift.DEFAULT_SHIFTS.associateBy { it.abbreviation }
    val summary = StatsSummary(
        from = LocalDate.of(2026, 12, 1),
        to = LocalDate.of(2026, 12, 31),
        totalDays = 31,
        workDays = 22,
        restDays = 8,
        emptyDays = 1,
        totalHours = 176.0,
        totalEarnings = 2176.0,
        byShift = listOf(
            ShiftBreakdown(byAbbr.getValue("M"), 10, 80.0, 960.0),
            ShiftBreakdown(byAbbr.getValue("T"), 8, 64.0, 768.0),
            ShiftBreakdown(byAbbr.getValue("N"), 4, 32.0, 448.0),
            ShiftBreakdown(byAbbr.getValue("L"), 6, 0.0, 0.0),
            ShiftBreakdown(byAbbr.getValue("V"), 2, 0.0, 0.0)
        )
    )
    Surface(
        modifier = Modifier.size(width = 412.dp, height = 1060.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        StatsContent(
            summary = summary,
            period = StatsPeriod.MONTH,
            yearMonth = YearMonth.of(2026, 12),
            onPeriodChange = {},
            onPrevious = {},
            onNext = {}
        )
    }
}

@Composable
private fun ContractsFixture() {
    val contracts = listOf(
        WorkContract(
            id = "c1",
            name = "Contrato Basurto",
            startDate = "2026-09-01",
            endDate = "2027-08-31",
            center = "Basurto",
            hasTurnicidad = true
        ),
        WorkContract(
            id = "c2",
            name = "Sustitución Cruces",
            startDate = "2026-01-15",
            endDate = "2026-06-30",
            center = "Cruces",
            hasTurnicidad = true
        ),
        WorkContract(
            id = "c3",
            name = "Contrato Navidad",
            startDate = "2026-12-20",
            endDate = "2027-01-15",
            center = "Basurto",
            hasTurnicidad = false
        )
    )
    Surface(
        modifier = Modifier.size(width = 412.dp, height = 980.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        ContractsContent(
            contracts = contracts,
            defaultYearMonth = YearMonth.of(2026, 12),
            today = LocalDate.of(2026, 12, 14),
            initialFilterMonth = 0,
            onSaveContracts = {},
            onOpenContract = {},
            onDismiss = {}
        )
    }
}

/**
 * Réplica fiel de los widgets de mes y de hoy (Glance no se puede
 * capturar en JVM). Mismos tokens, tintes, pastilla de hoy y punto
 * de nota que MonthCalendarWidget/TodayWidget.
 */
@Composable
private fun WidgetFixture() {
    val scheme = MaterialTheme.colorScheme
    val extra = LocalTxandakaColors.current
    val dark = extra.darkTheme
    val shifts = Shift.DEFAULT_SHIFTS.associateBy { it.abbreviation }
    val plan = mapOf(
        1 to "M", 2 to "M", 3 to "T", 4 to "T", 5 to "N", 6 to "L", 7 to "L",
        8 to "M", 9 to "M", 10 to "M", 11 to "T", 12 to "T", 13 to "L",
        14 to "M", 15 to "M", 16 to "T", 17 to "T", 18 to "T", 19 to "N",
        20 to "L", 21 to "L", 22 to "M", 23 to "M", 24 to "T", 25 to "V",
        26 to "V", 27 to "L", 28 to "M", 29 to "M", 30 to "T", 31 to "N"
    )
    val noteDays = setOf(9, 14, 18, 24)
    // Diciembre de 2026 empieza en martes: un hueco (30 nov) al inicio.
    val cells: List<Int?> = listOf(null) + (1..31).toList() + listOf(null, null, null)

    Column(
        modifier = Modifier
            .size(width = 412.dp, height = 700.dp)
            .background(scheme.background)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Widget de mes
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surface)
                .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Diciembre 2026",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text("Basurto", fontSize = 11.sp, color = scheme.onSurfaceVariant)
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("L", "M", "X", "J", "V", "S", "D").forEach { d ->
                    Text(
                        d,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            cells.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        val shift = day?.let { plan[it] }?.let { shifts[it] }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(1.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        shift != null -> shiftTint(shift.toComposeColor(), dark)
                                        day != null -> scheme.surfaceVariant.copy(alpha = 0.6f)
                                        else -> scheme.surface
                                    }
                                )
                                .padding(vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (day == 14) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(extra.monthOutline)
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        "14",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (dark) extra.header else extra.onHeader
                                    )
                                }
                            } else {
                                Text(
                                    text = day?.toString() ?: " ",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = when {
                                        day == null -> scheme.onSurfaceVariant
                                        shift != null -> shiftOnTint(shift.toComposeColor(), dark)
                                        else -> scheme.onSurface
                                    }
                                )
                            }
                            Text(
                                text = when {
                                    shift != null && day in noteDays -> "${shift.abbreviation} •"
                                    shift != null -> shift.abbreviation
                                    else -> " "
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = shift?.let { shiftOnTint(it.toComposeColor(), dark) }
                                    ?: extra.noteDot
                            )
                        }
                    }
                }
            }
        }

        // Widget de hoy / próximo turno
        val manana = shifts.getValue("M")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(extra.header)
                .padding(14.dp)
        ) {
            Text(
                "Lunes, 14 de diciembre · Basurto",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = extra.onHeaderMuted
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(shiftTint(manana.toComposeColor(), dark))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        "M",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = shiftOnTint(manana.toComposeColor(), dark)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "Mañana",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = extra.onHeader
                    )
                    Text("7:00–15:00", fontSize = 13.sp, color = extra.onHeaderMuted)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("✎ Revisión", fontSize = 12.sp, color = extra.onHeader)
            Spacer(Modifier.height(6.dp))
            Text(
                "Próximo: Mañana · M 7:00",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = extra.onHeaderMuted
            )
        }
    }
}
